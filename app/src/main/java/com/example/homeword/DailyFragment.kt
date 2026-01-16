package com.example.homeword

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.asLiveData
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.homeword.databinding.FragmentDailyBinding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

class DailyFragment : Fragment() {

    private var _binding: FragmentDailyBinding? = null
    private val binding get() = _binding!!
    private lateinit var taskDao: TaskDao
    private lateinit var taskAdapter: TaskAdapter
    private var isParentMode: Boolean = false
    private var latestTmpUri: Uri? = null

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                launchCamera()
            } else {
                Toast.makeText(requireContext(), "相机权限被拒绝", Toast.LENGTH_SHORT).show()
            }
        }

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { isSuccess ->
        if (isSuccess) {
            latestTmpUri?.let { uri ->
                handlePhotoTaken(uri.toString())
            }
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDailyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        taskDao = AppDatabase.getDatabase(requireContext()).taskDao()
        setupRecyclerView()
        
        lifecycleScope.launch {
            checkForMissedDays()
        }

        taskDao.getAllTasks().asLiveData().observe(viewLifecycleOwner) { tasks ->
            tasks?.let {
                taskAdapter.submitList(it.sortedByDescending { task -> task.date })
                updateTodayCard(it)
            }
        }

        binding.buttonCheckIn.setOnClickListener {
            checkCameraPermissionAndLaunch()
        }
    }
    
    private fun checkCameraPermissionAndLaunch() {
        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> {
                launchCamera()
            }
            shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) -> {
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
            else -> {
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }
    
    private fun launchCamera() {
        lifecycleScope.launch {
            val file = File.createTempFile("temp_image", ".jpg", requireContext().cacheDir)
            latestTmpUri = FileProvider.getUriForFile(requireContext(), "${requireContext().packageName}.provider", file)
            takePictureLauncher.launch(latestTmpUri)
        }
    }

    private fun handlePhotoTaken(photoPath: String) {
         lifecycleScope.launch {
            val todayStr = formatDate(Date())
            val allTasks = taskDao.getAllTasks().first()
            if (allTasks.any { it.date == todayStr }) return@launch

            val yesterdayStr = formatDate(getYesterday())
            val yesterdayTask = allTasks.find { it.date == yesterdayStr }
            
            val prevStreak = if (yesterdayTask?.status == "completed") yesterdayTask.streak else 0
            val newStreak = prevStreak + 1
            val reward = RewardUtil.getBaseReward(prevStreak).toDouble()

            val newTask = Task(
                date = todayStr,
                description = "完成日常作业",
                status = "completed",
                streak = newStreak,
                reward = reward,
                isRedeemed = false,
                photoPath = photoPath
            )
            taskDao.insert(newTask)
        }
    }

    private fun handlePhotoClicked(task: Task) {
        val intent = Intent(requireContext(), PhotoViewActivity::class.java).apply {
            putExtra("photo_uri", task.photoPath)
            putExtra("date", task.date) // Pass the date
        }
        startActivity(intent)
    }
    
    private suspend fun checkForMissedDays() {
        val allTasks = taskDao.getAllTasks().first()
        if (allTasks.isEmpty()) return

        val sortedTasks = allTasks.sortedBy { it.date }
        val oldestTaskDateStr = sortedTasks.first().date
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val oldestTaskDate = sdf.parse(oldestTaskDateStr) ?: return

        val calendar = Calendar.getInstance()
        calendar.time = oldestTaskDate
        
        val yesterdayCalendar = Calendar.getInstance()
        yesterdayCalendar.add(Calendar.DATE, -1)

        while (calendar.time.before(yesterdayCalendar.time)) {
            calendar.add(Calendar.DATE, 1)
            
            val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
            if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) {
                continue
            }
            
            val dateStr = formatDate(calendar.time)
            val exists = allTasks.any { it.date == dateStr }

            if (!exists) {
                val penalty = RewardUtil.getBaseReward(0) * 3.0
                val missedTask = Task(
                    date = dateStr,
                    description = "忘记打卡",
                    status = "missed",
                    streak = 0,
                    reward = -penalty,
                    isRedeemed = false,
                    photoPath = null
                )
                taskDao.insert(missedTask)
            }
        }
    }
    
    private fun handleIncompleteMark(task: Task) {
        lifecycleScope.launch {
            val penalty = abs(task.reward) * 3
            val updatedTask = task.copy(
                status = "incomplete",
                reward = -penalty,
                streak = 0 
            )
            taskDao.update(updatedTask)
        }
    }

    fun setParentMode(isParent: Boolean) {
        isParentMode = isParent
        if(::taskAdapter.isInitialized) {
            taskAdapter.setParentMode(isParent)
        }
    }

    private fun updateTodayCard(tasks: List<Task>) {
        val todayStr = formatDate(Date())
        binding.textViewTodayDate.text = todayStr
        
        val todayTask = tasks.find { it.date == todayStr }

        if (todayTask != null) {
            binding.layoutCheckedIn.visibility = View.VISIBLE
            binding.layoutNotCheckedIn.visibility = View.GONE
        } else {
            binding.layoutCheckedIn.visibility = View.GONE
            binding.layoutNotCheckedIn.visibility = View.VISIBLE
            lifecycleScope.launch {
                val yesterdayStr = formatDate(getYesterday())
                val yesterdayTask = tasks.find { it.date == yesterdayStr }
                val prevStreak = if (yesterdayTask?.status == "completed") yesterdayTask.streak else 0
                val reward = RewardUtil.getBaseReward(prevStreak)
                binding.textViewTodayReward.text = "+$reward 元"
            }
        }
    }

    private fun setupRecyclerView() {
        taskAdapter = TaskAdapter(
            onMarkIncompleteClicked = { task -> handleIncompleteMark(task) },
            onPhotoClicked = { task -> handlePhotoClicked(task) }
        )
        binding.recyclerViewTasks.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = taskAdapter
        }
    }

    private fun formatDate(date: Date): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(date)
    private fun getYesterday(): Date {
        return Calendar.getInstance().apply { add(Calendar.DATE, -1) }.time
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}