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
    @Test
    fun startingThemeIsPlainAndArtworkDrawsVisibleWheel() {
        val context = android.view.ContextThemeWrapper(
            instrumentation.targetContext, R.style.Theme_DecideIt_Splash,
        )
        val attributes = context.obtainStyledAttributes(intArrayOf(
            androidx.core.splashscreen.R.attr.windowSplashScreenAnimatedIcon,
            android.R.attr.windowBackground,
        ))
        try {
            // Single-splash design: the starting theme is intentionally
            // plain (brand background only). The in-app launch artwork is
            // the app's one splash screen, so nothing else may draw a logo
            // or wheel before it.
            for (index in 0..1) {
                val image = requireNotNull(attributes.getDrawable(index))
                val size = (288 * context.resources.displayMetrics.density).toInt()
                val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
                image.setBounds(0, 0, size, size)
                image.draw(android.graphics.Canvas(bitmap))
                val corner = bitmap.getPixel(0, 0)
                assertTrue((1..9).all { bitmap.getPixel(size / 2, size * it / 10) == corner })
                bitmap.recycle()
            }
        } finally {
            attributes.recycle()
        }
        // The launch artwork itself must draw a visible wheel.
        val artwork = requireNotNull(
            androidx.core.content.ContextCompat.getDrawable(context, R.drawable.launch_food_wheel)
        )
        val size = (288 * context.resources.displayMetrics.density).toInt()
        val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        artwork.setBounds(0, 0, size, size)
        artwork.draw(android.graphics.Canvas(bitmap))
        val corner = bitmap.getPixel(0, 0)
        assertTrue((1..9).any { bitmap.getPixel(size / 2, size * it / 10) != corner })
        bitmap.recycle()
    }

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

    private fun verifyResultActions(host: MainActivity) {
        val screen = host.layoutInflater.inflate(R.layout.fragment_spin, null)
        val actions = screen.findViewById<View>(R.id.result_actions)
        val accept = screen.findViewById<TextView>(R.id.dismiss_result)
        val remove = screen.findViewById<TextView>(R.id.remove_winner)
        val density = host.resources.displayMetrics.density
        fun layout(dp: Int) {
            val width = (dp * density).toInt()
            actions.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
            actions.layout(0, 0, width, actions.measuredHeight)
        }
        for (label in listOf(R.string.remove_winner, R.string.final_pair)) {
            remove.setText(label)
            layout(400)
            assertEquals(accept.height, remove.height)
            assertEquals(accept.top, remove.top)
            assertEquals(accept.baseline, remove.baseline)
            assertEquals(1, remove.lineCount)
            remove.textSize = 24f
            layout(240)
            assertTrue(remove.top > accept.bottom)
            assertEquals(actions.width, remove.width)
            assertEquals(accept.height, remove.height)
            remove.textSize = 15f
        }
        remove.visibility = View.GONE
        layout(300)
        assertEquals(actions.width, accept.width)
    }

    @Test
    fun navigatePickAndRestore() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                verifyResultActions(activity)
                assertEquals(R.id.homeFragment, activity.navigation().graph.startDestinationId)
            }
            // The verification emulator starts with empty app storage.
            scenario.awaitView(R.id.skip_button)
            scenario.onActivity { assertTrue(it.control<View>(R.id.nav_host_fragment).isShown) }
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
            scenario.open(R.id.templatesFragment, R.id.template_list)
            scenario.onActivity { host ->
                val all = com.decideit.app.data.repository.TemplateRepositoryImpl(host.applicationContext).getTemplates()
                assertEquals(100, all.size)
                assertEquals(100, all.map { it.key }.distinct().size)
                assertTrue(all.all { it.category.isNotBlank() && it.options.distinct().size >= 2 })
                val search = host.control<EditText>(R.id.search_input)
                search.setText("zzzznomatch")
                assertTrue(host.control<View>(R.id.reset_search).isShown)
                search.setText("Interstellar")
                assertTrue(!host.control<View>(R.id.reset_search).isShown)
            }
            scenario.open(R.id.diceFragment, R.id.roll_button)
            scenario.onActivity { host ->
                val preview = host.control<TextView>(R.id.possible_total)
                assertEquals(host.getString(R.string.dice_preview, 2, 12), preview.text.toString())
                host.control<View>(R.id.count_down).performClick()
                assertEquals(host.getString(R.string.dice_preview, 1, 6), preview.text.toString())
                assertTrue(!host.control<View>(R.id.count_down).isEnabled)
                host.control<EditText>(R.id.task_input).setText("Clap")
                host.control<View>(R.id.roll_button).performClick()
            }
            scenario.awaitView(R.id.dice_task)
            scenario.onActivity { host ->
                assertTrue(host.control<TextView>(R.id.dice_task).text.contains("Clap"))
                host.control<EditText>(R.id.task_input).setText("")
                assertTrue(!host.control<View>(R.id.dice_task).isShown)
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
            scenario.onActivity { it.navigation().navigate(R.id.toolsFragment) }
            scenario.awaitView(R.id.tool_list)
            scenario.onActivity {
                val list = it.control<androidx.recyclerview.widget.RecyclerView>(R.id.tool_list)
                assertEquals(8, list.adapter?.itemCount)
            }
            scenario.open(R.id.fingerFragment, R.id.finger_area)
            scenario.open(R.id.teamsFragment, R.id.count_up)
            scenario.onActivity {
                it.control<View>(R.id.count_up).performClick()
                assertTrue(it.control<TextView>(R.id.count_value).text.toString().endsWith("3"))
            }
            scenario.open(R.id.settingsFragment, R.id.privacy_policy)
            scenario.onActivity { host ->
                val minimum = (12 * host.resources.displayMetrics.density + 0.5f).toInt()
                for (id in listOf(R.id.forget_names, R.id.privacy_policy, R.id.privacy_choices)) {
                    val params = host.control<View>(id).layoutParams as android.view.ViewGroup.MarginLayoutParams
                    assertTrue(params.topMargin >= minimum)
                }
                host.control<View>(R.id.privacy_policy).performClick()
            }
        }
    }
}
