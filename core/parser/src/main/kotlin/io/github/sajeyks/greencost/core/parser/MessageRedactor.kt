package io.github.sajeyks.greencost.core.parser

/**
 * Strips a message of anything personal while keeping its shape, so a format can be shared safely.
 *
 * Receipt codes become `XXXXXXXXXX`, every digit becomes `#` (amounts, phones, dates and times keep
 * their layout, e.g. `Ksh#,###.##`), and capitalised names become `NAME`. The words M-Pesa itself uses
 * stay, because they are what a parser matches on.
 */
object MessageRedactor {
    private val code = Regex("""\b(?=[A-Z0-9]*\d)(?=[A-Z0-9]*[A-Z])[A-Z0-9]{10}\b""")
    private val digit = Regex("""\d""")
    private val capsRun = Regex("""\b[A-Z][A-Z'.&-]*(?:\s+[A-Z][A-Z'.&-]*)*\b""")
    private val email = Regex("""[\w.+-]+@[\w-]+\.[\w.]+""")

    /** Upper-case words M-Pesa writes itself. Anything else in capitals is treated as a name. */
    private val keep = setOf(
        "M-PESA", "MPESA", "KSH", "KSHS", "PIN", "OTP", "ATM", "AM", "PM", "SMS", "USSD", "ID",
        "OK", "KCB", "NCBA", "M-SHWARI", "MSHWARI", "FULIZA", "POCHI", "LA", "BIASHARA", "SIM",
        "MB", "GB", "C2B", "B2C", "OD", "XXXXXXXXXX", "NAME", "EMAIL", "CONFIRMED", "TILL", "PAYBILL", "SAFARICOM",
    )

    fun redact(body: String): String {
        var text = body.trim()
        text = email.replace(text, "EMAIL")
        text = code.replace(text, "XXXXXXXXXX")
        text = digit.replace(text, "#")
        text = capsRun.replace(text) { m ->
            val words = m.value.split(Regex("""\s+"""))
            // A capitalised word at a sentence start ("Confirmed", "Your") is not a name; runs of
            // ALL-CAPS words (an initial like the "K" in "JOHN K DOE" counts) are.
            val allCaps = words.none { w -> w.any(Char::isLowerCase) } && words.any { it.trimEnd('.').length >= 2 }
            if (!allCaps || words.all { it.trimEnd('.').uppercase() in keep }) {
                m.value
            } else {
                words.joinToString(" ") { if (it.trimEnd('.').uppercase() in keep) it else "NAME" }
                    .replace(Regex("""NAME(?: NAME)+"""), "NAME")
            }
        }
        return text
    }
}
