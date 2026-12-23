package io.github.sajeyks.greencost.core.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MessageRedactorTest {
    @Test fun `names, numbers and codes are removed but the shape stays`() {
        val out = MessageRedactor.redact(
            "SBM2NO3PQ4 Confirmed. Ksh1,250.00 sent to JOHN K DOE 0712345678 on 16/1/23 at 8:05 PM. " +
                "New M-PESA balance is Ksh3,860.50. Transaction cost, Ksh13.00.",
        )
        assertEquals(
            "XXXXXXXXXX Confirmed. Ksh#,###.## sent to NAME ########## on ##/#/## at #:## PM. " +
                "New M-PESA balance is Ksh#,###.##. Transaction cost, Ksh##.##.",
            out,
        )
    }

    @Test fun `M-Pesa words survive, emails do not`() {
        val out = MessageRedactor.redact("Give Ksh500 to FULIZA via PIN. Contact jane.doe@mail.com")
        assertEquals("Give Ksh### to FULIZA via PIN. Contact EMAIL", out)
        assertFalse(out.contains("jane"))
    }
}
