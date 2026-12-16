package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.LoanWithDetails
import com.example.data.local.PaymentEntity
import com.example.data.model.CurrencyUtils
import com.example.data.model.DateUtils
import com.example.data.model.LoanStatus
import java.io.File
import kotlin.math.roundToLong

object ShareAndExportHelper {

  fun buildPaymentReceiptText(
    payment: PaymentEntity,
    loanWithDetails: LoanWithDetails,
  ): String {
    val loan = loanWithDetails.loan
    val borrower = loanWithDetails.borrower
    val nextDueLabel = if (payment.remainingBalanceAfterMwk <= 0.0) {
      "PAID IN FULL"
    } else {
      DateUtils.formatEpochDay(loan.nextDueDateEpochDay)
    }

    return buildString {
      appendLine("REFORMED CLASSIC VILLAGE BANK (RCVB) - OFFICIAL PAYMENT RECEIPT")
      appendLine("----------------------------------------")
      appendLine("Receipt No.: ${payment.receiptNumber}")
      appendLine("Date: ${DateUtils.formatEpochDay(payment.paymentDateEpochDay)}")
      appendLine("Borrower: ${borrower.fullName}")
      appendLine("Member ID: ${borrower.nationalOrMemberId}")
      appendLine("Loan Product: ${loan.loanProduct} (${loan.loanCode})")
      appendLine("----------------------------------------")
      appendLine("Amount Paid Today: ${CurrencyUtils.formatMwk(payment.amountMwk)}")
      appendLine("Payment Method: ${payment.paymentMethod}")
      appendLine("Previous Balance: ${CurrencyUtils.formatMwk(payment.previousBalanceMwk)}")
      appendLine("Remaining Balance: ${CurrencyUtils.formatMwk(payment.remainingBalanceAfterMwk)}")
      appendLine("Next Due Date: $nextDueLabel")
      appendLine("----------------------------------------")
      appendLine("Recorded By: ${payment.recordedBy}")
      if (payment.officerNote.isNotBlank()) {
        appendLine("Officer Note: ${payment.officerNote}")
      }
      append("Thank you for banking with RCVB.")
    }
  }

  fun buildApplicationSummaryText(details: LoanWithDetails): String {
    val loan = details.loan
    val borrower = details.borrower
    return buildString {
      appendLine("REFORMED CLASSIC VILLAGE BANK (RCVB) - LOAN APPLICATION SUMMARY")
      appendLine("----------------------------------------")
      appendLine("Loan Ref: ${loan.loanCode} | Status: ${loan.effectiveStatus()}")
      appendLine("Borrower: ${borrower.fullName} (${borrower.nationalOrMemberId})")
      appendLine("Phone: ${borrower.phoneNumber}")
      appendLine("Village/Group: ${borrower.villageOrGroup}")
      appendLine("Product: ${loan.loanProduct}")
      appendLine("Requested Principal: ${CurrencyUtils.formatMwk(loan.principalAmountMwk)}")
      appendLine("Interest Rate: ${loan.interestRatePercent}%")
      appendLine("Total Repayable: ${CurrencyUtils.formatMwk(loan.totalRepayableMwk)}")
      appendLine("Installment: ${CurrencyUtils.formatMwk(loan.installmentAmountMwk)} (${loan.repaymentFrequency} x ${loan.repaymentPeriodCount})")
      appendLine("Guarantor: ${loan.guarantorFullName} (${loan.guarantorPhone})")
      appendLine("Verification Docs: ${loan.verifiedDocCount}/5 Verified")
      append("Prepared by: ${loan.officerName}")
    }
  }

