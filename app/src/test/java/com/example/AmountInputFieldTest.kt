package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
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
    fun amountInputField_rendersLabelCurrencyPlaceholderDigitsAndFocusWithOpaqueColor() {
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
                    placeholder = "0.00",
                    testTag = "test_amount"
                )
            }
        }

        // Verify label, currency symbol, placeholder, and container are all displayed with non-zero size
        val labelNode = composeTestRule.onNodeWithTag("test_amount_label", useUnmergedTree = true)
        val currencyNode = composeTestRule.onNodeWithTag("test_amount_currency", useUnmergedTree = true)
        val placeholderNode = composeTestRule.onNodeWithTag("test_amount_placeholder", useUnmergedTree = true)
        val amountNode = composeTestRule.onNodeWithTag("test_amount")

        labelNode.assertIsDisplayed()
        currencyNode.assertIsDisplayed()
        placeholderNode.assertIsDisplayed()
        amountNode.assertIsDisplayed()

        assertPositiveBounds("label", labelNode.fetchSemanticsNode().boundsInRoot.let { it.width to it.height })
        assertPositiveBounds("currency", currencyNode.fetchSemanticsNode().boundsInRoot.let { it.width to it.height })
        assertPositiveBounds("amount", amountNode.fetchSemanticsNode().boundsInRoot.let { it.width to it.height })

        // Focus and type decimal amount
        amountNode.performClick()
        amountNode.assertIsFocused()
        amountNode.performTextInput("12345.50")
        composeTestRule.waitForIdle()

        assertEquals("12345.50", latestValue)
        placeholderNode.assertDoesNotExist()
        amountNode.assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.EditableText,
                AnnotatedString("12345.50")
            )
        )
        assertTrue("Expected opaque text color", resolvedColor.alpha == 1f)

        val layoutResults = mutableListOf<TextLayoutResult>()
        val getTextLayoutAction = amountNode.fetchSemanticsNode().config
            .getOrElseNullable(SemanticsActions.GetTextLayoutResult) { null }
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
    fun amountInputField_showsErrorTextWhenValidationFails() {
        composeTestRule.setContent {
            PaisaTrackTheme(themeMode = ThemeMode.DARK) {
                AmountInputField(
                    value = "",
                    onValueChange = {},
                    currencySymbol = "₹",
                    label = "Amount",
                    errorMessage = "Enter an amount greater than 0",
                    testTag = "err_amount"
                )
            }
        }

        composeTestRule.onNodeWithTag("err_amount_label", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("err_amount_currency", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("err_amount_error", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("err_amount").assertIsDisplayed()
    }

    @Test
    fun addIncome_lightTheme_displaysSectionAndSavesExactPaise() {
        verifyAddTransactionFlow(ThemeMode.LIGHT, TransactionType.INCOME)
    }

    @Test
    fun addExpense_darkTheme_displaysSectionAndSavesExactPaise() {
        verifyAddTransactionFlow(ThemeMode.DARK, TransactionType.EXPENSE)
    }

    @Test
    fun addIncome_darkTheme_showsValidationErrorOnEmptySave() {
        composeTestRule.setContent {
            PaisaTrackTheme(themeMode = ThemeMode.DARK) {
                AddEditTransactionScreen(
                    existingTransaction = null,
                    initialType = TransactionType.INCOME,
                    initialDate = LocalDate.of(2026, 12, 29),
                    currencyCode = "INR",
                    currencySymbol = "₹",
                    onBack = {},
                    onSave = { _, _, _, _, _, _, _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithTag("save_transaction_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tx_amount_input_error", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun editIncome_lightTheme_prefills12345_50() {
        verifyEditTransactionPrefill(ThemeMode.LIGHT, TransactionType.INCOME)
    }

    @Test
    fun editExpense_darkTheme_prefills12345_50() {
        verifyEditTransactionPrefill(ThemeMode.DARK, TransactionType.EXPENSE)
    }

    @Test
    fun fullScreenForm_cancelAndBackButtons_navigateBackWithoutSaving() {
        var backClicks = 0
        var saveClicks = 0

        composeTestRule.setContent {
            PaisaTrackTheme(themeMode = ThemeMode.LIGHT) {
                AddEditTransactionScreen(
                    existingTransaction = null,
                    initialType = TransactionType.EXPENSE,
                    initialDate = LocalDate.of(2026, 12, 29),
                    currencyCode = "INR",
                    currencySymbol = "₹",
                    onBack = { backClicks++ },
                    onSave = { _, _, _, _, _, _, _, _ -> saveClicks++ }
                )
            }
        }

        composeTestRule.onNodeWithTag("cancel_transaction_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, backClicks)
        assertEquals(0, saveClicks)

        composeTestRule.onNodeWithTag("tx_form_back_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, backClicks)
        assertEquals(0, saveClicks)
    }

    @Test
    fun fullScreenForm_inlineDatePicker_expandsAndCollapsesWithoutOverlay() {
        composeTestRule.setContent {
            PaisaTrackTheme(themeMode = ThemeMode.LIGHT) {
                AddEditTransactionScreen(
                    existingTransaction = null,
                    initialType = TransactionType.INCOME,
                    initialDate = LocalDate.of(2026, 12, 29),
                    currencyCode = "INR",
                    currencySymbol = "₹",
                    onBack = {},
                    onSave = { _, _, _, _, _, _, _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithTag("tx_inline_date_picker").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tx_date_picker_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tx_inline_date_picker").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tx_date_picker_cancel").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tx_inline_date_picker").assertDoesNotExist()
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

        composeTestRule.onNodeWithTag("tx_amount_input_label", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("tx_amount_input_currency", useUnmergedTree = true)
            .assertIsDisplayed()

        val amountNode = composeTestRule.onNodeWithTag("tx_amount_input")
        amountNode.performScrollTo().assertIsDisplayed()
        amountNode.performClick()
        amountNode.performTextInput("12345.50")
        composeTestRule.waitForIdle()

        amountNode.assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.EditableText,
                AnnotatedString("12345.50")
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

        composeTestRule.onNodeWithTag("tx_amount_input_label", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("tx_amount_input_currency", useUnmergedTree = true)
            .assertIsDisplayed()

        val amountNode = composeTestRule.onNodeWithTag("tx_amount_input")
        amountNode.performScrollTo().assertIsDisplayed()
        amountNode.assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.EditableText,
                AnnotatedString("12345.50")
            )
        )
    }

    private fun assertPositiveBounds(name: String, size: Pair<Float, Float>) {
        assertTrue("Expected positive width for $name", size.first > 0f)
        assertTrue("Expected positive height for $name", size.second > 0f)
    }
}
