package id.voltbloom

import org.junit.Assert.*
import org.junit.Test
import id.voltbloom.ChargeSession.Action.*

class ChargeSessionTest {
    private val session = ChargeSession()

    @Test fun alreadyChargingAtStartup() {
        assertEquals(SHOW,session.power(true))
        assertTrue(session.pending)
    }
    @Test fun unpluggedStartupThenConnect() {
        assertEquals(NONE,session.power(false))
        assertEquals(SHOW,session.power(true))
    }
    @Test fun duplicateSignalsDoNotRestartAnimation() {
        session.power(true)
        session.visible()
        assertEquals(NONE,session.power(true))
        assertFalse(session.pending)
        session.dismiss()
        assertEquals(NONE,session.power(true))
    }
    @Test fun unplugCancelsDeferredDisplay() {
        session.power(true)
        assertEquals(NONE,session.power(true))
        assertTrue(session.pending)
        assertEquals(HIDE,session.power(false))
        assertFalse(session.pending)
        assertEquals(SHOW,session.power(true))
    }
    @Test fun testDoesNotConsumeNextConnection() {
        session.test()
        session.dismiss()
        assertEquals(SHOW,session.power(true))
    }
}
