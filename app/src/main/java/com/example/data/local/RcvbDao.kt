package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RcvbDao {
  @Transaction
  @Query("SELECT * FROM loans ORDER BY id DESC")
  fun observeAllLoansWithDetails(): Flow<List<LoanWithDetails>>

  @Transaction
  @Query("SELECT * FROM loans WHERE id = :loanId")
  fun observeLoanWithDetails(loanId: Long): Flow<LoanWithDetails?>

  @Transaction
  @Query("SELECT * FROM loans WHERE id = :loanId")
  suspend fun getLoanWithDetails(loanId: Long): LoanWithDetails?

  @Transaction
  @Query("SELECT * FROM borrowers ORDER BY fullName ASC")
  fun observeBorrowersWithLoans(): Flow<List<BorrowerWithLoans>>

  @Transaction
  @Query("SELECT * FROM borrowers WHERE id = :borrowerId")
  fun observeBorrowerWithLoans(borrowerId: Long): Flow<BorrowerWithLoans?>

  @Query("SELECT * FROM borrowers WHERE nationalOrMemberId = :memberId LIMIT 1")
  suspend fun findBorrowerByMemberId(memberId: String): BorrowerEntity?

  @Query("SELECT * FROM borrowers WHERE id = :borrowerId LIMIT 1")
  suspend fun getBorrowerById(borrowerId: Long): BorrowerEntity?

  @Query("SELECT * FROM payments ORDER BY paymentDateEpochDay DESC, id DESC")
  fun observeAllPayments(): Flow<List<PaymentEntity>>

  @Query("SELECT * FROM payments WHERE paymentDateEpochDay = :dateEpochDay ORDER BY id DESC")
  fun observePaymentsForDate(dateEpochDay: Long): Flow<List<PaymentEntity>>

  @Query("SELECT * FROM loans WHERE disbursementDateEpochDay = :dateEpochDay")
  fun observeLoansDisbursedOnDate(dateEpochDay: Long): Flow<List<LoanEntity>>

  @Query("SELECT * FROM reconciliation_logs WHERE dateEpochDay = :dateEpochDay LIMIT 1")
  fun observeReconciliationLog(dateEpochDay: Long): Flow<ReconciliationLogEntity?>

  @Query("SELECT COUNT(*) FROM loans")
  suspend fun getLoanCount(): Int

  @Query("SELECT COUNT(*) FROM payments")
  suspend fun getPaymentCount(): Int

  @Query("SELECT * FROM payments WHERE loanId = :loanId ORDER BY paymentDateEpochDay ASC, id ASC")
  suspend fun getPaymentsForLoan(loanId: Long): List<PaymentEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBorrower(borrower: BorrowerEntity): Long

  @Update
  suspend fun updateBorrower(borrower: BorrowerEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLoan(loan: LoanEntity): Long

  @Update
  suspend fun updateLoan(loan: LoanEntity)

  @Query("DELETE FROM loans WHERE id = :loanId")
  suspend fun deleteLoanById(loanId: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPayment(payment: PaymentEntity): Long

  @Query("DELETE FROM payments WHERE id = :paymentId")
  suspend fun deletePaymentById(paymentId: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertReconciliationLog(log: ReconciliationLogEntity)
}
