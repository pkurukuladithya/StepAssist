package com.stepassist.app.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.stepassist.app.StepAssistApp
import com.stepassist.app.databinding.FragmentSettingsBinding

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

        val prefs = (requireActivity().application as StepAssistApp).userPreferences

        binding.switchDarkMode.isChecked = prefs.isDarkModeEnabled
        binding.switchUnits.isChecked = prefs.isMetricUnits
        binding.switchNotifications.isChecked = prefs.isNotificationEnabled
        binding.switchAutoPause.isChecked = prefs.isAutoPauseEnabled
        binding.sliderSamplingRate.value = prefs.samplingRateMs.toFloat()
        binding.tvSamplingValue.text = "${prefs.samplingRateMs} ms (High Frequency)"

        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            prefs.isDarkModeEnabled = isChecked
        }

        binding.switchUnits.setOnCheckedChangeListener { _, isChecked ->
            prefs.isMetricUnits = isChecked
        }

        binding.switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            prefs.isNotificationEnabled = isChecked
        }

        binding.switchAutoPause.setOnCheckedChangeListener { _, isChecked ->
            prefs.isAutoPauseEnabled = isChecked
        }

        binding.sliderSamplingRate.addOnChangeListener { _, value, _ ->
            val rate = value.toLong()
            prefs.samplingRateMs = rate
            binding.tvSamplingValue.text = "$rate ms"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
