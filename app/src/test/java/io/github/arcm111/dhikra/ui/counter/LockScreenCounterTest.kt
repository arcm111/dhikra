package io.github.arcm111.dhikra.ui.counter

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockScreenCounterTest {

    @Test
    fun aScreenLeftUntouchedForTheTimeoutSleptByItself() {
        // 30 s timeout: off 30 s (or a little more, or a moment early) after the last touch.
        assertTrue(LockScreenCounter.sleptByItself(idleMs = 30_000, timeoutMs = 30_000))
        assertTrue(LockScreenCounter.sleptByItself(idleMs = 31_500, timeoutMs = 30_000))
        assertTrue(LockScreenCounter.sleptByItself(idleMs = 28_500, timeoutMs = 30_000))
        // Smart stay and the like keep it on longer: still by itself.
        assertTrue(LockScreenCounter.sleptByItself(idleMs = 95_000, timeoutMs = 30_000))
    }

    @Test
    fun aScreenTurnedOffSoonAfterATouchWasThePowerKey() {
        assertFalse(LockScreenCounter.sleptByItself(idleMs = 1_200, timeoutMs = 30_000))
        assertFalse(LockScreenCounter.sleptByItself(idleMs = 20_000, timeoutMs = 30_000))
        assertFalse(LockScreenCounter.sleptByItself(idleMs = 50_000, timeoutMs = 60_000))
    }
}
