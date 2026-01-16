package com.example.homeword

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.homeword.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 检查是否已保存用户名
        val sharedPref = getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", null)

        if (username != null) {
            // 如果存在用户名，直接跳转到主界面
            goToMainActivity()
            return // 提前结束onCreate，防止显示登录界面
        }

        // 如果不存在用户名，才显示登录界面
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.buttonEnter.setOnClickListener {
            val enteredUsername = binding.editTextUsername.text.toString()
            if (enteredUsername.isNotEmpty()) {
                // 保存用户名
                with(sharedPref.edit()) {
                    putString("username", enteredUsername)
                    apply()
                }
                // 跳转到主界面
                goToMainActivity()
            } else {
                Toast.makeText(this, "用户名不能为空！", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun goToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish() // 关闭当前页面，防止用户返回
    }
}