package io.github.arcm111.dhikra.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BeadsTest {

    @Test
    fun noBeadBeforeTheFirstCount() = assertEquals(0, Beads.lit(0))

    @Test
    fun theThirtyThirdCountLightsEveryBead() {
        assertEquals(1, Beads.lit(1))
        assertEquals(33, Beads.lit(33))
    }

    @Test
    fun aNewRoundStartsAtTheFirstBeadAfterTheHeadBead() {
        // 33 closes the circle; 34 lights the first bead again, and so on.
        assertEquals(1, Beads.lit(34))
        assertEquals(2, Beads.lit(35))
        assertEquals(33, Beads.lit(66))
        assertEquals(1, Beads.lit(67))
        // ١٠٠ = three rounds of 33 and one more.
        assertEquals(1, Beads.lit(100))
    }

    @Test
    fun atMostThirtyThreeBeadsAndOneEachForShorterCounts() {
        assertEquals(33, Beads.of(null))
        assertEquals(33, Beads.of(100))
        assertEquals(33, Beads.of(33))
        assertEquals(3, Beads.of(3))
        // A step of three: its three beads, all lit at three.
        assertEquals(3, Beads.lit(3, Beads.of(3)))
    }

    @Test
    fun theRoundsLastCountClosesTheCircleOnTheHeadBead() {
        assertEquals(0f, Beads.progress(0), 0f)
        assertEquals(1f / 33f, Beads.progress(1), 1e-6f)
        assertEquals(32f / 33f, Beads.progress(32), 1e-6f)
        // The 33rd count reaches back to the head bead: the whole circle.
        assertEquals(1f, Beads.progress(33), 0f)
        assertEquals(1f / 33f, Beads.progress(34), 1e-6f)
        // A step of ten: its tenth count closes the circle too.
        assertEquals(1f, Beads.progress(10, Beads.of(10)), 0f)
        assertEquals(0.5f, Beads.progress(5, Beads.of(10)), 0f)
    }
}
