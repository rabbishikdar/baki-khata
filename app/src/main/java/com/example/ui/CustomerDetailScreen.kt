package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.R
import com.example.data.Customer
import com.example.data.LedgerTransaction
import com.example.data.TransactionType
import com.example.data.UiState
import com.example.ui.theme.BakiRed
import com.example.ui.theme.BakiRedContainer
import com.example.ui.theme.JomaGreen
import com.example.ui.theme.JomaGreenContainer
import com.example.ui.theme.SmsBlue
import com.example.ui.theme.WhatsAppGreen
import com.example.util.formatTaka
import com.example.util.formatTimestampBn
import com.example.util.launchPhoneDialer
import com.example.util.normalizePhoneForSms

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
  viewModel: BakiViewModel,
  customerId: String,
  onNavigateBack: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val customerFlow = remember(viewModel, customerId) {
    viewModel.observeCustomerState(customerId)
  }
  val transactionsFlow = remember(viewModel, customerId) {
    viewModel.observeTransactionsState(customerId)
  }
  val customerState by customerFlow.collectAsStateWithLifecycle()
  val transactionsState by transactionsFlow.collectAsStateWithLifecycle()
  val shopProfile by viewModel.shopProfile.collectAsStateWithLifecycle()
  val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  var addTxInitialType by remember { mutableStateOf<TransactionType?>(null) }
  var showEditCustomer by remember { mutableStateOf(false) }
  var showDeleteCustomerConfirm by remember { mutableStateOf(false) }
  var deleteTxTarget by remember { mutableStateOf<LedgerTransaction?>(null) }
  var showReminderSheet by remember { mutableStateOf(false) }

  LaunchedEffect(lifecycleOwner, viewModel) {
    lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
      viewModel.events.collect { message ->
        snackbarHostState.showSnackbar(message)
      }
    }
  }

  val shopTitle = shopProfile?.shopName?.ifBlank { null }
    ?: stringResource(R.string.default_shop_name)
  val customer = (customerState as? UiState.Success)?.data

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.testTag("detail_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "ফিরে যান",
            )
          }
        },
        title = {
          Column {
            Text(
              text = customer?.name ?: "গ্রাহকের খাতা",
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (customer != null) {
              Text(
                text = customer.phone.ifBlank { "নম্বর যোগ করা হয়নি" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        },
        actions = {
          if (customer != null) {
            if (normalizePhoneForSms(customer.phone) != null) {
              IconButton(
                onClick = { launchPhoneDialer(context, customer.phone) },
                modifier = Modifier.testTag("call_customer_button"),
              ) {
                Icon(Icons.Rounded.Call, contentDescription = "কল করুন")
              }
            }
            IconButton(
              onClick = { showEditCustomer = true },
              modifier = Modifier.testTag("edit_customer_button"),
            ) {
              Icon(Icons.Rounded.Edit, contentDescription = "তথ্য পরিবর্তন")
            }
            IconButton(
              onClick = { showDeleteCustomerConfirm = true },
              modifier = Modifier.testTag("delete_customer_button"),
            ) {
              Icon(
                Icons.Rounded.Delete,
                contentDescription = "গ্রাহক মুছুন",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )
    },
    bottomBar = {
      if (customer != null) {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 6.dp,
          shadowElevation = 8.dp,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .navigationBarsPadding()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Button(
              onClick = { addTxInitialType = TransactionType.BAKI },
              colors = ButtonDefaults.buttonColors(
                containerColor = BakiRed,
                contentColor = Color.White,
              ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .testTag("give_baki_button"),
            ) {
              Icon(Icons.Rounded.RemoveCircle, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.give_baki), fontWeight = FontWeight.Bold)
            }

            Button(
              onClick = { addTxInitialType = TransactionType.JOMA },
              colors = ButtonDefaults.buttonColors(
                containerColor = JomaGreen,
                contentColor = Color.White,
              ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .testTag("take_joma_button"),
            ) {
              Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.take_joma), fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      when (val cState = customerState) {
        is UiState.Loading -> {
          Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }

        is UiState.Error -> {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.padding(16.dp),
          ) {
            Text(
              text = cState.message,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(16.dp),
            )
          }
        }

        is UiState.Success -> {
          val activeCustomer = cState.data
          if (activeCustomer == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              Text("গ্রাহক পাওয়া যায়নি")
            }
          } else {
            LazyColumn(
              modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              item(key = "balance_header") {
                CustomerLedgerSummaryCard(
                  customer = activeCustomer,
                  onOpenReminder = { showReminderSheet = true },
                )
              }

              item(key = "tx_header") {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "লেনদেনের বিবরণ",
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Text(
                    text = "${activeCustomer.transactionCount} টি এন্ট্রি",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              when (val txState = transactionsState) {
                is UiState.Loading -> {
                  item(key = "tx_loading") {
                    Box(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      CircularProgressIndicator()
                    }
                  }
                }

                is UiState.Error -> {
                  item(key = "tx_error") {
                    Text(
                      text = txState.message,
                      color = MaterialTheme.colorScheme.error,
                    )
                  }
                }

                is UiState.Success -> {
                  if (txState.data.isEmpty()) {
                    item(key = "tx_empty") {
                      Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                      ) {
                        Text(
                          text = "এখনো কোনো বাকি বা জমার হিসাব নেই। নিচের বাটন থেকে প্রথম হিসাব যোগ করুন।",
                          style = MaterialTheme.typography.bodyMedium,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.padding(20.dp),
                        )
                      }
                    }
                  } else {
                    items(
                      items = txState.data,
                      key = { it.id },
                    ) { tx ->
                      TransactionItemCard(
                        transaction = tx,
                        onDeleteClick = { deleteTxTarget = tx },
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  val txType = addTxInitialType
  if (txType != null && customer != null) {
    AddTransactionSheet(
      customerName = customer.name,
      currentDue = customer.netBalance,
      initialType = txType,
      isBusy = isMutating,
      onDismiss = { addTxInitialType = null },
      onSubmit = { selectedType, amount, note ->
        viewModel.addTransaction(customer.id, selectedType, amount, note) {
          addTxInitialType = null
        }
      },
    )
  }

  if (showEditCustomer && customer != null) {
    AddEditCustomerSheet(
      existingCustomer = customer,
      isBusy = isMutating,
      onDismiss = { showEditCustomer = false },
      onSave = { name, phone, note, _ ->
        viewModel.updateCustomerInfo(customer.id, name, phone, note) {
          showEditCustomer = false
        }
      },
    )
  }

  if (showReminderSheet && customer != null) {
    ReminderMessageSheet(
      customer = customer,
      shopName = shopTitle,
      onDismiss = { showReminderSheet = false },
      onEditCustomerPhone = { showEditCustomer = true },
      onReminderLaunched = { feedback ->
        viewModel.markReminderSent(customer.id)
        viewModel.emitMessage(feedback)
      },
    )
  }

  if (showDeleteCustomerConfirm && customer != null) {
    AlertDialog(
      onDismissRequest = { showDeleteCustomerConfirm = false },
      title = { Text("গ্রাহক মুছে ফেলবেন?") },
      text = {
        Text("${customer.name}-এর সব বাকি ও জমার হিসাব স্থায়ীভাবে মুছে যাবে।")
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteCustomerConfirm = false
            viewModel.deleteCustomer(customer.id) {
              onNavigateBack()
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("মুছে ফেলুন")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteCustomerConfirm = false }) {
          Text("বাতিল")
        }
      },
    )
  }

  val txToDelete = deleteTxTarget
  if (txToDelete != null && customer != null) {
    AlertDialog(
      onDismissRequest = { deleteTxTarget = null },
      title = { Text("লেনদেন মুছে ফেলবেন?") },
      text = {
        Text("${txToDelete.transactionType.labelBn} ${formatTaka(txToDelete.amount)} হিসাবটি মুছে যাবে এবং মোট বাকি পুনরায় হিসাব হবে।")
      },
      confirmButton = {
        Button(
          onClick = {
            deleteTxTarget = null
            viewModel.deleteTransaction(customer.id, txToDelete.id)
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("মুছুন")
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTxTarget = null }) {
          Text("না")
        }
      },
    )
  }
}

@Composable
private fun CustomerLedgerSummaryCard(
  customer: Customer,
  onOpenReminder: () -> Unit,
) {
  val isDue = customer.netBalance > 0.009
  val isAdvance = customer.netBalance < -0.009
  val statusColor = when {
    isDue -> BakiRed
    isAdvance -> JomaGreen
    else -> MaterialTheme.colorScheme.primary
  }
  val statusBg = when {
    isDue -> BakiRedContainer
    isAdvance -> JomaGreenContainer
    else -> MaterialTheme.colorScheme.primaryContainer
  }

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Surface(
        color = statusBg,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = when {
              isDue -> "মোট বাকি (পাওনা)"
              isAdvance -> "মোট আগাম জমা"
              else -> "হিসাব সম্পূর্ণ পরিশোধিত"
            },
            style = MaterialTheme.typography.labelLarge,
            color = statusColor,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = when {
              isDue -> formatTaka(customer.netBalance)
              isAdvance -> formatTaka(-customer.netBalance)
              else -> "৳0"
            },
            style = MaterialTheme.typography.displaySmall,
            color = statusColor,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = "মোট বাকি দিয়েছেন",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = formatTaka(customer.totalBaki),
              style = MaterialTheme.typography.titleMedium,
              color = BakiRed,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = "মোট জমা নিয়েছেন",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = formatTaka(customer.totalJoma),
              style = MaterialTheme.typography.titleMedium,
              color = JomaGreen,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      if (customer.note.isNotBlank()) {
        Text(
          text = "নোট: ${customer.note}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (customer.lastReminderAt != null) {
        Text(
          text = "সর্বশেষ তাগাদা পাঠানো হয়েছে: ${formatTimestampBn(customer.lastReminderAt)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onOpenReminder,
          colors = ButtonDefaults.buttonColors(
            containerColor = WhatsAppGreen,
            contentColor = Color.White,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("detail_whatsapp_button"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("WhatsApp তাগাদা", maxLines = 1)
        }

        Button(
          onClick = onOpenReminder,
          colors = ButtonDefaults.buttonColors(
            containerColor = SmsBlue,
            contentColor = Color.White,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("detail_sms_button"),
        ) {
          Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("SMS পাঠান", maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun TransactionItemCard(
  transaction: LedgerTransaction,
  onDeleteClick: () -> Unit,
) {
  val isBaki = transaction.transactionType == TransactionType.BAKI
  val color = if (isBaki) BakiRed else JomaGreen
  val bg = if (isBaki) BakiRedContainer else JomaGreenContainer

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(bg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isBaki) Icons.Rounded.RemoveCircle else Icons.Rounded.AddCircle,
          contentDescription = null,
          tint = color,
          modifier = Modifier.size(20.dp),
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = transaction.note.ifBlank { transaction.transactionType.labelBn },
          style = MaterialTheme.typography.titleSmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "${transaction.transactionType.labelBn} • ${formatTimestampBn(transaction.createdAt)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Text(
        text = if (isBaki) "+${formatTaka(transaction.amount)}" else "-${formatTaka(transaction.amount)}",
        style = MaterialTheme.typography.titleMedium,
        color = color,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 4.dp),
      )

      IconButton(
        onClick = onDeleteClick,
        modifier = Modifier.testTag("delete_tx_${transaction.id}"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Delete,
          contentDescription = "লেনদেন মুছুন",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}
