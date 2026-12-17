package com.example.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.Customer
import com.google.firebase.Timestamp
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val takaFormatter = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))

fun normalizeBengaliDigits(input: String): String {
  if (input.isEmpty()) return input
  val sb = StringBuilder(input.length)
  for (ch in input) {
    if (ch in '\u09E6'..'\u09EF') {
      sb.append(('0'.code + (ch.code - '\u09E6'.code)).toChar())
    } else {
      sb.append(ch)
    }
  }
  return sb.toString()
}

fun formatTaka(amount: Double): String {
  val absVal = abs(amount)
  val formatted = takaFormatter.format(absVal)
  return if (amount < -0.009) "-৳$formatted" else "৳$formatted"
}

fun formatTakaPlain(amount: Double): String {
  return "৳${takaFormatter.format(abs(amount))}"
}

fun formatTimestampBn(timestamp: Timestamp?): String {
  if (timestamp == null) return "এইমাত্র"
  val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.forLanguageTag("bn-BD"))
  return sdf.format(Date(timestamp.seconds * 1000L))
}

fun normalizePhoneForWhatsApp(rawPhone: String): String? {
  val cleaned = normalizeBengaliDigits(rawPhone).trim().replace(Regex("[\\s\\-().]"), "")
  if (cleaned.isEmpty()) return null
  val digitsOnly = cleaned.removePrefix("+")
  if (!digitsOnly.all { it in '0'..'9' } || digitsOnly.length < 7) return null

  return when {
    digitsOnly.startsWith("01") && digitsOnly.length == 11 -> "88$digitsOnly"
    digitsOnly.startsWith("880") && digitsOnly.length >= 13 -> digitsOnly
    else -> digitsOnly
  }
}

fun normalizePhoneForSms(rawPhone: String): String? {
  val cleaned = normalizeBengaliDigits(rawPhone).trim().replace(Regex("[\\s\\-().]"), "")
  if (cleaned.isEmpty()) return null
  val hasPlus = cleaned.startsWith("+")
  val digits = cleaned.removePrefix("+")
  if (!digits.all { it in '0'..'9' } || digits.length < 5) return null
  return if (hasPlus) "+$digits" else digits
}

enum class ReminderTemplate(val titleBn: String) {
  POLITE_DUE("নম্র তাগাদা"),
  DETAILED_SUMMARY("বিস্তারিত হিসাব"),
  SETTLED_THANKS("ধন্যবাদ বার্তা");

  fun buildMessage(customer: Customer, shopName: String): String {
    val cleanShop = shopName.ifBlank { "আমাদের দোকান" }
    val dueText = formatTakaPlain(customer.netBalance)
    return when (this) {
      POLITE_DUE -> {
        if (customer.netBalance > 0.009) {
          "আসসালামু আলাইকুম ${customer.name},\n$cleanShop থেকে বলছি। আপনার মোট বাকি পরিমাণ $dueText টাকা। অনুগ্রহ করে সুবিধামতো পরিশোধ করবেন। ধন্যবাদ।"
        } else if (customer.netBalance < -0.009) {
          "আসসালামু আলাইকুম ${customer.name},\n$cleanShop থেকে বলছি। আপনার কাছে আমাদের $dueText টাকা আগাম জমা আছে। ধন্যবাদ।"
        } else {
          "আসসালামু আলাইকুম ${customer.name},\n$cleanShop থেকে বলছি। আপনার বর্তমান কোনো বাকি নেই। আমাদের সাথে থাকার জন্য ধন্যবাদ।"
        }
      }
      DETAILED_SUMMARY -> {
        val totalBakiText = formatTakaPlain(customer.totalBaki)
        val totalJomaText = formatTakaPlain(customer.totalJoma)
        val statusLine = when {
          customer.netBalance > 0.009 -> "বর্তমান মোট বাকি: $dueText টাকা"
          customer.netBalance < -0.009 -> "বর্তমান আগাম জমা: $dueText টাকা"
          else -> "বর্তমান বাকি: ৳0 (পরিশোধিত)"
        }
        "আসসালামু আলাইকুম ${customer.name},\n$cleanShop-এর বাকি খাতার হিসাব:\n• মোট বাকি: $totalBakiText টাকা\n• মোট জমা: $totalJomaText টাকা\n• $statusLine\nঅনুগ্রহ করে হিসাবটি মিলিয়ে নেবেন। ধন্যবাদ।"
      }
      SETTLED_THANKS -> {
        "আসসালামু আলাইকুম ${customer.name},\n$cleanShop-এর পক্ষ থেকে ধন্যবাদ। আপনার সাথে লেনদেনের জন্য আমরা কৃতজ্ঞ।"
      }
    }
  }
}

fun launchWhatsAppReminder(
  context: Context,
  rawPhone: String,
  message: String,
): Boolean {
  val waPhone = normalizePhoneForWhatsApp(rawPhone) ?: return false
  val encodedText = Uri.encode(message)
  val uri = Uri.parse("https://wa.me/$waPhone?text=$encodedText")
  val intent = Intent(Intent.ACTION_VIEW, uri).apply {
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  return try {
    context.startActivity(intent)
    true
  } catch (_: ActivityNotFoundException) {
    false
  }
}

fun launchSmsReminder(
  context: Context,
  rawPhone: String,
  message: String,
): Boolean {
  val smsPhone = normalizePhoneForSms(rawPhone) ?: return false
  val intent = Intent(Intent.ACTION_SENDTO).apply {
    data = Uri.parse("smsto:${Uri.encode(smsPhone)}")
    putExtra("sms_body", message)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  return try {
    context.startActivity(intent)
    true
  } catch (_: ActivityNotFoundException) {
    false
  }
}

fun launchPhoneDialer(
  context: Context,
  rawPhone: String,
): Boolean {
  val phone = normalizePhoneForSms(rawPhone) ?: return false
  val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}")).apply {
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  return try {
    context.startActivity(intent)
    true
  } catch (_: ActivityNotFoundException) {
    false
  }
}

fun copyMessageToClipboard(context: Context, message: String) {
  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
  clipboard.setPrimaryClip(ClipData.newPlainText("Baki Reminder", message))
}
