package com.example.temanibadahsikecil.ui.view

import AudioRecorderHelper
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.MotionEvent
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.example.temanibadahsikecil.R
import com.example.temanibadahsikecil.data.model.DoaModel
import com.example.temanibadahsikecil.databinding.RecordDoaBinding
import com.example.temanibadahsikecil.ui.adapter.WhisperLib
import java.io.File
import java.io.FileOutputStream

class RecordDoaActivity : AppCompatActivity(){

    private lateinit var binding: RecordDoaBinding
    private val recorder = AudioRecorderHelper(this)

    private var whisperContext: Long = 0L
    private val whisperLib = WhisperLib()


    // JADIKAN VARIABEL GLOBAL: Agar bisa diakses saat pindah halaman
    private var targetDoaText: String = ""
    private var dataDoa: DoaModel? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = RecordDoaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val tvJudulUjian = findViewById<TextView>(R.id.tvJudulUjian)
        val btnRec = findViewById<ImageButton>(R.id.btnRec)

        // Ambil data Doa dari Intent sebelumnya
        dataDoa = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra("EXTRA_DOA", DoaModel::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra("EXTRA_DOA")
        }

        tvJudulUjian.text = "Tes: ${dataDoa?.title ?:"Doa"}"

        val modelPath = copyAssetToInternalStorage("ggml-model-tiny-augmented2.bin")
        whisperContext = whisperLib.initContext(modelPath)
        if (whisperContext != 0L) {
            Log.d("WHISPER_CHECK", "AI Siap Mendengar di Halaman Doa! Pointer: $whisperContext")
        }

        dataDoa?.let { doa ->
            targetDoaText = doa.arabicText
        }

        val scaleDown = ObjectAnimator.ofPropertyValuesHolder(
            btnRec,
            PropertyValuesHolder.ofFloat("scaleX", 1.3f),
            PropertyValuesHolder.ofFloat("scaleY", 1.3f)
        ).apply {
            duration = 500
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
        }

        btnRec.setOnTouchListener { view, event ->
            when (event.action){
                MotionEvent.ACTION_DOWN -> {
                    if (checkPermission()) {
                        onRecordButtonPressed()
                        Toast.makeText(this, "Mulai Merekam...", Toast.LENGTH_SHORT).show()

                        scaleDown.start()
                        view.isPressed = true
                    } else {
                        requestPermission()
                    }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    onStopButtonPressed()
                    Toast.makeText(this, "Sedang Mengevaluasi...", Toast.LENGTH_LONG).show() // Ubah pesan agar anak sabar menunggu

                    scaleDown.cancel()
                    view.scaleX = 1.0f
                    view.scaleY = 1.0f
                    view.isPressed = false

                    true
                }
                else -> false
            }
        }

        binding.btnBack.setOnClickListener { finish() }
    }

    private fun copyAssetToInternalStorage(fileName: String): String {
        val file = File(filesDir, fileName)
        if (!file.exists()) {
            assets.open(fileName).use { inputStream ->
                FileOutputStream(file).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
        }
        return file.absolutePath
    }

    override fun onDestroy() {
        super.onDestroy()
        if (whisperContext != 0L) {
            whisperLib.freeContext(whisperContext)
            Log.d("WHISPER_CHECK", "AI Beristirahat. Memori dibebaskan.")
        }
    }

    private fun onRecordButtonPressed(){
        recorder.startRecording()
        Log.d("App", "Mulai merekam...")
    }

    private fun onStopButtonPressed() {
        val namaDoa = dataDoa?.title ?: "Doa"
        val audioFile = recorder.stopRecording(namaDoa)

        Log.d("App", "Rekaman selesai, mulai transkripsi...")

        // --- JALANKAN DI BACKGROUND AGAR TIDAK CRASH ---
        Thread {
            if (whisperContext != 0L) {
                // 1. Eksekusi JNI Whisper (Butuh ~9 detik)
                val hasilRekamanAI = whisperLib.fullTranscribe(whisperContext, 4, audioFile)

                // 2. Balikkan ke UI Thread untuk pindah halaman
                runOnUiThread {
                    Log.d("HASIL_DOA", "Teks Doa: $hasilRekamanAI")

                    // 3. JEMBATAN INTENT: Lompat ke layar CorrectionResultActivity
                    val intent = Intent(this@RecordDoaActivity, CorrectionResultActivity::class.java).apply {
                        putExtra("HASIL_REKAMAN_AI", hasilRekamanAI)
                        putExtra("DATA_DOA_UTUH", dataDoa)
                    }

                    startActivity(intent)

                    // Catatan: Jika ingin menghapus cache asli, pastikan file sudah di-copy
                    // recorder.deleteCache()
                }
            }
        }.start()
    }

    private fun checkPermission(): Boolean {
        val permission = android.Manifest.permission.RECORD_AUDIO
        val result = androidx.core.content.ContextCompat.checkSelfPermission(this, permission)
        return result == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    private fun requestPermission() {
        androidx.core.app.ActivityCompat.requestPermissions(
            this,
            arrayOf(android.Manifest.permission.RECORD_AUDIO),
            200
        )
    }
}