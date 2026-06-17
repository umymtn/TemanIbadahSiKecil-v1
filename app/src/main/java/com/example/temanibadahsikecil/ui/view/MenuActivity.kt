package com.example.temanibadahsikecil.ui.view

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.temanibadahsikecil.R
import com.example.temanibadahsikecil.databinding.MenuBinding

class MenuActivity : AppCompatActivity() {

    private lateinit var binding: MenuBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = MenuBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val btnMulai = findViewById<AppCompatButton>(R.id.btnMulai)

        btnMulai.setOnClickListener{
            val nextToMenuDoa = Intent(this, MenuDoaActivity::class.java)
            startActivity((nextToMenuDoa))
        }
    }
}