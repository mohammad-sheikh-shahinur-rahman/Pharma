package com.itamadersomajinc.pharmapos

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.testing.TestNavHostController
import androidx.navigation.navOptions
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.itamadersomajinc.pharmapos.ui.navigation.Routes
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun routeTitlesCoverEveryDestination() {
        assertEquals("ড্যাশবোর্ড", Routes.title(Routes.DASHBOARD))
        assertEquals("বিক্রয়", Routes.title(Routes.POS))
        assertEquals("মজুদ", Routes.title(Routes.INVENTORY))
        assertEquals("হিসাব", Routes.title(Routes.ACCOUNTS))
        assertEquals("রেজিস্টার", Routes.title(Routes.DGDA))
        assertEquals("সিঙ্ক", Routes.title(Routes.SYNC))
        assertEquals("সেটিংস", Routes.title(Routes.SETTINGS))
        assertEquals("ডকুমেন্টস", Routes.title(Routes.DOCS))
        assertEquals("মোবাইল কাউন্টার", Routes.title(Routes.MOBILE_POS))
        assertTrue(Routes.DGDA in Routes.moreTabs)
        assertTrue(Routes.SYNC in Routes.moreTabs)
        assertTrue(Routes.SETTINGS in Routes.moreTabs)
        assertTrue(Routes.DOCS in Routes.moreTabs)
    }

    @Test fun navHostNavigatesAcrossDestinationsWithStateRestore() {
        composeRule.setContent {
            val navController = rememberNavController()
            val backStack by navController.currentBackStackEntryAsState()
            val current = backStack?.destination?.route ?: ""
            androidx.compose.foundation.layout.Column {
                Text(current, modifier = Modifier.testTag("current_route"))
                TestTabs(onNavigate = { route ->
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                })
                NavHost(navController = navController, startDestination = Routes.DASHBOARD) {
                    composable(Routes.DASHBOARD) { Text("screen-dashboard") }
                    composable(Routes.POS) { Text("screen-pos") }
                    composable(Routes.INVENTORY) { Text("screen-inventory") }
                    composable(Routes.ACCOUNTS) { Text("screen-accounts") }
                    composable(Routes.DGDA) { Text("screen-dgda") }
                    composable(Routes.SYNC) { Text("screen-sync") }
                    composable(Routes.SETTINGS) { Text("screen-settings") }
                    composable(Routes.DOCS) { Text("screen-docs") }
                }
            }
        }
        composeRule.onNodeWithText("screen-dashboard").assertIsDisplayed()
        composeRule.onNodeWithTag("tab-${Routes.POS}").performScrollTo().performClick()
        composeRule.onNodeWithText("screen-pos").assertIsDisplayed()
        composeRule.onNodeWithTag("tab-${Routes.INVENTORY}").performScrollTo().performClick()
        composeRule.onNodeWithText("screen-inventory").assertIsDisplayed()
        composeRule.onNodeWithTag("tab-${Routes.ACCOUNTS}").performScrollTo().performClick()
        composeRule.onNodeWithText("screen-accounts").assertIsDisplayed()
        composeRule.onNodeWithTag("tab-${Routes.DGDA}").performScrollTo().performClick()
        composeRule.onNodeWithText("screen-dgda").assertIsDisplayed()
        composeRule.onNodeWithTag("tab-${Routes.SYNC}").performScrollTo().performClick()
        composeRule.onNodeWithText("screen-sync").assertIsDisplayed()
        composeRule.onNodeWithTag("tab-${Routes.SETTINGS}").performScrollTo().performClick()
        composeRule.onNodeWithText("screen-settings").assertIsDisplayed()
        composeRule.onNodeWithTag("tab-${Routes.DOCS}").performScrollTo().performClick()
        composeRule.onNodeWithText("screen-docs").assertIsDisplayed()
        composeRule.onNodeWithTag("tab-${Routes.DASHBOARD}").performScrollTo().performClick()
        composeRule.onNodeWithText("screen-dashboard").assertIsDisplayed()
    }

    @Test fun testNavHostControllerStartsAtDashboard() {
        lateinit var controller: TestNavHostController
        composeRule.setContent {
            controller = TestNavHostController(LocalContext.current)
            controller.navigatorProvider.addNavigator(androidx.navigation.compose.ComposeNavigator())
            androidx.compose.material3.Surface {
                NavHost(controller, startDestination = Routes.DASHBOARD) {
                    composable(Routes.DASHBOARD) { Text("home") }
                    composable(Routes.MOBILE_POS) { Text("mobile") }
                }
            }
        }
        composeRule.runOnIdle {
            assertEquals(Routes.DASHBOARD, controller.currentBackStackEntry?.destination?.route)
            controller.navigate(Routes.MOBILE_POS)
        }
        composeRule.onNodeWithText("mobile").assertIsDisplayed()
        composeRule.runOnIdle {
            assertEquals(Routes.MOBILE_POS, controller.currentBackStackEntry?.destination?.route)
            controller.popBackStack()
        }
        composeRule.onNodeWithText("home").assertIsDisplayed()
    }

    @Composable
    private fun TestTabs(onNavigate: (String) -> Unit) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState())
        ) {
            listOf(
                Routes.DASHBOARD, Routes.POS, Routes.INVENTORY, Routes.ACCOUNTS,
                Routes.DGDA, Routes.SYNC, Routes.SETTINGS, Routes.DOCS
            ).forEach { route ->
                androidx.compose.material3.TextButton(
                    onClick = { onNavigate(route) },
                    modifier = Modifier.testTag("tab-$route")
                ) { Text(route) }
            }
        }
    }
}
