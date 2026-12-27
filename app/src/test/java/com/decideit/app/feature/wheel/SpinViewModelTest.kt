package com.decideit.app.feature.wheel

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import com.decideit.app.domain.model.DraftOption
import com.decideit.app.domain.model.UserPreferences
import com.decideit.app.domain.model.WheelDraft
import com.decideit.app.domain.rules.WheelLimits
import com.decideit.app.domain.spin.IntRandom
import com.decideit.app.domain.spin.SpinPlanner
import com.decideit.app.domain.spin.WheelGeometry
import com.decideit.app.navigation.NavArgs
import com.decideit.app.testing.FakeHistoryRepository
import com.decideit.app.testing.FakePreferencesRepository
import com.decideit.app.testing.FakeTemplateRepository
import com.decideit.app.testing.FakeWheelRepository
import com.decideit.app.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class SpinViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val wheels = FakeWheelRepository()
    private val history = FakeHistoryRepository()
    private val preferences = FakePreferencesRepository()
    private val templates = FakeTemplateRepository()

    @Test
    fun spinChoosesWinnerBeforeAnimationAndIgnoresSecondSpin() = runTest {
        val id = wheels.save(
            WheelDraft(null, "Eat", listOf(DraftOption("Pizza", 0), DraftOption("Soup", 1), DraftOption("Salad", 2))),
        )
        val viewModel = spin(wheelId = id, randomIndex = 2)
        viewModel.spin(0f)
        assertEquals(SpinPhase.Spinning, viewModel.state.value.phase)
        assertEquals(2, viewModel.state.value.winnerIndex)
        assertEquals(
            2,
            WheelGeometry.winnerIndexAtRotation(viewModel.state.value.targetRotation, 3),
        )

        viewModel.spin(10f)
        assertEquals(2, viewModel.state.value.winnerIndex)

        viewModel.onAnimationFinished()
        assertEquals(SpinPhase.Result, viewModel.state.value.phase)
        assertEquals("Salad", viewModel.state.value.options[viewModel.state.value.winnerIndex!!])
        assertEquals(1, history.snapshot().size)
    }

    @Test
    fun recreatedViewSnapsToTheSameWinner() = runTest {
        val viewModel = spin(templateKey = "eat", randomIndex = 1)
        viewModel.spin(0f)
        val token = viewModel.state.value.spinToken
        assertTrue(viewModel.claimAnimation(token))
        assertFalse(viewModel.claimAnimation(token))
        viewModel.onAnimationFinished()
        assertEquals(1, viewModel.state.value.winnerIndex)
        assertEquals(SpinPhase.Result, viewModel.state.value.phase)
    }

    @Test
    fun historyCanBeDisabledAndUnsavedTemplateCanBeSaved() = runTest {
        preferences.setSaveHistory(false)
        val viewModel = spin(templateKey = "eat", randomIndex = 0)
        viewModel.spin(0f)
        viewModel.onAnimationFinished()
        assertTrue(history.snapshot().isEmpty())

        preferences.setSaveHistory(true)
        viewModel.saveWheel()
        val saved = wheels.observeWheels().first().single()
        assertEquals("What should I eat?", saved.title)
        assertEquals(saved.id, viewModel.state.value.wheelId)
    }

    @Test
    fun restoredSpinKeepsTheOriginalWinner() = runTest {
        val handle = SavedStateHandle(
            mapOf(
                NavArgs.TEMPLATE_KEY to "eat",
                "spin_token" to 4L,
                "spin_winner" to 2,
                "spin_target" to 120f,
                "spin_phase" to "spinning",
            ),
        )
        val viewModel = SpinViewModel(
            handle,
            wheels,
            history,
            preferences,
            templates,
            SpinPlanner(IntRandom { 0 }, WheelLimits()),
        )
        assertEquals(SpinPhase.Spinning, viewModel.state.value.phase)
        assertEquals(2, viewModel.state.value.winnerIndex)
        assertEquals(120f, viewModel.state.value.targetRotation)
    }

    @Test
    fun disabledHistoryDoesNotRelinkAnOlderMatchingResult() = runTest {
        history.record(null, "What should I eat?", "Pizza")
        preferences.setSaveHistory(false)
        val vm = spin(templateKey = "eat", randomIndex = 0)
        vm.spin(0f)
        vm.onAnimationFinished()
        vm.saveWheel()
        assertTrue(history.snapshot().single().wheelId == null)
    }

    @Test
    fun eliminationEndsWithOneAndResetRestoresEveryone() = runTest {
        val vm = spin(templateKey = "eat", randomIndex = 0)
        vm.setEliminationMode(true)
        repeat(2) {
            vm.spin(0f)
            vm.onAnimationFinished()
            vm.removeWinner()
        }
        assertEquals(listOf("Salad"), vm.state.value.options)
        assertEquals(SpinPhase.Result, vm.state.value.phase)
        vm.resetWheel()
        assertEquals(3, vm.state.value.options.size)
    }

    @Test
    fun autoSpinRequestIsConsumedOnce() = runTest {
        val handle = SavedStateHandle(mapOf(NavArgs.TEMPLATE_KEY to "eat", "autoSpin" to true))
        fun create() = SpinViewModel(handle, wheels, history, preferences, templates,
            SpinPlanner(IntRandom { 0 }, WheelLimits()))
        val vm = create()
        assertEquals(SpinPhase.Spinning, vm.state.value.phase)
        vm.onAnimationFinished()
        vm.dismissResult()
        assertEquals(SpinPhase.Idle, create().state.value.phase)
        assertEquals(1, history.snapshot().size)
    }

    private suspend fun spin(
        wheelId: Long = 0L,
        templateKey: String = "",
        randomIndex: Int,
    ): SpinViewModel {
        val handle = SavedStateHandle(
            mapOf(
                NavArgs.WHEEL_ID to wheelId,
                NavArgs.TEMPLATE_KEY to templateKey,
            ),
        )
        return SpinViewModel(
            handle,
            wheels,
            history,
            preferences,
            templates,
            SpinPlanner(IntRandom { randomIndex }, WheelLimits()),
        )
    }
}
