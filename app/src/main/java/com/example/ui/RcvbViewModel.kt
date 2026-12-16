package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BorrowerWithLoans
import com.example.data.local.LoanEntity
import com.example.data.local.LoanWithDetails
import com.example.data.local.PaymentEntity
import com.example.data.local.RcvbDatabase
import com.example.data.local.ReconciliationLogEntity
import com.example.data.model.DateUtils
import com.example.data.model.LoanStatus
import com.example.data.model.PaymentMethod
import com.example.data.repository.NewLoanInput
import com.example.data.repository.RcvbRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PortfolioSummary(
  val totalDisbursedMwk: Double = 0.0,
  val totalCollectedMwk: Double = 0.0,
  val outstandingBalanceMwk: Double = 0.0,
  val overdueCount: Int = 0,
)

data class LoansTabUiState(
  val summary: PortfolioSummary = PortfolioSummary(),
  val allLoans: List<LoanWithDetails> = emptyList(),
  val filteredLoans: List<LoanWithDetails> = emptyList(),
  val searchQuery: String = "",
  val selectedStatusFilter: String = "All",
  val isLoading: Boolean = true,
)

data class CollectionsTabUiState(
  val overdueLoans: List<LoanWithDetails> = emptyList(),
  val activeLoans: List<LoanWithDetails> = emptyList(),
)

data class ReconcileTabUiState(
  val selectedDateEpochDay: Long = DateUtils.todayEpochDay(),
  val paymentsOnDate: List<PaymentEntity> = emptyList(),
  val loansById: Map<Long, LoanWithDetails> = emptyMap(),
  val cashCollectedMwk: Double = 0.0,
  val airtelCollectedMwk: Double = 0.0,
  val tnmCollectedMwk: Double = 0.0,
  val bankCollectedMwk: Double = 0.0,
  val totalCollectionsMwk: Double = 0.0,
  val totalDisbursementsMwk: Double = 0.0,
  val disbursementCount: Int = 0,
  val savedLog: ReconciliationLogEntity? = null,
)

data class SavedReceiptEvent(
  val payment: PaymentEntity,
  val loanWithDetails: LoanWithDetails,
)

