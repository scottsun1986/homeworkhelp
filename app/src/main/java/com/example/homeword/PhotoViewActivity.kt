package com.example.homeword

import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.homeword.databinding.ActivityPhotoViewBinding

class PhotoViewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPhotoViewBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPhotoViewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val photoUriString = intent.getStringExtra("photo_uri")
        val dateString = intent.getStringExtra("date")

        if (photoUriString != null) {
            binding.imageView.setImageURI(Uri.parse(photoUriString))
        }
        
        binding.textViewDateTitle.text = "打卡记录：$dateString"

        binding.imageView.setOnClickListener {
            finish()
        }
    }
}