package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.agent.AndroidActionExecutor
import com.example.data.local.SettingsRepository
import com.example.data.model.AgentStepUi
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.AssistantScreenUiState
import com.example.ui.theme.SufairaTheme
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun backendUrlValidation_enforcesHttpsForRemoteHosts() {
        assertTrue(SettingsRepository.validateBackendUrl("https://api.sufaira.app").isValid)
        assertTrue(SettingsRepository.validateBackendUrl("http://10.0.2.2:8080").isValid)
        assertFalse(SettingsRepository.validateBackendUrl("http://api.sufaira.app").isValid)
        assertFalse(SettingsRepository.validateBackendUrl("").isValid)
    }

    @Test
    fun actionExecutor_dateTimeReturnsBengaliAndBlocksUnsafeUrl() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val executor = AndroidActionExecutor(context)

        val dateRes = executor.executeStep(
            AgentStepUi(
                stepId = "s1",
                titleBn = "তারিখ ও সময়",
                toolName = "get_datetime",
                arguments = mapOf("mode" to JsonPrimitive("both")),
            ),
        )
        assertTrue(dateRes.success)
        assertTrue(dateRes.messageBn.contains("সময়"))

        val unsafeUrlRes = executor.executeStep(
            AgentStepUi(
                stepId = "s2",
                titleBn = "লিংক খোলা",
                toolName = "open_url",
                arguments = mapOf("url" to JsonPrimitive("javascript:alert(1)")),
            ),
        )
        assertFalse(unsafeUrlRes.success)
    }

    @Test
    fun assistantScreen_displaysBengaliGreetingAndControls() {
        composeRule.setContent {
            SufairaTheme {
                AssistantScreen(
                    uiState = AssistantScreenUiState(),
                    onInputTextChanged = {},
                    onSendMessage = {},
                    onMicClicked = {},
                    onCancelListening = {},
                    onStopSpeaking = {},
                    onToggleContinuousMode = {},
                    onSpeakMessage = {},
                    onDeleteMessage = {},
                    onClearHistory = {},
                    onConfirmPendingStep = {},
                    onCancelPendingStep = {},
                    onOpenSettings = {},
                    onOpenCapabilities = {},
                    onDismissBanner = {},
                )
            }
        }

        composeRule.onNodeWithText("সুফাইরা আক্তার").assertIsDisplayed()
        composeRule.onNodeWithText("আমি সুফাইরা আক্তার। বলুন, আপনাকে কীভাবে সাহায্য করতে পারি?").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_orb_button").assertIsDisplayed()
        composeRule.onNodeWithTag("mic_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_button").assertIsDisplayed()
    }
}
