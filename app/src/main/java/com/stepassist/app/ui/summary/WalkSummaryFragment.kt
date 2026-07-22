package com.stepassist.app.ui.summary

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.navArgs
import com.stepassist.app.databinding.FragmentWalkSummaryBinding
import com.stepassist.app.databinding.ItemTimelineMilestoneBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WalkSummaryFragment : Fragment() {

    private var _binding: FragmentWalkSummaryBinding? = null
    private val binding get() = _binding!!

    private val args: WalkSummaryFragmentArgs by navArgs()
    private val viewModel: WalkSummaryViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWalkSummaryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.loadWalkSummary(args.walkId)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    val walk = state.walk ?: return@collect
                    val analytics = state.analytics

                    binding.tvSummaryTitle.text = walk.name

                    val sdf = SimpleDateFormat("dd MMMM yyyy • hh:mm a", Locale.getDefault())
                    binding.tvSummaryDate.text = sdf.format(Date(walk.startTimeMillis))

                    binding.tvSumDuration.text = formatDuration(walk.durationMillis)
                    binding.tvSumDistance.text = "%.2f km".format(walk.distanceMeters / 1000.0)
                    binding.tvSumSteps.text = "${walk.stepCount}"
                    binding.tvSumAvgSpeed.text = "%.2f km/h".format(walk.avgSpeedMps * 3.6)
                    binding.tvSumMaxSpeed.text = "%.2f km/h".format(walk.maxSpeedMps * 3.6)
                    binding.tvSumCalories.text = "%.0f kcal".format(walk.caloriesKcal)

                    if (analytics != null) {
                        val motionStr = """
                            Avg Acceleration: ${"%.2f".format(analytics.avgAccel / 9.81)} g • Max Accel: ${"%.2f".format(analytics.maxAccel / 9.81)} g
                            Cadence: ${"%.0f".format(analytics.avgStepFreqSpm)} steps/min • Peak: ${"%.0f".format(analytics.peakStepFreqSpm)} steps/min
                            Stability: ${"%.1f".format(analytics.movementStabilityPercent)}% • Smoothness: ${analytics.motionSmoothnessText}
                            RMS: ${"%.2f".format(analytics.rmsAccel)} m/s² • Variance: ${"%.2f".format(analytics.varianceAccel)}
                        """.trimIndent()
                        binding.tvMotionDetails.text = motionStr

                        // Populate Timeline
                        binding.llTimelineContainer.removeAllViews()
                        for (item in analytics.timeline) {
                            val itemBinding = ItemTimelineMilestoneBinding.inflate(
                                layoutInflater, binding.llTimelineContainer, false
                            )
                            itemBinding.tvMilestoneTime.text = item.timeFormatted
                            itemBinding.tvMilestoneTitle.text = item.title
                            itemBinding.tvMilestoneDesc.text = item.description
                            binding.llTimelineContainer.addView(itemBinding.root)
                        }
                    }

                    binding.summaryRouteMapView.setRoutePoints(state.gpsPoints)

                    binding.sliderReplay.addOnChangeListener { _, value, _ ->
                        binding.summaryRouteMapView.setReplayProgress(value / 100f)
                    }

                    binding.btnReplayPlay.setOnClickListener {
                        animateReplay()
                    }
                }
            }
        }

        binding.btnExportPdf.setOnClickListener {
            viewModel.exportPdf(requireContext()) { file ->
                Toast.makeText(requireContext(), "PDF Saved: ${file.name}", Toast.LENGTH_LONG).show()
                viewModel.shareExportFile(requireContext(), file, "application/pdf")
            }
        }

        binding.btnExportCsv.setOnClickListener {
            viewModel.exportCsv(requireContext()) { file ->
                Toast.makeText(requireContext(), "CSV Saved: ${file.name}", Toast.LENGTH_LONG).show()
                viewModel.shareExportFile(requireContext(), file, "text/csv")
            }
        }

        binding.btnExportGpx.setOnClickListener {
            viewModel.exportGpx(requireContext()) { file ->
                Toast.makeText(requireContext(), "GPX Saved: ${file.name}", Toast.LENGTH_LONG).show()
                viewModel.shareExportFile(requireContext(), file, "application/gpx+xml")
            }
        }

        binding.btnExportJson.setOnClickListener {
            viewModel.exportJson(requireContext()) { file ->
                Toast.makeText(requireContext(), "JSON Saved: ${file.name}", Toast.LENGTH_LONG).show()
                viewModel.shareExportFile(requireContext(), file, "application/json")
            }
        }

        binding.btnShare.setOnClickListener {
            viewModel.exportPdf(requireContext()) { file ->
                viewModel.shareExportFile(requireContext(), file, "application/pdf")
            }
        }
    }

    private fun animateReplay() {
        lifecycleScope.launch {
            for (i in 0..100) {
                if (!isAdded) break
                binding.sliderReplay.value = i.toFloat()
                kotlinx.coroutines.delay(30L)
            }
        }
    }

    private fun formatDuration(millis: Long): String {
        val seconds = (millis / 1000) % 60
        val minutes = (millis / (1000 * 60)) % 60
        val hours = millis / (1000 * 60 * 60)
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
