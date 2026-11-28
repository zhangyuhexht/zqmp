package com.zqmp.player.ui

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemeTest {
  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun brandThemeRendersContent() {
    composeRule.setContent {
      ZqmpTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        Text("ZQMP")
      }
    }
    composeRule.onNodeWithText("ZQMP").assertIsDisplayed()
  }
}