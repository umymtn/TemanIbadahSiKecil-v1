package com.example.temanibadahsikecil.ui.view

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.temanibadahsikecil.R
import com.example.temanibadahsikecil.data.model.DoaModel
import com.example.temanibadahsikecil.data.source.WhisperHelper

class CorrectionResultActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.correction_result)

        val tvTranskripsiAnak = findViewById<TextView>(R.id.tvTranskripsiAnak)
        val tvTeksDoaEvaluasi = findViewById<TextView>(R.id.tvTeksDoaEvaluasi)
        val btnUlangi = findViewById<Button>(R.id.btnUlangi)
        val btnNext = findViewById<Button>(R.id.btnNext)

        // Tangkap hasil AI
        val hasilWhisper = intent.getStringExtra("HASIL_REKAMAN_AI") ?: ""

        // Tangkap seluruh data Doa
        val dataDoaUtuh = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra("DATA_DOA_UTUH", DoaModel::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra("DATA_DOA_UTUH")
        }

        // Tampilkan teks langsung ke layar
        tvTranskripsiAnak.text = hasilWhisper

        // Jalankan Evaluasi Multi-Layer
        if (dataDoaUtuh != null) {
            // Tampilkan teks berwarna (Merah/Hijau)
            val teksBerwarna = evaluasiBerdasarkanCheckpoint(hasilWhisper, dataDoaUtuh)
            tvTeksDoaEvaluasi.text = teksBerwarna
            tvTeksDoaEvaluasi.movementMethod = LinkMovementMethod.getInstance()
            tvTeksDoaEvaluasi.highlightColor = Color.TRANSPARENT

            // Hitung Skor Global
            val skorAngka = hitungPersentaseSkor(dataDoaUtuh.arabicText, hasilWhisper)
            val hasilAkhir = dapatkanPredikatDanPesan(skorAngka)

            // Tampilkan Skor ke UI
            val tvSkor = findViewById<TextView>(R.id.tvSkorAkhir)
            val tvPesan = findViewById<TextView>(R.id.tvPesanAkhir)

            tvSkor.text = "${hasilAkhir.skor}% - ${hasilAkhir.predikat}"
            tvPesan.text = hasilAkhir.pesan
        }

        btnUlangi.setOnClickListener {
            tvTranskripsiAnak.text = "Mengulang..."
            tvTeksDoaEvaluasi.text = ""
            tvTeksDoaEvaluasi.clearComposingText()
            finish()
        }
        btnNext.setOnClickListener {
            val intent = Intent(this, MenuDoaActivity::class.java)
            startActivity(intent)
        }
    }

    // FUNGSI MEMASANGKAN KATA
    private fun isKataBerpasangan(kataTarget: String, kataAI: String): Boolean {
        val bersihTarget = kataTarget.replace(Regex("[\\u064B-\\u065F]"), "")
        val bersihAI = kataAI.replace(Regex("[\\u064B-\\u065F]"), "")

        if (bersihTarget == bersihAI) return true
        val minLen = bersihTarget.length.coerceAtMost(bersihAI.length)
        if (minLen == 0) return false

        var matchCount = 0
        for (i in 0 until minLen) {
            if (bersihTarget[i] == bersihAI[i]) matchCount++
        }
        val rasio = matchCount.toDouble() / bersihTarget.length.coerceAtLeast(bersihAI.length)
        return rasio >= 0.5
    }

    // MULTI-LAYER ALIGNMENT & EVALUATION

    private fun evaluasiBerdasarkanCheckpoint(teksWhisperUtuh: String, doaTarget: DoaModel): SpannableStringBuilder {
        val targetText = doaTarget.arabicText
        val spannable = SpannableStringBuilder(targetText)

        val targetWords = targetText.split("\\s+".toRegex()).filter { it.isNotBlank() }
        val actualWords = teksWhisperUtuh.split("\\s+".toRegex()).filter { it.isNotBlank() }

        var aIndex = 0
        var searchIndexUi = 0

        for (tIndex in targetWords.indices) {
            val tWord = targetWords[tIndex]
            val wordStartIndex = targetText.indexOf(tWord, searchIndexUi)
            if (wordStartIndex == -1) continue
            val wordEndIndex = wordStartIndex + tWord.length
            searchIndexUi = wordEndIndex

            var status = "MISSING"
            var pairedActualWord = ""


            // LAYER 1: WORD-LEVEL ALIGNMENT
            if (aIndex < actualWords.size) {
                val aWord = actualWords[aIndex]
                if (tWord == aWord) {
                    status = "CORRECT"
                    pairedActualWord = aWord
                    aIndex++
                } else {
                    val isMirip = isKataBerpasangan(tWord, aWord)
                    if (isMirip) {
                        status = "WRONG_MAKHRAJ"
                        pairedActualWord = aWord
                        aIndex++
                    } else {
                        var isNextTargetMatched = false
                        if (tIndex + 1 < targetWords.size) {
                            if (isKataBerpasangan(targetWords[tIndex + 1], aWord)) isNextTargetMatched = true
                        }
                        if (isNextTargetMatched) {
                            status = "MISSING"
                        } else {
                            status = "WRONG_MAKHRAJ"
                            pairedActualWord = aWord
                            aIndex++
                        }
                    }
                }
            }

            val checkpointsDiKataIni = doaTarget.checkpoints.filter { cp ->
                cp.index in wordStartIndex until wordEndIndex
            }

            var feedbackTitle = ""
            var feedbackPesan = ""

            // LAYER 2 & 3: ORTHOGRAPHY & PROSODY INTEGRATION
            when (status) {
                "MISSING" -> {
                    feedbackTitle = "Kata Terlewat 🔍"
                    feedbackPesan = "Kata ini sepertinya belum terbaca atau terlewat."
                    spannable.setSpan(ForegroundColorSpan(Color.parseColor("#F44336")), wordStartIndex, wordEndIndex, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                "CORRECT", "WRONG_MAKHRAJ" -> {
                    val indexErrorAbsolut = mutableListOf<Int>()
                    var isInsertionError = false

                    // ALGORITMA TWO-POINTER
                    if (status == "WRONG_MAKHRAJ") {
                        var tIdx = 0
                        var aIdx = 0

                        while (tIdx < tWord.length && aIdx < pairedActualWord.length) {
                            val tChar = tWord[tIdx]
                            val aChar = pairedActualWord[aIdx]

                            if (tChar == aChar) {
                                tIdx++
                                aIdx++
                            } else {
                                var foundInTarget = false
                                for (offset in 1..3) {
                                    if (tIdx + offset < tWord.length && tWord[tIdx + offset] == aChar) {
                                        for (i in 0 until offset) indexErrorAbsolut.add(wordStartIndex + tIdx + i)
                                        tIdx += offset
                                        foundInTarget = true
                                        break
                                    }
                                }

                                if (!foundInTarget) {
                                    var foundInActual = false
                                    for (offset in 1..3) {
                                        if (aIdx + offset < pairedActualWord.length && tChar == pairedActualWord[aIdx + offset]) {
                                            aIdx += offset
                                            foundInActual = true
                                            break
                                        }
                                    }

                                    if (!foundInActual) {
                                        indexErrorAbsolut.add(wordStartIndex + tIdx)
                                        tIdx++
                                        aIdx++
                                    }
                                }
                            }
                        }

                        // Menangkap sisa huruf yang terlewat di akhir kata
                        while (tIdx < tWord.length) {
                            indexErrorAbsolut.add(wordStartIndex + tIdx)
                            tIdx++
                        }

                        // Menangkap kelebihan huruf dari bacaan anak
                        while (aIdx < pairedActualWord.length) {
                            // menandai di posisi terakhir kata target
                            val safeIndex = (wordStartIndex + tWord.length - 1).coerceAtLeast(wordStartIndex)
                            indexErrorAbsolut.add(safeIndex)
                            isInsertionError = true
                            aIdx++
                        }
                    }

                    var isCheckpointTertabrak = false
                    val kumpulanFeedback = StringBuilder()
                    val indexMerah = mutableListOf<Int>() // Menyimpan titik akurat yang harus merah

                    // EVALUASI CHECKPOINT (Makhraj & Mad)
                    for (cp in checkpointsDiKataIni) {
                        val hitBoxStart = wordStartIndex.coerceAtLeast(cp.index - 1)
                        val hitBoxEnd = wordEndIndex.coerceAtMost(cp.index + cp.huruf.length + 1)

                        // Ambil error yang BENAR-BENAR JATUH di area Hitbox
                        val errorsInHitbox = indexErrorAbsolut.filter { it in hitBoxStart..hitBoxEnd }
                        val isHurufSalah = errorsInHitbox.isNotEmpty()

                        var isDurasiKurang = false
                        if (!isHurufSalah && cp.tipe.lowercase() == "mad") {
                            if (!WhisperHelper.isMadSesuaiEjaan(tWord, pairedActualWord)) {
                                isDurasiKurang = true
                            }
                        }

                        if (isHurufSalah || isDurasiKurang) {
                            isCheckpointTertabrak = true

                            // MASUKKAN KOORDINAT ERROR KE DAFTAR MERAH
                            if (isHurufSalah) {
                                indexMerah.addAll(errorsInHitbox) // Warnai persis di huruf yang salah
                            } else {
                                for (i in cp.index until (cp.index + cp.huruf.length)) indexMerah.add(i)
                            }

                            val pesanPeringatan = if (isDurasiKurang) {
                                "Bacaan ini kurang panjang (Mad). Yuk, tahan lebih lama suaranya!"
                            } else {
                                cp.feedback
                            }
                            kumpulanFeedback.append("• [${cp.tipe.uppercase()}]: $pesanPeringatan\n")
                        }
                    }

                    if (indexErrorAbsolut.isNotEmpty() || isCheckpointTertabrak) {
                        // Memberi Dasar Hijau untuk seluruh kata
                        spannable.setSpan(ForegroundColorSpan(Color.parseColor("#4CAF50")), wordStartIndex, wordEndIndex, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)

                        // Gabungkan semua titik error (baik dari deteksi makhraj umum maupun dari checkpoint/Mad)
                        val semuaTitikMerah = mutableSetOf<Int>()
                        semuaTitikMerah.addAll(indexErrorAbsolut)
                        semuaTitikMerah.addAll(indexMerah)

                        // Timpa Merah pekat untuk SEMUA kesalahan
                        for (idx in semuaTitikMerah) {
                            if (idx < targetText.length) {
                                spannable.setSpan(ForegroundColorSpan(Color.parseColor("#F44336")), idx, idx + 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                            }
                        }

                        // Set Feedback
                        if (isCheckpointTertabrak) {
                            feedbackTitle = "Koreksi Makhraj / Mad 🔍"
                            feedbackPesan = kumpulanFeedback.toString().trim()
                        } else {
                            feedbackTitle = "Koreksi Pelafalan 🔍"

                            feedbackPesan = when {
                                isInsertionError -> "Bacaan pada kata ini sedikit kepanjangan. Coba dibaca lebih pas ya."
                                else -> "Ada sebagian huruf atau harakat yang belum tepat."
                            }
                        }
                    } else {
                        // Lulus Tanpa Kesalahan
                        feedbackTitle = "Hebat! ✨"
                        feedbackPesan = "Pelafalan kata ini sudah terucap dengan baik dan jelas!"
                        spannable.setSpan(ForegroundColorSpan(Color.parseColor("#4CAF50")), wordStartIndex, wordEndIndex, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                }
            }

            // CLICKABLE SPAN UNTUK MEMUNCULKAN POP-UP FEEDBACK
            val clickableSpan = object : ClickableSpan() {
                override fun onClick(widget: View) { tampilkanPopUpFeedback(feedbackTitle, feedbackPesan) }
                override fun updateDrawState(ds: TextPaint) { ds.isUnderlineText = false; ds.isFakeBoldText = true }
            }
            spannable.setSpan(clickableSpan, wordStartIndex, wordEndIndex, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return spannable
    }

    // FITUR SKORING: LEVENSHTEIN DISTANCE & RUBRIK PENILAIAN

    private fun hitungLevenshteinDistance(s1: String, s2: String): Int {
        val dp = Array(s1.length + 1) { IntArray(s2.length + 1) }
        for (i in 0..s1.length) dp[i][0] = i
        for (j in 0..s2.length) dp[0][j] = j

        for (i in 1..s1.length) {
            for (j in 1..s2.length) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,       // Deletion (Penghapusan)
                    dp[i][j - 1] + 1,       // Insertion (Penyisipan)
                    dp[i - 1][j - 1] + cost // Substitution (Penggantian)
                )
            }
        }
        return dp[s1.length][s2.length]
    }

    private fun hitungPersentaseSkor(target: String, aktual: String): Int {
        // Bersihkan spasi berlebih agar kalkulasi adil
        val tBersih = target.replace(Regex("\\s+"), " ").trim()
        val aBersih = aktual.replace(Regex("\\s+"), " ").trim()

        val maxLength = Math.max(tBersih.length, aBersih.length)
        if (maxLength == 0) return 0 // Mencegah error bagi nol

        val distance = hitungLevenshteinDistance(tBersih, aBersih)
        val similarity = (1.0 - (distance.toDouble() / maxLength)) * 100

        // Dibulatkan dan dipastikan nilainya 0 - 100
        return Math.round(similarity).toInt().coerceIn(0, 100)
    }

    private fun tampilkanPopUpFeedback(judul: String, pesan: String) {
        AlertDialog.Builder(this)
            .setTitle(judul)
            .setMessage(pesan)
            .setPositiveButton("OK, Paham!") { dialog, _ ->
                dialog.dismiss()
            }
            .setCancelable(true)
            .show()
    }

    data class HasilEvaluasiAkhir(val skor: Int, val predikat: String, val pesan: String)

    private fun dapatkanPredikatDanPesan(skor: Int): HasilEvaluasiAkhir {
        return when (skor) {
            in 90..100 -> HasilEvaluasiAkhir(skor, "Mumtaz", "MasyaAllaah, hebat! Bacaan doamu sudah sangat jelas dan tepat. Bintang lima buat kamu!")
            in 80..89 -> HasilEvaluasiAkhir(skor, "Jayyid", "Alhamdulillah, sudah bagus! Yuk perbaiki sedikit lagi pelafalannya supaya makin sempurna.")
            in 65..79 -> HasilEvaluasiAkhir(skor, "Maqbul", "Semangatmu luar biasa! Coba kita baca lagi pelan-pelan supaya doanya makin pas ya!")
            else -> HasilEvaluasiAkhir(skor, "Perlu Bimbingan", "Ups, suaramu masih kurang jelas nih. Jangan menyerah, yuk tarik napas dan rekam sekali lagi!")
        }
    }
}