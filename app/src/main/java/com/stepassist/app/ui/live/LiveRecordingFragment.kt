package com.stepassist.app.ui.live

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Color
import android.os.Bundle
import android.os.IBinder
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.google.android.material.tabs.TabLayout
import com.stepassist.app.R
import com.stepassist.app.StepAssistApp
import com.stepassist.app.databinding.FragmentLiveRecordingBinding
import com.stepassist.app.service.LiveTrackingState
import com.stepassist.app.service.WalkTrackingService
import kotlinx.coroutines.launch
import java.util.Locale

class LiveRecordingFragment : Fragment() {

    private var _binding: FragmentLiveRecordingBinding? = null
    private val binding get() = _binding!!

    private val args: LiveRecordingFragmentArgs by navArgs()
    private val viewModel: TrackingViewModel by viewModels()

    private var trackingService: WalkTrackingService? = null
    private var isBound = false

    private val speedHistory = mutableListOf<Float>()
    private val accelXHistory = mutableListOf<Float>()
    private val accelYHistory = mutableListOf<Float>()
    private val accelZHistory = mutableListOf<Float>()

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as WalkTrackingService.LocalBinder
            trackingService = binder.getService()
            isBound = true
            observeServiceState()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            trackingService = null
            isBound = false
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLiveRecordingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvLiveTitle.text = args.walkName

        val prefs = (requireActivity().application as StepAssistApp).userPreferences
        val serviceIntent = Intent(requireContext(), WalkTrackingService::class.java).apply {
            action = WalkTrackingService.ACTION_START
            putExtra(WalkTrackingService.EXTRA_WALK_NAME, args.walkName)
            putExtra(WalkTrackingService.EXTRA_DESTINATION, args.destination)
            putExtra(WalkTrackingService.EXTRA_NOTES, args.notes)
            putExtra(WalkTrackingService.EXTRA_WEATHER, args.weather)
            putExtra(WalkTrackingService.EXTRA_SAMPLING_RATE, prefs.samplingRateMs)
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            requireContext().startForegroundService(serviceIntent)
        } else {
            requireContext().startService(serviceIntent)
        }

        requireContext().bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE)

        binding.fabPauseResume.setOnClickListener {
            val state = trackingService?.trackingState?.value ?: return@setOnClickListener
            if (state.isPaused) {
                val intent = Intent(requireContext(), WalkTrackingService::class.java).apply {
                    action = WalkTrackingService.ACTION_RESUME
                }
                requireContext().startService(intent)
            } else {
                val intent = Intent(requireContext(), WalkTrackingService::class.java).apply {
                    action = WalkTrackingService.ACTION_PAUSE
                }
                requireContext().startService(intent)
            }
        }

        binding.btnFinishWalk.setOnClickListener {
            finishRecordingAndSave()
        }

        binding.tabLiveGraph.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                updateGraphDisplay()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun observeServiceState() {
        val service = trackingService ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                service.trackingState.collect { state ->
                    updateUi(state)
                }
            }
        }
    }

    private fun updateUi(state: LiveTrackingState) {
        val sec = (state.durationMillis / 1000) % 60
        val min = (state.durationMillis / (1000 * 60)) % 60
        val hr = state.durationMillis / (1000 * 60 * 60)

        binding.tvDurationTimer.text = if (hr > 0) {
            String.format(Locale.getDefault(), "%02d:%02d:%02d", hr, min, sec)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", min, sec)
        }

        binding.tvLiveDistance.text = "%.2f km".format(state.distanceMeters / 1000.0)
        binding.tvLiveSteps.text = "${state.stepCount}"
        binding.tvLiveCurrentSpeed.text = "%.1f km/h".format(state.currentSpeedMps * 3.6f)

        binding.tvLiveCurrentPace.text = if (state.currentPaceMinPerKm > 0) {
            val paceMin = state.currentPaceMinPerKm.toInt()
            val paceSec = ((state.currentPaceMinPerKm - paceMin) * 60).toInt()
            String.format(Locale.getDefault(), "%d:%02d /km", paceMin, paceSec)
        } else "--:--"

        if (state.isPaused) {
            binding.tvLiveStatus.text = "● Paused"
            binding.fabPauseResume.setImageResource(R.drawable.ic_play)
        } else {
            binding.tvLiveStatus.text = "● Recording"
            binding.fabPauseResume.setImageResource(R.drawable.ic_pause)
        }

        // Update live graph buffers
        speedHistory.add(state.currentSpeedMps * 3.6f)
        accelXHistory.add(state.accelX)
        accelYHistory.add(state.accelY)
        accelZHistory.add(state.accelZ)

        if (speedHistory.size > 60) speedHistory.removeAt(0)
        if (accelXHistory.size > 60) accelXHistory.removeAt(0)
        if (accelYHistory.size > 60) accelYHistory.removeAt(0)
        if (accelZHistory.size > 60) accelZHistory.removeAt(0)

        updateGraphDisplay()
        binding.liveRouteMapView.setRoutePoints(state.gpsPoints)
    }

    private fun updateGraphDisplay() {
        val selectedTab = binding.tabLiveGraph.selectedTabPosition
        if (selectedTab == 0) {
            binding.liveGraphView.setSingleSeriesData(speedHistory, Color.parseColor("#D81B60"))
        } else {
            val seriesMap = mapOf(
                "X" to accelXHistory.toList(),
                "Y" to accelYHistory.toList(),
                "Z" to accelZHistory.toList()
            )
            val colorMap = mapOf(
                "X" to Color.parseColor("#E91E63"),
                "Y" to Color.parseColor("#9C27B0"),
                "Z" to Color.parseColor("#00BCD4")
            )
            binding.liveGraphView.setMultiSeriesData(seriesMap, colorMap)
        }
    }

    private fun finishRecordingAndSave() {
        val finalState = trackingService?.stopRecording() ?: return
        viewModel.saveCompletedWalk(finalState) { walkId ->
            val action = LiveRecordingFragmentDirections.actionLiveRecordingToWalkSummary(walkId)
            findNavController().navigate(action)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        if (isBound) {
            requireContext().unbindService(serviceConnection)
            isBound = false
        }
        _binding = null
    }
}
