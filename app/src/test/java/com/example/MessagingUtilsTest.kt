package com.example

import com.example.data.Customer
import com.example.util.ReminderTemplate
import com.example.util.formatTaka
import com.example.util.normalizeBengaliDigits
import com.example.util.normalizePhoneForSms
import com.example.util.normalizePhoneForWhatsApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MessagingUtilsTest {

  @Test
  fun normalizeBengaliDigits_converts_bengali_numerals_to_ascii() {
    assertEquals("01712345678", normalizeBengaliDigits("০১৭১২৩৪৫৬৭৮"))
    assertEquals("1500.50", normalizeBengaliDigits("১৫০০.৫০"))
  }

  @Test
  fun normalizePhoneForWhatsApp_handles_bangladesh_and_bengali_digits() {
    assertEquals("8801712345678", normalizePhoneForWhatsApp("01712-345678"))
    assertEquals("8801712345678", normalizePhoneForWhatsApp("০১৭১২৩৪৫৬৭৮"))
    assertEquals("8801812345678", normalizePhoneForWhatsApp("+880 1812 345678"))
    assertNull(normalizePhoneForWhatsApp("123"))
  }

  @Test
  fun normalizePhoneForSms_preserves_plus_and_normalizes_bengali() {
    assertEquals("+8801712345678", normalizePhoneForSms("+৮৮০১৭১২৩৪৫৬৭৮"))
    assertEquals("01712345678", normalizePhoneForSms("০১৭১২-৩৪৫৬৭৮"))
    assertNull(normalizePhoneForSms(""))
  }

  @Test
  fun formatTaka_formats_positive_zero_and_negative_cleanly() {
    assertEquals("৳1,500", formatTaka(1500.0))
    assertEquals("৳0", formatTaka(0.0))
    assertEquals("-৳250.5", formatTaka(-250.5))
  }

  @Test
  fun reminderTemplate_includes_shop_customer_and_due_amount() {
    val customer = Customer(
      id = "c1",
      name = "করিম স্টোর",
      phone = "01712345678",
      totalBaki = 2000.0,
      totalJoma = 500.0,
      netBalance = 1500.0,
    )
    val msg = ReminderTemplate.POLITE_DUE.buildMessage(customer, "মা স্টোর")
    assertTrue(msg.contains("করিম স্টোর"))
    assertTrue(msg.contains("মা স্টোর"))
    assertTrue(msg.contains("৳1,500"))
  }
}
