package com.example.temanibadahsikecil.ui.adapter

class WhisperLib {

    companion object {
        init {
            // Memuat library "libwhisper.so" yang sudah kita rakit dengan CMake tadi
            System.loadLibrary("whisper")
        }
    }

    /**
     * Menginisialisasi model Whisper.
     * @param modelPath Path ke file model (.bin) di dalam folder assets atau internal storage.
     * @return Pointer (Long) ke context Whisper yang akan digunakan untuk transkripsi.
     */
    external fun initContext(modelPath: String): Long

    /**
     * Melakukan transkripsi audio.
     * @param context Pointer context yang didapat dari initContext.
     * @param audioData Array audio dalam format Float (PCM 16kHz).
     * @return Teks hasil transkripsi yang nantinya akan diproses oleh Algoritma Koreksi.
     */
    external fun fullTranscribe(context: Long, numThreads: Int, audioData: FloatArray): String

    /**
     * Membebaskan memori context setelah selesai digunakan.
     * Sangat penting agar aplikasi tidak memakan banyak RAM.
     */
    external fun freeContext(context: Long)
}