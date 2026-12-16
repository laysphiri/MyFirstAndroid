package com.example.data.repository

import com.example.data.local.BorrowerEntity
import com.example.data.local.BorrowerWithLoans
import com.example.data.local.LoanEntity
import com.example.data.local.LoanWithDetails
import com.example.data.local.PaymentEntity
import com.example.data.local.RcvbDao
import com.example.data.local.ReconciliationLogEntity
import com.example.data.model.DateUtils
import com.example.data.model.GuarantorRelationship
import com.example.data.model.LoanMath
import com.example.data.model.LoanProduct
import com.example.data.model.LoanStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.RepaymentFrequency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.max

data class NewLoanInput(
  val borrowerFullName: String,
  val borrowerMemberId: String,
  val borrowerPhone: String,
  val borrowerVillageOrGroup: String,
  val loanProduct: LoanProduct,
  val principalAmountMwk: Double,
  val interestRatePercent: Double,
  val repaymentPeriodCount: Int,
  val repaymentFrequency: RepaymentFrequency,
  val applicationDateEpochDay: Long,
  val collateralDescription: String,
  val guarantorFullName: String,
  val guarantorIdNumber: String,
  val guarantorPhone: String,
  val guarantorRelationship: GuarantorRelationship,
  val guarantorVillage: String,
  val guarantorConsentConfirmed: Boolean,
  val docNationalIdChecked: Boolean,
  val docPassbookVerified: Boolean,
  val docGuarantorConfirmed: Boolean,
  val docCollateralInspected: Boolean,
  val docPhotoSignatureCaptured: Boolean,
  val verificationNotes: String,
  val officerName: String = "Lester Phiri",
)

class RcvbRepository(private val dao: RcvbDao) {

  private val seedMutex = Mutex()

  val allLoansWithDetails: Flow<List<LoanWithDetails>> = dao.observeAllLoansWithDetails()
  val allBorrowersWithLoans: Flow<List<BorrowerWithLoans>> = dao.observeBorrowersWithLoans()
  val allPayments: Flow<List<PaymentEntity>> = dao.observeAllPayments()

  fun observeLoan(loanId: Long): Flow<LoanWithDetails?> = dao.observeLoanWithDetails(loanId)

  fun observeBorrower(borrowerId: Long): Flow<BorrowerWithLoans?> =
    dao.observeBorrowerWithLoans(borrowerId)

  fun observePaymentsForDate(dateEpochDay: Long): Flow<List<PaymentEntity>> =
    dao.observePaymentsForDate(dateEpochDay)

  fun observeLoansDisbursedOnDate(dateEpochDay: Long): Flow<List<LoanEntity>> =
    dao.observeLoansDisbursedOnDate(dateEpochDay)

  fun observeReconciliationLog(dateEpochDay: Long): Flow<ReconciliationLogEntity?> =
    dao.observeReconciliationLog(dateEpochDay)

