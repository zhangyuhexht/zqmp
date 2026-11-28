package com.zqmp.player.ui

import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.zqmp.player.ZqmpApp
import com.zqmp.player.core.LocalNetworkAccess
import com.zqmp.player.core.Prefs
import com.zqmp.player.data.AppState
import com.zqmp.player.data.TrackDto
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AuthFlowTest {
  @get:Rule
  val composeRule = createComposeRule()

  private val context = InstrumentationRegistry.getInstrumentation().targetContext

  @Before
  fun resetState() = runBlocking {
    Prefs.clearToken(context)
    Prefs.setServerUrl(context, "")
    Prefs.setLoggedIn(context, false)
    AppState.loggedIn.value = false
    AppState.sessionExpired.value = false
    AppState.loginRequested.value = false
    UiMessage.pendingUnlike.value = null
  }

  @Test
  fun failedConnectionDoesNotSaveCredentialsOrBlockReopeningLogin() {
    val permission = LocalNetworkAccess.permissionFor("https://127.0.0.1:1", Build.VERSION.SDK_INT)
    if (permission != null) {
      InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(context.packageName, permission)
    }
    var cancelled = false
    composeRule.setContent {
      LoginScreen(onLoggedIn = {}, onCancel = { cancelled = true })
    }
    composeRule.onNodeWithText("服务器地址").performTextInput("https://127.0.0.1:1")
    composeRule.onNodeWithText("访问令牌").performTextInput("0123456789abcdef0123456789abcdef")
    composeRule.onNodeWithText("连接并生成二维码").performScrollTo().performClick()
    composeRule.waitUntil(timeoutMillis = 15_000) {
      composeRule.onAllNodesWithText("连接失败，请检查地址、令牌与网络。")
        .fetchSemanticsNodes().isNotEmpty()
    }
    runBlocking {
      assertNull(Prefs.token(context))
      assertFalse(Prefs.loggedIn(context))
    }
    composeRule.onNodeWithText("暂不登录").performScrollTo().performClick()
    assertTrue(cancelled)
  }

  @Test
  fun staleCredentialsWithoutConfirmedSessionStayInGuestMode() {
    runBlocking {
      Prefs.setServerUrl(context, "https://127.0.0.1:1")
      Prefs.setToken(context, "0123456789abcdef0123456789abcdef")
      Prefs.setLoggedIn(context, false)
    }

    composeRule.setContent {
      ZqmpTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) { Root() }
    }
    composeRule.waitUntil(timeoutMillis = 5_000) {
      composeRule.onAllNodesWithText("设置").fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithText("设置").performClick()
    composeRule.waitUntil(timeoutMillis = 5_000) {
      composeRule.onAllNodesWithText("登录 QQ 音乐").fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithText("登录 QQ 音乐").assertIsDisplayed()
  }

  @Test
  fun offlineLogoutClearsLocalLoginState() = runBlocking {
    Prefs.setServerUrl(context, "https://127.0.0.1:1")
    Prefs.setToken(context, "0123456789abcdef0123456789abcdef")
    Prefs.setLoggedIn(context, true)
    AppState.loggedIn.value = true

    (context.applicationContext as ZqmpApp).repo.logout()

    assertNull(Prefs.token(context))
    assertFalse(Prefs.loggedIn(context))
    assertFalse(AppState.loggedIn.value)
  }

  @Test
  fun logoutButtonRequiresConfirmation() = runBlocking {
    Prefs.setServerUrl(context, "https://127.0.0.1:1")
    Prefs.setToken(context, "0123456789abcdef0123456789abcdef")
    Prefs.setLoggedIn(context, true)
    AppState.loggedIn.value = true

    composeRule.setContent {
      ZqmpTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        val nav = rememberNavController()
        val repo = rememberRepo()
        val scope = rememberCoroutineScope()
        val actions = remember(nav, repo, scope) { ScreenNav(nav, repo, scope) }
        SettingsScreen(actions)
      }
    }
    composeRule.onNodeWithText("退出登录").performScrollTo()
    composeRule.onNodeWithText("退出登录").assertIsDisplayed().performClick()
    composeRule.waitUntil(timeoutMillis = 5_000) {
      composeRule.onAllNodesWithText("退出登录？").fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithText("退出登录？").assertIsDisplayed()
    composeRule.onNodeWithText("取消").performClick()
    composeRule.waitForIdle()

    assertTrue(AppState.loggedIn.value)
    assertNotNull(Prefs.token(context))
  }

  @Test
  fun unlikeConfirmationCanBeDismissedWithoutChanges() {
    val track = TrackDto(mid = "003Yq04o3TMYU1", name = "测试歌曲")
    UiMessage.pendingUnlike.value = track

    composeRule.setContent {
      ZqmpTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) { MainScreen() }
    }

    composeRule.onNodeWithText("取消喜欢？").assertIsDisplayed()
    composeRule.onNodeWithText("保留").performClick()
    composeRule.waitForIdle()
    assertNull(UiMessage.pendingUnlike.value)
  }

  @Test
  fun unlikeConfirmationRequiresPressingConfirm() {
    val track = TrackDto(mid = "003Yq04o3TMYU1", name = "测试歌曲")
    UiMessage.pendingUnlike.value = track

    composeRule.setContent {
      ZqmpTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) { MainScreen() }
    }

    composeRule.onNodeWithText("取消喜欢？").assertIsDisplayed()
    composeRule.onNodeWithText("取消喜欢").performClick()
    composeRule.waitForIdle()
    assertNull(UiMessage.pendingUnlike.value)
  }
}
