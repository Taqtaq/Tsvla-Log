package ge.tsvla.log
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.*
import org.junit.Test
class CalendarGridTest {
    @Test fun mondayFirstAndLeapDay() {
        val weeks=monthWeeks(YearMonth.of(2024,2))
        assertEquals(5,weeks.size)
        assertEquals(listOf(null,null,null,LocalDate.of(2024,2,1)),weeks.first().take(4))
        assertEquals((1..29).toList(),weeks.flatten().filterNotNull().map{it.dayOfMonth})
    }
    @Test fun sixWeekMonthKeepsLastDayAndNoNeighbouringDates() {
        val weeks=monthWeeks(YearMonth.of(2026,8))
        assertEquals(6,weeks.size)
        assertTrue(weeks.all{it.size==7})
        assertEquals(LocalDate.of(2026,8,31),weeks.last().first())
        assertTrue(weeks.last().drop(1).all{it==null})
    }
    @Test fun fourWeekMonthDoesNotAddEmptyRows() {
        assertEquals(4,monthWeeks(YearMonth.of(2021,2)).size)
    }
}
