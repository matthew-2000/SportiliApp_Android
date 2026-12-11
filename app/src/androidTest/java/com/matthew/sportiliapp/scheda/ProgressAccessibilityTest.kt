package com.matthew.sportiliapp.scheda

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.matthew.sportiliapp.ui.theme.SportiliAppTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProgressAccessibilityTest {
    @get:Rule val compose = createComposeRule()

    @Test fun largeTextKeepsSummaryAndRangeLabelsWholeAndFiltersRemainUsable() {
        val day = 86_400_000L
        val now = System.currentTimeMillis()
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.8f)) {
                SportiliAppTheme {
                    Column(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                        ProgressChartCard(emptyList(), listOf(
                            WeightLogRecord("old", 40.0, now - 100 * day),
                            WeightLogRecord("recent", 47.5, now - 70 * day)
                        ))
                    }
                }
            }
        }
        // Default range is 3 months: the summary starts from the month of its first point.
        val since = "Da " + java.text.SimpleDateFormat("MMMM", java.util.Locale.ITALIAN).format(java.util.Date(now - 70 * day))
        for (label in listOf("Record", since, "Allenamenti", "1 mese", "3 mesi", "Tutto")) {
            val node = compose.onNodeWithText(label, useUnmergedTree = true)
            node.performScrollTo().assertIsDisplayed()
            val layouts = mutableListOf<TextLayoutResult>()
            node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertEquals("$label must not split across lines", 1, layouts.single().lineCount)
            val layout = layouts.single()
            assertFalse("$label must not be ellipsized", layout.isLineEllipsized(0))
            assertTrue("$label must fit horizontally", layout.getLineRight(0) <= layout.size.width + 1f)
        }
        compose.onNodeWithText("1 mese").performScrollTo().performClick()
        compose.onNodeWithText("Nessun dato in questo periodo.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Tutto").performScrollTo().performClick()
        compose.onNodeWithText("Nessun dato in questo periodo.").assertDoesNotExist()
        compose.onNodeWithContentDescription("Grafico massimo:", substring = true).assertExists()
    }
}
