package com.example.homeword

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.homeword.databinding.ItemTaskBinding

class TaskAdapter(
    private val onMarkIncompleteClicked: (Task) -> Unit,
    private val onPhotoClicked: (Task) -> Unit
) : ListAdapter<Task, TaskAdapter.TaskViewHolder>(TaskDiffCallback()) {

    private var isParentMode: Boolean = false

    fun setParentMode(isParent: Boolean) {
        isParentMode = isParent
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TaskViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = getItem(position)
        holder.bind(task, isParentMode, onMarkIncompleteClicked, onPhotoClicked)
    }

    class TaskViewHolder(private val binding: ItemTaskBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(
            task: Task, 
            isParentMode: Boolean, 
            onMarkIncompleteClicked: (Task) -> Unit,
            onPhotoClicked: (Task) -> Unit
        ) {
            // --- Bind data ---
            binding.textViewDate.text = task.date
            binding.textViewReward.text = if (task.reward >= 0) "+${task.reward}" else "${task.reward}"
            binding.textViewReward.setTextColor(
                ContextCompat.getColor(
                    itemView.context,
                    if (task.reward >= 0) R.color.brand_blue else com.google.android.material.R.color.design_default_color_error
                )
            )

            when (task.status) {
                "completed" -> {
                    binding.statusIcon.setImageResource(R.drawable.ic_check_circle)
                    binding.itemContainer.setBackgroundResource(R.drawable.list_item_border_completed)
                    binding.textViewTitle.text = "作业打卡成功"
                }
                "missed" -> {
                    binding.statusIcon.setImageResource(R.drawable.ic_cancel)
                    binding.itemContainer.setBackgroundResource(R.drawable.list_item_border_missed)
                    binding.textViewTitle.text = "忘记打卡 (系统)"
                }
                "incomplete" -> {
                    binding.statusIcon.setImageResource(R.drawable.ic_warning)
                    binding.itemContainer.setBackgroundResource(R.drawable.list_item_border_incomplete)
                    binding.textViewTitle.text = "作业记录不全"
                }
            }
            binding.textViewRedeemed.visibility = if(task.isRedeemed) View.VISIBLE else View.GONE
            
            // --- Handle click listeners ---

            // 1. Set click listener for the entire item to view photo
            if (task.photoPath != null) {
                itemView.setOnClickListener { onPhotoClicked(task) }
            } else {
                itemView.setOnClickListener(null)
            }

            // 2. Set click listener for the specific "mark incomplete" button
            val isActionable = isParentMode && task.status == "completed" && !task.isRedeemed
            if (isActionable) {
                binding.buttonMarkIncomplete.visibility = View.VISIBLE
                binding.buttonMarkIncomplete.setOnClickListener { 
                    onMarkIncompleteClicked(task) 
                }
            } else {
                binding.buttonMarkIncomplete.visibility = View.GONE
                binding.buttonMarkIncomplete.setOnClickListener(null) // Important to remove old listener
            }
        }
    }
}

class TaskDiffCallback : DiffUtil.ItemCallback<Task>() {
    override fun areItemsTheSame(oldItem: Task, newItem: Task): Boolean = oldItem.id == newItem.id
    override fun areContentsTheSame(oldItem: Task, newItem: Task): Boolean = oldItem == newItem
}