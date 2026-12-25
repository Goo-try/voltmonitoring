package com.example.voltmonitoring.ui.events

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.voltmonitoring.databinding.FragmentEventsBinding
import androidx.core.os.bundleOf
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.voltmonitoring.R
import com.example.voltmonitoring.data.EventItem
import com.example.voltmonitoring.databinding.DialogNoteBinding
import com.example.voltmonitoring.ui.history.HistoryDetailFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class EventsFragment : Fragment() {

    private var _binding: FragmentEventsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: EventsViewModel by viewModels()
    private val adapter = EventsAdapter(
        onEventClick = { event ->
            val args = bundleOf(
                HistoryDetailFragment.ARG_DATE to EventsAdapter.dateString(event)
            )
            val navController = findNavController()
            navController.navigate(
                R.id.nav_history,
                null,
                NavOptions.Builder()
                    .setPopUpTo(navController.graph.startDestinationId, false)
                    .build()
            )
            navController.navigate(R.id.action_history_to_detail, args)
        },
        onNoteClick = { event ->
            showNoteDialog(event)
        }
    )

    private var scrolledToBottom = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEventsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvEvents.adapter = adapter
        binding.fabAddNote.setOnClickListener {
            val lastEvent = viewModel.uiState.value.events.lastOrNull() ?: return@setOnClickListener
            showNoteDialog(lastEvent)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    render(state)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.load()
    }

    private fun render(state: EventsUiState) {
        binding.fabAddNote.visibility = if (state.events.isEmpty()) View.GONE else View.VISIBLE
        binding.tvEmpty.visibility = if (state.events.isEmpty()) View.VISIBLE else View.GONE

        adapter.submitList(state.events) {
            if (!scrolledToBottom && adapter.itemCount > 0) {
                scrolledToBottom = true
                binding.rvEvents.scrollToPosition(adapter.itemCount - 1)
            }
        }
    }

    private fun showNoteDialog(event: EventItem) {
        val dialogBinding = DialogNoteBinding.inflate(layoutInflater)
        dialogBinding.tvEvent.text = EventsAdapter.formatTimeRange(event)
        dialogBinding.etNote.setText(event.note.orEmpty())
        dialogBinding.btnDeleteNote.visibility =
            if (event.note != null) View.VISIBLE else View.GONE

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.events_note_dialog_title)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.events_note_save) { _, _ ->
                val text = dialogBinding.etNote.text?.toString()?.trim().orEmpty()
                if (text.isNotEmpty()) viewModel.saveNote(event, text)
            }
            .setNegativeButton(R.string.events_note_cancel, null)
            .create()

        dialogBinding.btnDeleteNote.setOnClickListener {
            viewModel.deleteNote(event)
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvEvents.adapter = null
        _binding = null
    }
}
