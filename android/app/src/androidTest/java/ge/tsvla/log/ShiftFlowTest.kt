package ge.tsvla.log

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import java.io.File
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShiftFlowTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun enter(label: String, value: String) {
        ui.onNode(hasSetTextAction() and hasText(label)).performScrollTo().performTextReplacement(value)
    }

    @Test fun overnightShiftSurvivesActivityRecreationAndExports() {
        val marker = "Device test café ${System.currentTimeMillis()}"
        ui.onNodeWithTag("log-screen").performScrollToNode(hasText("Add shift"))
        ui.onNodeWithText("Add shift").performClick()
        enter("Job or venue", marker)
        enter("Starts (HH:mm)", "22:00")
        enter("Ends (HH:mm)", "02:00")
        enter("Unpaid break (minutes)", "30")
        enter("Hourly rate (GEL)", "8")
        enter("Tips or bonus (GEL)", "2")
        ui.onNodeWithText("Save").performClick()
        ui.waitUntil(30_000) { ui.onAllNodesWithTag("log-screen").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("log-screen").performScrollToNode(hasText(marker, substring=true))
        ui.onNodeWithText("22:00–02:00 (+1) · 30.00 GEL").assertExists()

        ui.activityRule.scenario.recreate()
        ui.waitUntil(30_000) { ui.onAllNodesWithTag("log-screen").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("log-screen").performScrollToNode(hasText(marker, substring=true))
        ui.onNodeWithTag("log-screen").performScrollToNode(hasText("Expected: 30.00 GEL"))
        ui.onNodeWithText("Expected: 30.00 GEL").assertExists()
        ui.onNodeWithText("Record payment").performClick()
        ui.onNode(hasSetTextAction() and hasText("Received for this month (GEL)")).performTextReplacement("25")
        ui.onNodeWithText("Save").performClick()
        ui.waitUntil(30_000) { ui.onAllNodesWithText("Difference: -5.00 GEL").fetchSemanticsNodes().isNotEmpty() }

        val inst = InstrumentationRegistry.getInstrumentation()
        val file = File(ui.activity.cacheDir, "test-export-${System.currentTimeMillis()}.csv")
        val filter = IntentFilter(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            addDataType("text/csv")
        }
        val simulatedPicker = Intent().setData(Uri.fromFile(file))
        val monitor = inst.addMonitor(filter, Instrumentation.ActivityResult(Activity.RESULT_OK, simulatedPicker), true)
        try {
            ui.onNodeWithTag("log-screen").performScrollToNode(hasText("Export CSV"))
            ui.onNodeWithText("Export CSV").performClick()
            ui.waitUntil(45_000) { monitor.hits > 0 && file.exists() && file.length() > 0 }
            val exported = file.readText(Charsets.UTF_8)
            assertTrue(exported.contains(marker))
            assertTrue(exported.contains(",210,8.00,2.00,30.00,GEL"))
        } finally {
            inst.removeMonitor(monitor)
            file.delete()
        }

        val app = ui.activity.application as TsvlaApplication
        val month = YearMonth.from(LocalDate.now(ZoneId.of("Asia/Tbilisi")))
        val rows = runBlocking {
            withTimeout(15_000) {
                app.repository.watchShifts(month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString()).first()
            }
        }
        assertTrue(buildCsv(rows).contains(marker))
        assertTrue(buildCsv(rows).contains(",210,8.00,2.00,30.00,GEL"))
    }
}
