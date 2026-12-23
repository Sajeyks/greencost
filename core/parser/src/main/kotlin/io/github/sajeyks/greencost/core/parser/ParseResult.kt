package io.github.sajeyks.greencost.core.parser

import io.github.sajeyks.greencost.core.model.Transaction

sealed interface ParseResult {
    /** A transaction we understood. */
    data class Parsed(val transaction: Transaction) : ParseResult

    /** Not a transaction (promotion, balance check, failed attempt). Safe to skip. */
    data class Ignored(val reason: String) : ParseResult

    /** Looks like a transaction but matched no known format. Shown to the user as "not understood". */
    data class Unrecognized(val reason: String) : ParseResult
}