  fun buildOverdueReminderText(details: LoanWithDetails, todayEpochDay: Long = DateUtils.todayEpochDay()): String {
    val loan = details.loan
    val borrower = details.borrower
    val daysOverdue = loan.daysOverdue(todayEpochDay)
    return buildString {
      appendLine("REFORMED CLASSIC VILLAGE BANK (RCVB) - OVERDUE PAYMENT REMINDER")
      appendLine("----------------------------------------")
      appendLine("Dear ${borrower.fullName} (${borrower.nationalOrMemberId}),")
      appendLine("Your ${loan.loanProduct} (${loan.loanCode}) installment is $daysOverdue day(s) past due.")
      appendLine("Due Date: ${DateUtils.formatEpochDay(loan.nextDueDateEpochDay)}")
      appendLine("Scheduled Installment: ${CurrencyUtils.formatMwk(loan.installmentAmountMwk)}")
      appendLine("Remaining Balance: ${CurrencyUtils.formatMwk(loan.remainingBalanceMwk)}")
      appendLine("Guarantor on File: ${loan.guarantorFullName} (${loan.guarantorPhone})")
      append("Please settle your installment via Cash, Airtel Money, or TNM Mpamba at your earliest convenience. Thank you.")
    }
  }

  fun buildEodSummaryText(
    dateEpochDay: Long,
    cashCollected: Double,
    airtelCollected: Double,
    tnmCollected: Double,
    bankCollected: Double,
    totalCollected: Double,
    totalDisbursed: Double,
    actualPhysicalCash: Double?,
    officerName: String,
    handoverNotes: String,
  ): String {
    val variance = actualPhysicalCash?.minus(cashCollected)
    val varianceLabel = when {
      variance == null -> "Not counted"
      variance.roundToLong() == 0L -> "Balanced (MWK 0)"
      variance > 0 -> "Cash Surplus (${CurrencyUtils.formatSignedMwk(variance)})"
      else -> "Cash Shortage (${CurrencyUtils.formatSignedMwk(variance)})"
    }

    return buildString {
      appendLine("RCVB END-OF-DAY SETTLEMENT REPORT")
      appendLine("Date: ${DateUtils.formatEpochDay(dateEpochDay)}")
      appendLine("----------------------------------------")
      appendLine("Cash Collected: ${CurrencyUtils.formatMwk(cashCollected)}")
      appendLine("Airtel Money: ${CurrencyUtils.formatMwk(airtelCollected)}")
      appendLine("TNM Mpamba: ${CurrencyUtils.formatMwk(tnmCollected)}")
      appendLine("Bank Deposit: ${CurrencyUtils.formatMwk(bankCollected)}")
      appendLine("Total Collections: ${CurrencyUtils.formatMwk(totalCollected)}")
      appendLine("Total Disbursements: ${CurrencyUtils.formatMwk(totalDisbursed)}")
      appendLine("----------------------------------------")
      appendLine("Physical Cash Counted: ${actualPhysicalCash?.let { CurrencyUtils.formatMwk(it) } ?: "N/A"}")
      appendLine("Cash Variance: $varianceLabel")
      appendLine("Officer Sign-Off: ${officerName.ifBlank { "Pending" }}")
      if (handoverNotes.isNotBlank()) {
        appendLine("Handover Notes: $handoverNotes")
      }
    }
  }

