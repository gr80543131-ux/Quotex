package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SignalDao {
  @Query("SELECT * FROM signal_records ORDER BY entryTimestampMillis DESC, id DESC")
  fun observeAllSignals(): Flow<List<SignalRecordEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSignal(record: SignalRecordEntity): Long

  @Query("DELETE FROM signal_records WHERE id = :id")
  suspend fun deleteSignalById(id: Long)

  @Query("DELETE FROM signal_records")
  suspend fun clearAllSignals()
}
