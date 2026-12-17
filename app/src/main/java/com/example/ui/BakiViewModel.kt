package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BakiRepository
import com.example.data.Customer
import com.example.data.CustomerFilter
import com.example.data.DashboardSummary
import com.example.data.LedgerTransaction
import com.example.data.ShopProfile
import com.example.data.TransactionType
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BakiViewModel(
  private val repository: BakiRepository,
  val currentUserId: String,
) : ViewModel() {

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _selectedFilter = MutableStateFlow(CustomerFilter.ALL)
  val selectedFilter: StateFlow<CustomerFilter> = _selectedFilter.asStateFlow()

  private val _isMutating = MutableStateFlow(false)
  val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

  private val _events = Channel<String>(Channel.BUFFERED)
  val events: Flow<String> = _events.receiveAsFlow()

  private val customerStateFlows = mutableMapOf<String, StateFlow<UiState<Customer?>>>()
  private val transactionsStateFlows = mutableMapOf<String, StateFlow<UiState<List<LedgerTransaction>>>>()

  val shopProfile: StateFlow<ShopProfile?> = repository.observeShopProfile(currentUserId)
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      Log.w(TAG, "Error observing shop profile", firestoreError ?: error)
      emit(null)
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = null,
    )

  val customersState: StateFlow<UiState<List<Customer>>> = repository.observeCustomers(currentUserId)
    .map<List<Customer>, UiState<List<Customer>>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w(TAG, "Error observing customers", rootError)
      emit(UiState.Error(rootError.localizedMessage ?: "তালিকা লোড করা যায়নি"))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading,
    )

  val dashboardSummary: StateFlow<DashboardSummary> = customersState
    .map { state ->
      val list = (state as? UiState.Success)?.data.orEmpty()
      val totalReceivable = list.filter { it.netBalance > 0.0 }.sumOf { it.netBalance }
      val totalAdvance = list.filter { it.netBalance < 0.0 }.sumOf { -it.netBalance }
      val totalCollected = list.sumOf { it.totalJoma }
      val totalCreditGiven = list.sumOf { it.totalBaki }
      val dueCount = list.count { it.netBalance > 0.009 }
      DashboardSummary(
        totalReceivable = totalReceivable,
        totalCollected = totalCollected,
        totalCreditGiven = totalCreditGiven,
        totalAdvance = totalAdvance,
        dueCustomerCount = dueCount,
        totalCustomerCount = list.size,
      )
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = DashboardSummary(),
    )

  val filteredCustomersState: StateFlow<UiState<List<Customer>>> = combine(
    customersState,
    _searchQuery,
    _selectedFilter,
  ) { state, query, filter ->
    when (state) {
      is UiState.Loading -> UiState.Loading
      is UiState.Error -> state
      is UiState.Success -> {
        val q = query.trim().lowercase()
        val filtered = state.data.filter { customer ->
          val matchesQuery = q.isEmpty() ||
            customer.name.lowercase().contains(q) ||
            customer.phone.lowercase().contains(q) ||
            customer.note.lowercase().contains(q)
          val matchesFilter = when (filter) {
            CustomerFilter.ALL -> true
            CustomerFilter.DUE_ONLY -> customer.netBalance > 0.009
            CustomerFilter.SETTLED -> customer.netBalance in -0.009..0.009
            CustomerFilter.ADVANCE -> customer.netBalance < -0.009
          }
          matchesQuery && matchesFilter
        }
        UiState.Success(filtered)
      }
    }
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
    initialValue = UiState.Loading,
  )

  fun observeCustomerState(customerId: String): StateFlow<UiState<Customer?>> =
    customerStateFlows.getOrPut(customerId) {
      repository.observeCustomer(currentUserId, customerId)
        .map<Customer?, UiState<Customer?>> { UiState.Success(it) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val rootError = firestoreError ?: error
          Log.w(TAG, "Error observing customer $customerId", rootError)
          emit(UiState.Error(rootError.localizedMessage ?: "গ্রাহকের তথ্য লোড হয়নি"))
        }
        .stateIn(
          scope = viewModelScope,
          started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
          initialValue = UiState.Loading,
        )
    }

  fun observeTransactionsState(customerId: String): StateFlow<UiState<List<LedgerTransaction>>> =
    transactionsStateFlows.getOrPut(customerId) {
      repository.observeTransactions(currentUserId, customerId)
        .map<List<LedgerTransaction>, UiState<List<LedgerTransaction>>> { UiState.Success(it) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val rootError = firestoreError ?: error
          Log.w(TAG, "Error observing transactions for $customerId", rootError)
          emit(UiState.Error(rootError.localizedMessage ?: "লেনদেনের তালিকা লোড হয়নি"))
        }
        .stateIn(
          scope = viewModelScope,
          started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
          initialValue = UiState.Loading,
        )
    }

  fun onSearchQueryChanged(query: String) {
    _searchQuery.value = query
  }

  fun onFilterSelected(filter: CustomerFilter) {
    _selectedFilter.value = filter
  }

  fun addCustomer(
    name: String,
    phone: String,
    note: String,
    initialBaki: Double,
    onSuccess: (String) -> Unit = {},
  ) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.addCustomer(currentUserId, name, phone, note, initialBaki)
      _isMutating.value = false
      result.onSuccess { customerId ->
        _events.trySend("নতুন গ্রাহক যোগ করা হয়েছে")
        onSuccess(customerId)
      }.onFailure { e ->
        _events.trySend(e.localizedMessage ?: "গ্রাহক যোগ করা যায়নি")
      }
    }
  }

  fun updateCustomerInfo(
    customerId: String,
    name: String,
    phone: String,
    note: String,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.updateCustomerInfo(currentUserId, customerId, name, phone, note)
      _isMutating.value = false
      result.onSuccess {
        _events.trySend("গ্রাহকের তথ্য হালনাগাদ হয়েছে")
        onSuccess()
      }.onFailure { e ->
        _events.trySend(e.localizedMessage ?: "তথ্য হালনাগাদ করা যায়নি")
      }
    }
  }

  fun deleteCustomer(customerId: String, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.deleteCustomer(currentUserId, customerId)
      _isMutating.value = false
      result.onSuccess {
        _events.trySend("গ্রাহক মুছে ফেলা হয়েছে")
        onSuccess()
      }.onFailure { e ->
        _events.trySend(e.localizedMessage ?: "গ্রাহক মুছে ফেলা যায়নি")
      }
    }
  }

  fun addTransaction(
    customerId: String,
    type: TransactionType,
    amount: Double,
    note: String,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.addTransaction(currentUserId, customerId, type, amount, note)
      _isMutating.value = false
      result.onSuccess {
        val msg = if (type == TransactionType.BAKI) "বাকি হিসাব যোগ হয়েছে" else "জমা হিসাব যোগ হয়েছে"
        _events.trySend(msg)
        onSuccess()
      }.onFailure { e ->
        _events.trySend(e.localizedMessage ?: "লেনদেন সংরক্ষণ করা যায়নি")
      }
    }
  }

  fun deleteTransaction(customerId: String, transactionId: String) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.deleteTransaction(currentUserId, customerId, transactionId)
      _isMutating.value = false
      result.onSuccess {
        _events.trySend("লেনদেন মুছে ফেলা হয়েছে")
      }.onFailure { e ->
        _events.trySend(e.localizedMessage ?: "লেনদেন মুছে ফেলা যায়নি")
      }
    }
  }

  fun markReminderSent(customerId: String) {
    viewModelScope.launch {
      repository.markReminderSent(currentUserId, customerId)
    }
  }

  fun saveShopProfile(
    shopName: String,
    ownerName: String,
    phone: String,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.saveShopProfile(currentUserId, shopName, ownerName, phone)
      _isMutating.value = false
      result.onSuccess {
        _events.trySend("দোকানের তথ্য সংরক্ষণ হয়েছে")
        onSuccess()
      }.onFailure { e ->
        _events.trySend(e.localizedMessage ?: "দোকানের তথ্য সংরক্ষণ হয়নি")
      }
    }
  }

  fun emitMessage(message: String) {
    _events.trySend(message)
  }

  private companion object {
    const val TAG = "BakiViewModel"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
