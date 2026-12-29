package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.components.AmountInputField
import com.example.ui.components.sanitizeAmountInput
import com.example.ui.screens.AddEditTransactionScreen
import com.example.ui.theme.PaisaTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AmountInputFieldTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun sanitizeAmountInput_preservesDecimalsAndFiltersInvalidCharacters() {
        assertEquals("12345.50", sanitizeAmountInput("12345.50"))
        assertEquals("12345.5099", sanitizeAmountInput("12345.50.99"))
        assertEquals("12,345.50", sanitizeAmountInput("₹12,345.50abc"))
        assertEquals("500", sanitizeAmountInput("-500", allowNegative = false))
        assertEquals("-500", sanitizeAmountInput("-500", allowNegative = true))
        assertEquals("-5002.5", sanitizeAmountInput("-500-2.5", allowNegative = true))
    }

    @Test
    fun amountInputField_rendersTypedDecimalDigitsWithOpaqueThemeTextColor() {
        var latestValue = ""
        var resolvedColor = Color.Unspecified

        composeTestRule.setContent {
            PaisaTrackTheme(themeMode = ThemeMode.LIGHT) {
                var value by remember { mutableStateOf("") }
                resolvedColor = MaterialTheme.colorScheme.onSurface
                AmountInputField(
                    value = value,
                    onValueChange = {
                        value = it
                        latestValue = it
                    },
                    currencySymbol = "₹",
                    label = "Amount",
                    testTag = "test_amount"
                )
            }
        }

        val amountNode = composeTestRule.onNodeWithTag("test_amount")
        amountNode.assertIsDisplayed()
        amountNode.performTextInput("12345.50")
        composeTestRule.waitForIdle()

        assertEquals("12345.50", latestValue)
        amountNode.assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.EditableText,
                androidx.compose.ui.text.AnnotatedString("12345.50")
            )
        )
        assertTrue("Expected opaque text color", resolvedColor.alpha == 1f)

        val bounds = amountNode.fetchSemanticsNode().boundsInRoot
        assertTrue("Expected positive input width", bounds.width > 0f)
        assertTrue("Expected positive input height", bounds.height > 0f)

        // Confirm Compose actually laid out the typed characters with visible bounds.
        val layoutResults = mutableListOf<TextLayoutResult>()
        val getTextLayoutAction = amountNode.fetchSemanticsNode().config
            .getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) { null }
        if (getTextLayoutAction != null) {
            getTextLayoutAction.action?.invoke(layoutResults)
            assertTrue("Expected TextLayoutResult for typed amount", layoutResults.isNotEmpty())
            assertEquals("12345.50", layoutResults.first().layoutInput.text.text)
            assertTrue(
                "Expected rendered glyph color to be opaque",
                layoutResults.first().layoutInput.style.color.alpha == 1f
            )
        }
    }

    @Test
    fun addIncome_lightTheme_typing12345_50_displaysAndSavesExactPaise() {
        verifyAddTransactionFlow(ThemeMode.LIGHT, TransactionType.INCOME)
    }

    @Test
    fun addExpense_darkTheme_typing12345_50_displaysAndSavesExactPaise() {
        verifyAddTransactionFlow(ThemeMode.DARK, TransactionType.EXPENSE)
    }

    @Test
    fun editIncome_lightTheme_prefills12345_50() {
        verifyEditTransactionPrefill(ThemeMode.LIGHT, TransactionType.INCOME)
    }

    @Test
    fun editExpense_darkTheme_prefills12345_50() {
        verifyEditTransactionPrefill(ThemeMode.DARK, TransactionType.EXPENSE)
    }

    private fun verifyAddTransactionFlow(themeMode: ThemeMode, type: TransactionType) {
        var savedPaise: Long? = null
        var savedType: TransactionType? = null

        composeTestRule.setContent {
            PaisaTrackTheme(themeMode = themeMode) {
                AddEditTransactionScreen(
                    existingTransaction = null,
                    initialType = type,
                    initialDate = LocalDate.of(2026, 12, 29),
                    currencyCode = "INR",
                    currencySymbol = "₹",
                    onBack = {},
                    onSave = { _, txType, amountPaise, _, _, _, _, _ ->
                        savedType = txType
                        savedPaise = amountPaise
                    }
                )
            }
        }

        val amountNode = composeTestRule.onNodeWithTag("tx_amount_input")
        amountNode.performScrollTo().assertIsDisplayed()
        amountNode.performTextInput("12345.50")
        composeTestRule.waitForIdle()

        amountNode.assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.EditableText,
                androidx.compose.ui.text.AnnotatedString("12345.50")
            )
        )

        val titleNode = composeTestRule.onNodeWithTag("tx_title_input")
        titleNode.performScrollTo().performTextInput("Test Entry")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("save_transaction_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(type, savedType)
        assertEquals(1234550L, savedPaise)
    }

    private fun verifyEditTransactionPrefill(themeMode: ThemeMode, type: TransactionType) {
        val date = LocalDate.of(2026, 12, 29)
        val existing = TransactionItem(
            id = 42L,
            type = type,
            amountPaise = 1234550L,
            title = "Existing Entry",
            category = if (type == TransactionType.INCOME) "Salary" else "Food",
            date = date,
            yearMonth = YearMonth.from(date),
            paymentMethod = "UPI",
            notes = "",
            createdAt = 1000L,
            updatedAt = 1000L
        )

        composeTestRule.setContent {
            PaisaTrackTheme(themeMode = themeMode) {
                AddEditTransactionScreen(
                    existingTransaction = existing,
                    initialType = type,
                    initialDate = existing.date,
                    currencyCode = "INR",
                    currencySymbol = "₹",
                    onBack = {},
                    onSave = { _, _, _, _, _, _, _, _ -> }
                )
            }
        }

        val amountNode = composeTestRule.onNodeWithTag("tx_amount_input")
        amountNode.performScrollTo().assertIsDisplayed()
        amountNode.assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.EditableText,
                androidx.compose.ui.text.AnnotatedString("12345.50")
            )
        )
    }
}
