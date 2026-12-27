package com.decideit.app

import android.os.SystemClock
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReleaseSmokeTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    private fun <T : View> MainActivity.control(id: Int): T = requireNotNull(findViewById<T>(id))

    private fun MainActivity.navigation() =
        (supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment).navController

    private fun ActivityScenario<MainActivity>.awaitView(id: Int) {
        val deadline = SystemClock.elapsedRealtime() + 15000L
        while (SystemClock.elapsedRealtime() < deadline) {
            instrumentation.waitForIdleSync()
            var visible = false
            onActivity { host -> visible = host.findViewById<View>(id)?.isShown == true }
            if (visible) return
            SystemClock.sleep(100)
        }
        error("View did not become visible: " + instrumentation.targetContext.resources.getResourceEntryName(id))
    }

    private fun ActivityScenario<MainActivity>.open(destination: Int, view: Int) {
        onActivity { host -> host.navigation().navigate(destination) }
        awaitView(view)
    }

    @Test
    fun navigatePickAndRestore() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertEquals(R.id.homeFragment, activity.navigation().graph.startDestinationId)
            }
            // The verification emulator starts with empty app storage.
            scenario.awaitView(R.id.skip_button)
            scenario.onActivity { it.control<View>(R.id.next_button).performClick() }
            scenario.recreate()
            scenario.awaitView(R.id.page_2)
            scenario.onActivity { it.control<View>(R.id.skip_button).performClick() }
            scenario.awaitView(R.id.quick_spin)
            val destinations = listOf(
                R.id.savedFragment to R.id.create_wheel,
                R.id.toolsFragment to R.id.tool_list,
                R.id.historyFragment to R.id.search_input,
                R.id.homeFragment to R.id.edit_options,
            )
            for ((destination, controlId) in destinations) {
                scenario.onActivity { host ->
                    host.control<com.google.android.material.bottomnavigation.BottomNavigationView>(
                        R.id.bottom_nav,
                    ).selectedItemId = destination
                }
                scenario.awaitView(controlId)
                scenario.onActivity { assertEquals(destination, it.navigation().currentDestination?.id) }
            }
            scenario.onActivity { it.control<View>(R.id.quick_spin).performClick() }
            scenario.awaitView(R.id.result_text)
            var winner = ""
            scenario.onActivity {
                winner = it.control<TextView>(R.id.result_text).text.toString()
                assertTrue(winner.isNotBlank())
            }
            scenario.recreate()
            scenario.awaitView(R.id.result_text)
            scenario.onActivity {
                assertEquals(winner, it.control<TextView>(R.id.result_text).text.toString())
            }
            scenario.open(R.id.namePicker, R.id.names)
            scenario.onActivity {
                it.control<EditText>(R.id.names).setText("Ali\nSara")
                it.control<View>(R.id.pick).performClick()
                assertTrue(it.control<TextView>(R.id.result).text.toString() in listOf("Ali", "Sara"))
            }
            scenario.open(R.id.randomNumber, R.id.low)
            scenario.onActivity {
                it.control<EditText>(R.id.low).setText("7")
                it.control<EditText>(R.id.high).setText("7")
                it.control<View>(R.id.pick).performClick()
                assertEquals("7", it.control<TextView>(R.id.result).text.toString())
            }
            scenario.open(R.id.namesFragment, R.id.names_input)
            scenario.onActivity {
                it.control<EditText>(R.id.names_input).setText("Ali\nSara")
                it.control<View>(R.id.pick_button).performClick()
            }
            scenario.awaitView(R.id.bunny_board)
            scenario.recreate()
            scenario.awaitView(R.id.bunny_board)
            scenario.open(R.id.fingerFragment, R.id.finger_area)
            scenario.open(R.id.teamsFragment, R.id.count_up)
            scenario.onActivity {
                it.control<View>(R.id.count_up).performClick()
                assertTrue(it.control<TextView>(R.id.count_value).text.toString().endsWith("3"))
            }
            scenario.open(R.id.settingsFragment, R.id.privacy_policy)
            scenario.onActivity { it.control<View>(R.id.privacy_policy).performClick() }
        }
    }
}
