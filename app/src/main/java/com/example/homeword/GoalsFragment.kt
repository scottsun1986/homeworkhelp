package com.example.homeword

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.asLiveData
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.homeword.databinding.FragmentGoalsBinding
import kotlinx.coroutines.launch

class GoalsFragment : Fragment() {

    private var _binding: FragmentGoalsBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var goalDao: GoalDao
    private lateinit var goalAdapter: GoalAdapter
    
    private var isParentMode: Boolean = false 
    private val instructionPrefs by lazy {
        requireActivity().getSharedPreferences("goal_instructions", Context.MODE_PRIVATE)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGoalsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        goalDao = AppDatabase.getDatabase(requireContext()).goalDao()
        
        setupRecyclerView()
        loadInstructions()

        goalDao.getAllGoals().asLiveData().observe(viewLifecycleOwner) { goals ->
            goals?.let { goalAdapter.submitList(it) }
        }

        binding.buttonAddGoal.setOnClickListener {
            addGoal()
        }
    }
    
    fun setParentMode(isParent: Boolean) {
        isParentMode = isParent
        if (::goalAdapter.isInitialized) {
            goalAdapter.setParentMode(isParent)
        }
        updateInstructionView()
    }
    
    private fun loadInstructions() {
        val instructions = instructionPrefs.getString("instructions", "完成以下事情可以获得奖励：\n1. 考试取得好成绩\n2. 帮助做家务")
        binding.textViewInstructions.text = instructions
        binding.editTextInstructions.setText(instructions)
    }
    
    private fun saveInstructions() {
        val newInstructions = binding.editTextInstructions.text.toString()
        instructionPrefs.edit().putString("instructions", newInstructions).apply()
        binding.textViewInstructions.text = newInstructions
    }
    
    private fun updateInstructionView() {
        if (isParentMode) {
            binding.textViewInstructions.visibility = View.GONE
            binding.editTextInstructions.visibility = View.VISIBLE
        } else {
            // When turning parent mode off, save any changes
            saveInstructions()
            binding.textViewInstructions.visibility = View.VISIBLE
            binding.editTextInstructions.visibility = View.GONE
        }
    }

    private fun setupRecyclerView() {
        goalAdapter = GoalAdapter(
            onCompletionChanged = { goal ->
                lifecycleScope.launch { goalDao.update(goal) }
            },
            onDeleteClicked = { goal ->
                lifecycleScope.launch { goalDao.delete(goal) }
            },
            onNotesChanged = { goal, notes ->
                lifecycleScope.launch { goalDao.update(goal.copy(notes = notes)) }
            }
        )
        binding.recyclerViewGoals.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = goalAdapter
        }
    }

    private fun addGoal() {
        val title = binding.editTextGoalTitle.text.toString()
        val rewardStr = binding.editTextGoalReward.text.toString()

        if (title.isEmpty() || rewardStr.isEmpty()) {
            Toast.makeText(requireContext(), "请填写所有字段", Toast.LENGTH_SHORT).show()
            return
        }
        
        val reward = rewardStr.toDoubleOrNull()
        if (reward == null || reward <= 0) {
            Toast.makeText(requireContext(), "请输入有效的奖励金额", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            goalDao.insert(Goal(title = title, reward = reward))
            binding.editTextGoalTitle.text.clear()
            binding.editTextGoalReward.text.clear()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}