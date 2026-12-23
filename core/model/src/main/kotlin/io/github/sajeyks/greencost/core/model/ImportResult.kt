package io.github.sajeyks.greencost.core.model

/** What one import (an SMS scan or a statement) did to the store. */
data class ImportResult(
    val read: Int,
    val added: Int,
    val merged: Int,
    val conflicts: Int,
    val notUnderstood: Int,
) {
    companion object {
        val EMPTY = ImportResult(0, 0, 0, 0, 0)
    }
}

/** Light, dark or follow the phone. */
enum class Appearance { SYSTEM, LIGHT, DARK }

/** A PDF statement that was imported. */
data class StatementImport(
    val fileName: String,
    val importedAt: java.time.Instant,
    val firstDate: java.time.LocalDate?,
    val lastDate: java.time.LocalDate?,
    val result: ImportResult,
)

/** Where a notification or link should take the user. Encoded into the launch intent. */
sealed interface AppLink {
    data object Insights : AppLink
    /** [year] null = All-time Wrapped. */
    data class Wrapped(val year: Int?) : AppLink
    data object Update : AppLink

    fun encode(): String = when (this) {
        Insights -> "insights"
        is Wrapped -> "wrapped/${year ?: "all"}"
        Update -> "update"
    }

    companion object {
        const val EXTRA = "io.github.sajeyks.greencost.OPEN"

        fun decode(value: String?): AppLink? = when {
            value == null -> null
            value == "insights" -> Insights
            value == "update" -> Update
            value.startsWith("wrapped/") -> Wrapped(value.removePrefix("wrapped/").toIntOrNull())
            else -> null
        }
    }
}
