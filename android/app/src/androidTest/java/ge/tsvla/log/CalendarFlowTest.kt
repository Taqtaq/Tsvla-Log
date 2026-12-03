package ge.tsvla.log
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CalendarFlowTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun selectedDayPrefillsShiftEditor() {
        val today = LocalDate.now(ZoneId.of("Asia/Tbilisi"))
        val month = YearMonth.from(today)
        val day = month.atDay(if (today.dayOfMonth == 15) 16 else 15)
        val tag = "day-$day"
        ui.onNodeWithTag("log-screen").performScrollToNode(hasTestTag(tag))
        ui.onNodeWithTag(tag).performClick().assertIsSelected()
        ui.onNodeWithTag("log-screen").performScrollToNode(hasText("Add shift"))
        ui.onNodeWithText("Add shift").performClick()
        ui.onNode(hasSetTextAction() and hasText("Start date (YYYY-MM-DD)"))
            .performScrollTo().assertTextContains(day.toString())
    }
}
