import numpy as np
import wave
import json
import Levenshtein
import difflib
import os
import re # Buat bersih-bersih teks

class SimpleWhisperDecoder:
    def __init__(self, processor_dir):
        # Kita load kamus vocab.json secara manual (Gak butuh Transformers!)
        vocab_path = os.path.join(processor_dir, "vocab.json")
        try:
            with open(vocab_path, "r", encoding="utf-8") as f:
                self.vocab = json.load(f)
            # Balik kamusnya: dari {Kata: Angka} jadi {Angka: Kata}
            self.decoder = {v: k for k, v in self.vocab.items()}
        except Exception as e:
            print(f"Error loading vocab: {e}")
            self.decoder = {}

    def decode(self, token_ids):
        text = ""
        for t_id in token_ids:
            # Ambil potongan kata berdasarkan ID
            token = self.decoder.get(t_id, "")

            # Bersihkan token spesial Whisper (biasanya pake karakter Ġ)
            token = token.replace("Ġ", " ")
            text += token

        # Bersihkan tag spesial kayak <|startoftranscript|>
        # Pake Regex buat hapus semua yang ada di dalam <...>
        clean_text = re.sub(r'<\|.*?\|>', '', text)
        return clean_text.strip()

class AudioBridge:
    def __init__(self):
        # Cari folder my_processor
        script_dir = os.path.dirname(__file__)
        processor_dir = os.path.join(script_dir, "my_processor")

        # Panggil decoder buatan kita sendiri
        self.my_processor = SimpleWhisperDecoder(processor_dir)

    def preprocess_audio(self, audio_path):
        try:
            # Baca Audio pake 'wave' (Bawaan Python, Ringan)
            with wave.open(audio_path, 'rb') as wf:
                if wf.getframerate() != 16000:
                    return json.dumps({"status": "error", "message": "Sample rate harus 16000Hz"})

                raw_bytes = wf.readframes(wf.getnframes())
                audio_int16 = np.frombuffer(raw_bytes, dtype=np.int16)
                audio_float = audio_int16.astype(np.float32) / 32768.0

            # Disini triknya: Kita gak pake WhisperProcessor buat audio feature
            # Kita kirim data mentah aja, karena TFLite sebenernya butuh Mel Spectrogram.
            # TAPI, untuk mempersingkat (karena kita gak punya librosa/torch),
            # Kita bisa akali:
            # Opsional: Kalau TFLite kamu butuh Mel Spectrogram, kita butuh kode tambahan.
            # Tapi kalau TFLite kamu menerima Waveform, ini udah cukup.
            # Asumsi: Kita kirim raw float dulu.

            # NOTE: Karena kita membuang Transformers, kita kehilangan fitur
            # "Audio -> Mel Spectrogram" otomatis.
            # Tapi tenang, ini langkah 'Decode' dulu.

            return json.dumps({
                "status": "success",
                "data": audio_float.tolist()
            })

        except Exception as e:
            return json.dumps({"status": "error", "message": str(e)})

    def postprocess_and_correct(self, result_ids_java, doa_target):
        try:
            # 1. Decode Pake Alat Sendiri
            # result_ids_java isinya list angka [50258, 100, 200...]
            pred_text = self.my_processor.decode(result_ids_java)

            # 2. Logic Penilaian (Levenshtein)
            doa_clean = doa_target.strip()
            lev_sim = Levenshtein.ratio(pred_text.lower(), doa_clean.lower())

            # 3. Feedback Text
            if lev_sim >= 0.90:
                msg = "✅ Masya Allah! Bacaanmu sudah benar!"
            elif lev_sim >= 0.70:
                msg = "⚠️ Sedikit lagi! Coba perbaiki pelafalannya."
            else:
                msg = "❌ Masih perlu latihan. Yuk coba lagi."

            # 4. Coloring Diff
            diff_html = self.get_diff_html(pred_text.lower(), doa_clean.lower())

            return json.dumps({
                "status": "success",
                "transcription": pred_text,
                "score": round(lev_sim * 100, 1),
                "feedback": msg,
                "diff_html": diff_html
            })

        except Exception as e:
            return json.dumps({"status": "error", "message": str(e)})

    def get_diff_html(self, pred, ref):
        diff = difflib.ndiff(pred, ref)
        result = ""
        for d in diff:
            if d.startswith("  "):
                result += d[-1]
            elif d.startswith("- "):
                result += f"<font color='#FF0000'><b>{d[-1]}</b></font>"
            elif d.startswith("+ "):
                result += f"<font color='#FFA500'><b>{d[-1]}</b></font>"
        return result