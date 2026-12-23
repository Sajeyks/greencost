package io.github.sajeyks.greencost.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [TransactionEntity::class, UnrecognizedMessageEntity::class, StatementImportEntity::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class GreenCostDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
}
