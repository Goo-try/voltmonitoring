package com.example.voltmonitoring.ui.voltage

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.voltmonitoring.R
import com.example.voltmonitoring.databinding.FragmentVoltageBinding
import kotlinx.coroutines.launch
import java.util.Locale

class VoltageFragment : Fragment() {

    private var _binding: FragmentVoltageBinding? = null
    private val binding get() = _binding!!

    private val viewModel: VoltageViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVoltageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // корутина
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    renderConnection(state)
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.wave.collect { samples ->
                    binding.scopeView.setSamples(samples)
                }
            }
        }
    }

    private fun renderConnection(state: VoltageUiState) {
        val connected = state.connection == ConnectionState.CONNECTED
        binding.tvConnection.text = getString(
            if (connected) R.string.voltage_connected else R.string.voltage_disconnected
        )
        binding.tvConnection.setTextColor(
            requireContext().getColor(
                if (connected) R.color.hero_connected else R.color.hero_disconnected
            )
        )
        binding.tvVoltage.text = formatVoltage(state.voltage)
        binding.tvSessionMin.text = formatVoltage(state.sessionMin)
        binding.tvSessionMax.text = formatVoltage(state.sessionMax)
        binding.tvDayMin.text = formatVoltage(state.dayMin)
        binding.tvDayMax.text = formatVoltage(state.dayMax)
    }

    private fun formatVoltage(value: Double?): String =
        value?.let { String.format(Locale.forLanguageTag("ru-RU"), "%.1f В", it) }
            ?: getString(R.string.voltage_placeholder_value)

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}