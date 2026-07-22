package com.stepassist.app.ui.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.stepassist.app.data.db.WalkEntity
import com.stepassist.app.databinding.ItemWalkHistoryBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RecentWalksAdapter(
    private val onItemClick: (WalkEntity) -> Unit
) : ListAdapter<WalkEntity, RecentWalksAdapter.WalkViewHolder>(WalkDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WalkViewHolder {
        val binding = ItemWalkHistoryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return WalkViewHolder(binding)
    }

    override fun onBindViewHolder(holder: WalkViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class WalkViewHolder(private val binding: ItemWalkHistoryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(walk: WalkEntity) {
            binding.tvItemName.text = walk.name

            val sdf = SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault())
            val dateStr = sdf.format(Date(walk.startTimeMillis))

            val distKm = "%.2f km".format(walk.distanceMeters / 1000.0)
            val durationMin = walk.durationMillis / (1000 * 60)

            binding.tvItemDetails.text = "$dateStr • $distKm • ${durationMin} min • ${walk.stepCount} steps"

            binding.root.setOnClickListener { onItemClick(walk) }
        }
    }

    class WalkDiffCallback : DiffUtil.ItemCallback<WalkEntity>() {
        override fun areItemsTheSame(oldItem: WalkEntity, newItem: WalkEntity) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: WalkEntity, newItem: WalkEntity) = oldItem == newItem
    }
}
