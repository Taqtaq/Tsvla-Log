package ge.tsvla.log
import org.junit.Assert.*
import org.junit.Test
class ShiftMathTest {
    @Test fun overnight() {
        assertEquals(ShiftMath.Result(210, 2800, 3000), ShiftMath.calc(1320, 120, 30, 800, 200))
    }
    @Test fun roundingAndExactMoney() {
        assertEquals(1L, ShiftMath.calc(540, 570, 0, 1, 0).wageTet)
        assertEquals(805L, ShiftMath.tetri("8,05"))
    }
    @Test fun rejectsInvalidShiftsAndNumbers() {
        assertTrue(runCatching { ShiftMath.calc(540, 540, 0, 800, 0) }.isFailure)
        assertTrue(runCatching { ShiftMath.calc(540, 600, 60, 800, 0) }.isFailure)
        assertTrue(runCatching { ShiftMath.tetri("1e3") }.isFailure)
        assertTrue(runCatching { ShiftMath.minutes("24:00") }.isFailure)
        assertEquals(1320, ShiftMath.minutes("22:00"))
    }
    @Test fun protectsTextInCsv() {
        assertEquals("\"' =1+2\"", ShiftMath.csvText(" =1+2"))
        assertEquals("\"Cafe, A\"", ShiftMath.csvText("Cafe, A"))
    }
}
