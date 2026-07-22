package com.stepassist.app.ui.history

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.widget.PopupMenu
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.stepassist.app.R
import com.stepassist.app.data.db.WalkEntity
import com.stepassist.app.databinding.ItemWalkHistoryBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryAdapter(
    private val onItemClick: (WalkEntity) -> Unit,
    private val onRenameClick: (WalkEntity) -> Unit,
    private val onDeleteClick: (WalkEntity) -> Unit
) : ListAdapter<WalkEntity, HistoryAdapter.HistoryViewHolder>(HistoryDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val binding = ItemWalkHistoryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return HistoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class HistoryViewHolder(private val binding: ItemWalkHistoryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(walk: WalkEntity) {
            binding.tvItemName.text = walk.name

            val sdf = SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault())
            val dateStr = sdf.format(Date(walk.startTimeMillis))
            val distKm = "%.2f km".format(walk.distanceMeters / 1000.0)
            val durationMin = walk.durationMillis / (1000 * 60)

            binding.tvItemDetails.text = "$dateStr • $distKm • ${durationMin} min • ${walk.stepCount} steps"

            binding.root.setOnClickListener { onItemClick(walk) }

            binding.ivMenu.setOnClickListener { view ->
                val popup = PopupMenu(view.context, view)
                popup.menu.add(0, 1, 0, "Open Details")
                popup.menu.add(0, 2, 1, "Rename Walk")
                popup.menu.add(0, 3, 2, "Delete Walk")
                popup.setOnMenuItemClickListener { menuItem ->
                    when (menuItem.itemId) {
                        1 -> onItemClick(walk)
                        2 -> onRenameClick(walk)
                        3 -> onDeleteClick(walk)
                    }
                    true
                }
                popup.show()
            }
        }
    }

    class HistoryDiffCallback : DiffUtil.ItemCallback<WalkEntity>() {
        override fun areItemsTheSame(oldItem: WalkEntity, newItem: WalkEntity) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: WalkEntity, newItem: WalkEntity) = oldItem == newItem
    }
}
