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
import com.decideit.app.core.ui.launchOnStarted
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
        binding.searchInput.doAfterTextChanged { editable ->
            val query = editable?.toString().orEmpty()
            val all = viewModel.templates.value
            adapter.submitList(
                if (query.isBlank()) all else all.filter { it.title.contains(query, ignoreCase = true) },
            )
        }
        launchOnStarted {
            viewModel.templates.collect { adapter.submitList(it) }
        }
    }

    override fun onDestroyView() {
        binding?.templateList?.adapter = null
        binding = null
        super.onDestroyView()
    }
}
