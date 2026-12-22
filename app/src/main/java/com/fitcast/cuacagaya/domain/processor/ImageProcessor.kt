package com.fitcast.cuacagaya.domain.processor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.core.graphics.scale
import androidx.exifinterface.media.ExifInterface
import androidx.palette.graphics.Palette
import com.fitcast.cuacagaya.data.local.entity.ColorTone
import com.fitcast.cuacagaya.data.local.entity.WardrobeCategory
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.data.remote.GeminiStudioImageClient
import com.fitcast.cuacagaya.data.remote.NanoBananaGarmentResult
import com.google.android.gms.common.moduleinstall.InstallStatusListener
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume

data class DetectedColorSwatch(
    val name: String,
    val hex: String,
    val tone: String
)

enum class CutoutStage {
    GENERATING_AI_STUDIO,
    CHECKING_MODULE,
    DOWNLOADING_MODULE,
    SEGMENTING
}

data class CutoutProgress(
    val stage: CutoutStage,
    val downloadPercent: Int = 0
)

data class PreviewAnalysisResult(
    val originalPreviewPath: String,
    val cutoutPreviewPath: String?,
    val cutoutSucceeded: Boolean,
    val multipleGarmentsDetected: Boolean = false,
    val cutoutFailureReason: String? = null,
    val swatchesFromCutout: List<DetectedColorSwatch>,
    val swatchesFromOriginal: List<DetectedColorSwatch>,
    val widthPx: Int,
    val heightPx: Int
)

private data class SegmentationOutcome(
    val foregroundBitmap: Bitmap?,
    val significantSubjectCount: Int,
    val primarySubjectBitmap: Bitmap?
)

data class SavedGarmentMedia(
    val imagePath: String,
    val thumbnailPath: String,
    val dominantColorHex: String,
    val colorTone: String,
    val widthPx: Int,
    val heightPx: Int
)

