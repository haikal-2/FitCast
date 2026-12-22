package com.fitcast.cuacagaya.ui.wardrobe

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitcast.cuacagaya.data.local.entity.ColorTone
import com.fitcast.cuacagaya.data.local.entity.OwnerIds
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.data.preferences.UserPreferencesRepository
import com.fitcast.cuacagaya.data.repository.WardrobeRepository
import com.fitcast.cuacagaya.domain.processor.CutoutStage
import com.fitcast.cuacagaya.domain.processor.DetectedColorSwatch
import com.fitcast.cuacagaya.domain.processor.ImageProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class MlScanPhase {
    EMPTY,
    SCANNING,
    SCANNED
}

data class AddItemScanUiState(
    val phase: MlScanPhase = MlScanPhase.EMPTY,
    val cutoutStage: CutoutStage? = null,
    val downloadPercent: Int = 0,
    val sourceUri: Uri? = null,
    val originalPreviewPath: String? = null,
    val cutoutPreviewPath: String? = null,
    val existingImagePath: String? = null,
    val cutoutSucceeded: Boolean = false,
    val multipleGarmentsDetected: Boolean = false,
    val useOriginalPhoto: Boolean = false,
    val resolutionLabel: String = "",
    val errorMessage: String? = null
) {
    val hasAnyPhoto: Boolean
        get() = sourceUri != null || !originalPreviewPath.isNullOrBlank() || !existingImagePath.isNullOrBlank()

    val activePreviewPath: String?
        get() = when {
            !useOriginalPhoto && !cutoutPreviewPath.isNullOrBlank() -> cutoutPreviewPath
            !originalPreviewPath.isNullOrBlank() -> originalPreviewPath
            else -> existingImagePath
        }
}

