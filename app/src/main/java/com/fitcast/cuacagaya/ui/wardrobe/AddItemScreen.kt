package com.fitcast.cuacagaya.ui.wardrobe

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.fitcast.cuacagaya.R
import com.fitcast.cuacagaya.data.local.entity.ColorTone
import com.fitcast.cuacagaya.data.local.entity.OutfitStyle
import com.fitcast.cuacagaya.data.local.entity.WardrobeCategory
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.data.local.entity.WarmthLevel
import com.fitcast.cuacagaya.domain.processor.CutoutStage
import com.fitcast.cuacagaya.domain.processor.DetectedColorSwatch
import com.fitcast.cuacagaya.ui.components.FitCastChip
import com.fitcast.cuacagaya.ui.components.FitCastPrimaryButton
import com.fitcast.cuacagaya.ui.components.FitCastSecondaryButton
import com.fitcast.cuacagaya.ui.components.parseGarmentColor
import com.fitcast.cuacagaya.ui.theme.FitCastDimens
import com.fitcast.cuacagaya.ui.theme.FitCastTheme
import kotlinx.coroutines.launch
import java.io.File

internal data class SaveItemPayload(
    val name: String,
    val category: String,
    val warmthLevel: String,
    val primaryStyle: String,
    val maxWear: Int,
    val colorHex: String,
    val colorName: String,
    val colorTone: String,
    val suitableForRain: Boolean,
    val styleTags: String
)

