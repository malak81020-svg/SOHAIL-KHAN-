package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.People
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SmsBrandLogo
import com.example.ui.components.StatKpiCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.SmsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read string from context matches Student Management System`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Student Management System", appName)
    }

    @Test
    fun `brand components render cleanly under SmsTheme`() {
        composeTestRule.setContent {
            SmsTheme {
                Column {
                    SmsBrandLogo()
                    StatKpiCard(
                        title = "Total Students",
                        value = "128",
                        subtitle = "Active learners",
                        icon = Icons.Filled.People,
                        accentColor = PrimaryPurple
                    )
                    StatusPill(status = "Active")
                    EmptyStateCard(
                        icon = Icons.Filled.People,
                        title = "No Records Yet",
                        message = "Add your first student or load demo data."
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Student Management System Logo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Total Students").assertIsDisplayed()
        composeTestRule.onNodeWithText("128").assertIsDisplayed()
        composeTestRule.onNodeWithText("Active").assertIsDisplayed()
        composeTestRule.onNodeWithText("No Records Yet").assertIsDisplayed()
    }
}
