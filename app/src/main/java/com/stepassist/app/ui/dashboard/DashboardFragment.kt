package com.stepassist.app.ui.dashboard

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
import androidx.recyclerview.widget.LinearLayoutManager
import com.stepassist.app.R
import com.stepassist.app.databinding.FragmentDashboardBinding
import kotlinx.coroutines.launch

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DashboardViewModel by viewModels()
    private lateinit var adapter: RecentWalksAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = RecentWalksAdapter { walk ->
            val action = DashboardFragmentDirections.actionDashboardToWalkSummary(walk.id)
            findNavController().navigate(action)
        }

        binding.rvRecentWalks.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRecentWalks.adapter = adapter

        binding.btnStartNewWalk.setOnClickListener {
            findNavController().navigate(R.id.action_dashboard_to_startWalk)
        }

        binding.tvViewAll.setOnClickListener {
            findNavController().navigate(R.id.historyFragment)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.tvWalksCount.text = "${state.todayWalksCount}"
                    binding.tvTotalDistance.text = "%.2f km".format(state.todayTotalDistanceMeters / 1000.0)
                    binding.tvTotalSteps.text = "${state.todayTotalSteps}"
                    binding.tvTotalCalories.text = "%.0f kcal".format(state.todayTotalCaloriesKcal)

                    binding.goalProgressRing.setGoalProgress(state.todayTotalSteps, state.dailyGoalSteps)

                    adapter.submitList(state.recentWalks)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