  suspend fun ensureSeeded() {
    seedMutex.withLock {
      if (dao.getLoanCount() > 0) return
      val today = DateUtils.todayEpochDay()

      // 1. Pending Loan - Chisomo Banda (4/5 docs checked)
      val chisomoId = dao.insertBorrower(
        BorrowerEntity(
          fullName = "Chisomo Banda",
          nationalOrMemberId = "RCVB-LL-0412",
          phoneNumber = "+265 999 412 810",
          villageOrGroup = "Nsundwe Trading Centre · Chimwemwe Group",
        )
      )
      val calc1 = LoanMath.calculate(150_000.0, 15.0, 6)
      dao.insertLoan(
        LoanEntity(
          loanCode = "LN-${DateUtils.currentYear()}-001",
          borrowerId = chisomoId,
          loanProduct = LoanProduct.MULIMI_AGRI.displayName,
          principalAmountMwk = calc1.principalMwk,
          interestRatePercent = calc1.interestRatePercent,
          repaymentPeriodCount = calc1.periodCount,
          repaymentFrequency = RepaymentFrequency.MONTHLY.displayName,
          totalInterestMwk = calc1.totalInterestMwk,
          totalRepayableMwk = calc1.totalRepayableMwk,
          installmentAmountMwk = calc1.installmentAmountMwk,
          totalPaidMwk = 0.0,
          remainingBalanceMwk = calc1.totalRepayableMwk,
          status = LoanStatus.PENDING,
          applicationDateEpochDay = today - 2L,
          disbursementDateEpochDay = null,
          nextDueDateEpochDay = null,
          collateralDescription = "20 bags of hybrid maize & 2-acre Dimba garden tools",
          guarantorFullName = "Dalitso Nkhoma",
          guarantorIdNumber = "MWI-NRB-772104",
          guarantorPhone = "+265 888 219 450",
          guarantorRelationship = GuarantorRelationship.GROUP_MEMBER.displayName,
          guarantorVillage = "Nsundwe Trading Centre",
          guarantorConsentConfirmed = true,
          docNationalIdChecked = true,
          docPassbookVerified = true,
          docGuarantorConfirmed = true,
          docCollateralInspected = false,
          docPhotoSignatureCaptured = true,
          verificationNotes = "Awaiting field agent visit to inspect Dimba storage shed.",
        )
      )

      // 2. Approved Loan - Kondwani Phiri (5/5 docs checked, ready to disburse)
      val kondwaniId = dao.insertBorrower(
        BorrowerEntity(
          fullName = "Kondwani Phiri",
          nationalOrMemberId = "RCVB-MC-0289",
          phoneNumber = "+265 888 304 512",
          villageOrGroup = "Mchinji Boma · Tiyanjane Traders",
        )
      )
      val calc2 = LoanMath.calculate(250_000.0, 18.0, 12)
      dao.insertLoan(
        LoanEntity(
          loanCode = "LN-${DateUtils.currentYear()}-002",
          borrowerId = kondwaniId,
          loanProduct = LoanProduct.BUSINESS_TRADING.displayName,
          principalAmountMwk = calc2.principalMwk,
          interestRatePercent = calc2.interestRatePercent,
          repaymentPeriodCount = calc2.periodCount,
          repaymentFrequency = RepaymentFrequency.BI_WEEKLY.displayName,
          totalInterestMwk = calc2.totalInterestMwk,
          totalRepayableMwk = calc2.totalRepayableMwk,
          installmentAmountMwk = calc2.installmentAmountMwk,
          totalPaidMwk = 0.0,
          remainingBalanceMwk = calc2.totalRepayableMwk,
          status = LoanStatus.APPROVED,
          applicationDateEpochDay = today - 4L,
          disbursementDateEpochDay = null,
          nextDueDateEpochDay = null,
          collateralDescription = "Hardware stall inventory & solar battery kit",
          guarantorFullName = "Alinafe Lungu",
          guarantorIdNumber = "MWI-NRB-553910",
          guarantorPhone = "+265 994 118 672",
          guarantorRelationship = GuarantorRelationship.BUSINESS_PARTNER.displayName,
          guarantorVillage = "Mchinji Boma",
          guarantorConsentConfirmed = true,
          docNationalIdChecked = true,
          docPassbookVerified = true,
          docGuarantorConfirmed = true,
          docCollateralInspected = true,
          docPhotoSignatureCaptured = true,
          verificationNotes = "All 5 checks passed by Branch Supervisor.",
        )
      )

      // 3. Active Disbursed Loan with 2 payments (including 1 today) - Thandiwe Mwale
      val thandiweId = dao.insertBorrower(
        BorrowerEntity(
          fullName = "Thandiwe Mwale",
          nationalOrMemberId = "RCVB-BT-0156",
          phoneNumber = "+265 991 778 203",
          villageOrGroup = "Lizulu Trading Centre · Umodzi Group",
        )
      )
      val calc3 = LoanMath.calculate(300_000.0, 20.0, 6)
      // Total Repayable = 360,000; Installment = 60,000; 2 payments = 120,000; Remaining = 240,000
      val disbursedDay3 = today - 60L
      val nextDue3 = DateUtils.advanceDueDate(today, RepaymentFrequency.MONTHLY)
      val thandiweLoanId = dao.insertLoan(
        LoanEntity(
          loanCode = "LN-${DateUtils.currentYear()}-003",
          borrowerId = thandiweId,
          loanProduct = LoanProduct.BUSINESS_TRADING.displayName,
          principalAmountMwk = calc3.principalMwk,
          interestRatePercent = calc3.interestRatePercent,
          repaymentPeriodCount = calc3.periodCount,
          repaymentFrequency = RepaymentFrequency.MONTHLY.displayName,
          totalInterestMwk = calc3.totalInterestMwk,
          totalRepayableMwk = calc3.totalRepayableMwk,
          installmentAmountMwk = calc3.installmentAmountMwk,
          totalPaidMwk = 120_000.0,
          remainingBalanceMwk = 240_000.0,
          status = LoanStatus.DISBURSED,
          applicationDateEpochDay = disbursedDay3 - 3L,
          disbursementDateEpochDay = disbursedDay3,
          nextDueDateEpochDay = nextDue3,
          collateralDescription = "Secondhand clothing bales & deep freezer",
          guarantorFullName = "Memory Kamanga",
          guarantorIdNumber = "RCVB-LL-0098",
          guarantorPhone = "+265 995 620 118",
          guarantorRelationship = GuarantorRelationship.GROUP_MEMBER.displayName,
          guarantorVillage = "Mitundu Market",
          guarantorConsentConfirmed = true,
          docNationalIdChecked = true,
          docPassbookVerified = true,
          docGuarantorConfirmed = true,
          docCollateralInspected = true,
          docPhotoSignatureCaptured = true,
          verificationNotes = "Verified at Lizulu Tuesday market meeting.",
        )
      )
      dao.insertPayment(
        PaymentEntity(
          loanId = thandiweLoanId,
          receiptNumber = "RCVB-${DateUtils.currentYear()}-001",
          amountMwk = 60_000.0,
          previousBalanceMwk = 360_000.0,
          remainingBalanceAfterMwk = 300_000.0,
          paymentDateEpochDay = today - 30L,
          paymentMethod = PaymentMethod.AIRTEL_MONEY.displayName,
          officerNote = "Installment 1 paid promptly via Airtel Money",
          recordedBy = "Lester Phiri",
        )
      )
      dao.insertPayment(
        PaymentEntity(
          loanId = thandiweLoanId,
          receiptNumber = "RCVB-${DateUtils.currentYear()}-002",
          amountMwk = 60_000.0,
          previousBalanceMwk = 300_000.0,
          remainingBalanceAfterMwk = 240_000.0,
          paymentDateEpochDay = today,
          paymentMethod = PaymentMethod.CASH.displayName,
          officerNote = "Installment 2 collected in cash at Lizulu",
          recordedBy = "Lester Phiri",
        )
      )

      // 4. Overdue Loan showing 9 days past due - Yamikani Gondwe
      val yamikaniId = dao.insertBorrower(
        BorrowerEntity(
          fullName = "Yamikani Gondwe",
          nationalOrMemberId = "RCVB-DW-0334",
          phoneNumber = "+265 884 551 904",
          villageOrGroup = "Dowa Turn-Off · Limbikani Farmers",
        )
      )
      val calc4 = LoanMath.calculate(180_000.0, 15.0, 12)
      // Total Repayable = 207,000; Installment = 17,250; 1 payment = 17,250; Remaining = 189,750
      val yamikaniLoanId = dao.insertLoan(
        LoanEntity(
          loanCode = "LN-${DateUtils.currentYear()}-004",
          borrowerId = yamikaniId,
          loanProduct = LoanProduct.MULIMI_AGRI.displayName,
          principalAmountMwk = calc4.principalMwk,
          interestRatePercent = calc4.interestRatePercent,
          repaymentPeriodCount = calc4.periodCount,
          repaymentFrequency = RepaymentFrequency.WEEKLY.displayName,
          totalInterestMwk = calc4.totalInterestMwk,
          totalRepayableMwk = calc4.totalRepayableMwk,
          installmentAmountMwk = calc4.installmentAmountMwk,
          totalPaidMwk = 17_250.0,
          remainingBalanceMwk = 189_750.0,
          status = LoanStatus.DISBURSED,
          applicationDateEpochDay = today - 26L,
          disbursementDateEpochDay = today - 23L,
          nextDueDateEpochDay = today - 9L,
          collateralDescription = "4 dairy goats & groundnut shelling machine",
          guarantorFullName = "Tiwonge Mbewe",
          guarantorIdNumber = "MWI-NRB-904312",
          guarantorPhone = "+265 999 813 240",
          guarantorRelationship = GuarantorRelationship.COMMUNITY_LEADER.displayName,
          guarantorVillage = "Dowa Turn-Off",
          guarantorConsentConfirmed = true,
          docNationalIdChecked = true,
          docPassbookVerified = true,
          docGuarantorConfirmed = true,
          docCollateralInspected = true,
          docPhotoSignatureCaptured = true,
          verificationNotes = "Follow up with guarantor GVH Mbewe if unpaid by Friday.",
        )
      )
      dao.insertPayment(
        PaymentEntity(
          loanId = yamikaniLoanId,
          receiptNumber = "RCVB-${DateUtils.currentYear()}-003",
          amountMwk = 17_250.0,
          previousBalanceMwk = 207_000.0,
          remainingBalanceAfterMwk = 189_750.0,
          paymentDateEpochDay = today - 16L,
          paymentMethod = PaymentMethod.TNM_MPAMBA.displayName,
          officerNote = "Week 1 installment via TNM Mpamba",
          recordedBy = "Lester Phiri",
        )
      )

      // 5. Paid Off Loan - Memory Kamanga (4 installments completed)
      val memoryId = dao.insertBorrower(
        BorrowerEntity(
          fullName = "Memory Kamanga",
          nationalOrMemberId = "RCVB-LL-0098",
          phoneNumber = "+265 995 620 118",
          villageOrGroup = "Mitundu Market · Chifundo Group",
        )
      )
      val calc5 = LoanMath.calculate(100_000.0, 10.0, 4)
      // Total Repayable = 110,000; 4 installments of 27,500
      val memoryLoanId = dao.insertLoan(
        LoanEntity(
          loanCode = "LN-${DateUtils.currentYear()}-005",
          borrowerId = memoryId,
          loanProduct = LoanProduct.EMERGENCY_PERSONAL.displayName,
          principalAmountMwk = calc5.principalMwk,
          interestRatePercent = calc5.interestRatePercent,
          repaymentPeriodCount = calc5.periodCount,
          repaymentFrequency = RepaymentFrequency.WEEKLY.displayName,
          totalInterestMwk = calc5.totalInterestMwk,
          totalRepayableMwk = calc5.totalRepayableMwk,
          installmentAmountMwk = calc5.installmentAmountMwk,
          totalPaidMwk = 110_000.0,
          remainingBalanceMwk = 0.0,
          status = LoanStatus.PAID_OFF,
          applicationDateEpochDay = today - 40L,
          disbursementDateEpochDay = today - 38L,
          nextDueDateEpochDay = null,
          collateralDescription = "Solar irrigation pump & bicycle",
          guarantorFullName = "Limbani Zimba",
          guarantorIdNumber = "MWI-NRB-618225",
          guarantorPhone = "+265 881 409 731",
          guarantorRelationship = GuarantorRelationship.SPOUSE.displayName,
          guarantorVillage = "Mitundu Market",
          guarantorConsentConfirmed = true,
          docNationalIdChecked = true,
          docPassbookVerified = true,
          docGuarantorConfirmed = true,
          docCollateralInspected = true,
          docPhotoSignatureCaptured = true,
          verificationNotes = "Cleared all 4 weekly installments on schedule.",
        )
      )
      val methods5 = listOf(
        PaymentMethod.CASH.displayName,
        PaymentMethod.AIRTEL_MONEY.displayName,
        PaymentMethod.CASH.displayName,
        PaymentMethod.BANK_DEPOSIT.displayName,
      )
      for (i in 0..3) {
        val prev = 110_000.0 - (i * 27_500.0)
        val after = prev - 27_500.0
        dao.insertPayment(
          PaymentEntity(
            loanId = memoryLoanId,
            receiptNumber = "RCVB-${DateUtils.currentYear()}-00${4 + i}",
            amountMwk = 27_500.0,
            previousBalanceMwk = prev,
            remainingBalanceAfterMwk = after,
            paymentDateEpochDay = today - (31L - (i * 7L)),
            paymentMethod = methods5[i],
            officerNote = if (i == 3) "Final settlement - Paid in full" else "Weekly installment ${i + 1}",
            recordedBy = "Lester Phiri",
          )
        )
      }
    }
  }

