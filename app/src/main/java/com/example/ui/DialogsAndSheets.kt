package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Customer
import com.example.data.ShopProfile
import com.example.data.TransactionType
import com.example.ui.theme.BakiRed
import com.example.ui.theme.JomaGreen
import com.example.ui.theme.SmsBlue
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ReminderTemplate
import com.example.util.copyMessageToClipboard
import com.example.util.formatTaka
import com.example.util.launchSmsReminder
import com.example.util.launchWhatsAppReminder
import com.example.util.normalizeBengaliDigits
import com.example.util.normalizePhoneForSms
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCustomerSheet(
  existingCustomer: Customer?,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSave: (name: String, phone: String, note: String, initialBaki: Double) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var name by remember { mutableStateOf(existingCustomer?.name ?: "") }
  var phone by remember { mutableStateOf(existingCustomer?.phone ?: "") }
  var note by remember { mutableStateOf(existingCustomer?.note ?: "") }
  var initialBakiText by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp)
        .navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = if (existingCustomer == null) "নতুন গ্রাহক যোগ করুন" else "গ্রাহকের তথ্য পরিবর্তন",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )

      OutlinedTextField(
        value = name,
        onValueChange = { if (it.length <= 80) { name = it; errorText = null } },
        label = { Text("গ্রাহকের নাম *") },
        placeholder = { Text("যেমন: করিম স্টোর / রহিম মিয়া") },
        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("customer_name_input"),
      )

      OutlinedTextField(
        value = phone,
        onValueChange = { if (it.length <= 25) { phone = it; errorText = null } },
        label = { Text("মোবাইল নম্বর (WhatsApp / SMS-এর জন্য)") },
        placeholder = { Text("যেমন: 017XXXXXXXX") },
        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("customer_phone_input"),
      )

      OutlinedTextField(
        value = note,
        onValueChange = { if (it.length <= 200) note = it },
        label = { Text("ঠিকানা বা নোট (ঐচ্ছিক)") },
        placeholder = { Text("যেমন: বাজার রোড, পাশের দোকান") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("customer_note_input"),
      )

      if (existingCustomer == null) {
        OutlinedTextField(
          value = initialBakiText,
          onValueChange = { rawInput ->
            val input = normalizeBengaliDigits(rawInput)
            if (input.isEmpty() || input.matches(Regex("^\\d{0,8}(\\.\\d{0,2})?$"))) {
              initialBakiText = input
              errorText = null
            }
          },
          label = { Text("পূর্বের বাকি টাকা থাকলে লিখুন (৳)") },
          placeholder = { Text("0") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("customer_initial_baki_input"),
        )
      }

      if (errorText != null) {
        Text(
          text = errorText ?: "",
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodySmall,
        )
      }

      Spacer(modifier = Modifier.height(4.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier
            .weight(1f)
            .height(50.dp),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text("বাতিল")
        }
        Button(
          onClick = {
            val cleanName = name.trim()
            if (cleanName.isEmpty()) {
              errorText = "অনুগ্রহ করে গ্রাহকের নাম লিখুন"
              return@Button
            }
            val initialBaki = initialBakiText.toDoubleOrNull() ?: 0.0
            if (initialBaki < 0.0 || initialBaki > 100_000_000.0) {
              errorText = "সঠিক টাকার পরিমাণ লিখুন"
              return@Button
            }
            onSave(cleanName, phone.trim(), note.trim(), initialBaki)
          },
          enabled = !isBusy,
          modifier = Modifier
            .weight(1.4f)
            .height(50.dp)
            .testTag("save_customer_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text(if (existingCustomer == null) "সংরক্ষণ করুন" else "আপডেট করুন")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionSheet(
  customerName: String,
  currentDue: Double,
  initialType: TransactionType,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (type: TransactionType, amount: Double, note: String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedType by remember { mutableStateOf(initialType) }
  var amountText by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  val accentColor = if (selectedType == TransactionType.BAKI) BakiRed else JomaGreen
  val quickAmounts = listOf(100, 500, 1000, 2000, 5000)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp)
        .navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "$customerName — হিসাব যোগ",
        style = MaterialTheme.typography.titleLarge,
      )

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        TransactionType.entries.forEachIndexed { index, type ->
          SegmentedButton(
            selected = selectedType == type,
            onClick = { selectedType = type },
            shape = SegmentedButtonDefaults.itemShape(index = index, count = TransactionType.entries.size),
            modifier = Modifier.testTag("tx_type_${type.name.lowercase()}"),
          ) {
            Text(
              text = type.labelBn,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      OutlinedTextField(
        value = amountText,
        onValueChange = { rawInput ->
          val input = normalizeBengaliDigits(rawInput)
          if (input.isEmpty() || input.matches(Regex("^\\d{0,8}(\\.\\d{0,2})?$"))) {
            amountText = input
            errorText = null
          }
        },
        label = { Text("টাকার পরিমাণ (৳) *") },
        placeholder = { Text("0") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tx_amount_input"),
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        if (selectedType == TransactionType.JOMA && currentDue > 0.009) {
          SuggestionChip(
            onClick = {
              amountText = if (currentDue % 1.0 == 0.0) {
                currentDue.toLong().toString()
              } else {
                String.format(Locale.US, "%.2f", currentDue)
              }
              if (note.isBlank()) {
                note = "সম্পূর্ণ বাকি পরিশোধ"
              }
              errorText = null
            },
            label = { Text("পুরো বাকি (${formatTaka(currentDue)})") },
          )
        }
        quickAmounts.forEach { preset ->
          SuggestionChip(
            onClick = {
              amountText = preset.toString()
              errorText = null
            },
            label = { Text("+৳$preset") },
          )
        }
      }

      OutlinedTextField(
        value = note,
        onValueChange = { if (it.length <= 200) note = it },
        label = { Text("বিবরণ / পণ্যের নাম (ঐচ্ছিক)") },
        placeholder = {
          Text(
            if (selectedType == TransactionType.BAKI) "যেমন: চাল, ডাল ও তেল"
            else "যেমন: নগদ পরিশোধ / বিকাশ"
          )
        },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tx_note_input"),
      )

      if (errorText != null) {
        Text(
          text = errorText ?: "",
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodySmall,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier
            .weight(1f)
            .height(50.dp),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text("বাতিল")
        }
        Button(
          onClick = {
            val amount = amountText.toDoubleOrNull()
            if (amount == null || amount <= 0.0 || amount > 100_000_000.0) {
              errorText = "অনুগ্রহ করে ০-এর বেশি সঠিক পরিমাণ লিখুন"
              return@Button
            }
            onSubmit(selectedType, amount, note.trim())
          },
          enabled = !isBusy,
          colors = ButtonDefaults.buttonColors(
            containerColor = accentColor,
            contentColor = Color.White,
          ),
          modifier = Modifier
            .weight(1.5f)
            .height(50.dp)
            .testTag("save_tx_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text(
            text = if (selectedType == TransactionType.BAKI) "বাকি যোগ করুন" else "জমা যোগ করুন",
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderMessageSheet(
  customer: Customer,
  shopName: String,
  onDismiss: () -> Unit,
  onEditCustomerPhone: () -> Unit,
  onReminderLaunched: (String) -> Unit,
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTemplate by remember {
    mutableStateOf(
      if (customer.netBalance > 0.009) ReminderTemplate.POLITE_DUE else ReminderTemplate.SETTLED_THANKS
    )
  }
  var messageText by remember(customer.id, customer.netBalance, shopName) {
    mutableStateOf(selectedTemplate.buildMessage(customer, shopName))
  }
  val hasValidPhone = remember(customer.phone) { normalizePhoneForSms(customer.phone) != null }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp)
        .navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "তাগাদা / মেসেজ পাঠান",
        style = MaterialTheme.typography.titleLarge,
      )

      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = customer.name,
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = customer.phone.ifBlank { "মোবাইল নম্বর যোগ করা হয়নি" },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = when {
              customer.netBalance > 0.009 -> "বাকি: ${formatTaka(customer.netBalance)}"
              customer.netBalance < -0.009 -> "আগাম: ${formatTaka(-customer.netBalance)}"
              else -> "পরিশোধিত"
            },
            style = MaterialTheme.typography.titleSmall,
            color = if (customer.netBalance > 0.009) BakiRed else JomaGreen,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      if (!hasValidPhone) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "মেসেজ পাঠাতে গ্রাহকের মোবাইল নম্বর যোগ করুন।",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = {
              onDismiss()
              onEditCustomerPhone()
            }) {
              Text("নম্বর যোগ")
            }
          }
        }
      }

      Text(
        text = "মেসেজের ধরন বেছে নিন:",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ReminderTemplate.entries.forEach { template ->
          FilterChip(
            selected = selectedTemplate == template,
            onClick = {
              selectedTemplate = template
              messageText = template.buildMessage(customer, shopName)
            },
            label = { Text(template.titleBn) },
          )
        }
      }

      OutlinedTextField(
        value = messageText,
        onValueChange = { messageText = it },
        label = { Text("মেসেজ (প্রয়োজনে পরিবর্তন করুন)") },
        minLines = 4,
        maxLines = 7,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("reminder_message_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = {
            if (launchWhatsAppReminder(context, customer.phone, messageText)) {
              onReminderLaunched("WhatsApp-এ মেসেজ খোলা হয়েছে")
            } else {
              copyMessageToClipboard(context, messageText)
              onReminderLaunched("WhatsApp পাওয়া যায়নি; মেসেজ কপি করা হয়েছে")
            }
          },
          enabled = hasValidPhone && messageText.isNotBlank(),
          colors = ButtonDefaults.buttonColors(
            containerColor = WhatsAppGreen,
            contentColor = Color.White,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("send_whatsapp_button"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("WhatsApp", fontWeight = FontWeight.Bold)
        }

        Button(
          onClick = {
            if (launchSmsReminder(context, customer.phone, messageText)) {
              onReminderLaunched("SMS অ্যাপ খোলা হয়েছে")
            } else {
              copyMessageToClipboard(context, messageText)
              onReminderLaunched("SMS অ্যাপ পাওয়া যায়নি; মেসেজ কপি করা হয়েছে")
            }
          },
          enabled = hasValidPhone && messageText.isNotBlank(),
          colors = ButtonDefaults.buttonColors(
            containerColor = SmsBlue,
            contentColor = Color.White,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("send_sms_button"),
        ) {
          Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("SMS পাঠান", fontWeight = FontWeight.Bold)
        }
      }

      OutlinedButton(
        onClick = {
          copyMessageToClipboard(context, messageText)
          onReminderLaunched("মেসেজ কপি করা হয়েছে")
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("copy_reminder_button"),
      ) {
        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("মেসেজ কপি করুন")
      }
    }
  }
}

@Composable
fun ShopSettingsDialog(
  profile: ShopProfile?,
  userEmail: String?,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSaveProfile: (shopName: String, ownerName: String, phone: String) -> Unit,
  onSignOut: () -> Unit,
) {
  var shopName by remember(profile) { mutableStateOf(profile?.shopName ?: "আমার বাকি খাতা") }
  var ownerName by remember(profile) { mutableStateOf(profile?.ownerName ?: "") }
  var phone by remember(profile) { mutableStateOf(profile?.phone ?: "") }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = "দোকান ও প্রোফাইল সেটিংস",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.verticalScroll(rememberScrollState()),
      ) {
        if (!userEmail.isNullOrBlank()) {
          Text(
            text = "অ্যাকাউন্ট: $userEmail",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        OutlinedTextField(
          value = shopName,
          onValueChange = { if (it.length <= 80) { shopName = it; errorText = null } },
          label = { Text("দোকানের নাম *") },
          leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("shop_name_input"),
        )

        OutlinedTextField(
          value = ownerName,
          onValueChange = { if (it.length <= 80) ownerName = it },
          label = { Text("মালিকের নাম (ঐচ্ছিক)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = phone,
          onValueChange = { if (it.length <= 25) phone = it },
          label = { Text("দোকানের ফোন নম্বর (ঐচ্ছিক)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          modifier = Modifier.fillMaxWidth(),
        )

        if (errorText != null) {
          Text(
            text = errorText ?: "",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        OutlinedButton(
          onClick = onSignOut,
          colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.error,
          ),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("সাইন আউট করুন")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val cleanShop = shopName.trim()
          if (cleanShop.isEmpty()) {
            errorText = "দোকানের নাম লিখুন"
            return@Button
          }
          onSaveProfile(cleanShop, ownerName.trim(), phone.trim())
        },
        enabled = !isBusy,
        modifier = Modifier.testTag("save_shop_settings_button"),
      ) {
        Text("সংরক্ষণ")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("বন্ধ করুন")
      }
    },
  )
}
