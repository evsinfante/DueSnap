package com.group10.duesnap.ui.scan

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.group10.duesnap.R
import com.group10.duesnap.databinding.FragmentReviewBinding
import com.group10.duesnap.ui.common.collectWhenStarted
import com.group10.duesnap.ui.common.showDateTimePicker


/** Shows every date ML Kit found so the user can fix, untick, and save them. */
class ReviewFragment : Fragment() {

    private var _binding: FragmentReviewBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ScanViewModel by activityViewModels()
    private lateinit var adapter: CandidateAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentReviewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val candidates = viewModel.candidates.value
        adapter = CandidateAdapter(candidates) { position ->
            val candidate = candidates[position]
            showDateTimePicker(requireContext(), candidate.dueMillis) { picked ->
                candidate.dueMillis = picked
                adapter.notifyItemChanged(position)
            }
        }
        binding.recyclerCandidates.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerCandidates.adapter = adapter

        binding.textSummary.text = resources.getQuantityString(R.plurals.found_dates, candidates.size, candidates.size)
        binding.textEmpty.isVisible = candidates.isEmpty()
        binding.buttonSave.isEnabled = candidates.isNotEmpty()

        binding.buttonSave.setOnClickListener {
            requireActivity().currentFocus?.clearFocus()   // commit the field being typed in
            binding.buttonSave.isEnabled = false
            viewModel.saveSelected()
        }

        collectWhenStarted(viewModel.events) { event ->
            if (event is ScanEvent.Saved) {
                val message = resources.getQuantityString(R.plurals.saved_count, event.count, event.count)
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                findNavController().popBackStack(R.id.deadlineListFragment, false)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
