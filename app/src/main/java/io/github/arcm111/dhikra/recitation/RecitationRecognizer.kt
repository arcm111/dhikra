package io.github.arcm111.dhikra.recitation

import android.content.res.AssetManager
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineZipformerCtcModelConfig

/**
 * Writes the letters of a recitation heard, on the phone: the model in `assets/recitation`
 * (quran-asr-tiny, trained on the Quran alone), run by sherpa-onnx. Blocking; [release] it after use.
 */
class RecitationRecognizer(assets: AssetManager) {
    private val recognizer = OfflineRecognizer(
        assetManager = assets,
        config = OfflineRecognizerConfig(
            featConfig = FeatureConfig(sampleRate = SAMPLE_RATE, featureDim = 80),
            modelConfig = OfflineModelConfig(
                zipformerCtc = OfflineZipformerCtcModelConfig(model = "recitation/model.int8.onnx"),
                tokens = "recitation/tokens.txt",
                numThreads = 2,
            ),
        ),
    )

    /** A text recognised, and when each of its characters was said: seconds from the start of the sound. */
    class Text(val text: String, val times: FloatArray)

    /**
     * What is said in [samples]. The last words, not over yet, are often kept back for more: to the
     * [end], a moment of silence added has them told too (the last of them as far as it goes).
     */
    fun recognize(samples: FloatArray, end: Boolean): Text {
        val stream = recognizer.createStream()
        try {
            stream.acceptWaveform(if (end) samples.copyOf(samples.size + SAMPLE_RATE / 2) else samples, SAMPLE_RATE)
            recognizer.decode(stream)
            val result = recognizer.getResult(stream)
            val text = StringBuilder()
            val times = ArrayList<Float>()
            result.tokens.forEachIndexed { i, token ->
                text.append(token)
                repeat(token.length) { times += result.timestamps.getOrElse(i) { 0f } }
            }
            return Text(text.toString(), times.toFloatArray())
        } finally {
            stream.release()
        }
    }

    fun release() = recognizer.release()

    companion object { const val SAMPLE_RATE = 16_000 }
}