@OptIn(ExperimentalCoroutinesApi::class)
class RcvbViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: RcvbRepository by lazy {
    val db = RcvbDatabase.getInstance(application)
    RcvbRepository(db.rcvbDao())
  }

  private val _searchQuery = MutableStateFlow("")
  private val _statusFilter = MutableStateFlow("All")
  private val _selectedReconcileDate = MutableStateFlow(DateUtils.todayEpochDay())
  private val _isLoaded = MutableStateFlow(false)

  private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

  private val _savedReceiptDialog = MutableStateFlow<SavedReceiptEvent?>(null)
  val savedReceiptDialog: StateFlow<SavedReceiptEvent?> = _savedReceiptDialog.asStateFlow()

  init {
    viewModelScope.launch {
      repository.ensureSeeded()
      _isLoaded.value = true
    }
  }

  val allLoansFlow: StateFlow<List<LoanWithDetails>> = repository.allLoansWithDetails
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val loansTabUiState: StateFlow<LoansTabUiState> = combine(
    allLoansFlow,
    _searchQuery,
    _statusFilter,
    _isLoaded,
  ) { loans, query, filter, loaded ->
    val today = DateUtils.todayEpochDay()
    val disbursedOrPaid = loans.filter {
      val eff = it.loan.effectiveStatus(today)
      eff == LoanStatus.DISBURSED || eff == LoanStatus.OVERDUE || eff == LoanStatus.PAID_OFF
    }
    val totalDisbursed = disbursedOrPaid.sumOf { it.loan.principalAmountMwk }
    val totalCollected = loans.sumOf { it.loan.totalPaidMwk }
    val outstanding = disbursedOrPaid.sumOf { it.loan.remainingBalanceMwk }
    val overdueCount = loans.count { it.loan.effectiveStatus(today) == LoanStatus.OVERDUE }

    val q = query.trim().lowercase()
    val filtered = loans.filter { details ->
      val effStatus = details.loan.effectiveStatus(today)
      val matchesStatus = filter == "All" || effStatus.equals(filter, ignoreCase = true)
      val matchesQuery = q.isEmpty() ||
        details.borrower.fullName.lowercase().contains(q) ||
        details.borrower.phoneNumber.lowercase().contains(q) ||
        details.borrower.nationalOrMemberId.lowercase().contains(q) ||
        details.loan.loanCode.lowercase().contains(q)
      matchesStatus && matchesQuery
    }

    LoansTabUiState(
      summary = PortfolioSummary(
        totalDisbursedMwk = totalDisbursed,
        totalCollectedMwk = totalCollected,
        outstandingBalanceMwk = outstanding,
        overdueCount = overdueCount,
      ),
      allLoans = loans,
      filteredLoans = filtered,
      searchQuery = query,
      selectedStatusFilter = filter,
      isLoading = !loaded,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LoansTabUiState())

  val collectionsTabUiState: StateFlow<CollectionsTabUiState> = combine(
    allLoansFlow,
    _isLoaded,
  ) { loans, _ ->
    val today = DateUtils.todayEpochDay()
    val overdue = loans
      .filter { it.loan.effectiveStatus(today) == LoanStatus.OVERDUE }
      .sortedByDescending { it.loan.daysOverdue(today) }
    val active = loans
      .filter { it.loan.effectiveStatus(today) == LoanStatus.DISBURSED }
      .sortedBy { it.loan.nextDueDateEpochDay ?: Long.MAX_VALUE }
    CollectionsTabUiState(overdueLoans = overdue, activeLoans = active)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CollectionsTabUiState())

  val reconcileTabUiState: StateFlow<ReconcileTabUiState> = _selectedReconcileDate
    .flatMapLatest { dateEpochDay ->
      combine(
        repository.observePaymentsForDate(dateEpochDay),
        repository.observeLoansDisbursedOnDate(dateEpochDay),
        repository.observeReconciliationLog(dateEpochDay),
        allLoansFlow,
      ) { payments, disbursedLoans, log, allLoans ->
        val cash = payments.filter { it.paymentMethod == PaymentMethod.CASH.displayName }
          .sumOf { it.amountMwk }
        val airtel = payments.filter { it.paymentMethod == PaymentMethod.AIRTEL_MONEY.displayName }
          .sumOf { it.amountMwk }
        val tnm = payments.filter { it.paymentMethod == PaymentMethod.TNM_MPAMBA.displayName }
          .sumOf { it.amountMwk }
        val bank = payments.filter { it.paymentMethod == PaymentMethod.BANK_DEPOSIT.displayName }
          .sumOf { it.amountMwk }
        val totalCollected = payments.sumOf { it.amountMwk }
        val totalDisbursed = disbursedLoans.sumOf { it.principalAmountMwk }

        ReconcileTabUiState(
          selectedDateEpochDay = dateEpochDay,
          paymentsOnDate = payments,
          loansById = allLoans.associateBy { it.loan.id },
          cashCollectedMwk = cash,
          airtelCollectedMwk = airtel,
          tnmCollectedMwk = tnm,
          bankCollectedMwk = bank,
          totalCollectionsMwk = totalCollected,
          totalDisbursementsMwk = totalDisbursed,
          disbursementCount = disbursedLoans.size,
          savedLog = log,
        )
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReconcileTabUiState())

  val borrowersWithLoansFlow: StateFlow<List<BorrowerWithLoans>> = repository.allBorrowersWithLoans
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  fun observeLoan(loanId: Long): Flow<LoanWithDetails?> = repository.observeLoan(loanId)

  fun observeBorrower(borrowerId: Long): Flow<BorrowerWithLoans?> =
    repository.observeBorrower(borrowerId)

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun setStatusFilter(status: String) {
    _statusFilter.value = status
  }

  fun setReconcileDate(epochDay: Long) {
    _selectedReconcileDate.value = epochDay
  }

  fun dismissReceiptDialog() {
    _savedReceiptDialog.value = null
  }

  suspend fun getNextReceiptNumber(): String = repository.nextReceiptNumber()

  fun createLoanApplication(input: NewLoanInput, onCreated: (Long) -> Unit) {
    viewModelScope.launch {
      val id = repository.createLoanApplication(input)
      _snackbarMessage.emit("Loan application saved")
      onCreated(id)
    }
  }

  fun updateChecklist(
    loanId: Long,
    nationalId: Boolean,
    passbook: Boolean,
    guarantorConfirmed: Boolean,
    collateralInspected: Boolean,
    photoSignature: Boolean,
    notes: String,
  ) {
    viewModelScope.launch {
      repository.updateChecklist(
        loanId = loanId,
        nationalId = nationalId,
        passbook = passbook,
        guarantorConfirmed = guarantorConfirmed,
        collateralInspected = collateralInspected,
        photoSignature = photoSignature,
        notes = notes,
      )
      _snackbarMessage.emit("Verification checklist updated")
    }
  }

  fun updateLoanStatus(loanId: Long, targetStatus: String) {
    viewModelScope.launch {
      val result = repository.updateLoanStatus(loanId, targetStatus)
      result.fold(
        onSuccess = {
          val msg = when (targetStatus) {
            LoanStatus.APPROVED -> "Loan approved"
            LoanStatus.DISBURSED -> "Loan disbursed & first due date set"
            else -> "Loan status updated to $targetStatus"
          }
          _snackbarMessage.emit(msg)
        },
        onFailure = { err ->
          _snackbarMessage.emit(err.message ?: "Unable to update loan status")
        },
      )
    }
  }

  fun recordPayment(
    loanId: Long,
    amountMwk: Double,
    paymentDateEpochDay: Long,
    paymentMethod: PaymentMethod,
    receiptNumber: String,
    officerNote: String,
  ) {
    viewModelScope.launch {
      val result = repository.recordPayment(
        loanId = loanId,
        amountMwk = amountMwk,
        paymentDateEpochDay = paymentDateEpochDay,
        paymentMethod = paymentMethod,
        receiptNumber = receiptNumber,
        officerNote = officerNote,
      )
      result.fold(
        onSuccess = { (payment, loanWithDetails) ->
          _snackbarMessage.emit("Payment ${payment.receiptNumber} recorded")
          _savedReceiptDialog.value = SavedReceiptEvent(payment, loanWithDetails)
        },
        onFailure = { err ->
          _snackbarMessage.emit(err.message ?: "Unable to record payment")
        },
      )
    }
  }

  fun deletePayment(payment: PaymentEntity) {
    viewModelScope.launch {
      repository.deletePayment(payment)
      _snackbarMessage.emit("Payment entry deleted and balance updated")
    }
  }

  fun deleteLoan(loanId: Long, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      repository.deleteLoan(loanId)
      _snackbarMessage.emit("Loan record deleted")
      onDeleted()
    }
  }

  fun saveReconciliation(
    dateEpochDay: Long,
    actualPhysicalCashMwk: Double,
    systemCashCollectedMwk: Double,
    officerSignOffName: String,
    handoverNotes: String,
  ) {
    viewModelScope.launch {
      repository.saveReconciliationLog(
        dateEpochDay = dateEpochDay,
        actualPhysicalCashMwk = actualPhysicalCashMwk,
        systemCashCollectedMwk = systemCashCollectedMwk,
        officerSignOffName = officerSignOffName,
        handoverNotes = handoverNotes,
      )
      _snackbarMessage.emit("Daily cash reconciliation saved")
    }
  }

  fun notifyMessage(message: String) {
    viewModelScope.launch {
      _snackbarMessage.emit(message)
    }
  }
}