@Composable
fun AddItemScreen(
    viewModel: WardrobeViewModel,
    onBack: () -> Unit,
    onNavigateToWardrobe: () -> Unit = onBack,
    editItemId: Long? = null
) {
    val swatches by viewModel.detectedSwatches.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessingImage.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()

    var editingItem by remember { mutableStateOf<WardrobeItemEntity?>(null) }
    var isLoadingEdit by remember { mutableStateOf(editItemId != null) }
    var savedModalItem by remember { mutableStateOf<WardrobeItemEntity?>(null) }

    LaunchedEffect(editItemId) {
        if (editItemId != null) {
            isLoadingEdit = true
            val existing = viewModel.getItemById(editItemId)
            editingItem = existing
            if (existing != null) {
                viewModel.seedScanStateForEdit(existing)
            } else {
                viewModel.resetScanState()
            }
            isLoadingEdit = false
        } else {
            editingItem = null
            viewModel.resetScanState()
        }
    }

    if (isLoadingEdit) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = FitCastTheme.colors.voltLime)
        }
        return
    }

    AddItemScreenContent(
        editingItem = editingItem,
        swatches = swatches,
        scanState = scanState,
        isProcessing = isProcessing,
        savedModalItem = savedModalItem,
        onPhotoChosen = { uri -> viewModel.startPhotoScan(uri, attemptCutout = true) },
        onRetryCutout = { viewModel.retryCutout() },
        onToggleUseOriginal = { useOriginal -> viewModel.setUseOriginalPhoto(useOriginal) },
        onRemovePhoto = { viewModel.resetScanState() },
        onAddCustomSwatch = { viewModel.addCustomSwatch(it) },
        onSave = { payload ->
            viewModel.saveClothingItem(
                editingItem = editingItem,
                name = payload.name,
                category = payload.category,
                warmthLevel = payload.warmthLevel,
                style = payload.primaryStyle,
                maxWear = payload.maxWear,
                colorHex = payload.colorHex,
                colorName = payload.colorName,
                colorTone = payload.colorTone,
                suitableForRain = payload.suitableForRain,
                styleTags = payload.styleTags,
                onSaved = { saved ->
                    if (editingItem != null) {
                        onBack()
                    } else {
                        savedModalItem = saved
                    }
                }
            )
        },
        onDismissSuccess = {
            savedModalItem = null
            onBack()
        },
        onViewInWardrobe = {
            savedModalItem = null
            onNavigateToWardrobe()
        },
        onAddAnother = {
            savedModalItem = null
            viewModel.resetScanState()
        },
        onBack = onBack
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddItemScreenContent(
    editingItem: WardrobeItemEntity?,
    swatches: List<DetectedColorSwatch>,
    scanState: AddItemScanUiState,
    isProcessing: Boolean,
    savedModalItem: WardrobeItemEntity?,
    onPhotoChosen: (Uri) -> Unit,
    onRetryCutout: () -> Unit,
    onToggleUseOriginal: (Boolean) -> Unit,
    onRemovePhoto: () -> Unit,
    onAddCustomSwatch: (DetectedColorSwatch) -> Unit,
    onSave: (SaveItemPayload) -> Unit,
    onDismissSuccess: () -> Unit,
    onViewInWardrobe: () -> Unit,
    onAddAnother: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colors = FitCastTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val cameraDeniedMsg = stringResource(R.string.add_item_camera_permission_denied)

    var name by rememberSaveable(editingItem?.id) { mutableStateOf(editingItem?.name.orEmpty()) }
    var category by rememberSaveable(editingItem?.id) { mutableStateOf(editingItem?.category.orEmpty()) }
    var warmth by rememberSaveable(editingItem?.id) { mutableStateOf(editingItem?.warmthLevel ?: WarmthLevel.MEDIUM) }
    var suitableForRain by rememberSaveable(editingItem?.id) { mutableStateOf(editingItem?.suitableForRain ?: false) }
    var maxWear by rememberSaveable(editingItem?.id) { mutableIntStateOf(editingItem?.maxWearBeforeWash ?: 2) }
    var styleTagsCsv by rememberSaveable(editingItem?.id) { mutableStateOf(editingItem?.styleTags.orEmpty()) }
    val selectedStyleTags = remember(styleTagsCsv) {
        styleTagsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
    }
    var selectedSwatchIndex by rememberSaveable { mutableIntStateOf(0) }
    var showBeforePreview by rememberSaveable { mutableStateOf(false) }
    var showCustomColorDialog by rememberSaveable { mutableStateOf(false) }
    var showFullscreenPreview by rememberSaveable { mutableStateOf(false) }
    var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(swatches) {
        if (selectedSwatchIndex >= swatches.size) {
            selectedSwatchIndex = 0
        }
    }

    LaunchedEffect(scanState.useOriginalPhoto, scanState.cutoutSucceeded) {
        if (scanState.useOriginalPhoto || !scanState.cutoutSucceeded) {
            showBeforePreview = true
        } else {
            showBeforePreview = false
        }
    }

    val activeSwatch = swatches.getOrNull(selectedSwatchIndex) ?: swatches.firstOrNull()

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            selectedSwatchIndex = 0
            onPhotoChosen(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val captured = pendingCameraUriString?.toUri()
        if (success && captured != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            selectedSwatchIndex = 0
            onPhotoChosen(captured)
        }
        pendingCameraUriString = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createTempCameraUri(context)
            if (uri != null) {
                pendingCameraUriString = uri.toString()
                cameraLauncher.launch(uri)
            }
        } else {
            scope.launch { snackbarHostState.showSnackbar(cameraDeniedMsg) }
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    fun launchCamera() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = createTempCameraUri(context)
            if (uri != null) {
                pendingCameraUriString = uri.toString()
                cameraLauncher.launch(uri)
            }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchGallery() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun resetForm() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        name = ""
        category = ""
        warmth = WarmthLevel.MEDIUM
        suitableForRain = false
        maxWear = 2
        styleTagsCsv = ""
        selectedSwatchIndex = 0
        showBeforePreview = false
        onRemovePhoto()
    }

    val isEditMode = editingItem != null
    val canSave = scanState.hasAnyPhoto &&
        !scanState.multipleGarmentsDetected &&
        name.isNotBlank() &&
        category.isNotBlank() &&
        !isProcessing &&
        scanState.phase != MlScanPhase.SCANNING

    val styleOptions = remember { listOf("Casual", "Formal", "Sport", "Workwear", "Outdoor") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Surface(
                color = colors.obsidianChrome,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = FitCastDimens.Grid1, vertical = FitCastDimens.Grid1),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(FitCastDimens.MinTouchTarget)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = stringResource(if (isEditMode) R.string.edit_item_title else R.string.add_item_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isEditMode) {
                            TextButton(
                                onClick = { resetForm() },
                                modifier = Modifier.defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
                            ) {
                                Text(
                                    text = stringResource(R.string.add_item_reset),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.mutedText
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(FitCastDimens.MinTouchTarget))
                        }
                    }
                    HorizontalDivider(color = colors.subtleBorder)
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = colors.subtleBorder)
                    if (!canSave && !isProcessing && scanState.phase != MlScanPhase.SCANNING) {
                        Text(
                            text = if (scanState.multipleGarmentsDetected) {
                                scanState.errorMessage ?: "Gagal menyimpan: terdeteksi lebih dari 1 pakaian / tertumpuk. Foto 1 pakaian saja."
                            } else {
                                stringResource(R.string.add_item_validation_hint)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (scanState.multipleGarmentsDetected) colors.dangerText else colors.mutedText,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = FitCastDimens.Grid2, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FitCastSecondaryButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = onBack,
                            modifier = Modifier.defaultMinSize(minWidth = 96.dp)
                        )
                        FitCastPrimaryButton(
                            text = stringResource(
                                when {
                                    isProcessing -> R.string.add_item_saving
                                    isEditMode -> R.string.add_item_update_cta
                                    else -> R.string.add_item_save_cta
                                }
                            ),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val primaryStyle = when {
                                    selectedStyleTags.contains("Formal") -> OutfitStyle.FORMAL
                                    selectedStyleTags.contains("Sport") || selectedStyleTags.contains("Outdoor") -> OutfitStyle.SPORT
                                    else -> OutfitStyle.CASUAL
                                }
                                onSave(
                                    SaveItemPayload(
                                        name = name.trim(),
                                        category = category,
                                        warmthLevel = warmth,
                                        primaryStyle = primaryStyle,
                                        maxWear = maxWear,
                                        colorHex = activeSwatch?.hex.orEmpty(),
                                        colorName = activeSwatch?.name.orEmpty(),
                                        colorTone = activeSwatch?.tone ?: ColorTone.NEUTRAL,
                                        suitableForRain = suitableForRain,
                                        styleTags = selectedStyleTags.joinToString(",")
                                    )
                                )
                            },
                            enabled = canSave,
                            isLoading = isProcessing,
                            leadingIcon = Icons.Outlined.Checkroom,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(FitCastDimens.Grid2),
            verticalArrangement = Arrangement.spacedBy(FitCastDimens.Grid2)
        ) {
            // Card 1: Foto Pakaian & ML Kit Auto-Cut + Before/After Preview
            PhotoCutoutCard(
                scanState = scanState,
                showBeforePreview = showBeforePreview,
                onSelectBefore = { showBeforePreview = true },
                onSelectAfter = { showBeforePreview = false },
                onOpenCamera = { launchCamera() },
                onOpenGallery = { launchGallery() },
                onRetryCutout = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRetryCutout()
                },
                onToggleUseOriginal = { useOrig ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleUseOriginal(useOrig)
                },
                onRemovePhoto = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRemovePhoto()
                },
                onOpenFullscreen = { showFullscreenPreview = true }
            )

            // Card 2: Warna Terdeteksi (Non-Transparent Pixels) + Koreksi Manual
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.add_item_color_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.add_item_color_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText
                        )
                    }
                    TextButton(
                        onClick = { showCustomColorDialog = true },
                        modifier = Modifier.defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = colors.voltLime,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.add_item_color_custom),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.voltLime
                        )
                    }
                }

                if (swatches.isEmpty()) {
                    Text(
                        text = stringResource(R.string.add_item_color_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(swatches, key = { _, s -> s.hex }) { index, swatch ->
                            val isSelected = index == selectedSwatchIndex
                            val swatchColor = parseGarmentColor(swatch.hex)
                            val checkTint = if (swatchColor.luminance() > 0.55f) colors.obsidianChrome else MaterialTheme.colorScheme.onSurface

                            Surface(
                                shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                                color = if (isSelected) colors.elevatedSurface else MaterialTheme.colorScheme.background,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) colors.voltLime else colors.subtleBorder
                                ),
                                modifier = Modifier
                                    .width(88.dp)
                                    .clip(RoundedCornerShape(FitCastDimens.RadiusCard))
                                    .clickable(role = Role.RadioButton) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedSwatchIndex = index
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .border(1.dp, colors.subtleBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = checkTint,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = swatch.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = swatch.hex,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.mutedText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Card 3: Nama Pakaian & Kategori
            SectionCard {
                Text(
                    text = stringResource(R.string.add_item_name_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.add_item_name_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedText
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.voltLime,
                        unfocusedBorderColor = colors.subtleBorder,
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = colors.voltLime
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.add_item_category_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val categories = listOf(
                        WardrobeCategory.TOP to R.string.category_top,
                        WardrobeCategory.OUTER to R.string.category_outer,
                        WardrobeCategory.BOTTOM to R.string.category_bottom,
                        WardrobeCategory.SHOES to R.string.category_shoes,
                        WardrobeCategory.ACCESSORY to R.string.category_accessory
                    )
                    categories.forEach { (catKey, labelRes) ->
                        FitCastChip(
                            label = stringResource(labelRes),
                            selected = category == catKey,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                category = catKey
                            }
                        )
                    }
                }
            }

            // Card 4: Kehangatan & Cocok Hujan
            SectionCard {
                val tempBand = when (warmth) {
                    WarmthLevel.LIGHT -> ">= 27°C"
                    WarmthLevel.MEDIUM -> "20°C - 26°C"
                    else -> "< 20°C"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.add_item_warmth_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tempBand,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.electricCobalt
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        WarmthLevel.LIGHT to R.string.warmth_light,
                        WarmthLevel.MEDIUM to R.string.warmth_medium,
                        WarmthLevel.HEAVY to R.string.warmth_heavy
                    ).forEach { (warmthKey, labelRes) ->
                        FitCastChip(
                            label = stringResource(labelRes),
                            selected = warmth == warmthKey,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                warmth = warmthKey
                            }
                        )
                    }
                }

                HorizontalDivider(color = colors.subtleBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Switch) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            suitableForRain = !suitableForRain
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WaterDrop,
                            contentDescription = null,
                            tint = colors.electricCobalt,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.add_item_rain_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.add_item_rain_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText
                            )
                        }
                    }
                    Switch(
                        checked = suitableForRain,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            suitableForRain = it
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onVoltLime,
                            checkedTrackColor = colors.voltLime
                        )
                    )
                }
            }

            // Card 5: Batas Pakai & Gaya Pakaian
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.add_item_wear_limit_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.add_item_wear_limit_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (maxWear > 1) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    maxWear--
                                }
                            },
                            enabled = maxWear > 1,
                            modifier = Modifier.size(FitCastDimens.MinTouchTarget)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.add_item_wear_minus_cd),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${maxWear}x",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.voltLime
                        )
                        IconButton(
                            onClick = {
                                if (maxWear < 10) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    maxWear++
                                }
                            },
                            enabled = maxWear < 10,
                            modifier = Modifier.size(FitCastDimens.MinTouchTarget)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.add_item_wear_plus_cd),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.subtleBorder)

                Text(
                    text = stringResource(R.string.add_item_style_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    styleOptions.forEach { tag ->
                        val isSelected = selectedStyleTags.contains(tag)
                        FitCastChip(
                            label = tag,
                            selected = isSelected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val updatedTags = if (isSelected) selectedStyleTags - tag else selectedStyleTags + tag
                                styleTagsCsv = updatedTags.joinToString(",")
                            }
                        )
                    }
                }
            }
        }
    }

    if (savedModalItem != null) {
        AlertDialog(
            onDismissRequest = onDismissSuccess,
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = colors.voltLime,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.add_item_success_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.add_item_success_body, savedModalItem.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedText
                )
            },
            confirmButton = {
                FitCastPrimaryButton(
                    text = stringResource(R.string.add_item_view_wardrobe),
                    onClick = onViewInWardrobe
                )
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        resetForm()
                        onAddAnother()
                    },
                    modifier = Modifier.heightIn(min = FitCastDimens.MinTouchTarget)
                ) {
                    Text(
                        text = stringResource(R.string.add_item_add_another),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.electricCobalt
                    )
                }
            }
        )
    }

    if (showFullscreenPreview) {
        val fullscreenPath = if (showBeforePreview) {
            scanState.originalPreviewPath ?: scanState.existingImagePath
        } else {
            scanState.cutoutPreviewPath ?: scanState.originalPreviewPath ?: scanState.existingImagePath
        }
        Dialog(
            onDismissRequest = { showFullscreenPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.obsidianChrome.copy(alpha = 0.96f))
                    .clickable { showFullscreenPreview = false }
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                val model: Any? = fullscreenPath?.let(::File)?.takeIf { it.exists() } ?: scanState.sourceUri
                if (model != null) {
                    AsyncImage(
                        model = model,
                        contentDescription = stringResource(R.string.add_item_fullscreen_cd),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                IconButton(
                    onClick = { showFullscreenPreview = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .size(FitCastDimens.MinTouchTarget)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }

    if (showCustomColorDialog) {
        ManualColorPickerDialog(
            onDismiss = { showCustomColorDialog = false },
            onSelectColor = { swatch ->
                onAddCustomSwatch(swatch)
                selectedSwatchIndex = 0
                showCustomColorDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhotoCutoutCard(
    scanState: AddItemScanUiState,
    showBeforePreview: Boolean,
    onSelectBefore: () -> Unit,
    onSelectAfter: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenGallery: () -> Unit,
    onRetryCutout: () -> Unit,
    onToggleUseOriginal: (Boolean) -> Unit,
    onRemovePhoto: () -> Unit,
    onOpenFullscreen: () -> Unit
) {
    val colors = FitCastTheme.colors
    val isScanning = scanState.phase == MlScanPhase.SCANNING
    val hasBothBeforeAndAfter = scanState.cutoutSucceeded &&
        !scanState.originalPreviewPath.isNullOrBlank() &&
        !scanState.cutoutPreviewPath.isNullOrBlank()

    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.add_item_photo_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.add_item_photo_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText
                )
            }
            if (scanState.resolutionLabel.isNotBlank()) {
                Text(
                    text = scanState.resolutionLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText
                )
            }
        }

        // Before / After toggle when both original and cutout are available
        if (hasBothBeforeAndAfter && !isScanning) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FitCastChip(
                    label = stringResource(R.string.add_item_preview_before),
                    selected = showBeforePreview,
                    onClick = onSelectBefore,
                    modifier = Modifier.weight(1f)
                )
                FitCastChip(
                    label = stringResource(R.string.add_item_preview_after),
                    selected = !showBeforePreview,
                    onClick = onSelectAfter,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Interactive photo canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(FitCastDimens.RadiusCard))
                .background(MaterialTheme.colorScheme.background)
                .border(1.dp, colors.subtleBorder, RoundedCornerShape(FitCastDimens.RadiusCard))
                .clickable(enabled = !scanState.hasAnyPhoto && !isScanning, role = Role.Button) {
                    onOpenGallery()
                },
            contentAlignment = Alignment.Center
        ) {
            if (!scanState.hasAnyPhoto && !isScanning) {
                Column(
                    modifier = Modifier.padding(FitCastDimens.Grid3),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddAPhoto,
                        contentDescription = null,
                        tint = colors.voltLime,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = stringResource(R.string.add_item_upload_prompt),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.add_item_upload_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                }
            } else {
                // Checkerboard backdrop to clearly display transparent PNG cutout
                val displayingCutout = !showBeforePreview && !scanState.cutoutPreviewPath.isNullOrBlank()
                if (displayingCutout) {
                    TransparencyCheckerboard(modifier = Modifier.fillMaxSize())
                }

                val displayPath = if (showBeforePreview) {
                    scanState.originalPreviewPath ?: scanState.existingImagePath
                } else {
                    scanState.cutoutPreviewPath ?: scanState.originalPreviewPath ?: scanState.existingImagePath
                }
                val imageModel: Any? = displayPath?.let(::File)?.takeIf { it.exists() } ?: scanState.sourceUri

                if (imageModel != null) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = stringResource(R.string.add_item_photo_title),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    )
                }

                if (isScanning) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.obsidianChrome.copy(alpha = 0.78f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = colors.voltLime,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(32.dp)
                            )
                            val stageLabel = when (scanState.cutoutStage) {
                                CutoutStage.GENERATING_AI_STUDIO -> "Nano Banana AI sedang membuat foto katalog studio…"
                                CutoutStage.CHECKING_MODULE -> stringResource(R.string.add_item_mlkit_checking)
                                CutoutStage.DOWNLOADING_MODULE -> stringResource(
                                    R.string.add_item_mlkit_downloading,
                                    scanState.downloadPercent
                                )
                                CutoutStage.SEGMENTING, null -> stringResource(R.string.add_item_mlkit_segmenting)
                            }
                            Text(
                                text = stageLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (scanState.cutoutStage == CutoutStage.DOWNLOADING_MODULE) {
                                LinearProgressIndicator(
                                    progress = { (scanState.downloadPercent / 100f).coerceIn(0f, 1f) },
                                    color = colors.voltLime,
                                    trackColor = colors.elevatedSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }
                } else {
                    // Status pill top-left
                    val badgeText = when {
                        scanState.useOriginalPhoto -> stringResource(R.string.add_item_mlkit_original_active)
                        scanState.cutoutSucceeded -> stringResource(R.string.add_item_mlkit_done)
                        else -> stringResource(R.string.add_item_mlkit_original_active)
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.obsidianChrome.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, colors.subtleBorder),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoFixHigh,
                                contentDescription = null,
                                tint = if (!scanState.useOriginalPhoto && scanState.cutoutSucceeded) colors.voltLime else colors.electricCobalt,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    // Fullscreen button top-right (48dp touch area)
                    IconButton(
                        onClick = onOpenFullscreen,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(FitCastDimens.MinTouchTarget)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colors.obsidianChrome.copy(alpha = 0.84f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Fullscreen,
                                contentDescription = stringResource(R.string.add_item_fullscreen_cd),
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Honest error banner if ML Kit cutout failed or module could not download
        if (!scanState.errorMessage.isNullOrBlank() && !isScanning) {
            Surface(
                shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                color = colors.softDangerTint,
                border = BorderStroke(1.dp, colors.laundryRed.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = scanState.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.dangerText,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Primary camera / gallery actions when empty, or cutout/photo controls when loaded
        if (!scanState.hasAnyPhoto) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FitCastSecondaryButton(
                    text = stringResource(R.string.add_item_camera),
                    onClick = onOpenCamera,
                    leadingIcon = Icons.Outlined.PhotoCamera,
                    enabled = !isScanning,
                    modifier = Modifier.weight(1f)
                )
                FitCastSecondaryButton(
                    text = stringResource(R.string.add_item_gallery),
                    onClick = onOpenGallery,
                    leadingIcon = Icons.Outlined.PhotoLibrary,
                    enabled = !isScanning,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (scanState.sourceUri != null) {
                    FitCastSecondaryButton(
                        text = stringResource(R.string.add_item_retry_cutout),
                        onClick = onRetryCutout,
                        leadingIcon = Icons.Outlined.Refresh,
                        enabled = !isScanning
                    )
                }
                if (scanState.cutoutSucceeded) {
                    FitCastSecondaryButton(
                        text = stringResource(
                            if (scanState.useOriginalPhoto) R.string.add_item_use_cutout
                            else R.string.add_item_use_original
                        ),
                        onClick = { onToggleUseOriginal(!scanState.useOriginalPhoto) },
                        enabled = !isScanning
                    )
                }
                FitCastSecondaryButton(
                    text = stringResource(R.string.add_item_camera),
                    onClick = onOpenCamera,
                    leadingIcon = Icons.Outlined.PhotoCamera,
                    enabled = !isScanning
                )
                FitCastSecondaryButton(
                    text = stringResource(R.string.add_item_gallery),
                    onClick = onOpenGallery,
                    leadingIcon = Icons.Outlined.PhotoLibrary,
                    enabled = !isScanning
                )
                FitCastSecondaryButton(
                    text = stringResource(R.string.add_item_remove_photo),
                    onClick = onRemovePhoto,
                    leadingIcon = Icons.Outlined.DeleteOutline,
                    enabled = !isScanning
                )
            }
        }
    }
}

@Composable
private fun TransparencyCheckerboard(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cell = 12.dp.toPx()
        val cols = (size.width / cell).toInt() + 1
        val rows = (size.height / cell).toInt() + 1
        val light = Color(0xFF282F2D)
        val dark = Color(0xFF1B201F)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                drawRect(
                    color = if ((r + c) % 2 == 0) light else dark,
                    topLeft = Offset(c * cell, r * cell),
                    size = Size(cell, cell)
                )
            }
        }
    }
}

@Composable
private fun SectionCard(
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(FitCastDimens.RadiusHero),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, FitCastTheme.colors.subtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(FitCastDimens.Grid2),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManualColorPickerDialog(
    onDismiss: () -> Unit,
    onSelectColor: (DetectedColorSwatch) -> Unit
) {
    val colors = FitCastTheme.colors
    val presets = remember {
        listOf(
            DetectedColorSwatch("Hitam", "#18181B", ColorTone.NEUTRAL),
            DetectedColorSwatch("Putih", "#F8FAFC", ColorTone.NEUTRAL),
            DetectedColorSwatch("Abu Tua", "#475569", ColorTone.NEUTRAL),
            DetectedColorSwatch("Navy", "#1E3A8A", ColorTone.COOL),
            DetectedColorSwatch("Biru", "#2563EB", ColorTone.COOL),
            DetectedColorSwatch("Zaitun", "#3D5A40", ColorTone.COOL),
            DetectedColorSwatch("Beige", "#D6C5B3", ColorTone.WARM),
            DetectedColorSwatch("Cokelat", "#78350F", ColorTone.WARM),
            DetectedColorSwatch("Marun", "#7F1D1D", ColorTone.WARM),
            DetectedColorSwatch("Kuning", "#CA8A04", ColorTone.WARM)
        )
    }

    var customName by remember { mutableStateOf("") }
    var customHex by remember { mutableStateOf("#") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.add_item_color_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        Box(
                            modifier = Modifier
                                .size(FitCastDimens.MinTouchTarget)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { onSelectColor(preset) },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(parseGarmentColor(preset.hex))
                                    .border(1.dp, colors.subtleBorder, CircleShape)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text(stringResource(R.string.add_item_color_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customHex,
                    onValueChange = { input ->
                        val cleaned = input.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }
                        if (cleaned.length <= 7) customHex = cleaned
                    },
                    label = { Text(stringResource(R.string.add_item_color_hex_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val validHex = Regex("^#[0-9A-F]{6}$").matches(customHex)
            FitCastPrimaryButton(
                text = stringResource(R.string.action_save),
                enabled = validHex,
                onClick = {
                    val parsed = parseGarmentColor(customHex)
                    val tone = if (parsed.red > parsed.blue + 0.12f) ColorTone.WARM else ColorTone.NEUTRAL
                    onSelectColor(
                        DetectedColorSwatch(
                            name = customName.trim().ifBlank { customHex },
                            hex = customHex,
                            tone = tone
                        )
                    )
                }
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = FitCastDimens.MinTouchTarget)
            ) {
                Text(stringResource(R.string.action_cancel), color = colors.mutedText)
            }
        }
    )
}

private fun createTempCameraUri(context: Context): Uri? {
    return runCatching {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()
}

@Preview(showBackground = true, widthDp = 360, heightDp = 900)
@Composable
private fun AddItemEmptyPreview() {
    FitCastTheme {
        AddItemScreenContent(
            editingItem = null,
            swatches = emptyList(),
            scanState = AddItemScanUiState(phase = MlScanPhase.EMPTY),
            isProcessing = false,
            savedModalItem = null,
            onPhotoChosen = {},
            onRetryCutout = {},
            onToggleUseOriginal = {},
            onRemovePhoto = {},
            onAddCustomSwatch = {},
            onSave = {},
            onDismissSuccess = {},
            onViewInWardrobe = {},
            onAddAnother = {},
            onBack = {}
        )
    }
}
