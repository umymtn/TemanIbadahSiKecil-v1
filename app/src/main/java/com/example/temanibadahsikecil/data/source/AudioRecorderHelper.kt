import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Environment
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AudioRecorderHelper(private val context: Context) {

    private var recorder: AudioRecord? = null
    private var isRecording = false
    private var recordingThread: Thread? = null

    private val audioDataList = mutableListOf<Float>()

    // Konfigurasi WAJIB untuk Whisper
    private val SAMPLE_RATE = 16000
    private val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
    private val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    private val BUFFER_SIZE = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)

    @SuppressLint("MissingPermission") // Pastikan izin sudah dicek di Activity
    fun startRecording() {
        try {
            audioDataList.clear()
            recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                BUFFER_SIZE
            )

            if (recorder?.state != AudioRecord.STATE_INITIALIZED) {
                Log.e("AudioRecorder", "Gagal inisialisasi AudioRecord")
                return
            }

            recorder?.startRecording()
            isRecording = true

            // Jalankan di thread terpisah biar UI gak macet
            recordingThread = Thread {
                val buffer = ShortArray(BUFFER_SIZE / 2)
                while (isRecording) {
                    val read = recorder?.read(buffer, 0, buffer.size) ?: 0
                    if (read > 0) {
                        // KONVERSI: PCM 16-bit (Short) ke Float (-1.0f sampai 1.0f)
                        for (i in 0 until read) {
                            audioDataList.add(buffer[i] / 32768.0f)
                        }
                    }
                }
            }
            recordingThread?.start()

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Tambahkan parameter doaName agar nama filenya rapi
    fun stopRecording(doaName: String = "Doa"): FloatArray {
        // Matikan rekaman
        if (recorder != null) {
            isRecording = false
            try {
                recorder?.stop()
                recorder?.release()
                recordingThread?.join() // Tunggu thread selesai mengumpulkan suara
            } catch (e: Exception) {
                e.printStackTrace()
            }
            recorder = null
        }

        val floatData = audioDataList.toFloatArray()

        // 🔥 SIMPAN KE PENYIMPANAN INTERNAL SEBAGAI FILE WAV 🔥
        writeAudioDataToInternalStorage(floatData, doaName)

        return floatData
    }

    // Fungsi pembuat file WAV mandiri
    private fun writeAudioDataToInternalStorage(audioData: FloatArray, doaName: String) {
        try {
            if (audioData.isEmpty()) return

            val channels = 1
            val bitsPerSample = 16

            // 1. Ubah FloatArray kembali menjadi data mentah PCM (ByteArray)
            val byteData = ByteArray(audioData.size * 2)
            for (i in audioData.indices) {
                var sample = (audioData[i] * 32767.0f).toInt()
                if (sample > 32767) sample = 32767
                if (sample < -32768) sample = -32768

                byteData[i * 2] = (sample and 0xFF).toByte()
                byteData[i * 2 + 1] = (sample shr 8).toByte()
            }

            // 2. Buat nama file unik (Contoh: 20260422_153000_Doa_Tidur.wav)
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val cleanName = doaName.replace(" ", "_").replace("/", "_")
            val fileName = "${timeStamp}_${cleanName}.wav"

            // 3. Simpan di folder Music bawaan aplikasi (Aman & Permanen)
//            val destFolder = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
            val destFolder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (destFolder != null) {
                if (!destFolder.exists()) destFolder.mkdirs()
                val destFile = File(destFolder, fileName)

                // 4. Jahit Header WAV 44-Byte dan simpan ke memori
                FileOutputStream(destFile).use { out ->
                    val totalDataLen = byteData.size + 36
                    val totalAudioLen = byteData.size
                    val header = ByteArray(44)

                    header[0] = 'R'.code.toByte(); header[1] = 'I'.code.toByte()
                    header[2] = 'F'.code.toByte(); header[3] = 'F'.code.toByte()
                    header[4] = (totalDataLen and 0xff).toByte(); header[5] = ((totalDataLen shr 8) and 0xff).toByte()
                    header[6] = ((totalDataLen shr 16) and 0xff).toByte(); header[7] = ((totalDataLen shr 24) and 0xff).toByte()
                    header[8] = 'W'.code.toByte(); header[9] = 'A'.code.toByte()
                    header[10] = 'V'.code.toByte(); header[11] = 'E'.code.toByte()
                    header[12] = 'f'.code.toByte(); header[13] = 'm'.code.toByte()
                    header[14] = 't'.code.toByte(); header[15] = ' '.code.toByte()
                    header[16] = 16; header[17] = 0; header[18] = 0; header[19] = 0
                    header[20] = 1; header[21] = 0
                    header[22] = channels.toByte(); header[23] = 0
                    header[24] = (SAMPLE_RATE and 0xff).toByte(); header[25] = ((SAMPLE_RATE shr 8) and 0xff).toByte()
                    header[26] = ((SAMPLE_RATE shr 16) and 0xff).toByte(); header[27] = ((SAMPLE_RATE shr 24) and 0xff).toByte()
                    val byteRate = SAMPLE_RATE * channels * bitsPerSample / 8
                    header[28] = (byteRate and 0xff).toByte(); header[29] = ((byteRate shr 8) and 0xff).toByte()
                    header[30] = ((byteRate shr 16) and 0xff).toByte(); header[31] = ((byteRate shr 24) and 0xff).toByte()
                    header[32] = (channels * bitsPerSample / 8).toByte(); header[33] = 0
                    header[34] = bitsPerSample.toByte(); header[35] = 0
                    header[36] = 'd'.code.toByte(); header[37] = 'a'.code.toByte()
                    header[38] = 't'.code.toByte(); header[39] = 'a'.code.toByte()
                    header[40] = (totalAudioLen and 0xff).toByte(); header[41] = ((totalAudioLen shr 8) and 0xff).toByte()
                    header[42] = ((totalAudioLen shr 16) and 0xff).toByte(); header[43] = ((totalAudioLen shr 24) and 0xff).toByte()

                    out.write(header, 0, 44)
                    out.write(byteData)
                }
                Log.d("AudioRecorder", "✅ WAV sukses disimpan untuk Validator di: ${destFile.absolutePath}")
            }
        } catch (e: Exception) {
            Log.e("AudioRecorder", "❌ Gagal menyimpan WAV: ${e.message}")
        }
    }
}