data class RecentlyAddedHighlight(
    val itemId: Long,
    val itemName: String,
    val category: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class WardrobeViewModel(
    private val repository: WardrobeRepository,
    private val userPreferences: UserPreferencesRepository,
    private val imageProcessor: ImageProcessor
) : ViewModel() {

    val activeOwnerId: StateFlow<String> = userPreferences.activeOwnerId
        .stateIn(viewModelScope, SharingStarted.Eagerly, OwnerIds.GUEST)

    val allItems: StateFlow<List<WardrobeItemEntity>> = userPreferences.activeOwnerId
        .flatMapLatest { ownerId -> repository.observeAllItems(ownerId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dirtyItems: StateFlow<List<WardrobeItemEntity>> = userPreferences.activeOwnerId
        .flatMapLatest { ownerId -> repository.observeDirtyItems(ownerId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyWashedItems: StateFlow<List<WardrobeItemEntity>> = userPreferences.activeOwnerId
        .flatMapLatest { ownerId -> repository.observeRecentlyWashedItems(ownerId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isProcessingImage = MutableStateFlow(false)
    val isProcessingImage: StateFlow<Boolean> = _isProcessingImage.asStateFlow()

    private val _detectedSwatches = MutableStateFlow<List<DetectedColorSwatch>>(emptyList())
    val detectedSwatches: StateFlow<List<DetectedColorSwatch>> = _detectedSwatches.asStateFlow()

    private val _scanState = MutableStateFlow(AddItemScanUiState())
    val scanState: StateFlow<AddItemScanUiState> = _scanState.asStateFlow()

    private val _recentlyAdded = MutableStateFlow<RecentlyAddedHighlight?>(null)
    val recentlyAdded: StateFlow<RecentlyAddedHighlight?> = _recentlyAdded.asStateFlow()

    private var cachedCutoutSwatches: List<DetectedColorSwatch> = emptyList()
    private var cachedOriginalSwatches: List<DetectedColorSwatch> = emptyList()
    private var scanJob: Job? = null

    suspend fun getItemById(itemId: Long): WardrobeItemEntity? = repository.getItemById(itemId)

    fun seedScanStateForEdit(item: WardrobeItemEntity) {
        scanJob?.cancel()
        val initialSwatch = DetectedColorSwatch(
            name = item.colorName.ifBlank { item.colorHex },
            hex = item.colorHex.ifBlank { "#475569" },
            tone = item.colorTone.ifBlank { ColorTone.NEUTRAL }
        )
        cachedCutoutSwatches = listOf(initialSwatch)
        cachedOriginalSwatches = listOf(initialSwatch)
        _detectedSwatches.value = listOf(initialSwatch)
        _scanState.value = AddItemScanUiState(
            phase = if (item.imagePath.isNotBlank()) MlScanPhase.SCANNED else MlScanPhase.EMPTY,
            existingImagePath = item.imagePath.ifBlank { null },
            cutoutSucceeded = item.imagePath.endsWith(".png", ignoreCase = true),
            useOriginalPhoto = !item.imagePath.endsWith(".png", ignoreCase = true)
        )
    }

    fun startPhotoScan(uri: Uri?, attemptCutout: Boolean = true) {
        scanJob?.cancel()
        if (uri == null) {
            resetScanState()
            return
        }

        scanJob = viewModelScope.launch {
            _scanState.value = AddItemScanUiState(
                phase = MlScanPhase.SCANNING,
                cutoutStage = if (attemptCutout) CutoutStage.CHECKING_MODULE else null,
                downloadPercent = 0,
                sourceUri = uri
            )

            val analyzed = imageProcessor.analyzePhotoForPreview(
                uri = uri,
                attemptCutout = attemptCutout,
                onProgress = { progress ->
                    _scanState.update { state ->
                        if (state.phase == MlScanPhase.SCANNING) {
                            state.copy(
                                cutoutStage = progress.stage,
                                downloadPercent = progress.downloadPercent
                            )
                        } else {
                            state
                        }
                    }
                }
            )

            if (analyzed == null) {
                cachedCutoutSwatches = emptyList()
                cachedOriginalSwatches = emptyList()
                _detectedSwatches.value = emptyList()
                _scanState.value = AddItemScanUiState(
                    phase = MlScanPhase.EMPTY,
                    errorMessage = "Gagal membaca foto. Silakan pilih foto lain."
                )
                return@launch
            }

            cachedCutoutSwatches = analyzed.swatchesFromCutout
            cachedOriginalSwatches = analyzed.swatchesFromOriginal

            val useOriginal = !analyzed.cutoutSucceeded || !attemptCutout
            _detectedSwatches.value = if (useOriginal) {
                analyzed.swatchesFromOriginal
            } else {
                analyzed.swatchesFromCutout.ifEmpty { analyzed.swatchesFromOriginal }
            }

            val resLabel = if (analyzed.widthPx > 0 && analyzed.heightPx > 0) {
                "${analyzed.widthPx} × ${analyzed.heightPx} px"
            } else {
                ""
            }

            _scanState.value = AddItemScanUiState(
                phase = MlScanPhase.SCANNED,
                cutoutStage = null,
                downloadPercent = 100,
                sourceUri = uri,
                originalPreviewPath = analyzed.originalPreviewPath,
                cutoutPreviewPath = analyzed.cutoutPreviewPath,
                existingImagePath = null,
                cutoutSucceeded = analyzed.cutoutSucceeded,
                multipleGarmentsDetected = analyzed.multipleGarmentsDetected,
                useOriginalPhoto = useOriginal,
                resolutionLabel = resLabel,
                errorMessage = analyzed.cutoutFailureReason
            )
        }
    }

    fun retryCutout() {
        val currentUri = _scanState.value.sourceUri ?: return
        startPhotoScan(currentUri, attemptCutout = true)
    }

    fun setUseOriginalPhoto(useOriginal: Boolean) {
        val state = _scanState.value
        val effectiveUseOriginal = if (!state.cutoutSucceeded) true else useOriginal
        _scanState.update { it.copy(useOriginalPhoto = effectiveUseOriginal) }
        val activeSwatches = if (effectiveUseOriginal) {
            cachedOriginalSwatches
        } else {
            cachedCutoutSwatches.ifEmpty { cachedOriginalSwatches }
        }
        if (activeSwatches.isNotEmpty()) {
            _detectedSwatches.value = activeSwatches
        }
    }

    fun resetScanState() {
        scanJob?.cancel()
        cachedCutoutSwatches = emptyList()
        cachedOriginalSwatches = emptyList()
        _scanState.value = AddItemScanUiState(phase = MlScanPhase.EMPTY)
        _detectedSwatches.value = emptyList()
    }

    fun addCustomSwatch(swatch: DetectedColorSwatch) {
        val current = _detectedSwatches.value
        if (current.none { it.hex.equals(swatch.hex, ignoreCase = true) }) {
            _detectedSwatches.value = listOf(swatch) + current
        }
    }

    fun clearRecentlyAdded() {
        _recentlyAdded.value = null
    }

    fun saveClothingItem(
        editingItem: WardrobeItemEntity?,
        name: String,
        category: String,
        warmthLevel: String,
        style: String,
        maxWear: Int,
        colorHex: String,
        colorName: String,
        colorTone: String,
        suitableForRain: Boolean,
        styleTags: String,
        onSaved: (WardrobeItemEntity) -> Unit
    ) {
        val state = _scanState.value
        if (_isProcessingImage.value || !state.hasAnyPhoto || state.multipleGarmentsDetected || name.isBlank() || category.isBlank()) return

        viewModelScope.launch {
            _isProcessingImage.value = true
            try {
                val hasNewPhoto = state.sourceUri != null || !state.originalPreviewPath.isNullOrBlank()
                var finalImagePath = editingItem?.imagePath.orEmpty()
                var finalThumbPath = editingItem?.thumbnailPath.orEmpty()
                var fallbackHex = colorHex
                var fallbackTone = colorTone

                if (hasNewPhoto) {
                    val isTransparentCutout = !state.useOriginalPhoto && !state.cutoutPreviewPath.isNullOrBlank()
                    val chosenSourcePath = if (isTransparentCutout) state.cutoutPreviewPath else state.originalPreviewPath
                    val savedMedia = imageProcessor.saveFinalGarmentMedia(
                        sourceFilePath = chosenSourcePath,
                        fallbackUri = state.sourceUri,
                        isTransparentCutout = isTransparentCutout
                    ) ?: return@launch

                    val oldImagePath = editingItem?.imagePath.orEmpty()
                    val oldThumbPath = editingItem?.thumbnailPath.orEmpty()
                    finalImagePath = savedMedia.imagePath
                    finalThumbPath = savedMedia.thumbnailPath
                    if (fallbackHex.isBlank()) fallbackHex = savedMedia.dominantColorHex
                    if (fallbackTone.isBlank()) fallbackTone = savedMedia.colorTone

                    // Remove superseded files if user replaced an existing item's photo.
                    if (oldImagePath.isNotBlank() && oldImagePath != finalImagePath) {
                        withContext(Dispatchers.IO) {
                            runCatching { File(oldImagePath).delete() }
                            if (oldThumbPath.isNotBlank() && oldThumbPath != finalThumbPath) {
                                runCatching { File(oldThumbPath).delete() }
                            }
                        }
                    }
                }

                val resolvedHex = fallbackHex.ifBlank { "#475569" }
                val resolvedTone = fallbackTone.ifBlank { ColorTone.NEUTRAL }
                val resolvedColorName = colorName.ifBlank { resolvedHex }
                val safeMaxWear = maxWear.coerceIn(1, 10)

                val savedEntity = if (editingItem != null) {
                    val updated = editingItem.copy(
                        name = name.trim(),
                        category = category,
                        warmthLevel = warmthLevel,
                        style = style,
                        styleTags = styleTags,
                        colorName = resolvedColorName,
                        colorHex = resolvedHex,
                        colorTone = resolvedTone,
                        suitableForRain = suitableForRain,
                        imagePath = finalImagePath,
                        thumbnailPath = finalThumbPath,
                        maxWearBeforeWash = safeMaxWear,
                        isClean = editingItem.wearCount < safeMaxWear && editingItem.isClean
                    )
                    repository.updateItem(updated)
                    updated
                } else {
                    val resolvedOwnerId = userPreferences.activeOwnerId.first()
                    val newItem = WardrobeItemEntity(
                        ownerId = resolvedOwnerId,
                        name = name.trim(),
                        category = category,
                        warmthLevel = warmthLevel,
                        style = style,
                        styleTags = styleTags,
                        colorName = resolvedColorName,
                        colorHex = resolvedHex,
                        colorTone = resolvedTone,
                        suitableForRain = suitableForRain,
                        imagePath = finalImagePath,
                        thumbnailPath = finalThumbPath,
                        maxWearBeforeWash = safeMaxWear,
                        createdAt = System.currentTimeMillis()
                    )
                    val insertedId = repository.addItem(newItem)
                    val inserted = newItem.copy(id = insertedId)
                    _recentlyAdded.value = RecentlyAddedHighlight(
                        itemId = insertedId,
                        itemName = inserted.name,
                        category = inserted.category
                    )
                    inserted
                }

                onSaved(savedEntity)
            } finally {
                _isProcessingImage.value = false
            }
        }
    }

    fun updateItem(item: WardrobeItemEntity) = viewModelScope.launch {
        repository.updateItem(item)
    }

    fun toggleLaundryStatus(item: WardrobeItemEntity) = viewModelScope.launch {
        repository.toggleLaundryStatus(item)
    }

    fun deleteItem(item: WardrobeItemEntity) = viewModelScope.launch {
        repository.deleteItem(item)
    }

    fun washItem(itemId: Long) = viewModelScope.launch {
        repository.markItemWashed(activeOwnerId.value, itemId)
    }

    fun washAll() = viewModelScope.launch {
        repository.markAllWashed(activeOwnerId.value)
    }
}
