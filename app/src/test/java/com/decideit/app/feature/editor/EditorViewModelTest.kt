package com.decideit.app.feature.editor

import androidx.lifecycle.SavedStateHandle
import com.decideit.app.domain.rules.OptionsProblem
import com.decideit.app.domain.rules.TitleProblem
import com.decideit.app.domain.rules.WheelLimits
import com.decideit.app.domain.rules.WheelValidator
import com.decideit.app.navigation.NavArgs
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
import android.app.Application

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class EditorViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val wheels = FakeWheelRepository()
    private val templates = FakeTemplateRepository()

    @Test
    fun addRemoveReorderAndRejectBlankSave() = runTest {
        val viewModel = editor()
        assertEquals(2, viewModel.state.value.options.size)

        viewModel.onTitleChanged("Weekend")
        viewModel.onOptionChanged(viewModel.state.value.options[0].key, "Walk")
        viewModel.addOption()
        val third = viewModel.state.value.options.last()
        viewModel.onOptionChanged(third.key, "Read")
        viewModel.move(third.key, -1)
        assertEquals(listOf("Walk", "Read", ""), viewModel.state.value.options.map { it.text })

        viewModel.removeOption(viewModel.state.value.options.last().key)
        viewModel.save(openSpin = false)
        val saved = wheels.observeWheels().first().single()
        assertEquals("Weekend", saved.title)
        assertEquals(listOf("Walk", "Read"), saved.options.map { it.text })
    }

    @Test
    fun blankTitleAndTooFewOptionsShowErrors() {
        val viewModel = editor()
        viewModel.save(openSpin = false)
        assertTrue(viewModel.state.value.showErrors)
        assertEquals(TitleProblem.Blank, viewModel.state.value.titleProblem)
        assertEquals(OptionsProblem.TooFew, viewModel.state.value.optionsProblem)
    }

    @Test
    fun paletteChangeMarksDraftDirtyAndSaves() = runTest {
        val viewModel = editor()
        viewModel.onTitleChanged("Games")
        viewModel.onOptionChanged(viewModel.state.value.options[0].key, "Chess")
        viewModel.onOptionChanged(viewModel.state.value.options[1].key, "Cards")
        viewModel.onPaletteChanged(2)
        assertTrue(viewModel.isDirty())
        viewModel.save(openSpin = false)
        assertEquals(2, wheels.observeWheels().first().single().paletteIndex)
        assertFalse(viewModel.isDirty())
    }

    @Test
    fun templateLoadsAsNewUnsavedCopy() {
        val viewModel = EditorViewModel(
            SavedStateHandle(mapOf(NavArgs.TEMPLATE_KEY to "eat")),
            wheels,
            templates,
            WheelValidator(WheelLimits()),
            WheelLimits(),
        )
        assertEquals("What should I eat?", viewModel.state.value.title)
        assertEquals(listOf("Pizza", "Soup", "Salad"), viewModel.state.value.options.map { it.text })
        assertTrue(viewModel.state.value.isNew)
    }

    @Test
    fun pasteUsesAllSlotsAndRejectsOverflowAtomically() {
        val vm = editor()
        val names = (1..50).map { "Player $it" }
        assertFalse(vm.addBulk("x".repeat(61)))
        assertTrue(vm.addBulk(names.joinToString("\n")))
        assertFalse(vm.addBulk("Extra"))
        assertEquals(names, vm.state.value.options.map { it.text })
    }

    @Test
    fun savedDraftSurvivesProcessRecreationWithoutDuplicate() = runTest {
        val handle = SavedStateHandle()
        fun create() = EditorViewModel(handle, wheels, templates, WheelValidator(WheelLimits()), WheelLimits())
        val vm = create()
        vm.onTitleChanged("Lunch")
        vm.addBulk("A\nB")
        vm.save(false)
        val restored = create()
        assertFalse(restored.isDirty())
        restored.save(false)
        assertEquals(1, wheels.observeWheels().first().size)
    }

    private fun editor() = EditorViewModel(
        SavedStateHandle(),
        wheels,
        templates,
        WheelValidator(WheelLimits()),
        WheelLimits(),
    )
}
