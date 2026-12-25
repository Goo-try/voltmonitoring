package com.example.voltmonitoring.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.voltmonitoring.R
import com.example.voltmonitoring.data.HistoryDay
import com.example.voltmonitoring.data.OutageEvent
import com.example.voltmonitoring.databinding.FragmentHistoryDetailBinding
import com.example.voltmonitoring.databinding.ItemOutageRowBinding
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

class HistoryDetailFragment : Fragment() {

    private var _binding: FragmentHistoryDetailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HistoryDetailViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    render(state)
                }
            }
        }
    }

    private fun render(state: HistoryDetailUiState) {
        val day = state.day

        binding.tvDate.text = DATE_FORMAT.format(day.date)
        binding.tvWeekday.text = WEEKDAY_FORMAT.format(day.date)
        binding.tvToday.visibility = if (day.date == LocalDate.now()) View.VISIBLE else View.GONE

        binding.tvMin.text = formatVoltage(day, day.minTenths)
        binding.tvAvg.text = formatVoltage(day, day.avgTenths)
        binding.tvMax.text = formatVoltage(day, day.maxTenths)

        binding.chartView.setSamples(state.minutes)
        binding.chartView.setOutages(state.outages)

        renderOutages(day, state.outages)
    }

    private fun formatVoltage(day: HistoryDay, tenths: Int): String =
        if (day.hasData) {
            String.format(Locale.forLanguageTag("ru-RU"), "%.1f В", tenths / 10f)
        } else {
            getString(R.string.voltage_placeholder_value)
        }

    private fun renderOutages(day: HistoryDay, outages: List<OutageEvent>) {
        binding.llOutages.removeAllViews()

        if (outages.isEmpty() && day.outageMs == 0L) {
            binding.tvOutagesSummary.visibility = View.GONE
            binding.dividerOutages.visibility = View.GONE
            binding.tvOutagesEmpty.visibility = View.VISIBLE
            return
        }

        binding.tvOutagesEmpty.visibility = View.GONE

        if (outages.isEmpty()) {
            binding.tvOutagesSummary.text = formatOutage(day.outageMs)
            binding.dividerOutages.visibility = View.GONE
            return
        }

        val times = resources.getQuantityString(
            R.plurals.history_detail_outage_times,
            outages.size,
            outages.size
        )
        binding.tvOutagesSummary.text = "$times · ${formatOutage(day.outageMs)}"
        binding.dividerOutages.visibility = View.VISIBLE

        val inflater = LayoutInflater.from(requireContext())
        for (event in outages) {
            val row = ItemOutageRowBinding.inflate(inflater, binding.llOutages, false)
            row.tvTime.text = formatTimeRange(event)
            row.tvDuration.text = formatOutage(event.durationMs)
            binding.llOutages.addView(row.root)
        }
    }

    private fun formatTimeRange(event: OutageEvent): String {
        val start = Instant.ofEpochMilli(event.epoch * 1000 + event.startMs)
            .atOffset(ZoneOffset.UTC)
        val end = Instant.ofEpochMilli(event.epoch * 1000 + event.startMs + event.durationMs)
            .atOffset(ZoneOffset.UTC)
        return "${TIME_FORMAT.format(start)} - ${TIME_FORMAT.format(end)}"
    }

    private fun formatOutage(ms: Long): String = when {
        ms <= 0 -> getString(R.string.history_detail_outage_zero)
        ms < 60_000 -> String.format(Locale.forLanguageTag("ru-RU"), "%.1f с", ms / 1000.0)
        else -> {
            val totalSeconds = ms / 1000
            "${totalSeconds / 60} мин ${totalSeconds % 60} с"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARG_DATE = "date"

        private val DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ru-RU"))
        private val WEEKDAY_FORMAT =
            DateTimeFormatter.ofPattern("EEEE", Locale.forLanguageTag("ru-RU"))
        private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss")
    }
}
