package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    BorrowerEntity::class,
    LoanEntity::class,
    PaymentEntity::class,
    ReconciliationLogEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class RcvbDatabase : RoomDatabase() {
  abstract fun rcvbDao(): RcvbDao

  companion object {
    @Volatile
    private var INSTANCE: RcvbDatabase? = null

    fun getInstance(context: Context): RcvbDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          RcvbDatabase::class.java,
          "rcvb_loans.db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}
