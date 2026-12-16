package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.data.model.DateUtils
import com.example.data.model.LoanStatus

@Entity(tableName = "borrowers")
data class BorrowerEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val fullName: String,
  val nationalOrMemberId: String,
  val phoneNumber: String,
  val villageOrGroup: String,
  val createdAtEpochMillis: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "loans",
  foreignKeys = [
    ForeignKey(
      entity = BorrowerEntity::class,
      parentColumns = ["id"],
      childColumns = ["borrowerId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("borrowerId")],
)
data class LoanEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val loanCode: String,
  val borrowerId: Long,
  val loanProduct: String,
  val principalAmountMwk: Double,
  val interestRatePercent: Double,
  val repaymentPeriodCount: Int,
  val repaymentFrequency: String,
  val totalInterestMwk: Double,
  val totalRepayableMwk: Double,
  val installmentAmountMwk: Double,
  val totalPaidMwk: Double = 0.0,
  val remainingBalanceMwk: Double,
  val status: String = LoanStatus.PENDING,
  val applicationDateEpochDay: Long,
  val disbursementDateEpochDay: Long? = null,
  val nextDueDateEpochDay: Long? = null,
  val collateralDescription: String,
  // Mandatory Guarantor Details
  val guarantorFullName: String,
  val guarantorIdNumber: String,
  val guarantorPhone: String,
  val guarantorRelationship: String,
  val guarantorVillage: String,
  val guarantorConsentConfirmed: Boolean,
  // Document Verification Checklist
  val docNationalIdChecked: Boolean = false,
  val docPassbookVerified: Boolean = false,
  val docGuarantorConfirmed: Boolean = false,
  val docCollateralInspected: Boolean = false,
  val docPhotoSignatureCaptured: Boolean = false,
  val verificationNotes: String = "",
  val officerName: String = "Lester Phiri",
) {
  val verifiedDocCount: Int
    get() = listOf(
      docNationalIdChecked,
      docPassbookVerified,
      docGuarantorConfirmed,
      docCollateralInspected,
      docPhotoSignatureCaptured,
    ).count { it }

  val isReadyForApproval: Boolean
    get() = verifiedDocCount == 5

  fun effectiveStatus(todayEpochDay: Long = DateUtils.todayEpochDay()): String {
    if (remainingBalanceMwk <= 0.0 && status == LoanStatus.PAID_OFF) {
      return LoanStatus.PAID_OFF
    }
    if (status == LoanStatus.DISBURSED && remainingBalanceMwk > 0.0) {
      val due = nextDueDateEpochDay
      if (due != null && due < todayEpochDay) {
        return LoanStatus.OVERDUE
      }
      return LoanStatus.DISBURSED
    }
    return status
  }

  fun daysOverdue(todayEpochDay: Long = DateUtils.todayEpochDay()): Long {
    if (status != LoanStatus.DISBURSED || remainingBalanceMwk <= 0.0) return 0L
    val due = nextDueDateEpochDay ?: return 0L
    return (todayEpochDay - due).coerceAtLeast(0L)
  }
}

@Entity(
  tableName = "payments",
  foreignKeys = [
    ForeignKey(
      entity = LoanEntity::class,
      parentColumns = ["id"],
      childColumns = ["loanId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("loanId"), Index("paymentDateEpochDay")],
)
data class PaymentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val loanId: Long,
  val receiptNumber: String,
  val amountMwk: Double,
  val previousBalanceMwk: Double,
  val remainingBalanceAfterMwk: Double,
  val paymentDateEpochDay: Long,
  val paymentMethod: String,
  val officerNote: String = "",
  val recordedBy: String = "Lester Phiri",
  val createdAtEpochMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "reconciliation_logs")
data class ReconciliationLogEntity(
  @PrimaryKey val dateEpochDay: Long,
  val actualPhysicalCashMwk: Double,
  val systemCashCollectedMwk: Double,
  val varianceMwk: Double,
  val officerSignOffName: String,
  val handoverNotes: String,
  val updatedAtEpochMillis: Long = System.currentTimeMillis(),
)

data class LoanWithDetails(
  @Embedded val loan: LoanEntity,
  @Relation(
    parentColumn = "borrowerId",
    entityColumn = "id",
  )
  val borrower: BorrowerEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "loanId",
  )
  val payments: List<PaymentEntity>,
)

data class BorrowerWithLoans(
  @Embedded val borrower: BorrowerEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "borrowerId",
  )
  val loans: List<LoanEntity>,
)
