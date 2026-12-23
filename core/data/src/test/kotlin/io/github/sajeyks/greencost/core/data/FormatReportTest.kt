package io.github.sajeyks.greencost.core.data

import io.github.sajeyks.greencost.core.model.MessageLabel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatReportTest {
    @Test fun `issue link is prefilled and carries no personal data`() {
        val raw = "SBM2NO3PQ4 Confirmed. Ksh1,250.00 sent to JOHN DOE 0712345678 on 16/1/23 at 8:05 PM."
        val url = FormatReport.issueUrl("https://github.com/Sajeyks/greencost/", MessageLabel.SENT, FormatReport.redact(raw), "0.1.0")
        assertTrue(url.startsWith("https://github.com/Sajeyks/greencost/issues/new?template=sms-format.yml&"))
        assertTrue(url.contains("kind=Sent%20money"))
        listOf("JOHN", "0712345678", "SBM2NO3PQ4", "1%2C250").forEach { assertFalse(it, url.contains(it)) }
    }
}
