package com.fitcast.cuacagaya.data.remote

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.fitcast.cuacagaya.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

sealed class NanoBananaGarmentResult {
    data class Success(val bitmap: Bitmap) : NanoBananaGarmentResult()
    data class MultipleGarmentsDetected(val reason: String) : NanoBananaGarmentResult()
    data class Unavailable(val reason: String) : NanoBananaGarmentResult()
}

/**
 * Client for Google Gemini "Nano Banana" (gemini-2.5-flash-image) REST API.
 * Transforms raw phone photos of clothing into clean e-commerce studio catalog product shots
 * and composes realistic layered flat-lay lookbooks for Mix & Match Studio.
 */
class GeminiStudioImageClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun isConfigured(): Boolean = BuildConfig.GEMINI_API_KEY.isNotBlank()

    suspend fun generateGarmentStudioShot(sourceBitmap: Bitmap): NanoBananaGarmentResult =
        withContext(Dispatchers.IO) {
            val apiKey = BuildConfig.GEMINI_API_KEY.trim()
            if (apiKey.isBlank()) {
                return@withContext NanoBananaGarmentResult.Unavailable("GEMINI_API_KEY belum diatur di local.properties")
            }

            val base64Jpeg = encodeBitmapToBase64Jpeg(sourceBitmap, maxDim = 768, quality = 86)

            val prompt = """
                You are a professional fashion e-commerce product photographer.
                First inspect the input image carefully:
                - If the photo clearly shows TWO OR MORE separate/layered clothing items stacked or worn together (for example a jacket layered over a distinct t-shirt, or multiple garments piled together), DO NOT generate an image and reply ONLY with the exact text: MULTI_GARMENT_DETECTED.
                - If the photo shows ONE primary garment (shirt, jacket, hoodie, pants, shoes, or accessory), adopt that EXACT garment—preserving its exact color, fabric texture, pattern, prints, buttons, zippers, and silhouette—and generate a clean, high-resolution, square studio flat-lay catalog product photo of ONLY that garment neatly folded or laid flat, centered on a soft bright neutral studio surface (#F3F4F6) with diffused daylight and a subtle soft natural contact shadow. Remove hands, hangers, people, clutter, and messy backgrounds completely. Do not add text, logos, or watermarks.
            """.trimIndent()

            val parts = JSONArray().apply {
                put(JSONObject().put("text", prompt))
                put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject()
                            .put("mimeType", "image/jpeg")
                            .put("data", base64Jpeg)
                    )
                )
            }

            val bodyJson = JSONObject()
                .put(
                    "contents",
                    JSONArray().put(JSONObject().put("parts", parts))
                )
                .put(
                    "generationConfig",
                    JSONObject().put(
                        "responseModalities",
                        JSONArray().put("TEXT").put("IMAGE")
                    )
                )

            executeNanoBananaRequest(apiKey, bodyJson, allowMultiGarmentSignal = true)
        }

    suspend fun generateOutfitLookbook(
        garments: List<Pair<String, Bitmap>>,
        isRainy: Boolean
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY.trim()
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("GEMINI_API_KEY belum diatur di local.properties"))
        }
        if (garments.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Tidak ada pakaian untuk disusun"))
        }

        val itemListText = garments.mapIndexed { idx, (label, _) ->
            "${idx + 1}. $label"
        }.joinToString(", ")

        val mood = if (isRainy) {
            "cool moody overcast lighting, slight crisp atmospheric editorial mood"
        } else {
            "clean modern architectural daylight editorial mood"
        }

        val prompt = """
            Create ONE single vertical 4:5 editorial fashion lookbook flat-lay photograph on a realistic textured matte dark gray concrete studio surface, $mood.
            Arrange the EXACT provided clothing items ($itemListText) in a stylish floating/layered flat-lay composition:
            - If there is an Outer jacket/hoodie and a Top shirt/tee, layer the Outer neatly open over the Top in the upper-center of the frame (like a professional streetwear flat-lay).
            - Place the Bottom pants/chino slightly angled directly below the upper garments.
            - If Shoes are provided, place them cleanly near the lower-right corner.
            Preserve the exact colors, fabrics, and designs of every input garment. Soft realistic drop shadows on the concrete background. NO people, NO mannequins, NO text, NO labels, NO icons, NO watermarks.
        """.trimIndent()

        val parts = JSONArray().apply {
            put(JSONObject().put("text", prompt))
            garments.forEach { (label, bmp) ->
                put(JSONObject().put("text", "Item: $label"))
                put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject()
                            .put("mimeType", "image/jpeg")
                            .put("data", encodeBitmapToBase64Jpeg(bmp, maxDim = 512, quality = 82))
                    )
                )
            }
        }

        val bodyJson = JSONObject()
            .put(
                "contents",
                JSONArray().put(JSONObject().put("parts", parts))
            )
            .put(
                "generationConfig",
                JSONObject().put(
                    "responseModalities",
                    JSONArray().put("IMAGE")
                )
            )

        when (val res = executeNanoBananaRequest(apiKey, bodyJson, allowMultiGarmentSignal = false)) {
            is NanoBananaGarmentResult.Success -> Result.success(res.bitmap)
            is NanoBananaGarmentResult.MultipleGarmentsDetected -> Result.failure(IllegalStateException(res.reason))
            is NanoBananaGarmentResult.Unavailable -> Result.failure(IllegalStateException(res.reason))
        }
    }

    private fun executeNanoBananaRequest(
        apiKey: String,
        bodyJson: JSONObject,
        allowMultiGarmentSignal: Boolean
    ): NanoBananaGarmentResult {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_ID:generateContent?key=$apiKey"
        val request = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val code = response.code
                    return NanoBananaGarmentResult.Unavailable("Layanan Nano Banana AI mengembalikan status $code.")
                }

                val root = JSONObject(rawBody)
                val candidates = root.optJSONArray("candidates") ?: return NanoBananaGarmentResult.Unavailable("Respons AI kosong.")
                val firstCandidate = candidates.optJSONObject(0) ?: return NanoBananaGarmentResult.Unavailable("Respons AI kosong.")
                val content = firstCandidate.optJSONObject("content") ?: return NanoBananaGarmentResult.Unavailable("Konten AI kosong.")
                val parts = content.optJSONArray("parts") ?: return NanoBananaGarmentResult.Unavailable("Hasil gambar AI kosong.")

                var textOutput = ""
                var imageBase64: String? = null

                for (i in 0 until parts.length()) {
                    val part = parts.optJSONObject(i) ?: continue
                    if (part.has("text")) {
                        textOutput += " " + part.optString("text")
                    }
                    val inlineData = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data")
                    if (inlineData != null && imageBase64 == null) {
                        val data = inlineData.optString("data")
                        if (data.isNotBlank()) imageBase64 = data
                    }
                }

                if (allowMultiGarmentSignal && textOutput.contains("MULTI_GARMENT_DETECTED", ignoreCase = true)) {
                    return NanoBananaGarmentResult.MultipleGarmentsDetected(
                        "Gagal menyimpan: AI mendeteksi lebih dari 1 pakaian atau pakaian tertumpuk dalam satu foto (mis. jaket & kaos). Foto 1 pakaian saja secara terpisah."
                    )
                }

                val decodedBase64 = imageBase64
                    ?: return NanoBananaGarmentResult.Unavailable("Nano Banana AI tidak mengembalikan gambar.")
                val bytes = Base64.decode(decodedBase64, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    ?: return NanoBananaGarmentResult.Unavailable("Gagal mendekode gambar dari AI.")

                NanoBananaGarmentResult.Success(bitmap)
            }
        } catch (_: Exception) {
            NanoBananaGarmentResult.Unavailable("Gagal terhubung ke Nano Banana AI. Periksa koneksi internet.")
        }
    }

    private fun encodeBitmapToBase64Jpeg(source: Bitmap, maxDim: Int, quality: Int): String {
        val ratio = minOf(maxDim.toFloat() / source.width, maxDim.toFloat() / source.height, 1f)
        val scaled = if (ratio < 0.99f) {
            Bitmap.createScaledBitmap(
                source,
                (source.width * ratio).toInt().coerceAtLeast(1),
                (source.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            source
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        if (scaled !== source) scaled.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    companion object {
        private const val MODEL_ID = "gemini-2.5-flash-image"
    }
}
