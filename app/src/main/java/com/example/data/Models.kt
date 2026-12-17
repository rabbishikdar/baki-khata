package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class ShopProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val shopName: String = "আমার বাকি খাতা",
  val ownerName: String = "",
  val phone: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Customer(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val phone: String = "",
  val note: String = "",
  val totalBaki: Double = 0.0,
  val totalJoma: Double = 0.0,
  val netBalance: Double = 0.0,
  val transactionCount: Long = 0L,
  val lastReminderAt: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class TransactionType(val labelBn: String) {
  BAKI("বাকি দিলাম"),
  JOMA("জমা নিলাম");

  companion object {
    fun fromString(raw: String?): TransactionType =
      entries.firstOrNull { it.name == raw } ?: BAKI
  }
}

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
  @DocumentId val id: String = "",
  val userId: String = "",
  val customerId: String = "",
  val type: String = TransactionType.BAKI.name,
  val amount: Double = 0.0,
  val note: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val transactionType: TransactionType
    get() = TransactionType.fromString(type)
}

enum class CustomerFilter(val labelBn: String) {
  ALL("সবাই"),
  DUE_ONLY("বাকি আছে"),
  SETTLED("পরিশোধিত"),
  ADVANCE("আগাম জমা"),
}

data class DashboardSummary(
  val totalReceivable: Double = 0.0,
  val totalCollected: Double = 0.0,
  val totalCreditGiven: Double = 0.0,
  val totalAdvance: Double = 0.0,
  val dueCustomerCount: Int = 0,
  val totalCustomerCount: Int = 0,
)

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}
