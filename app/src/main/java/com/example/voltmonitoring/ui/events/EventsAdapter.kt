package com.example.voltmonitoring.ui.events

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.voltmonitoring.R
import com.example.voltmonitoring.data.EventItem
import com.example.voltmonitoring.databinding.ItemEventBinding
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

class EventsAdapter(
    private val onEventClick: (EventItem) -> Unit,
    private val onNoteClick: (EventItem) -> Unit
) : ListAdapter<EventItem, EventsAdapter.EventViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder {
        val binding = ItemEventBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return EventViewHolder(binding)
    }

    override fun onBindViewHolder(holder: EventViewHolder, position: Int) {
        holder.bind(getItem(position), onEventClick, onNoteClick)
    }

    class EventViewHolder(
        private val binding: ItemEventBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(
            event: EventItem,
            onEventClick: (EventItem) -> Unit,
            onNoteClick: (EventItem) -> Unit
        ) {
            binding.tvTime.text = formatTimeRange(event)
            binding.tvDuration.text = formatOutage(event.durationMs)

            val context = binding.root.context
            val hasNote = !event.note.isNullOrBlank()
            binding.tvNote.text = if (hasNote) event.note else context.getString(R.string.events_add_note)
            binding.tvNote.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (hasNote) R.color.on_surface else R.color.on_surface_variant
                )
            )
            binding.tvNote.setOnClickListener { onNoteClick(event) }
            binding.root.setOnClickListener { onEventClick(event) }
        }

        private fun formatOutage(ms: Long): String = when {
            ms <= 0 -> binding.root.context.getString(R.string.history_detail_outage_zero)
            ms < 60_000 -> String.format(Locale.forLanguageTag("ru-RU"), "%.1f с", ms / 1000.0)
            else -> {
                val totalSeconds = ms / 1000
                "${totalSeconds / 60} мин ${totalSeconds % 60} с"
            }
        }
    }

    companion object {
        private val DATE_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ru-RU"))
        private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss")

        fun dateString(event: EventItem): String =
            Instant.ofEpochMilli(event.epoch * 1000 + event.startMs)
                .atOffset(ZoneOffset.UTC)
                .toLocalDate()
                .toString()

        fun formatTimeRange(event: EventItem): String {
            val start = Instant.ofEpochMilli(event.epoch * 1000 + event.startMs)
                .atOffset(ZoneOffset.UTC)
            val end = Instant.ofEpochMilli(event.epoch * 1000 + event.startMs + event.durationMs)
                .atOffset(ZoneOffset.UTC)
            return "${DATE_FORMAT.format(start.toLocalDate())} · " +
                "${TIME_FORMAT.format(start)} - ${TIME_FORMAT.format(end)}"
        }

        private val DIFF = object : DiffUtil.ItemCallback<EventItem>() {
            override fun areItemsTheSame(oldItem: EventItem, newItem: EventItem): Boolean =
                oldItem.epoch == newItem.epoch && oldItem.startMs == newItem.startMs

            override fun areContentsTheSame(oldItem: EventItem, newItem: EventItem): Boolean =
                oldItem == newItem
        }
    }
}