class ImageProcessor(
    private val context: Context,
    private val geminiClient: GeminiStudioImageClient = GeminiStudioImageClient()
) {

    fun isAiStudioConfigured(): Boolean = geminiClient.isConfigured()

    /**
     * Composes a single editorial studio flat-lay lookbook image of the selected outfit
     * via Gemini Nano Banana (gemini-2.5-flash-image) and caches it locally.
     */
    suspend fun generateStudioLookbook(
        items: List<WardrobeItemEntity>,
        isRainy: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!geminiClient.isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Tambahkan GEMINI_API_KEY di local.properties untuk mengaktifkan AI Studio Lookbook.")
            )
        }
        val key = items.joinToString("_") { "${it.id}_${it.imagePath.hashCode()}" } + "_rain_$isRainy"
        val cacheDir = File(context.cacheDir, "studio_lookbooks").apply { mkdirs() }
        val cachedFile = File(cacheDir, "lookbook_${key.hashCode()}.jpg")
        if (cachedFile.exists() && cachedFile.length() > 0L) {
            return@withContext Result.success(cachedFile.absolutePath)
        }

        val labeledBitmaps = mutableListOf<Pair<String, Bitmap>>()
        try {
            for (item in items.take(4)) {
                val path = item.imagePath.ifBlank { item.thumbnailPath }
                if (path.isBlank() || !File(path).exists()) continue
                val bmp = BitmapFactory.decodeFile(path) ?: continue
                val roleLabel = when (item.category) {
                    WardrobeCategory.OUTER -> "Outer (${item.name})"
                    WardrobeCategory.TOP -> "Top (${item.name})"
                    WardrobeCategory.BOTTOM -> "Bottom (${item.name})"
                    WardrobeCategory.SHOES -> "Shoes (${item.name})"
                    else -> item.name
                }
                labeledBitmaps.add(roleLabel to bmp)
            }
            if (labeledBitmaps.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Belum ada foto pakaian untuk dirender."))
            }

            val result = geminiClient.generateOutfitLookbook(labeledBitmaps, isRainy)
            result.map { rendered ->
                FileOutputStream(cachedFile).use { out ->
                    rendered.compress(Bitmap.CompressFormat.JPEG, 90, out)
                }
                rendered.recycle()
                cachedFile.absolutePath
            }
        } finally {
            labeledBitmaps.forEach { (_, bmp) -> runCatching { bmp.recycle() } }
        }
    }

    /**
     * Decodes a user-selected photo with EXIF orientation correction, caches an oriented original
     * preview, attempts ML Kit Subject Segmentation (downloading the Play Services module on demand
     * with live progress reporting), and extracts dominant colors exclusively from opaque pixels.
     */
    suspend fun analyzePhotoForPreview(
        uri: Uri,
        attemptCutout: Boolean = true,
        onProgress: (CutoutProgress) -> Unit = {}
    ): PreviewAnalysisResult? = withContext(Dispatchers.IO) {
        val originalBitmap = decodeSampledBitmap(uri, maxSize = MAX_IMAGE_DIMENSION)
            ?: return@withContext null

        val previewDir = File(context.cacheDir, "garment_preview").apply { mkdirs() }
        val stamp = System.currentTimeMillis()
        val originalPreviewFile = File(previewDir, "orig_$stamp.jpg")
        FileOutputStream(originalPreviewFile).use { out ->
            originalBitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }

        val swatchesFromOriginal = extractSwatchesFromOpaquePixels(originalBitmap)
        val width = originalBitmap.width
        val height = originalBitmap.height

        var cutoutPath: String? = null
        var cutoutSucceeded = false
        var multipleGarmentsDetected = false
        var failureReason: String? = null
        var swatchesFromCutout: List<DetectedColorSwatch> = emptyList()

        if (attemptCutout) {
            // 1. Primary path: Gemini Nano Banana (gemini-2.5-flash-image) AI Studio Product Shot
            if (geminiClient.isConfigured()) {
                onProgress(CutoutProgress(CutoutStage.GENERATING_AI_STUDIO))
                when (val aiResult = geminiClient.generateGarmentStudioShot(originalBitmap)) {
                    is NanoBananaGarmentResult.MultipleGarmentsDetected -> {
                        multipleGarmentsDetected = true
                        failureReason = aiResult.reason
                    }
                    is NanoBananaGarmentResult.Success -> {
                        val aiStudioFile = File(previewDir, "ai_studio_$stamp.png")
                        FileOutputStream(aiStudioFile).use { out ->
                            aiResult.bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
                        }
                        swatchesFromCutout = extractSwatchesFromOpaquePixels(aiResult.bitmap)
                        cutoutPath = aiStudioFile.absolutePath
                        cutoutSucceeded = true
                        aiResult.bitmap.recycle()
                    }
                    is NanoBananaGarmentResult.Unavailable -> {
                        // Fall through cleanly to on-device ML Kit Subject Segmentation below
                        failureReason = aiResult.reason
                    }
                }
            }

            // 2. Fallback path (when offline or GEMINI_API_KEY not yet set): On-device ML Kit Subject Segmentation
            if (!cutoutSucceeded && !multipleGarmentsDetected) {
                val options = SubjectSegmenterOptions.Builder()
                    .enableForegroundBitmap()
                    .enableMultipleSubjects(
                        SubjectSegmenterOptions.SubjectResultOptions.Builder()
                            .enableSubjectBitmap()
                            .build()
                    )
                    .build()
                val segmenter = SubjectSegmentation.getClient(options)
                try {
                    onProgress(CutoutProgress(CutoutStage.CHECKING_MODULE))
                    val moduleReady = ensureSubjectSegmenterModule(segmenter) { percent ->
                        onProgress(CutoutProgress(CutoutStage.DOWNLOADING_MODULE, percent))
                    }

                    onProgress(CutoutProgress(CutoutStage.SEGMENTING))
                    val segResult = withTimeoutOrNull(25_000L) {
                        segmentGarment(segmenter, originalBitmap)
                    }

                    val foreground = segResult?.foregroundBitmap
                    val disconnectedCount = if (foreground != null) countLargeOpaqueComponents(foreground) else 0
                    val subjectCount = segResult?.significantSubjectCount ?: 0

                    if (subjectCount >= 2 || disconnectedCount >= 2) {
                        multipleGarmentsDetected = true
                        failureReason = "Gagal menyimpan: terdeteksi lebih dari 1 pakaian atau pakaian tertumpuk dalam satu foto (mis. jaket & kaos). Foto 1 pakaian saja secara terpisah agar hasil AI Studio rapi."
                        if (foreground != null && foreground !== originalBitmap) foreground.recycle()
                        segResult?.primarySubjectBitmap?.let { if (it !== foreground && it !== originalBitmap) it.recycle() }
                    } else {
                        val chosenCutout = segResult?.primarySubjectBitmap ?: foreground
                        if (chosenCutout != null && hasSubstantialOpaqueSubject(chosenCutout)) {
                            val trimmed = trimTransparentBorders(chosenCutout)
                            val studioCanvas = composeCleanStudioFlatLay(trimmed)
                            val cutoutFile = File(previewDir, "cutout_$stamp.png")
                            FileOutputStream(cutoutFile).use { out ->
                                studioCanvas.compress(Bitmap.CompressFormat.PNG, 92, out)
                            }
                            swatchesFromCutout = extractSwatchesFromOpaquePixels(trimmed)
                            cutoutPath = cutoutFile.absolutePath
                            cutoutSucceeded = true
                            failureReason = null
                            studioCanvas.recycle()
                            if (trimmed !== chosenCutout) trimmed.recycle()
                            if (foreground != null && foreground !== originalBitmap) foreground.recycle()
                            segResult?.primarySubjectBitmap?.let { if (it !== foreground && it !== originalBitmap) it.recycle() }
                        } else {
                            if (foreground != null && foreground !== originalBitmap) foreground.recycle()
                            segResult?.primarySubjectBitmap?.let { if (it !== foreground && it !== originalBitmap) it.recycle() }
                            failureReason = if (!moduleReady) {
                                "Modul AI belum siap. Foto asli tetap bisa langsung kamu simpan, atau ketuk Ulangi Potong saat online."
                            } else {
                                "Subjek pakaian kurang kontras dengan latar. Foto asli siap disimpan, atau coba Ulangi Potong."
                            }
                        }
                    }
                } catch (_: Throwable) {
                    failureReason = "Pemrosesan AI belum berhasil pada foto ini. Foto asli tetap siap kamu simpan."
                } finally {
                    runCatching { segmenter.close() }
                }
            }
        }

        originalBitmap.recycle()

        PreviewAnalysisResult(
            originalPreviewPath = originalPreviewFile.absolutePath,
            cutoutPreviewPath = cutoutPath,
            cutoutSucceeded = cutoutSucceeded,
            multipleGarmentsDetected = multipleGarmentsDetected,
            cutoutFailureReason = failureReason,
            swatchesFromCutout = swatchesFromCutout,
            swatchesFromOriginal = swatchesFromOriginal,
            widthPx = width,
            heightPx = height
        )
    }

    /**
     * Persists the chosen final image (either transparent PNG cutout or EXIF-fixed original)
     * plus a dedicated compressed thumbnail (max 360px) inside app internal storage.
     */
    suspend fun saveFinalGarmentMedia(
        sourceFilePath: String?,
        fallbackUri: Uri?,
        isTransparentCutout: Boolean
    ): SavedGarmentMedia? = withContext(Dispatchers.IO) {
        val bitmap: Bitmap = when {
            !sourceFilePath.isNullOrBlank() && File(sourceFilePath).exists() -> {
                BitmapFactory.decodeFile(sourceFilePath)
            }
            fallbackUri != null -> {
                decodeSampledBitmap(fallbackUri, maxSize = MAX_IMAGE_DIMENSION)
            }
            else -> null
        } ?: return@withContext null

        val wardrobeDir = File(context.filesDir, "wardrobe").apply { mkdirs() }
        val stamp = System.currentTimeMillis()
        val mainFile = File(wardrobeDir, if (isTransparentCutout) "cloth_$stamp.png" else "cloth_$stamp.jpg")
        FileOutputStream(mainFile).use { out ->
            if (isTransparentCutout) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
            } else {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }
        }

        val thumbBitmap = createThumbnailBitmap(bitmap, maxSize = THUMBNAIL_DIMENSION)
        val thumbFile = File(wardrobeDir, if (isTransparentCutout) "thumb_$stamp.png" else "thumb_$stamp.jpg")
        FileOutputStream(thumbFile).use { out ->
            if (isTransparentCutout) {
                thumbBitmap.compress(Bitmap.CompressFormat.PNG, 85, out)
            } else {
                thumbBitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
        }

        val swatches = extractSwatchesFromOpaquePixels(thumbBitmap)
        val dominantHex = swatches.firstOrNull()?.hex ?: "#475569"
        val dominantTone = swatches.firstOrNull()?.tone ?: ColorTone.NEUTRAL
        val width = bitmap.width
        val height = bitmap.height

        if (thumbBitmap !== bitmap) thumbBitmap.recycle()
        bitmap.recycle()

        SavedGarmentMedia(
            imagePath = mainFile.absolutePath,
            thumbnailPath = thumbFile.absolutePath,
            dominantColorHex = dominantHex,
            colorTone = dominantTone,
            widthPx = width,
            heightPx = height
        )
    }

    private suspend fun ensureSubjectSegmenterModule(
        segmenter: SubjectSegmenter,
        onDownloadPercent: (Int) -> Unit
    ): Boolean {
        val client = ModuleInstall.getClient(context)
        val available = withTimeoutOrNull(8_000L) {
            suspendCancellableCoroutine { cont ->
                client.areModulesAvailable(segmenter)
                    .addOnSuccessListener { resp ->
                        if (cont.isActive) cont.resume(resp.areModulesAvailable())
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(false)
                    }
                    .addOnCanceledListener {
                        if (cont.isActive) cont.resume(false)
                    }
            }
        } ?: false

        if (available) return true

        // Request on-demand module download via Play Services ModuleInstallClient
        return withTimeoutOrNull(45_000L) {
            suspendCancellableCoroutine { cont ->
                val listener = object : InstallStatusListener {
                    override fun onInstallStatusUpdated(update: ModuleInstallStatusUpdate) {
                        val progress = update.progressInfo
                        if (progress != null && progress.totalBytesToDownload > 0L) {
                            val pct = ((progress.bytesDownloaded * 100L) / progress.totalBytesToDownload)
                                .toInt()
                                .coerceIn(0, 100)
                            onDownloadPercent(pct)
                        }
                        when (update.installState) {
                            ModuleInstallStatusUpdate.InstallState.STATE_COMPLETED -> {
                                client.unregisterListener(this)
                                if (cont.isActive) cont.resume(true)
                            }
                            ModuleInstallStatusUpdate.InstallState.STATE_FAILED,
                            ModuleInstallStatusUpdate.InstallState.STATE_CANCELED -> {
                                client.unregisterListener(this)
                                if (cont.isActive) cont.resume(false)
                            }
                            else -> Unit
                        }
                    }
                }

                cont.invokeOnCancellation {
                    runCatching { client.unregisterListener(listener) }
                }

                val request = ModuleInstallRequest.newBuilder()
                    .addApi(segmenter)
                    .setListener(listener)
                    .build()

                client.installModules(request)
                    .addOnSuccessListener { resp ->
                        if (resp.areModulesAlreadyInstalled()) {
                            runCatching { client.unregisterListener(listener) }
                            if (cont.isActive) cont.resume(true)
                        }
                    }
                    .addOnFailureListener {
                        runCatching { client.unregisterListener(listener) }
                        if (cont.isActive) cont.resume(false)
                    }
                    .addOnCanceledListener {
                        runCatching { client.unregisterListener(listener) }
                        if (cont.isActive) cont.resume(false)
                    }
            }
        } ?: false
    }

    private suspend fun segmentGarment(
        segmenter: SubjectSegmenter,
        bitmap: Bitmap
    ): SegmentationOutcome? = suspendCancellableCoroutine { cont ->
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        val totalArea = (bitmap.width.toLong() * bitmap.height.toLong()).coerceAtLeast(1L)
        segmenter.process(inputImage)
            .addOnSuccessListener { result ->
                val significantSubjects = result.subjects.filter { subject ->
                    val subjectArea = subject.width.toLong() * subject.height.toLong()
                    subjectArea >= (totalArea * 0.04).toLong()
                }
                val primaryBitmap = if (significantSubjects.size == 1) {
                    significantSubjects.first().bitmap
                } else {
                    null
                }
                if (cont.isActive) {
                    cont.resume(
                        SegmentationOutcome(
                            foregroundBitmap = result.foregroundBitmap,
                            significantSubjectCount = significantSubjects.size,
                            primarySubjectBitmap = primaryBitmap
                        )
                    )
                }
            }
            .addOnFailureListener {
                if (cont.isActive) cont.resume(null)
            }
            .addOnCanceledListener {
                if (cont.isActive) cont.resume(null)
            }
    }

    /**
     * Counts disconnected opaque garment regions (>= 4% of frame each) on a 64x64 mask
     * to detect stacked or multiple garments in a single photo.
     */
    private fun countLargeOpaqueComponents(bitmap: Bitmap): Int {
        val sample = createThumbnailBitmap(bitmap, maxSize = 64)
        val w = sample.width
        val h = sample.height
        val pixels = IntArray(w * h)
        sample.getPixels(pixels, 0, w, 0, 0, w, h)
        if (sample !== bitmap) sample.recycle()

        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        val minComponentPixels = ((w * h) * 0.045f).toInt().coerceAtLeast(18)
        var largeComponents = 0

        for (i in pixels.indices) {
            if (visited[i]) continue
            val alpha = (pixels[i] ushr 24) and 0xFF
            if (alpha < MIN_OPAQUE_ALPHA) continue

            var head = 0
            var tail = 0
            queue[tail++] = i
            visited[i] = true
            var count = 0

            while (head < tail) {
                val curr = queue[head++]
                count++
                val cx = curr % w
                val cy = curr / w
                val neighbors = intArrayOf(
                    if (cx > 0) curr - 1 else -1,
                    if (cx + 1 < w) curr + 1 else -1,
                    if (cy > 0) curr - w else -1,
                    if (cy + 1 < h) curr + w else -1
                )
                for (n in neighbors) {
                    if (n >= 0 && !visited[n] && (((pixels[n] ushr 24) and 0xFF) >= MIN_OPAQUE_ALPHA)) {
                        visited[n] = true
                        queue[tail++] = n
                    }
                }
            }
            if (count >= minComponentPixels) {
                largeComponents++
            }
        }
        return largeComponents
    }

    /**
     * Crops excess transparent margins around the segmented garment so it fills cards cleanly.
     */
    private fun trimTransparentBorders(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1

        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                val alpha = (pixels[rowOffset + x] ushr 24) and 0xFF
                if (alpha >= MIN_OPAQUE_ALPHA) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (maxX <= minX || maxY <= minY) return source
        val pad = (minOf(w, h) * 0.04f).toInt().coerceAtLeast(8)
        val left = (minX - pad).coerceAtLeast(0)
        val top = (minY - pad).coerceAtLeast(0)
        val right = (maxX + pad).coerceAtMost(w - 1)
        val bottom = (maxY + pad).coerceAtMost(h - 1)
        val cropW = (right - left + 1).coerceAtLeast(1)
        val cropH = (bottom - top + 1).coerceAtLeast(1)
        if (cropW >= w - 4 && cropH >= h - 4) return source

        return runCatching {
            Bitmap.createBitmap(source, left, top, cropW, cropH)
        }.getOrDefault(source)
    }

    /**
     * Places a segmented garment cleanly centered inside a square transparent canvas
     * with soft editorial lighting & subtle drop shadow so it looks polished in catalog cards.
     */
    private fun composeCleanStudioFlatLay(trimmedGarment: Bitmap): Bitmap {
        val canvasSize = 900
        val out = Bitmap.createBitmap(canvasSize, canvasSize, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        val maxGarmentSide = (canvasSize * 0.80f)
        val scale = minOf(maxGarmentSide / trimmedGarment.width, maxGarmentSide / trimmedGarment.height)
        val drawW = (trimmedGarment.width * scale).toInt().coerceAtLeast(1)
        val drawH = (trimmedGarment.height * scale).toInt().coerceAtLeast(1)
        val left = (canvasSize - drawW) / 2f
        val top = (canvasSize - drawH) / 2f

        // Soft studio contact shadow beneath the garment
        val shadowPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 15, 23, 42)
            maskFilter = android.graphics.BlurMaskFilter(24f, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        val scaled = trimmedGarment.scale(drawW, drawH)
        val alphaShadow = scaled.extractAlpha()
        canvas.drawBitmap(alphaShadow, left + 8f, top + 16f, shadowPaint)
        alphaShadow.recycle()

        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(scaled, left, top, paint)
        if (scaled !== trimmedGarment) scaled.recycle()
        return out
    }

    private fun hasSubstantialOpaqueSubject(bitmap: Bitmap): Boolean {
        val sample = createThumbnailBitmap(bitmap, maxSize = 64)
        val pixels = IntArray(sample.width * sample.height)
        sample.getPixels(pixels, 0, sample.width, 0, 0, sample.width, sample.height)
        if (sample !== bitmap) sample.recycle()
        val opaqueCount = filterOpaquePixels(pixels).size
        return opaqueCount >= (pixels.size * 0.03f).toInt().coerceAtLeast(16)
    }

    private fun extractSwatchesFromOpaquePixels(bitmap: Bitmap): List<DetectedColorSwatch> {
        val sample = createThumbnailBitmap(bitmap, maxSize = 160)
        val rawPixels = IntArray(sample.width * sample.height)
        sample.getPixels(rawPixels, 0, sample.width, 0, 0, sample.width, sample.height)
        if (sample !== bitmap) sample.recycle()

        val opaquePixels = filterOpaquePixels(rawPixels)
        if (opaquePixels.isEmpty()) return emptyList()

        // Pack opaque garment pixels into a dense opaque bitmap so Palette API ignores transparent background.
        val side = kotlin.math.sqrt(opaquePixels.size.toDouble()).toInt().coerceAtLeast(1)
        val count = side * side
        val packedBitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        packedBitmap.setPixels(opaquePixels, 0, side, 0, 0, side, side)

        val palette = Palette.from(packedBitmap).maximumColorCount(8).generate()
        packedBitmap.recycle()

        val candidates = listOfNotNull(
            palette.dominantSwatch,
            palette.vibrantSwatch,
            palette.mutedSwatch,
            palette.darkMutedSwatch,
            palette.lightMutedSwatch,
            palette.darkVibrantSwatch
        ) + palette.swatches.sortedByDescending { it.population }

        val seenHex = mutableSetOf<String>()
        val result = mutableListOf<DetectedColorSwatch>()
        for (swatch in candidates) {
            val hex = String.format("#%06X", 0xFFFFFF and swatch.rgb)
            if (seenHex.add(hex)) {
                result.add(
                    DetectedColorSwatch(
                        name = describeColorName(swatch.rgb),
                        hex = hex,
                        tone = classifyTone(swatch.rgb)
                    )
                )
            }
            if (result.size >= 4) break
        }

        if (result.isEmpty() && count > 0) {
            val firstRgb = opaquePixels[0]
            val hex = String.format("#%06X", 0xFFFFFF and firstRgb)
            result.add(DetectedColorSwatch(describeColorName(firstRgb), hex, classifyTone(firstRgb)))
        }
        return result
    }

    private fun createThumbnailBitmap(source: Bitmap, maxSize: Int): Bitmap {
        val ratio = minOf(maxSize.toFloat() / source.width, maxSize.toFloat() / source.height, 1f)
        if (ratio >= 0.99f) return source
        val targetW = (source.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (source.height * ratio).toInt().coerceAtLeast(1)
        return source.scale(targetW, targetH)
    }

    private fun decodeSampledBitmap(uri: Uri, maxSize: Int): Bitmap? {
        // Path 1 (API 28+): Single-pass ImageDecoder handles HEIC/HEIF, WebP, EXIF rotation,
        // Android Photo Picker URIs, and FileProvider camera URIs reliably in software ARGB_8888.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = true
                    val srcW = info.size.width.coerceAtLeast(1)
                    val srcH = info.size.height.coerceAtLeast(1)
                    val ratio = minOf(maxSize.toFloat() / srcW, maxSize.toFloat() / srcH, 1f)
                    if (ratio < 0.99f) {
                        decoder.setTargetSize(
                            (srcW * ratio).toInt().coerceAtLeast(1),
                            (srcH * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
            if (decoded != null) {
                return ensureSoftwareArgb8888(decoded)
            }
        }

        // Path 2 (Fallback for API 26-27 or non-standard content providers):
        // Copy stream ONCE to a local temp file so bounds, decode, and EXIF never fail on one-shot URIs.
        val tempFile = File(context.cacheDir, "decode_tmp_${System.currentTimeMillis()}.img")
        return try {
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                true
            } ?: false
            if (!copied || !tempFile.exists() || tempFile.length() == 0L) return null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tempFile.absolutePath, bounds)
            val rawWidth = bounds.outWidth
            val rawHeight = bounds.outHeight
            if (rawWidth <= 0 || rawHeight <= 0) return null

            var sampleSize = 1
            while (rawWidth / (sampleSize * 2) >= maxSize || rawHeight / (sampleSize * 2) >= maxSize) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val sampled = BitmapFactory.decodeFile(tempFile.absolutePath, decodeOpts) ?: return null
            val oriented = applyExifOrientationFile(tempFile, sampled)
            val scaled = createThumbnailBitmap(oriented, maxSize)
            if (scaled !== oriented) oriented.recycle()
            ensureSoftwareArgb8888(scaled)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { if (tempFile.exists()) tempFile.delete() }
        }
    }

    private fun ensureSoftwareArgb8888(bitmap: Bitmap): Bitmap {
        if (bitmap.config == Bitmap.Config.ARGB_8888) return bitmap
        val copy = bitmap.copy(Bitmap.Config.ARGB_8888, false)
        bitmap.recycle()
        return copy
    }

    private fun applyExifOrientationFile(file: File, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }

        return runCatching {
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) bitmap.recycle()
            rotated
        }.getOrDefault(bitmap)
    }

    companion object {
        private const val MAX_IMAGE_DIMENSION = 1024
        private const val THUMBNAIL_DIMENSION = 360
        const val MIN_OPAQUE_ALPHA = 160

        /**
         * Pure helper that extracts only opaque pixels (alpha >= MIN_OPAQUE_ALPHA)
         * and forces full alpha (0xFF) for downstream Palette color extraction.
         */
        fun filterOpaquePixels(argbPixels: IntArray, minAlpha: Int = MIN_OPAQUE_ALPHA): IntArray {
            val out = IntArray(argbPixels.size)
            var count = 0
            for (pixel in argbPixels) {
                val alpha = (pixel ushr 24) and 0xFF
                if (alpha >= minAlpha) {
                    out[count++] = pixel or (0xFF shl 24)
                }
            }
            return out.copyOf(count)
        }

        fun classifyTone(colorInt: Int): String {
            val hsv = FloatArray(3)
            Color.colorToHSV(colorInt, hsv)
            val hue = hsv[0]
            val sat = hsv[1]
            val value = hsv[2]

            return when {
                sat < 0.18f || value < 0.22f || (value > 0.88f && sat < 0.25f) -> ColorTone.NEUTRAL
                hue in 0f..65f || hue >= 300f -> ColorTone.WARM
                else -> ColorTone.COOL
            }
        }

        fun describeColorName(colorInt: Int): String {
            val hsv = FloatArray(3)
            Color.colorToHSV(colorInt, hsv)
            val hue = hsv[0]
            val sat = hsv[1]
            val value = hsv[2]

            if (value < 0.20f) return "Hitam"
            if (sat < 0.14f) {
                return when {
                    value > 0.86f -> "Putih"
                    value > 0.65f -> "Abu Muda"
                    else -> "Abu Tua"
                }
            }
            return when {
                hue < 18f || hue >= 342f -> if (value < 0.55f) "Marun" else "Merah"
                hue < 42f -> if (value < 0.6f) "Cokelat" else "Krem"
                hue < 68f -> if (sat < 0.35f) "Beige" else "Kuning"
                hue < 130f -> if (value < 0.45f) "Hijau Tua" else if (sat < 0.45f) "Sage" else "Zaitun"
                hue < 195f -> "Teal"
                hue < 250f -> if (value < 0.48f) "Navy" else "Biru"
                hue < 295f -> "Ungu"
                else -> "Merah Muda"
            }
        }
    }
}
