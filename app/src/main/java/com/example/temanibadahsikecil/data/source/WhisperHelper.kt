package com.example.temanibadahsikecil.data.source

import android.util.Log
object WhisperHelper {

    // Sang Hakim Mad (Versi Ortografis yang Anti-Bug 30 Detik)
    fun isMadSesuaiEjaan(kataTarget: String, kataAI: String): Boolean {
        // Hilangkan harakat agar kita menghitung murni huruf dasar (konsonan + mad)
        val bersihTarget = kataTarget.replace(Regex("[\\u064B-\\u065F]"), "")
        val bersihAI = kataAI.replace(Regex("[\\u064B-\\u065F]"), "")

        // Cegah pembagian dengan nol
        if (bersihTarget.isEmpty()) return true

        val rasioPanjang = bersihAI.length.toDouble() / bersihTarget.length.toDouble()

        Log.d("MAD_EVAL", "Target: $bersihTarget | AI: $bersihAI | Rasio: $rasioPanjang")

        // Jika huruf AI panjangnya sama dengan (1.0) atau lebih dari target, Mad SAH!
        return rasioPanjang >= 1.0
    }
}