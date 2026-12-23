package io.github.sajeyks.greencost.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/** One imported M-Pesa PDF statement: what it covered and what it changed. The file itself is not kept. */
@Entity(tableName = "statement_imports")
data class StatementImportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val importedAtEpochMillis: Long,
    /** ISO dates of the first and last transaction in the statement. */
    val firstDate: String?,
    val lastDate: String?,
    val rows: Int,
    val added: Int,
    val merged: Int,
    val conflicts: Int,
)
