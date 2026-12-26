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

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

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
}
