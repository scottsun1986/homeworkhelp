package com.example.homeword

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.asLiveData
import androidx.lifecycle.lifecycleScope
import com.example.homeword.databinding.FragmentWalletBinding
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class WalletFragment : Fragment() {

    private var _binding: FragmentWalletBinding? = null
    private val binding get() = _binding!!

    private lateinit var taskDao: TaskDao
    private lateinit var goalDao: GoalDao
    
    private var isParentMode: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWalletBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val database = AppDatabase.getDatabase(requireContext())
        taskDao = database.taskDao()
        goalDao = database.goalDao()

        // Combine flows from both tasks and goals to calculate wallet stats
        val combinedFlow = taskDao.getAllTasks().combine(goalDao.getAllGoals()) { tasks, goals ->
            calculateStats(tasks, goals)
        }

        combinedFlow.asLiveData().observe(viewLifecycleOwner) { stats ->
            binding.textViewUnredeemedBalance.text = "¥ ${stats.unredeemed}"
            binding.textViewTotalEarned.text = "¥ ${stats.totalEarned}"
            binding.textViewRedeemed.text = "¥ ${stats.redeemed}"
            binding.buttonRedeemAll.isEnabled = stats.unredeemed > 0
        }

        binding.buttonRedeemAll.setOnClickListener {
            lifecycleScope.launch {
                taskDao.redeemAll()
                goalDao.redeemAllCompleted()
            }
        }
    }

    // Public method to be called from MainActivity
    fun setParentMode(isParent: Boolean) {
        isParentMode = isParent
        updateUiForParentMode()
    }
    
    private fun updateUiForParentMode() {
        if (_binding != null) {
             if (isParentMode) {
                binding.buttonRedeemAll.visibility = View.VISIBLE
                binding.textViewChildMessage.visibility = View.GONE
            } else {
                binding.buttonRedeemAll.visibility = View.GONE
                binding.textViewChildMessage.visibility = View.VISIBLE
            }
        }
    }
    
    override fun onResume() {
        super.onResume()
        // Ensure UI is correct when fragment becomes visible
        updateUiForParentMode()
    }

    private fun calculateStats(tasks: List<Task>, goals: List<Goal>): WalletStats {
        var unredeemed = 0.0
        var redeemed = 0.0

        tasks.forEach {
            if (it.isRedeemed) {
                redeemed += it.reward // Now correctly accesses reward property
            } else {
                unredeemed += it.reward // Now correctly accesses reward property
            }
        }
        
        goals.forEach {
            if (it.isCompleted) {
                if (it.isRedeemed) {
                    redeemed += it.reward
                } else {
                    unredeemed += it.reward
                }
            }
        }

        return WalletStats(unredeemed, redeemed, unredeemed + redeemed)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

data class WalletStats(val unredeemed: Double, val redeemed: Double, val totalEarned: Double)
