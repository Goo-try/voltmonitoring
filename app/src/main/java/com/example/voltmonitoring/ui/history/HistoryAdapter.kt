package com.example.voltmonitoring.ui.history

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.voltmonitoring.R
import com.example.voltmonitoring.data.HistoryDay
import com.example.voltmonitoring.databinding.ItemHistoryDayBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class HistoryAdapter(
    private val onDayClick: (HistoryDay) -> Unit
) : ListAdapter<HistoryDay, HistoryAdapter.DayViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder {
        val binding = ItemHistoryDayBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DayViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
        holder.bind(getItem(position), onDayClick)
    }

    class DayViewHolder(
        private val binding: ItemHistoryDayBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(day: HistoryDay, onDayClick: (HistoryDay) -> Unit) {
            binding.tvDate.text = DATE_FORMAT.format(day.date)
            binding.tvWeekday.text = WEEKDAY_FORMAT.format(day.date)

            val isToday = day.date == LocalDate.now()
            binding.tvToday.visibility = if (isToday) View.VISIBLE else View.GONE

            binding.tvValues.text = if (day.hasData) {
                "${day.minTenths / 10} / ${day.avgTenths / 10} / ${day.maxTenths / 10}"
            } else {
                binding.root.context.getString(R.string.history_no_data_values)
            }

            if (day.hasData) {
                binding.root.setOnClickListener { onDayClick(day) }
            } else {
                binding.root.setOnClickListener(null)
            }

            binding.root.alpha = if (day.hasData) 1f else 0.55f
        }
    }

    private companion object {
        val DATE_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ru-RU"))
        val WEEKDAY_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("EEEE", Locale.forLanguageTag("ru-RU"))

        val DIFF = object : DiffUtil.ItemCallback<HistoryDay>() {
            override fun areItemsTheSame(oldItem: HistoryDay, newItem: HistoryDay): Boolean =
                oldItem.date == newItem.date

            override fun areContentsTheSame(oldItem: HistoryDay, newItem: HistoryDay): Boolean =
                oldItem == newItem
        }
    }
}