  suspend fun createLoanApplication(input: NewLoanInput): Long {
    val existingBorrower = dao.findBorrowerByMemberId(input.borrowerMemberId.trim())
    val borrowerId = if (existingBorrower != null) {
      dao.updateBorrower(
        existingBorrower.copy(
          fullName = input.borrowerFullName.trim(),
          phoneNumber = input.borrowerPhone.trim(),
          villageOrGroup = input.borrowerVillageOrGroup.trim(),
        )
      )
      existingBorrower.id
    } else {
      dao.insertBorrower(
        BorrowerEntity(
          fullName = input.borrowerFullName.trim(),
          nationalOrMemberId = input.borrowerMemberId.trim(),
          phoneNumber = input.borrowerPhone.trim(),
          villageOrGroup = input.borrowerVillageOrGroup.trim(),
        )
      )
    }

    val calc = LoanMath.calculate(
      principalMwk = input.principalAmountMwk,
      interestRatePercent = input.interestRatePercent,
      periodCount = input.repaymentPeriodCount,
    )
    val nextSeq = dao.getLoanCount() + 1
    val loanCode = "LN-${DateUtils.currentYear()}-${nextSeq.toString().padStart(3, '0')}"

    return dao.insertLoan(
      LoanEntity(
        loanCode = loanCode,
        borrowerId = borrowerId,
        loanProduct = input.loanProduct.displayName,
        principalAmountMwk = calc.principalMwk,
        interestRatePercent = calc.interestRatePercent,
        repaymentPeriodCount = calc.periodCount,
        repaymentFrequency = input.repaymentFrequency.displayName,
        totalInterestMwk = calc.totalInterestMwk,
        totalRepayableMwk = calc.totalRepayableMwk,
        installmentAmountMwk = calc.installmentAmountMwk,
        totalPaidMwk = 0.0,
        remainingBalanceMwk = calc.totalRepayableMwk,
        status = LoanStatus.PENDING,
        applicationDateEpochDay = input.applicationDateEpochDay,
        disbursementDateEpochDay = null,
        nextDueDateEpochDay = null,
        collateralDescription = input.collateralDescription.trim(),
        guarantorFullName = input.guarantorFullName.trim(),
        guarantorIdNumber = input.guarantorIdNumber.trim(),
        guarantorPhone = input.guarantorPhone.trim(),
        guarantorRelationship = input.guarantorRelationship.displayName,
        guarantorVillage = input.guarantorVillage.trim(),
        guarantorConsentConfirmed = input.guarantorConsentConfirmed,
        docNationalIdChecked = input.docNationalIdChecked,
        docPassbookVerified = input.docPassbookVerified,
        docGuarantorConfirmed = input.docGuarantorConfirmed,
        docCollateralInspected = input.docCollateralInspected,
        docPhotoSignatureCaptured = input.docPhotoSignatureCaptured,
        verificationNotes = input.verificationNotes.trim(),
        officerName = input.officerName,
      )
    )
  }

