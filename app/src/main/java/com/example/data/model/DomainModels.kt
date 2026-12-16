package com.example.data.model

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

enum class LoanProduct(val displayName: String, val defaultRate: Double) {
  MULIMI_AGRI("Mulimi Agricultural Loan", 15.0),
  BUSINESS_TRADING("Business / Trading Capital", 18.0),
  EMERGENCY_PERSONAL("Emergency / Personal", 10.0),
  GROUP_LOAN("Group Loan", 14.0);

  companion object {
    fun fromString(value: String): LoanProduct =
      entries.find { it.displayName.equals(value, ignoreCase = true) } ?: BUSINESS_TRADING
  }
}

enum class RepaymentFrequency(val displayName: String, val daysStep: Int) {
  WEEKLY("Weekly", 7),
  BI_WEEKLY("Bi-weekly", 14),
  MONTHLY("Monthly", 30);

  companion object {
    fun fromString(value: String): RepaymentFrequency =
      entries.find { it.displayName.equals(value, ignoreCase = true) } ?: MONTHLY
  }
}

enum class PaymentMethod(val displayName: String) {
  CASH("Cash"),
  AIRTEL_MONEY("Airtel Money"),
  TNM_MPAMBA("TNM Mpamba"),
  BANK_DEPOSIT("Bank Deposit");

  companion object {
    fun fromString(value: String): PaymentMethod =
      entries.find { it.displayName.equals(value, ignoreCase = true) } ?: CASH
  }
}

enum class GuarantorRelationship(val displayName: String) {
  GROUP_MEMBER("Group Member"),
  SPOUSE("Spouse"),
  RELATIVE("Relative"),
  COMMUNITY_LEADER("Community Leader"),
  BUSINESS_PARTNER("Business Partner");

  companion object {
    fun fromString(value: String): GuarantorRelationship =
      entries.find { it.displayName.equals(value, ignoreCase = true) } ?: GROUP_MEMBER
  }
}

object LoanStatus {
  const val PENDING = "Pending"
  const val APPROVED = "Approved"
  const val DISBURSED = "Disbursed"
  const val OVERDUE = "Overdue"
  const val PAID_OFF = "Paid Off"

  val allFilterTabs = listOf("All", PENDING, APPROVED, DISBURSED, OVERDUE, PAID_OFF)
}

data class LoanCalculation(
  val principalMwk: Double,
  val interestRatePercent: Double,
  val periodCount: Int,
  val totalInterestMwk: Double,
  val totalRepayableMwk: Double,
  val installmentAmountMwk: Double,
)

object LoanMath {
  fun calculate(
    principalMwk: Double,
    interestRatePercent: Double,
    periodCount: Int,
  ): LoanCalculation {
    val safePrincipal = principalMwk.coerceAtLeast(0.0)
    val safeRate = interestRatePercent.coerceAtLeast(0.0)
    val safeCount = periodCount.coerceAtLeast(1)
    val totalInterest = ((safePrincipal * (safeRate / 100.0)) * 100.0).roundToLong() / 100.0
    val totalRepayable = safePrincipal + totalInterest
    val installment = (totalRepayable / safeCount).roundToLong().toDouble()
    return LoanCalculation(
      principalMwk = safePrincipal,
      interestRatePercent = safeRate,
      periodCount = safeCount,
      totalInterestMwk = totalInterest,
      totalRepayableMwk = totalRepayable,
      installmentAmountMwk = installment,
    )
  }
}

object CurrencyUtils {
  private val mwkFormat = NumberFormat.getNumberInstance(Locale.US).apply {
    maximumFractionDigits = 0
    minimumFractionDigits = 0
  }

  fun formatMwk(amount: Double): String {
    val rounded = amount.roundToLong()
    return "MWK ${mwkFormat.format(rounded)}"
  }

  fun formatSignedMwk(amount: Double): String {
    val rounded = amount.roundToLong()
    return when {
      rounded > 0L -> "+MWK ${mwkFormat.format(rounded)}"
      rounded < 0L -> "-MWK ${mwkFormat.format(-rounded)}"
      else -> "MWK 0"
    }
  }

  fun formatRawNumber(amount: Double): String {
    return mwkFormat.format(amount.roundToLong())
  }
}

object DateUtils {
  private const val MILLIS_PER_DAY = 86_400_000L
  private val utcTimeZone: TimeZone = TimeZone.getTimeZone("UTC")

  fun todayEpochDay(): Long {
    val local = Calendar.getInstance()
    val utc = Calendar.getInstance(utcTimeZone).apply {
      clear()
      set(
        local.get(Calendar.YEAR),
        local.get(Calendar.MONTH),
        local.get(Calendar.DAY_OF_MONTH),
        0,
        0,
        0
      )
      set(Calendar.MILLISECOND, 0)
    }
    return utc.timeInMillis / MILLIS_PER_DAY
  }

  fun epochDayToUtcMillis(epochDay: Long): Long = epochDay * MILLIS_PER_DAY

  fun utcMillisToEpochDay(utcMillis: Long): Long = utcMillis / MILLIS_PER_DAY

  fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

  fun formatEpochDay(epochDay: Long?, pattern: String = "dd MMM yyyy"): String {
    if (epochDay == null) return "Not scheduled"
    val sdf = SimpleDateFormat(pattern, Locale.US).apply {
      timeZone = utcTimeZone
    }
    return sdf.format(Date(epochDay * MILLIS_PER_DAY))
  }

  fun formatIsoDate(epochDay: Long?): String = formatEpochDay(epochDay, "yyyy-MM-dd")

  fun advanceDueDate(fromEpochDay: Long, frequency: RepaymentFrequency): Long {
    return when (frequency) {
      RepaymentFrequency.WEEKLY -> fromEpochDay + 7L
      RepaymentFrequency.BI_WEEKLY -> fromEpochDay + 14L
      RepaymentFrequency.MONTHLY -> {
        val cal = Calendar.getInstance(utcTimeZone).apply {
          timeInMillis = fromEpochDay * MILLIS_PER_DAY
          add(Calendar.MONTH, 1)
        }
        cal.timeInMillis / MILLIS_PER_DAY
      }
    }
  }
}
