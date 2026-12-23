package io.github.sajeyks.greencost.core.data

import io.github.sajeyks.greencost.core.model.MessageLabel
import io.github.sajeyks.greencost.core.parser.MessageRedactor
import io.github.sajeyks.greencost.core.parser.MpesaSmsParser
import java.net.URLEncoder

/**
 * Turns a message GreenCost could not read into a safe report: redacted, labelled by the user, and
 * pre-filled into the repo's "SMS format" issue form so sending it is one tap.
 */
object FormatReport {
    fun redact(body: String): String = MessageRedactor.redact(body)

    /**
     * @param sourcePage the repo, e.g. https://github.com/Sajeyks/greencost
     * @param redacted the text the user saw and may have edited; never the raw message
     */
    fun issueUrl(sourcePage: String, label: MessageLabel, redacted: String, appVersion: String): String {
        val params = linkedMapOf(
            "template" to TEMPLATE,
            "title" to "SMS format: ${label.title}",
            "kind" to label.title,
            "message" to redacted,
            "version" to "$appVersion (parser $PARSER_VERSION)",
        )
        val query = params.entries.joinToString("&") { (k, v) -> "$k=${encode(v)}" }
        return "${sourcePage.trimEnd('/')}/issues/new?$query"
    }

    /** Plain text for sending another way (email, WhatsApp). */
    fun text(label: MessageLabel, redacted: String, appVersion: String): String =
        "GreenCost could not read this M-Pesa message.\nWhat it is: ${label.title}\n" +
            "App: $appVersion (parser $PARSER_VERSION)\n\n$redacted"

    private fun encode(value: String) = URLEncoder.encode(value, Charsets.UTF_8).replace("+", "%20")

    private const val TEMPLATE = "sms-format.yml"
    private val PARSER_VERSION = MpesaSmsParser.VERSION
}
