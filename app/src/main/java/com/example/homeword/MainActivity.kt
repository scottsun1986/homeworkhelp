package com.example.homeword

import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.asLiveData
import com.example.homeword.databinding.ActivityMainBinding
import kotlinx.coroutines.flow.combine
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var isParentMode = false
    
    private lateinit var taskDao: TaskDao
    private lateinit var goalDao: GoalDao

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // REMOVED: enableEdgeToEdge() - This was causing the issue.
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val database = AppDatabase.getDatabase(this)
        taskDao = database.taskDao()
        goalDao = database.goalDao()
        
        val sharedPref = getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "我的")
        binding.textViewTitle.text = "${username}的作业小管家"

        if (savedInstanceState == null) {
            replaceFragment(DailyFragment())
        }

        binding.bottomNavView.setOnItemSelectedListener {
            when (it.itemId) {
                R.id.navigation_daily -> replaceFragment(DailyFragment())
                R.id.navigation_goals -> replaceFragment(GoalsFragment())
                R.id.navigation_wallet -> replaceFragment(WalletFragment())
                else -> {}
            }
            true
        }

        binding.buttonParentMode.setOnClickListener {
            isParentMode = !isParentMode
            updateParentMode()
        }
        
        observeHeaderStats()
    }
    
    private fun observeHeaderStats() {
        val combinedFlow = taskDao.getAllTasks().combine(goalDao.getAllGoals()) { tasks, goals ->
            var unredeemed = 0.0
            tasks.forEach { if (!it.isRedeemed) unredeemed += it.reward }
            goals.forEach { if (it.isCompleted && !it.isRedeemed) unredeemed += it.reward }
            
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val sortedTasks = tasks.sortedByDescending { it.date }
            val todayTask = sortedTasks.firstOrNull { it.date == todayStr }

            val streak = if(todayTask != null && todayTask.status == "completed"){
                todayTask.streak
            } else {
                val yesterdayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(getYesterday())
                val yesterdayTask = sortedTasks.firstOrNull { it.date == yesterdayStr }
                if(yesterdayTask != null && yesterdayTask.status == "completed") yesterdayTask.streak else 0
            }
            
            Pair(unredeemed, streak)
        }
        
        combinedFlow.asLiveData().observe(this) { (unredeemed, streak) ->
            binding.textViewUnredeemedHeader.text = "¥ $unredeemed"
            binding.textViewStreakHeader.text = "$streak 天"
        }
    }
    
    private fun getYesterday(): Date {
        return Calendar.getInstance().apply { add(Calendar.DATE, -1) }.time
    }
    
    private fun updateParentMode() {
        binding.buttonParentMode.isActivated = isParentMode
        
        val currentFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
        when (currentFragment) {
            is DailyFragment -> currentFragment.setParentMode(isParentMode)
            is GoalsFragment -> currentFragment.setParentMode(isParentMode)
            is WalletFragment -> currentFragment.setParentMode(isParentMode)
        }
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.nav_host_fragment, fragment)
            .runOnCommit {
                updateParentMode()
            }
            .commit()
    }
}