  suspend fun updateChecklist(
    loanId: Long,
    nationalId: Boolean,
    passbook: Boolean,
    guarantorConfirmed: Boolean,
    collateralInspected: Boolean,
    photoSignature: Boolean,
    notes: String,
  ) {
    val existing = dao.getLoanWithDetails(loanId)?.loan ?: return
    dao.updateLoan(
      existing.copy(
        docNationalIdChecked = nationalId,
        docPassbookVerified = passbook,
        docGuarantorConfirmed = guarantorConfirmed,
        docCollateralInspected = collateralInspected,
        docPhotoSignatureCaptured = photoSignature,
        verificationNotes = notes,
      )
    )
  }

  suspend fun updateLoanStatus(loanId: Long, targetStatus: String): Result<Unit> {
    val existing = dao.getLoanWithDetails(loanId)?.loan
      ?: return Result.failure(IllegalArgumentException("Loan not found"))

    if (targetStatus == LoanStatus.APPROVED && !existing.isReadyForApproval) {
      return Result.failure(
        IllegalStateException("All 5 verification checklist items must be completed before approval.")
      )
    }

    val updated = when (targetStatus) {
      LoanStatus.APPROVED -> existing.copy(status = LoanStatus.APPROVED)
      LoanStatus.DISBURSED -> {
        val today = DateUtils.todayEpochDay()
        val freq = RepaymentFrequency.fromString(existing.repaymentFrequency)
        val firstDue = DateUtils.advanceDueDate(today, freq)
        existing.copy(
          status = LoanStatus.DISBURSED,
          disbursementDateEpochDay = existing.disbursementDateEpochDay ?: today,
          nextDueDateEpochDay = existing.nextDueDateEpochDay ?: firstDue,
        )
      }
      else -> existing.copy(status = targetStatus)
    }
    dao.updateLoan(updated)
    return Result.success(Unit)
  }

