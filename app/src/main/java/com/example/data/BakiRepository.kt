package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max

class BakiRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("Google দিয়ে সাইন ইন করা আবশ্যক।")
  }

  private fun verifyMatchingUser(userId: String): String {
    val uid = requireUserId()
    check(uid == userId) { "ব্যবহারকারীর পরিচয় মেলেনি।" }
    return uid
  }

  private fun handleStreamError(error: Throwable, operationType: OperationType, path: String, uid: String): Nothing {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val exceptionToLog = firestoreError ?: (error as? Exception)
    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
      handleFirestoreError(exceptionToLog, operationType, path)
    }
    throw error
  }

  fun observeShopProfile(userId: String): Flow<ShopProfile?> = flow {
    val uid = verifyMatchingUser(userId)
    val docRef = db.collection("users").document(uid)
    emitAll(
      docRef.snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(ShopProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          handleStreamError(error, OperationType.GET, docRef.path, uid)
        }
    )
  }

  suspend fun saveShopProfile(
    userId: String,
    shopName: String,
    ownerName: String,
    phone: String,
  ): Result<Unit> {
    val trimmedShop = shopName.trim()
    val trimmedOwner = ownerName.trim()
    val trimmedPhone = phone.trim()
    var path = "users/$userId"
    return try {
      val uid = verifyMatchingUser(userId)
      require(trimmedShop.length in 1..80) { "দোকানের নাম ১ থেকে ৮০ অক্ষরের মধ্যে হতে হবে।" }
      require(trimmedOwner.length <= 80) { "মালিকের নাম সর্বোচ্চ ৮০ অক্ষরের হতে পারবে।" }
      require(trimmedPhone.length <= 25) { "ফোন নম্বর সর্বোচ্চ ২৫ অক্ষরের হতে পারবে।" }

      val docRef = db.collection("users").document(uid)
      path = docRef.path
      val existing = docRef.get().await()
      if (existing.exists()) {
        docRef.update(
          mapOf(
            "shopName" to trimmedShop,
            "ownerName" to trimmedOwner,
            "phone" to trimmedPhone,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "shopName" to trimmedShop,
            "ownerName" to trimmedOwner,
            "phone" to trimmedPhone,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  fun observeCustomers(userId: String): Flow<List<Customer>> = flow {
    val uid = verifyMatchingUser(userId)
    val colRef = db.collection("users").document(uid).collection("customers")
    emitAll(
      colRef.orderBy("updatedAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(Customer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          handleStreamError(error, OperationType.LIST, colRef.path, uid)
        }
    )
  }

  fun observeCustomer(userId: String, customerId: String): Flow<Customer?> = flow {
    val uid = verifyMatchingUser(userId)
    val docRef = db.collection("users").document(uid)
      .collection("customers").document(customerId)
    emitAll(
      docRef.snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(Customer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          handleStreamError(error, OperationType.GET, docRef.path, uid)
        }
    )
  }

  fun observeTransactions(userId: String, customerId: String): Flow<List<LedgerTransaction>> = flow {
    val uid = verifyMatchingUser(userId)
    val colRef = db.collection("users").document(uid)
      .collection("customers").document(customerId)
      .collection("transactions")
    emitAll(
      colRef.orderBy("createdAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          handleStreamError(error, OperationType.LIST, colRef.path, uid)
        }
    )
  }

  suspend fun addCustomer(
    userId: String,
    name: String,
    phone: String,
    note: String,
    initialBaki: Double,
  ): Result<String> {
    val trimmedName = name.trim()
    val trimmedPhone = phone.trim()
    val trimmedNote = note.trim()
    var path = "users/$userId/customers"
    return try {
      val uid = verifyMatchingUser(userId)
      require(trimmedName.length in 1..80) { "গ্রাহকের নাম ১ থেকে ৮০ অক্ষরের মধ্যে হতে হবে।" }
      require(trimmedPhone.length <= 25) { "ফোন নম্বর সর্বোচ্চ ২৫ অক্ষরের হতে পারবে।" }
      require(trimmedNote.length <= 200) { "নোট সর্বোচ্চ ২০০ অক্ষরের হতে পারবে।" }
      require(initialBaki >= 0.0 && initialBaki <= 100_000_000.0) { "বাকি টাকার পরিমাণ সঠিক নয়।" }

      val customerRef = db.collection("users").document(uid)
        .collection("customers").document()
      path = customerRef.path

      val hasInitialBaki = initialBaki > 0.0
      val txCount = if (hasInitialBaki) 1L else 0L

      val customerPayload = mapOf(
        "userId" to uid,
        "name" to trimmedName,
        "phone" to trimmedPhone,
        "note" to trimmedNote,
        "totalBaki" to initialBaki,
        "totalJoma" to 0.0,
        "netBalance" to initialBaki,
        "transactionCount" to txCount,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )

      if (hasInitialBaki) {
        val txRef = customerRef.collection("transactions").document()
        val txPayload = mapOf(
          "userId" to uid,
          "customerId" to customerRef.id,
          "type" to TransactionType.BAKI.name,
          "amount" to initialBaki,
          "note" to "পূর্বের বাকি হিসাব",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        val batch = db.batch()
        batch.set(customerRef, customerPayload)
        batch.set(txRef, txPayload)
        batch.commit().await()
      } else {
        customerRef.set(customerPayload).await()
      }
      Result.success(customerRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateCustomerInfo(
    userId: String,
    customerId: String,
    name: String,
    phone: String,
    note: String,
  ): Result<Unit> {
    val trimmedName = name.trim()
    val trimmedPhone = phone.trim()
    val trimmedNote = note.trim()
    var path = "users/$userId/customers/$customerId"
    return try {
      val uid = verifyMatchingUser(userId)
      require(customerId.isNotBlank()) { "গ্রাহক আইডি সঠিক নয়।" }
      require(trimmedName.length in 1..80) { "গ্রাহকের নাম ১ থেকে ৮০ অক্ষরের মধ্যে হতে হবে।" }
      require(trimmedPhone.length <= 25) { "ফোন নম্বর সর্বোচ্চ ২৫ অক্ষরের হতে পারবে।" }
      require(trimmedNote.length <= 200) { "নোট সর্বোচ্চ ২০০ অক্ষরের হতে পারবে।" }

      val docRef = db.collection("users").document(uid)
        .collection("customers").document(customerId)
      path = docRef.path
      docRef.update(
        mapOf(
          "name" to trimmedName,
          "phone" to trimmedPhone,
          "note" to trimmedNote,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteCustomer(userId: String, customerId: String): Result<Unit> {
    var path = "users/$userId/customers/$customerId"
    return try {
      val uid = verifyMatchingUser(userId)
      require(customerId.isNotBlank()) { "গ্রাহক আইডি সঠিক নয়।" }
      val customerRef = db.collection("users").document(uid)
        .collection("customers").document(customerId)
      path = customerRef.path

      val txSnapshots = customerRef.collection("transactions").get().await()
      val docs = txSnapshots.documents
      for (chunk in docs.chunked(400)) {
        val batch = db.batch()
        chunk.forEach { batch.delete(it.reference) }
        batch.commit().await()
      }
      customerRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun addTransaction(
    userId: String,
    customerId: String,
    type: TransactionType,
    amount: Double,
    note: String,
  ): Result<Unit> {
    val trimmedNote = note.trim()
    var path = "users/$userId/customers/$customerId/transactions"
    return try {
      val uid = verifyMatchingUser(userId)
      require(customerId.isNotBlank()) { "গ্রাহক আইডি সঠিক নয়।" }
      require(amount > 0.0 && amount <= 100_000_000.0) { "টাকার পরিমাণ ০-এর বেশি হতে হবে।" }
      require(trimmedNote.length <= 200) { "বিবরণ সর্বোচ্চ ২০০ অক্ষরের হতে পারবে।" }

      val customerRef = db.collection("users").document(uid)
        .collection("customers").document(customerId)
      val txRef = customerRef.collection("transactions").document()
      path = txRef.path

      db.runTransaction { tx ->
        val customerSnap = tx.get(customerRef)
        if (!customerSnap.exists()) {
          throw IllegalStateException("গ্রাহক খুঁজে পাওয়া যায়নি।")
        }
        val currentBaki = (customerSnap.get("totalBaki") as? Number)?.toDouble() ?: 0.0
        val currentJoma = (customerSnap.get("totalJoma") as? Number)?.toDouble() ?: 0.0
        val currentCount = (customerSnap.get("transactionCount") as? Number)?.toLong() ?: 0L

        val newBaki = if (type == TransactionType.BAKI) currentBaki + amount else currentBaki
        val newJoma = if (type == TransactionType.JOMA) currentJoma + amount else currentJoma
        val newNet = newBaki - newJoma

        tx.set(
          txRef,
          mapOf(
            "userId" to uid,
            "customerId" to customerId,
            "type" to type.name,
            "amount" to amount,
            "note" to trimmedNote,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        tx.update(
          customerRef,
          mapOf(
            "totalBaki" to newBaki,
            "totalJoma" to newJoma,
            "netBalance" to newNet,
            "transactionCount" to currentCount + 1L,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteTransaction(
    userId: String,
    customerId: String,
    transactionId: String,
  ): Result<Unit> {
    var path = "users/$userId/customers/$customerId/transactions/$transactionId"
    return try {
      val uid = verifyMatchingUser(userId)
      require(customerId.isNotBlank() && transactionId.isNotBlank()) { "আইডি সঠিক নয়।" }

      val customerRef = db.collection("users").document(uid)
        .collection("customers").document(customerId)
      val txRef = customerRef.collection("transactions").document(transactionId)
      path = txRef.path

      db.runTransaction { tx ->
        val customerSnap = tx.get(customerRef)
        val txSnap = tx.get(txRef)
        if (!customerSnap.exists() || !txSnap.exists()) {
          return@runTransaction
        }

        val currentBaki = (customerSnap.get("totalBaki") as? Number)?.toDouble() ?: 0.0
        val currentJoma = (customerSnap.get("totalJoma") as? Number)?.toDouble() ?: 0.0
        val currentCount = (customerSnap.get("transactionCount") as? Number)?.toLong() ?: 0L

        val txType = TransactionType.fromString(txSnap.getString("type"))
        val txAmount = (txSnap.get("amount") as? Number)?.toDouble() ?: 0.0

        val newBaki = if (txType == TransactionType.BAKI) max(0.0, currentBaki - txAmount) else currentBaki
        val newJoma = if (txType == TransactionType.JOMA) max(0.0, currentJoma - txAmount) else currentJoma
        val newNet = newBaki - newJoma

        tx.delete(txRef)
        tx.update(
          customerRef,
          mapOf(
            "totalBaki" to newBaki,
            "totalJoma" to newJoma,
            "netBalance" to newNet,
            "transactionCount" to max(0L, currentCount - 1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun markReminderSent(userId: String, customerId: String): Result<Unit> {
    var path = "users/$userId/customers/$customerId"
    return try {
      val uid = verifyMatchingUser(userId)
      require(customerId.isNotBlank()) { "গ্রাহক আইডি সঠিক নয়।" }
      val docRef = db.collection("users").document(uid)
        .collection("customers").document(customerId)
      path = docRef.path
      docRef.update(
        mapOf(
          "lastReminderAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }
}
