package io.github.sajeyks.greencost.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY occurredAt")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE `key` IN (:keys)")
    suspend fun byKeys(keys: List<String>): List<TransactionEntity>

    @Query("SELECT COUNT(*) FROM transactions")
    fun observeCount(): Flow<Int>

    @Upsert
    suspend fun upsert(rows: List<TransactionEntity>)

    @Query("SELECT * FROM unrecognized_messages ORDER BY receivedAtEpochMillis DESC")
    fun observeUnrecognized(): Flow<List<UnrecognizedMessageEntity>>

    /** New rows only: a rescan must not undo the user's "reported" or "not a transaction". */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUnrecognized(rows: List<UnrecognizedMessageEntity>)

    @Query("UPDATE unrecognized_messages SET status = :status, label = :label WHERE smsId = :smsId")
    suspend fun setUnrecognizedStatus(smsId: Long, status: String, label: String?)

    @Query("DELETE FROM unrecognized_messages WHERE smsId IN (:smsIds)")
    suspend fun deleteUnrecognized(smsIds: List<Long>)

    /** Candidates for matching a record that has no shared key (e.g. a Fuliza repayment SMS has no code). */
    @Query("SELECT * FROM transactions WHERE kind = :kind AND amountCents = :amountCents AND occurredAt BETWEEN :from AND :to")
    suspend fun looseMatches(kind: String, amountCents: Long, from: String, to: String): List<TransactionEntity>

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query("DELETE FROM unrecognized_messages")
    suspend fun deleteAllUnrecognized()

    @Insert
    suspend fun insertStatementImport(row: StatementImportEntity): Long

    @Query("SELECT * FROM statement_imports ORDER BY importedAtEpochMillis DESC")
    fun observeStatementImports(): Flow<List<StatementImportEntity>>

    @Query("DELETE FROM statement_imports")
    suspend fun deleteAllStatementImports()
}