  suspend fun nextReceiptNumber(): String {
    val seq = dao.getPaymentCount() + 1
    return "RCVB-${DateUtils.currentYear()}-${seq.toString().padStart(3, '0')}"
  }

  suspend fun recordPayment(
    loanId: Long,
    amountMwk: Double,
    paymentDateEpochDay: Long,
    paymentMethod: PaymentMethod,
    receiptNumber: String,
    officerNote: String,
    recordedBy: String = "Lester Phiri",
  ): Result<Pair<PaymentEntity, LoanWithDetails>> {
    val details = dao.getLoanWithDetails(loanId)
      ?: return Result.failure(IllegalArgumentException("Loan not found"))
    val loan = details.loan
    if (amountMwk <= 0.0) {
      return Result.failure(IllegalArgumentException("Payment amount must be greater than zero"))
    }

    val previousBalance = loan.remainingBalanceMwk
    val appliedAmount = amountMwk.coerceAtMost(previousBalance)
    val newRemaining = max(0.0, previousBalance - appliedAmount)
    val newTotalPaid = loan.totalPaidMwk + appliedAmount
    val isPaidOff = newRemaining <= 0.01

    val finalRemaining = if (isPaidOff) 0.0 else newRemaining
    val freq = RepaymentFrequency.fromString(loan.repaymentFrequency)
    val baseDue = loan.nextDueDateEpochDay ?: paymentDateEpochDay
    val nextDue = if (isPaidOff) {
      null
    } else {
      val advanced = DateUtils.advanceDueDate(baseDue, freq)
      if (advanced <= paymentDateEpochDay) {
        DateUtils.advanceDueDate(paymentDateEpochDay, freq)
      } else {
        advanced
      }
    }

    val payment = PaymentEntity(
      loanId = loanId,
      receiptNumber = receiptNumber.ifBlank { nextReceiptNumber() },
      amountMwk = appliedAmount,
      previousBalanceMwk = previousBalance,
      remainingBalanceAfterMwk = finalRemaining,
      paymentDateEpochDay = paymentDateEpochDay,
      paymentMethod = paymentMethod.displayName,
      officerNote = officerNote.trim(),
      recordedBy = recordedBy,
    )
    val insertedId = dao.insertPayment(payment)

    val updatedLoan = loan.copy(
      totalPaidMwk = newTotalPaid,
      remainingBalanceMwk = finalRemaining,
      status = if (isPaidOff) LoanStatus.PAID_OFF else LoanStatus.DISBURSED,
      nextDueDateEpochDay = nextDue,
    )
    dao.updateLoan(updatedLoan)

    val updatedDetails = dao.getLoanWithDetails(loanId) ?: details.copy(loan = updatedLoan)
    return Result.success(payment.copy(id = insertedId) to updatedDetails)
  }

