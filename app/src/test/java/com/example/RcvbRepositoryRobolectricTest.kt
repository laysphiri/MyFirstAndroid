package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.RcvbDatabase
import com.example.data.model.CurrencyUtils
import com.example.data.model.DateUtils
import com.example.data.model.GuarantorRelationship
import com.example.data.model.LoanMath
import com.example.data.model.LoanProduct
import com.example.data.model.LoanStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.RepaymentFrequency
import com.example.data.repository.NewLoanInput
import com.example.data.repository.RcvbRepository
import com.example.util.ShareAndExportHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RcvbRepositoryRobolectricTest {

  private lateinit var db: RcvbDatabase
  private lateinit var repository: RcvbRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, RcvbDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repository = RcvbRepository(db.rcvbDao())
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `seeded database contains 5 loans across all statuses and today payment`() = runTest {
    repository.ensureSeeded()
    val loans = repository.allLoansWithDetails.first()
    val today = DateUtils.todayEpochDay()

    assertEquals(5, loans.size)
    assertEquals(1, loans.count { it.loan.effectiveStatus(today) == LoanStatus.PENDING })
    assertEquals(1, loans.count { it.loan.effectiveStatus(today) == LoanStatus.APPROVED })
    assertEquals(1, loans.count { it.loan.effectiveStatus(today) == LoanStatus.DISBURSED })
    assertEquals(1, loans.count { it.loan.effectiveStatus(today) == LoanStatus.OVERDUE })
    assertEquals(1, loans.count { it.loan.effectiveStatus(today) == LoanStatus.PAID_OFF })

    val overdueLoan = loans.first { it.loan.effectiveStatus(today) == LoanStatus.OVERDUE }
    assertTrue(overdueLoan.loan.daysOverdue(today) > 0)

    val todayPayments = repository.observePaymentsForDate(today).first()
    assertTrue("Expected at least 1 payment dated today", todayPayments.isNotEmpty())
  }

  @Test
  fun `approval blocked until 5 of 5 documents checked and disbursement sets due date`() = runTest {
    repository.ensureSeeded()
    val loans = repository.allLoansWithDetails.first()
    val pendingLoan = loans.first { it.loan.status == LoanStatus.PENDING }

    val failedApprove = repository.updateLoanStatus(pendingLoan.loan.id, LoanStatus.APPROVED)
    assertTrue(failedApprove.isFailure)

    repository.updateChecklist(
      loanId = pendingLoan.loan.id,
      nationalId = true,
      passbook = true,
      guarantorConfirmed = true,
      collateralInspected = true,
      photoSignature = true,
      notes = "Inspected and verified",
    )

    val approveResult = repository.updateLoanStatus(pendingLoan.loan.id, LoanStatus.APPROVED)
    assertTrue(approveResult.isSuccess)

    val disburseResult = repository.updateLoanStatus(pendingLoan.loan.id, LoanStatus.DISBURSED)
    assertTrue(disburseResult.isSuccess)

    val updated = repository.observeLoan(pendingLoan.loan.id).first()!!
    assertEquals(LoanStatus.DISBURSED, updated.loan.status)
    assertNotNull(updated.loan.nextDueDateEpochDay)
  }

  @Test
  fun `recording full remaining balance transitions loan to Paid Off and formats receipt`() = runTest {
    val today = DateUtils.todayEpochDay()
    val loanId = repository.createLoanApplication(
      NewLoanInput(
        borrowerFullName = "Pemphero Phiri",
        borrowerMemberId = "RCVB-LL-0999",
        borrowerPhone = "+265 999 000 111",
        borrowerVillageOrGroup = "Area 25, Lilongwe",
        loanProduct = LoanProduct.EMERGENCY_PERSONAL,
        principalAmountMwk = 50_000.0,
        interestRatePercent = 10.0,
        repaymentPeriodCount = 2,
        repaymentFrequency = RepaymentFrequency.WEEKLY,
        applicationDateEpochDay = today,
        collateralDescription = "Bicycle",
        guarantorFullName = "Grace Banda",
        guarantorIdNumber = "MWI-123456",
        guarantorPhone = "+265 888 111 222",
        guarantorRelationship = GuarantorRelationship.RELATIVE,
        guarantorVillage = "Area 25",
        guarantorConsentConfirmed = true,
        docNationalIdChecked = true,
        docPassbookVerified = true,
        docGuarantorConfirmed = true,
        docCollateralInspected = true,
        docPhotoSignatureCaptured = true,
        verificationNotes = "Ready",
      )
    )
    repository.updateLoanStatus(loanId, LoanStatus.APPROVED)
    repository.updateLoanStatus(loanId, LoanStatus.DISBURSED)

    val paymentResult = repository.recordPayment(
      loanId = loanId,
      amountMwk = 55_000.0,
      paymentDateEpochDay = today,
      paymentMethod = PaymentMethod.AIRTEL_MONEY,
      receiptNumber = "RCVB-2026-099",
      officerNote = "Full settlement",
    )
    assertTrue(paymentResult.isSuccess)

    val (payment, details) = paymentResult.getOrThrow()
    assertEquals(LoanStatus.PAID_OFF, details.loan.status)
    assertEquals(0.0, details.loan.remainingBalanceMwk, 0.01)

    val receipt = ShareAndExportHelper.buildPaymentReceiptText(payment, details)
    assertTrue(receipt.contains("REFORMED CLASSIC VILLAGE BANK (RCVB) - OFFICIAL PAYMENT RECEIPT"))
    assertTrue(receipt.contains("PAID IN FULL"))
    assertTrue(receipt.contains("RCVB-2026-099"))
  }

  @Test
  fun `loan math and csv escaping work accurately`() {
    val calc = LoanMath.calculate(200_000.0, 15.0, 6)
    assertEquals(30_000.0, calc.totalInterestMwk, 0.01)
    assertEquals(230_000.0, calc.totalRepayableMwk, 0.01)
    assertEquals(38_333.0, calc.installmentAmountMwk, 0.01)
    assertEquals("MWK 230,000", CurrencyUtils.formatMwk(calc.totalRepayableMwk))

    assertEquals("\"Banda, Chisomo\"", ShareAndExportHelper.escapeCsv("Banda, Chisomo"))
    assertEquals("\"Note \"\"OK\"\"\"", ShareAndExportHelper.escapeCsv("Note \"OK\""))
  }
}
