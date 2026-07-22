package com.stepassist.app.ui.start

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.stepassist.app.databinding.FragmentStartWalkBinding

class StartWalkFragment : Fragment() {

    private var _binding: FragmentStartWalkBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStartWalkBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnStartRecording.setOnClickListener {
            val name = binding.etWalkName.text.toString().ifBlank { "Morning Exercise" }
            val destination = binding.etDestination.text.toString().ifBlank { null }
            val weather = binding.etWeather.text.toString().ifBlank { null }
            val notes = binding.etNotes.text.toString().ifBlank { null }

            val action = StartWalkFragmentDirections.actionStartWalkToLiveRecording(
                walkName = name,
                destination = destination,
                notes = notes,
                weather = weather
            )
            findNavController().navigate(action)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