  fun shareText(context: Context, text: String, subject: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, subject)
      putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(sendIntent, subject).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
  }

  fun createDailyCollectionsCsvFile(
    context: Context,
    dateEpochDay: Long,
    payments: List<PaymentEntity>,
    loansById: Map<Long, LoanWithDetails>,
  ): File {
    val fileName = "rcvb_daily_collections_${DateUtils.formatIsoDate(dateEpochDay)}.csv"
    val content = buildDailyCollectionsCsvContent(payments, loansById)
    return writeCsvToCache(context, fileName, content)
  }

  fun buildDailyCollectionsCsvContent(
    payments: List<PaymentEntity>,
    loansById: Map<Long, LoanWithDetails>,
  ): String = buildString {
    appendLine("Receipt No.,Date,Borrower,Member ID,Loan Code,Amount MWK,Method,Officer Note")
    payments.forEach { p ->
      val loanDetails = loansById[p.loanId]
      val borrowerName = loanDetails?.borrower?.fullName ?: "Unknown"
      val memberId = loanDetails?.borrower?.nationalOrMemberId ?: ""
      val loanCode = loanDetails?.loan?.loanCode ?: ""
      appendLine(
        listOf(
          p.receiptNumber,
          DateUtils.formatIsoDate(p.paymentDateEpochDay),
          borrowerName,
          memberId,
          loanCode,
          p.amountMwk.roundToLong().toString(),
          p.paymentMethod,
          p.officerNote,
        ).joinToString(",") { escapeCsv(it) }
      )
    }
  }

  fun createAllLoansCsvFile(
    context: Context,
    loans: List<LoanWithDetails>,
  ): File {
    val fileName = "rcvb_all_loans_${DateUtils.formatIsoDate(DateUtils.todayEpochDay())}.csv"
    return writeCsvToCache(context, fileName, buildAllLoansCsvContent(loans))
  }

  fun buildAllLoansCsvContent(
    loans: List<LoanWithDetails>,
    todayEpochDay: Long = DateUtils.todayEpochDay(),
  ): String = buildString {
    appendLine("Loan Code,Borrower,Phone,Village/Group,Guarantor,Guarantor Phone,Principal MWK,Total Repayable MWK,Paid MWK,Remaining Balance MWK,Status,Next Due Date")
    loans.forEach { details ->
      val l = details.loan
      val b = details.borrower
      appendLine(
        listOf(
          l.loanCode,
          b.fullName,
          b.phoneNumber,
          b.villageOrGroup,
          l.guarantorFullName,
          l.guarantorPhone,
          l.principalAmountMwk.roundToLong().toString(),
          l.totalRepayableMwk.roundToLong().toString(),
          l.totalPaidMwk.roundToLong().toString(),
          l.remainingBalanceMwk.roundToLong().toString(),
          l.effectiveStatus(todayEpochDay),
          DateUtils.formatIsoDate(l.nextDueDateEpochDay),
        ).joinToString(",") { escapeCsv(it) }
      )
    }
  }

  fun createOverdueAccountsCsvFile(
    context: Context,
    loans: List<LoanWithDetails>,
  ): File {
    val fileName = "rcvb_overdue_accounts_${DateUtils.formatIsoDate(DateUtils.todayEpochDay())}.csv"
    return writeCsvToCache(context, fileName, buildOverdueAccountsCsvContent(loans))
  }

  fun buildOverdueAccountsCsvContent(
    loans: List<LoanWithDetails>,
    todayEpochDay: Long = DateUtils.todayEpochDay(),
  ): String = buildString {
    appendLine("Loan Code,Borrower,Borrower Phone,Village/Group,Days Overdue,Remaining Balance MWK,Next Due Date,Guarantor Name,Guarantor Contact")
    loans
      .filter { it.loan.effectiveStatus(todayEpochDay) == LoanStatus.OVERDUE }
      .sortedByDescending { it.loan.daysOverdue(todayEpochDay) }
      .forEach { details ->
        val l = details.loan
        val b = details.borrower
        appendLine(
          listOf(
            l.loanCode,
            b.fullName,
            b.phoneNumber,
            b.villageOrGroup,
            l.daysOverdue(todayEpochDay).toString(),
            l.remainingBalanceMwk.roundToLong().toString(),
            DateUtils.formatIsoDate(l.nextDueDateEpochDay),
            l.guarantorFullName,
            l.guarantorPhone,
          ).joinToString(",") { escapeCsv(it) }
        )
      }
  }

  fun shareCsvFile(context: Context, file: File, title: String) {
    val uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      file,
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/csv"
      putExtra(Intent.EXTRA_SUBJECT, title)
      putExtra(Intent.EXTRA_STREAM, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, title).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
  }

  private fun writeCsvToCache(context: Context, fileName: String, content: String): File {
    val exportsDir = File(context.cacheDir, "exports").apply {
      if (!exists()) mkdirs()
    }
    val file = File(exportsDir, fileName)
    file.writeText(content, Charsets.UTF_8)
    return file
  }

  fun escapeCsv(field: String): String {
    val needsQuotes = field.contains(',') || field.contains('"') || field.contains('\n') || field.contains('\r')
    return if (needsQuotes) {
      "\"${field.replace("\"", "\"\"")}\""
    } else {
      field
    }
  }
}
