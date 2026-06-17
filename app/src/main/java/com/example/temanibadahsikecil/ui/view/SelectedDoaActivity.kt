package com.example.temanibadahsikecil.ui.view

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.example.temanibadahsikecil.R
import com.example.temanibadahsikecil.data.model.DoaModel
import com.example.temanibadahsikecil.databinding.SelectedDoaBinding
import com.example.temanibadahsikecil.ui.adapter.WhisperLib
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class SelectedDoaActivity : AppCompatActivity() {

    private lateinit var binding: SelectedDoaBinding
    private var dataDoa: DoaModel? = null

    @SuppressLint("Recycle")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = SelectedDoaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Ambil data Doa dari Intent sebelumnya
        dataDoa = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra("EXTRA_DOA", DoaModel::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra("EXTRA_DOA")
        }

        // Tampilkan data ke UI
        dataDoa?.let { doa ->
            binding.textView.text = doa.title
            binding.tvArabic.text = doa.arabicText
            binding.tvLatin.text = doa.indoText
            binding.tvTranslate.text = doa.translate

            val imageResId = resources.getIdentifier(
                doa.imgSource,
                "drawable",
                packageName
            )

            if (imageResId != 0) {
                binding.imgItem.setImageResource(imageResId)
            } else {
                binding.imgItem.setImageResource(R.drawable.ic_launcher_background)
            }

            binding.btnBack.setOnClickListener {
                val intent = Intent(this, MenuDoaActivity::class.java)
                startActivity(intent)
            }

            val btnUji = findViewById<AppCompatButton>(R.id.btnUji)

            btnUji.setOnClickListener{
                val intent = Intent(this, RecordDoaActivity::class.java)
                intent.putExtra("EXTRA_DOA", dataDoa) // Bawa data doa ke ruang ujian
                startActivity(intent)
            }
        }

//    private fun onStopButtonPressed() {
//        val audioFile = recorder.stopRecording()
//
//        Log.d("App", "Rekaman selesai, mulai transkripsi...")
//
//        // --- JALANKAN DI BACKGROUND AGAR TIDAK CRASH ---
//        Thread {
//            if (whisperContext != 0L) {
//                // 1. Eksekusi JNI Whisper (Butuh ~9 detik)
//                val hasilRekamanAI = whisperLib.fullTranscribe(whisperContext, 4, audioFile)
//
//                // 2. Balikkan ke UI Thread untuk pindah halaman
//                runOnUiThread {
//                    Log.d("HASIL_DOA", "Teks Doa: $hasilRekamanAI")
//
//                    // 3. JEMBATAN INTENT: Lompat ke layar CorrectionResultActivity
//                    val intent = Intent(this@SelectedDoaActivity, CorrectionResultActivity::class.java).apply {
//                        putExtra("HASIL_REKAMAN_AI", hasilRekamanAI)
//                        putExtra("DATA_DOA_UTUH", dataDoa)
//                    }
//
//                    startActivity(intent)
//
//                    // Jangan lupa hapus file rekaman sementara agar memori HP anak tidak penuh
//                    // recorder.deleteCache() // Aktifkan jika fungsi ini sudah ada di AudioRecorderHelper
//                }
//            }
//        }.start()
//    }
    }
}
