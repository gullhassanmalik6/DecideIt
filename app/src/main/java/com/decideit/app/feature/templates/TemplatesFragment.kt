package com.decideit.app.feature.templates

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.decideit.app.R
import androidx.core.view.isVisible
import com.google.android.material.chip.Chip
import com.decideit.app.core.ui.templateSpanCount
import com.decideit.app.databinding.FragmentTemplatesBinding
import com.decideit.app.navigation.NavArgs
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class TemplatesFragment : Fragment() {
    private val viewModel: TemplatesViewModel by viewModels()
    private var binding: FragmentTemplatesBinding? = null
    private val adapter = TemplateAdapter(
        onCustomize = { template ->
            findNavController().navigate(R.id.editorFragment, NavArgs.of(templateKey = template.key))
        },
        onSpin = { template ->
            findNavController().navigate(R.id.spinFragment, NavArgs.of(templateKey = template.key, autoSpin = true))
        },
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val viewBinding = FragmentTemplatesBinding.inflate(inflater, container, false)
        binding = viewBinding
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = binding ?: return
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.templateList.layoutManager = GridLayoutManager(requireContext(), binding.root.templateSpanCount())
        binding.templateList.adapter = adapter
        val all = viewModel.templates.value
        val categories = listOf("") + all.map { it.category }.distinct().sorted()
        fun filter() {
            val query = binding.searchInput.text.toString().trim()
            val results = all.filter { wheel ->
                (category.isEmpty() || category == wheel.category) &&
                    (wheel.title.contains(query, true) || wheel.category.contains(query, true) ||
                        wheel.options.any { it.contains(query, true) })
            }
            binding.guide.setText(if (results.isEmpty()) R.string.no_ready_match else R.string.template_guide)
            binding.resetSearch.isVisible = results.isEmpty()
            adapter.submitList(results) { binding.templateList.scrollToPosition(0) }
        }
        category = savedInstanceState?.getString("category") ?: category
        if (category !in categories) category = ""
        categories.forEach { label ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = label.ifEmpty { getString(R.string.ready_all) }
                isCheckable = true
                isChecked = label == category
                setOnClickListener {
                    category = label
                    filter()
                }
            }
            binding.categories.addView(chip)
        }
        binding.resetSearch.setOnClickListener {
            binding.categories.getChildAt(0).performClick()
            binding.searchInput.text.clear()
            binding.categories.parent.let { (it as View).scrollTo(0, 0) }
        }
        binding.searchInput.doAfterTextChanged { filter() }
        filter()
    }

    private var category = ""

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("category", category)
    }

    override fun onDestroyView() {
        binding?.templateList?.adapter = null
        binding = null
        super.onDestroyView()
    }
}
