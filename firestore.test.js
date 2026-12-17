const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_shopkeeper_1";
const BOB_UID = "bob_shopkeeper_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot read or write any shop, customer, or transaction", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("customers").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").set({
      userId: ALICE_UID,
      name: "Karim",
      phone: "01711112222",
      note: "",
      totalBaki: 500,
      totalJoma: 0,
      netBalance: 500,
      transactionCount: 1,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Cross-user isolation: Alice cannot read, list, or write Bob's ledger data", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      shopName: "Bob Enterprise",
      ownerName: "Bob",
      phone: "01800000000",
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(BOB_UID).collection("customers").doc("bob_cust_1").set({
      userId: BOB_UID,
      name: "Rahim",
      phone: "01700000000",
      note: "Market",
      totalBaki: 1200,
      totalJoma: 200,
      netBalance: 1000,
      transactionCount: 2,
      createdAt: past,
      updatedAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("customers").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("customers").doc("bob_cust_1").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("customers").doc("bob_cust_1").update({
      name: "Hijacked",
      phone: "01700000000",
      note: "",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("customers").doc("bob_cust_1").delete()
  );
});

test("ShopProfile: owner create, partial update, and ghost/future-timestamp rejections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      shopName: "বিসমিল্লাহ স্টোর",
      ownerName: "আলী সাহেব",
      phone: "01712345678",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    profileRef.update({
      shopName: "বিসমিল্লাহ সুপার স্টোর",
      ownerName: "আলী সাহেব",
      phone: "01712345678",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field on update
  await assertFails(
    profileRef.update({
      shopName: "Updated",
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      shopName: "Future Shop",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Customers & Transactions: atomic batch create, list, action-based updates, and negative guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Empty list query must succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").orderBy("updatedAt", "desc").get()
  );

  // Atomic batch create: customer + initial BAKI transaction (mirrors BakiRepository.addCustomer)
  const customerRef = aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1");
  const txRef = customerRef.collection("transactions").doc("tx_1");
  const batch = aliceDb.batch();
  batch.set(customerRef, {
    userId: ALICE_UID,
    name: "করিম মিয়া",
    phone: "01711223344",
    note: "বাজার রোড",
    totalBaki: 1500.0,
    totalJoma: 0.0,
    netBalance: 1500.0,
    transactionCount: 1,
    createdAt: created,
    updatedAt: created,
  });
  batch.set(txRef, {
    userId: ALICE_UID,
    customerId: "cust_1",
    type: "BAKI",
    amount: 1500.0,
    note: "পূর্বের বাকি হিসাব",
    createdAt: created,
    updatedAt: created,
  });
  await assertSucceeds(batch.commit());

  // Mirror Kotlin list queries
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").orderBy("updatedAt", "desc").get()
  );
  await assertSucceeds(
    customerRef.collection("transactions").orderBy("createdAt", "desc").get()
  );

  // Action 1: Update customer info
  await assertSucceeds(
    customerRef.update({
      name: "করিম উদ্দিন",
      phone: "01711223355",
      note: "নতুন বাজার",
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Action 2: Update balance after JOMA transaction
  const tx2Ref = customerRef.collection("transactions").doc("tx_2");
  await assertSucceeds(
    tx2Ref.set({
      userId: ALICE_UID,
      customerId: "cust_1",
      type: "JOMA",
      amount: 500.0,
      note: "নগদ জমা",
      createdAt: new Date(Date.now() - 2500),
      updatedAt: new Date(Date.now() - 2500),
    })
  );
  await assertSucceeds(
    customerRef.update({
      totalBaki: 1500.0,
      totalJoma: 500.0,
      netBalance: 1000.0,
      transactionCount: 2,
      updatedAt: new Date(Date.now() - 2500),
    })
  );

  // Action 3: Mark reminder sent
  await assertSucceeds(
    customerRef.update({
      lastReminderAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Negative tests:
  // 1. Including @DocumentId "id" field must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_bad").set({
      id: "cust_bad",
      userId: ALICE_UID,
      name: "Bad",
      phone: "",
      note: "",
      totalBaki: 0,
      totalJoma: 0,
      netBalance: 0,
      transactionCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // 2. Mixed update action fields (e.g. changing name AND netBalance together) must fail
  await assertFails(
    customerRef.update({
      name: "Hack",
      netBalance: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 3. Transaction with amount <= 0 or invalid type must fail
  await assertFails(
    customerRef.collection("transactions").doc("tx_bad_amt").set({
      userId: ALICE_UID,
      customerId: "cust_1",
      type: "BAKI",
      amount: 0,
      note: "",
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    customerRef.collection("transactions").doc("tx_bad_type").set({
      userId: ALICE_UID,
      customerId: "cust_1",
      type: "DISCOUNT",
      amount: 100,
      note: "",
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 4. Transaction for non-existent customer must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("ghost_cust")
      .collection("transactions").doc("tx_orphan").set({
        userId: ALICE_UID,
        customerId: "ghost_cust",
        type: "BAKI",
        amount: 200,
        note: "",
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // 5. Delete transaction & customer succeed for owner
  await assertSucceeds(tx2Ref.delete());
  await assertSucceeds(txRef.delete());
  await assertSucceeds(customerRef.delete());
});
