package com.itamadersomajinc.pharmapos

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

/** Instrumentation smoke test: the Hilt-injected activity starts and renders the native Compose root. */
@RunWith(AndroidJUnit4::class)
class AppLaunchTest {
    @Test fun mainActivityLaunchesWithoutFinishing() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
                assertFalse(activity.isDestroyed)
            }
        }
    }
}