  suspend fun deletePayment(payment: PaymentEntity) {
    val details = dao.getLoanWithDetails(payment.loanId) ?: return
    dao.deletePaymentById(payment.id)
    val remainingPayments = dao.getPaymentsForLoan(payment.loanId)
    val newTotalPaid = remainingPayments.sumOf { it.amountMwk }
    val newRemaining = max(0.0, details.loan.totalRepayableMwk - newTotalPaid)
    val isPaidOff = newRemaining <= 0.01
    val freq = RepaymentFrequency.fromString(details.loan.repaymentFrequency)
    val restoredStatus = when {
      isPaidOff -> LoanStatus.PAID_OFF
      details.loan.disbursementDateEpochDay != null -> LoanStatus.DISBURSED
      else -> details.loan.status
    }
    val restoredDue = if (isPaidOff) {
      null
    } else {
      details.loan.nextDueDateEpochDay
        ?: details.loan.disbursementDateEpochDay?.let { DateUtils.advanceDueDate(it, freq) }
    }
    dao.updateLoan(
      details.loan.copy(
        totalPaidMwk = newTotalPaid,
        remainingBalanceMwk = if (isPaidOff) 0.0 else newRemaining,
        status = restoredStatus,
        nextDueDateEpochDay = restoredDue,
      )
    )
  }

  suspend fun deleteLoan(loanId: Long) {
    dao.deleteLoanById(loanId)
  }

  suspend fun saveReconciliationLog(
    dateEpochDay: Long,
    actualPhysicalCashMwk: Double,
    systemCashCollectedMwk: Double,
    officerSignOffName: String,
    handoverNotes: String,
  ) {
    val variance = actualPhysicalCashMwk - systemCashCollectedMwk
    dao.upsertReconciliationLog(
      ReconciliationLogEntity(
        dateEpochDay = dateEpochDay,
        actualPhysicalCashMwk = actualPhysicalCashMwk,
        systemCashCollectedMwk = systemCashCollectedMwk,
        varianceMwk = variance,
        officerSignOffName = officerSignOffName.trim(),
        handoverNotes = handoverNotes.trim(),
      )
    )
  }
}
