package ge.tsvla.log

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Run after ShiftFlowTest, with a force-stop between test classes and no data reset. */
@RunWith(AndroidJUnit4::class)
class ColdStartTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun previousShiftAndPaymentRemainAfterColdStart() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("cold_start_fixture") == "true")
        ui.waitUntil(45_000) { ui.onAllNodesWithTag("month-expected").filter(hasText("30.00 GEL")).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Received: 25.00 GEL").assertExists()
        ui.onNodeWithText("Difference: -5.00 GEL").assertExists()
        ui.onNodeWithTag("log-screen").performScrollToNode(hasText("Device test café ", substring=true))
        ui.onNodeWithText("Device test café ", substring=true).assertExists()
    }
}

