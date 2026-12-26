package com.example.voltmonitoring.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.voltmonitoring.databinding.FragmentSettingsBinding
import androidx.appcompat.app.AppCompatDelegate
import com.example.voltmonitoring.R
import com.example.voltmonitoring.data.ThemeMode
import com.example.voltmonitoring.data.ThemePreferences
import com.example.voltmonitoring.data.EspNetwork
import androidx.lifecycle.lifecycleScope
import androidx.core.content.edit
import android.content.Context
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        showSelectedTheme(ThemePreferences.getTheme(requireContext()))

        binding.rgTheme.setOnCheckedChangeListener { _, checkedId ->
            val mode = when (checkedId) {
                R.id.rbThemeLight -> ThemeMode.LIGHT
                R.id.rbThemeDark -> ThemeMode.DARK
                else -> ThemeMode.SYSTEM
            }
            ThemePreferences.setTheme(requireContext(), mode)
            AppCompatDelegate.setDefaultNightMode(mode.nightMode)
        }

        binding.etCalibration.setText(savedCalibration() ?: DEFAULT_CAL)
        binding.etCalibration.setSelection(binding.etCalibration.text?.length ?: 0)

        binding.btnApplyCalibration.setOnClickListener {
            applyCalibration()
        }
    }

    private fun savedCalibration(): String? =
        requireContext()
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CAL, null)

    private fun applyCalibration() {
        val value = binding.etCalibration.text
            ?.toString()
            ?.trim()
            ?.replace(',', '.')
            ?.toFloatOrNull()

        if (value == null || value !in 0.10f..1.00f) {
            Snackbar.make(
                binding.root,
                R.string.settings_calibration_invalid,
                Snackbar.LENGTH_SHORT
            ).show()
            return
        }

        val appContext = requireContext().applicationContext
        binding.btnApplyCalibration.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val network = EspNetwork.findEspNetwork(appContext)
                        ?: error("ESP32 network not found")
                    EspNetwork.bind(appContext, network)

                    val request = Request.Builder()
                        .url("http://192.168.4.1/api/cal?value=$value")
                        .build()

                    client.newCall(request).execute().use { it.isSuccessful }
                }.getOrDefault(false)
            }
            binding.btnApplyCalibration.isEnabled = true

            if (ok) {
                val applied = value.toString()
                appContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit {
                        putString(KEY_CAL, applied)
                    }
                binding.etCalibration.setText(applied)
                Snackbar.make(
                    binding.root,
                    R.string.settings_calibration_saved,
                    Snackbar.LENGTH_SHORT
                ).show()
            } else {
                Snackbar.make(
                    binding.root,
                    R.string.settings_calibration_error,
                    Snackbar.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun showSelectedTheme(mode: ThemeMode) {
        binding.rgTheme.check(
            when (mode) {
                ThemeMode.SYSTEM -> R.id.rbThemeSystem
                ThemeMode.LIGHT -> R.id.rbThemeLight
                ThemeMode.DARK -> R.id.rbThemeDark
            }
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private companion object {
        const val PREFS_NAME = "settings"
        const val KEY_CAL = "calibration"
        const val DEFAULT_CAL = "0.3623"
    }
}
