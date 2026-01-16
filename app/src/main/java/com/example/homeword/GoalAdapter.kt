package com.example.homeword

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.homeword.databinding.ItemGoalBinding

class GoalAdapter(
    private val onCompletionChanged: (Goal) -> Unit,
    private val onDeleteClicked: (Goal) -> Unit,
    private val onNotesChanged: (Goal, String) -> Unit // New listener for notes
) : ListAdapter<Goal, GoalAdapter.GoalViewHolder>(GoalDiffCallback()) {

    private var isParentMode: Boolean = false

    fun setParentMode(isParent: Boolean) {
        isParentMode = isParent
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GoalViewHolder {
        val binding = ItemGoalBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return GoalViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GoalViewHolder, position: Int) {
        val goal = getItem(position)
        holder.bind(goal, isParentMode, onCompletionChanged, onDeleteClicked, onNotesChanged)
    }

    class GoalViewHolder(private val binding: ItemGoalBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(
            goal: Goal,
            isParentMode: Boolean,
            onCompletionChanged: (Goal) -> Unit,
            onDeleteClicked: (Goal) -> Unit,
            onNotesChanged: (Goal, String) -> Unit
        ) {
            binding.textViewTitle.text = goal.title
            binding.textViewReward.text = "+${goal.reward}"
            
            binding.buttonToggleCompletion.isActivated = goal.isCompleted
            binding.textViewStatus.visibility = if(goal.isCompleted) View.VISIBLE else View.GONE
            binding.itemContainer.setBackgroundColor(
                ContextCompat.getColor(itemView.context, if(goal.isCompleted) R.color.brand_slate_50 else R.color.white)
            )

            binding.buttonToggleCompletion.setOnClickListener {
                if (!goal.isCompleted || isParentMode) {
                    onCompletionChanged(goal.copy(isCompleted = !goal.isCompleted))
                }
            }
            
            binding.buttonDelete.visibility = if (isParentMode) View.VISIBLE else View.GONE
            binding.buttonDelete.setOnClickListener { onDeleteClicked(goal) }

            // Handle notes visibility and editing
            if (isParentMode) {
                binding.textViewNotes.visibility = View.GONE
                binding.editTextNotes.visibility = View.VISIBLE
                binding.editTextNotes.setText(goal.notes)
                binding.editTextNotes.setOnEditorActionListener { v, actionId, event ->
                    if (actionId == EditorInfo.IME_ACTION_DONE) {
                        onNotesChanged(goal, v.text.toString())
                        v.clearFocus()
                    }
                    false
                }
            } else {
                binding.editTextNotes.visibility = View.GONE
                if (goal.notes.isNullOrEmpty()) {
                    binding.textViewNotes.visibility = View.GONE
                } else {
                    binding.textViewNotes.visibility = View.VISIBLE
                    binding.textViewNotes.text = goal.notes
                }
            }
        }
    }
}

class GoalDiffCallback : DiffUtil.ItemCallback<Goal>() {
    override fun areItemsTheSame(oldItem: Goal, newItem: Goal): Boolean = oldItem.id == newItem.id
    override fun areContentsTheSame(oldItem: Goal, newItem: Goal): Boolean = oldItem == newItem
}