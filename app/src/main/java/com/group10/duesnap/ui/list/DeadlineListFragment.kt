package com.group10.duesnap.ui.list

import android.app.ActivityOptions
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.core.view.MenuProvider
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import com.group10.duesnap.AboutActivity
import com.group10.duesnap.R
import com.group10.duesnap.databinding.FragmentDeadlineListBinding
import com.group10.duesnap.ui.common.DeadlineDialog
import com.group10.duesnap.ui.common.collectWhenStarted

/** Home screen: saved deadline cards, sorted by what's due next. */
class DeadlineListFragment : Fragment() {

    private var _binding: FragmentDeadlineListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DeadlineListViewModel by viewModels()
    private lateinit var adapter: DeadlineAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDeadlineListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = DeadlineAdapter(
            onClick = { deadline -> DeadlineDialog.show(this, deadline) { viewModel.save(it) } },
            onToggleDone = { viewModel.toggleDone(it) }
        )
        binding.recyclerDeadlines.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerDeadlines.adapter = adapter
        attachSwipeToDelete()

        binding.fabAdd.setOnClickListener {
            findNavController().navigate(R.id.action_list_to_add)
        }

        // Observe the ViewModel (coroutines + StateFlow)
        collectWhenStarted(viewModel.deadlines) { list ->
            adapter.submitList(list)
            binding.textEmpty.isVisible = list.isEmpty()
        }

        setUpMenu()
    }

    private fun attachSwipeToDelete() {
        val callback = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder) = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return
                val deleted = adapter.currentList[position]
                viewModel.delete(deleted)
                Snackbar.make(binding.root, R.string.deleted, Snackbar.LENGTH_LONG)
                    .setAnchorView(binding.fabAdd)
                    .setAction(R.string.undo) { viewModel.save(deleted) }
                    .show()
            }
        }
        ItemTouchHelper(callback).attachToRecyclerView(binding.recyclerDeadlines)
    }

    private fun setUpMenu() {
        requireActivity().addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.menu_list, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean = when (menuItem.itemId) {
                R.id.action_add_manual -> {
                    DeadlineDialog.show(this@DeadlineListFragment, null) { viewModel.save(it) }
                    true
                }
                R.id.action_test_reminder -> {
                    val message = if (viewModel.sendTestReminder()) R.string.test_reminder_sent else R.string.test_reminder_none
                    Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).setAnchorView(binding.fabAdd).show()
                    true
                }
                R.id.action_about -> {
                    // Open the About screen with the slide transition from class
                    val intent = Intent(requireContext(), AboutActivity::class.java)
                    startActivity(intent, ActivityOptions.makeSceneTransitionAnimation(requireActivity()).toBundle())
                    true
                }
                else -> false
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
