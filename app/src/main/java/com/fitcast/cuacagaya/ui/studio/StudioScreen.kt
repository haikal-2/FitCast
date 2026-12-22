package com.fitcast.cuacagaya.ui.studio

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitcast.cuacagaya.R
import com.fitcast.cuacagaya.data.local.entity.WardrobeCategory
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.ui.components.FitCastChip
import com.fitcast.cuacagaya.ui.components.FitCastOfflineBanner
import com.fitcast.cuacagaya.ui.components.FitCastPrimaryButton
import com.fitcast.cuacagaya.ui.components.FitCastTopBar
import com.fitcast.cuacagaya.ui.components.GarmentVisualImage
import com.fitcast.cuacagaya.ui.components.parseGarmentColor
import com.fitcast.cuacagaya.ui.home.CityPickerDialog
import com.fitcast.cuacagaya.ui.home.HomeUiState
import com.fitcast.cuacagaya.ui.home.HomeViewModel
import com.fitcast.cuacagaya.ui.home.NotificationBriefingDialog
import com.fitcast.cuacagaya.ui.theme.ElectricCobalt
import com.fitcast.cuacagaya.ui.theme.FitCastDimens
import com.fitcast.cuacagaya.ui.theme.FitCastTheme
import com.fitcast.cuacagaya.ui.theme.ObsidianDark
import com.fitcast.cuacagaya.ui.theme.PlusJakartaSans
import com.fitcast.cuacagaya.ui.theme.PureWhite
import com.fitcast.cuacagaya.ui.theme.VoltLime

private val StudioPanelDark = Color(0xFF141A18)
private val StudioCanvasTop = Color(0xFF566064)
private val StudioCanvasBottom = Color(0xFF8C9497)

@Composable
fun StudioScreen(
    viewModel: HomeViewModel,
    onNavigateToWardrobe: () -> Unit,
    onAboutClick: () -> Unit,
    onAddItemClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val undoLabel = stringResource(R.string.action_undo)
    var showCityDialog by remember { mutableStateOf(false) }
    var showNotificationDialog by remember { mutableStateOf(false) }
    var locationDenied by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms.values.any { it }) {
            locationDenied = false
            viewModel.refreshWeatherByGps()
        } else {
            locationDenied = true
            showCityDialog = true
        }
    }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            val canUndo = state.lastWearOutcome != null
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = if (canUndo) undoLabel else null,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && canUndo) {
                viewModel.undoLastWear()
            }
            viewModel.clearMessage()
        }
    }

    StudioScreenContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onLocationClick = { showCityDialog = true },
        onRetryWeather = {
            val city = state.weather?.cityName
            if (!city.isNullOrBlank()) viewModel.refreshWeatherByCity(city)
            else showCityDialog = true
        },
        onNotificationClick = { showNotificationDialog = true },
        onProfileClick = onAboutClick,
        onAddItemClick = onAddItemClick,
        onDismissHint = viewModel::dismissStudioHint,
        onSelectSlot = viewModel::selectStudioSlot,
        onShuffleClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.shuffleOutfit()
        },
        onToggleLock = { cat, item ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.toggleLock(cat, item)
        },
        onToggleFavorite = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.toggleFavoriteOutfit()
        },
        onQuickSwapItem = { item ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.selectItemForOutfit(item)
        },
        onWearOutfit = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.wearCurrentOutfit()
        },
        onSeeAllWardrobe = onNavigateToWardrobe
    )

    if (showCityDialog) {
        CityPickerDialog(
            currentCity = state.weather?.cityName.orEmpty(),
            showSettingsShortcut = locationDenied,
            searchResults = state.citySearchResults,
            isSearching = state.isSearchingCities,
            searchError = state.citySearchError,
            onSearchQueryChange = viewModel::searchCities,
            onSearchedCitySelected = { city ->
                viewModel.selectSearchedCity(city)
                showCityDialog = false
            },
            onUseGps = {
                showCityDialog = false
                locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION))
            },
            onCitySelected = { city ->
                viewModel.refreshWeatherByCity(city)
                showCityDialog = false
            },
            onDismiss = {
                viewModel.clearCitySearch()
                showCityDialog = false
            }
        )
    }

    if (showNotificationDialog) {
        NotificationBriefingDialog(
            weather = state.weather,
            laundryCount = state.laundryCount,
            briefingEnabled = state.morningBriefingEnabled,
            briefingHour = state.morningBriefingHour,
            briefingMinute = state.morningBriefingMinute,
            onUpdateBriefing = { enabled, hour, minute ->
                viewModel.updateMorningBriefing(context, enabled, hour, minute)
            },
            onDismiss = { showNotificationDialog = false }
        )
    }
}

@Composable
internal fun StudioScreenContent(
    state: HomeUiState,
    snackbarHostState: SnackbarHostState,
    onLocationClick: () -> Unit,
    onRetryWeather: () -> Unit,
    onNotificationClick: () -> Unit,
    onProfileClick: () -> Unit,
    onAddItemClick: () -> Unit,
    onDismissHint: () -> Unit,
    onSelectSlot: (String) -> Unit,
    onShuffleClick: () -> Unit,
    onToggleLock: (String, WardrobeItemEntity?) -> Unit,
    onToggleFavorite: () -> Unit,
    onQuickSwapItem: (WardrobeItemEntity) -> Unit,
    onWearOutfit: () -> Unit,
    onSeeAllWardrobe: () -> Unit
) {
    val colors = FitCastTheme.colors
    val weather = state.weather
    val rec = state.recommendation
    val tempInt = weather?.temperature?.toInt()
    val isRainy = rec?.bringUmbrella == true || (weather?.rainProbability ?: 0) >= 50
    val hasClothes = state.wardrobeItems.isNotEmpty()

    val weatherEditionSubtitle = when {
        tempInt == null -> "EDISI PADANAN HARIAN"
        isRainy -> "EDISI HUJAN RINGAN • ${tempInt}°C"
        tempInt >= 28 -> "EDISI CERAH HANGAT • ${tempInt}°C"
        tempInt < 20 -> "EDISI SEJUK LAYERING • ${tempInt}°C"
        else -> "EDISI NYAMAN • ${tempInt}°C"
    }
    val weatherPillLabel = when {
        tempInt == null -> "Atur Lokasi Cuaca"
        isRainy -> "${tempInt}°C • Hujan Ringan"
        tempInt >= 28 -> "${tempInt}°C • Cerah Terik"
        tempInt < 20 -> "${tempInt}°C • Sejuk"
        else -> "${tempInt}°C • Berawan"
    }
    val panelTitle = when {
        isRainy -> "Smart Rainy Layering"
        tempInt != null && tempInt >= 28 -> "Light Breathable Fit"
        else -> "Smart Daily Layering"
    }
    val panelSubtitle = when {
        !hasClothes -> "Tambahkan pakaian ke lemarimu untuk mulai memadukan."
        isRainy -> "Cocok untuk cuaca sejuk & berangin"
        tempInt != null && tempInt >= 28 -> "Pilihan bahan ringan & adem sepanjang hari"
        else -> "Harmoni warna & kenyamanan aktivitas harian"
    }

    val displayedItems = remember(rec, state.wardrobeItems) {
        val fromRec = listOfNotNull(rec?.outer, rec?.top, rec?.bottom, rec?.shoes)
        if (fromRec.isNotEmpty()) fromRec else state.wardrobeItems.filter { it.isClean }.take(4)
    }
    val paletteItems = remember(displayedItems) {
        displayedItems.distinctBy { it.colorHex.uppercase() }
    }
    val cleanItemsForSlot = remember(state.wardrobeItems, state.selectedStudioSlot) {
        val bySlot = state.wardrobeItems.filter { it.isClean && it.category == state.selectedStudioSlot }
        if (bySlot.isNotEmpty()) bySlot else state.wardrobeItems.filter { it.isClean }
    }
    val activeSlotItem = when (state.selectedStudioSlot) {
        WardrobeCategory.TOP -> rec?.top
        WardrobeCategory.BOTTOM -> rec?.bottom
        WardrobeCategory.SHOES -> rec?.shoes
        WardrobeCategory.OUTER -> rec?.outer
        else -> rec?.top
    }
    val isActiveSlotLocked = state.lockedCategories.contains(state.selectedStudioSlot)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        },
        topBar = {
            FitCastTopBar(
                cityName = weather?.cityName,
                temperatureCelsius = tempInt,
                onLocationClick = onLocationClick,
                onNotificationClick = onNotificationClick,
                onProfileClick = onProfileClick,
                isLoadingWeather = state.isLoadingWeather,
                hasUnreadNotification = state.laundryCount > 0,
                notificationBadgeColor = colors.voltLime
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = FitCastDimens.Grid2, vertical = FitCastDimens.Grid2),
            verticalArrangement = Arrangement.spacedBy(FitCastDimens.Grid2)
        ) {
            // Sub-header: Mix & Match Studio + Acak pill button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.studio_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = weatherEditionSubtitle,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.6.sp,
                        color = colors.mutedText
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.subtleBorder),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .heightIn(min = FitCastDimens.MinTouchTarget)
                        .clip(CircleShape)
                        .clickable(enabled = hasClothes, role = Role.Button, onClick = onShuffleClick)
                ) {
                    Row(
                        modifier = Modifier
                            .alpha(if (hasClothes) 1f else 0.5f)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = ElectricCobalt,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.action_shuffle),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (!state.studioHintSeen && hasClothes) {
                FirstTimeHintCard(
                    title = stringResource(R.string.hint_studio_title),
                    body = stringResource(R.string.hint_studio_body),
                    onDismiss = onDismissHint
                )
            }

            if (state.weatherError != null) {
                FitCastOfflineBanner(onRetry = onRetryWeather)
            }

            // Editorial Preview Canvas (Radius 24dp)
            // Empty state: Studio shadow silhouette in background + floating "Belum ada pakaian" popup.
            // Populated state: Popup & shadow removed -> clean real outfit canvas + hotspots + right action dock.
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.subtleBorder),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(StudioCanvasTop, Color(0xFF6B7478), StudioCanvasBottom)
                            )
                        )
                ) {
                    if (!hasClothes) {
                        // Subtle shadow silhouette backdrop mimicking the studio layering composition
                        StudioEmptyShadowBackdrop(modifier = Modifier.fillMaxSize())

                        // Dim overlay + Floating Empty Popup Card
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.42f))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                border = BorderStroke(1.dp, colors.subtleBorder),
                                shadowElevation = 10.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(VoltLime.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Checkroom,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.studio_empty_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = stringResource(R.string.studio_empty_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.mutedText,
                                        textAlign = TextAlign.Center
                                    )
                                    FitCastPrimaryButton(
                                        text = stringResource(R.string.action_add_item),
                                        onClick = onAddItemClick,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        // Populated Real Outfit Preview Canvas (shadow & popup removed!)
                        AnimatedContent(
                            targetState = state.shuffleNonce to displayedItems,
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
                            label = "studioEditorialCanvas",
                            modifier = Modifier.fillMaxSize()
                        ) { (_, itemsOnCanvas) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 12.dp, end = 64.dp, top = 54.dp, bottom = 52.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                itemsOnCanvas.take(3).forEach { garment ->
                                    val isLocked = state.lockedCategories.contains(garment.category)
                                    val isSlotSelected = state.selectedStudioSlot == garment.category
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable(role = Role.Button) {
                                                onSelectSlot(garment.category)
                                                onToggleLock(garment.category, garment)
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(170.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(PureWhite.copy(alpha = 0.10f))
                                                .border(
                                                    width = if (isLocked || isSlotSelected) 1.5.dp else 0.dp,
                                                    color = if (isLocked) VoltLime else PureWhite.copy(alpha = 0.35f),
                                                    shape = RoundedCornerShape(16.dp)
                                                )
                                                .padding(6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            GarmentVisualImage(
                                                item = garment,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }

                                        // Hotspot Pin Pill below garment
                                        Surface(
                                            shape = CircleShape,
                                            color = ObsidianDark.copy(alpha = 0.86f),
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = if (isLocked) VoltLime else PureWhite.copy(alpha = 0.25f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isLocked) VoltLime else PureWhite)
                                                )
                                                Text(
                                                    text = garment.name,
                                                    fontFamily = PlusJakartaSans,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    color = PureWhite,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Right floating vertical dock (Lock, Shuffle, Favorite)
                        Surface(
                            shape = CircleShape,
                            color = ObsidianDark.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.14f)),
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 10.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = { onToggleLock(state.selectedStudioSlot, activeSlotItem) },
                                    enabled = activeSlotItem != null,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(if (isActiveSlotLocked) VoltLime else Color.Transparent)
                                ) {
                                    Icon(
                                        imageVector = if (isActiveSlotLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                        contentDescription = stringResource(
                                            if (isActiveSlotLocked) R.string.studio_unlock_cd else R.string.studio_lock_cd,
                                            state.selectedStudioSlot
                                        ),
                                        tint = if (isActiveSlotLocked) ObsidianDark else PureWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onShuffleClick,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = stringResource(R.string.action_shuffle),
                                        tint = PureWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onToggleFavorite,
                                    enabled = displayedItems.isNotEmpty(),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = if (state.isFavoriteOutfit) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = stringResource(
                                            if (state.isFavoriteOutfit) R.string.studio_unfavorite_cd
                                            else R.string.studio_favorite_cd
                                        ),
                                        tint = if (state.isFavoriteOutfit) Color(0xFFEF4444) else PureWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Top-left white weather badge
                    Surface(
                        shape = CircleShape,
                        color = PureWhite.copy(alpha = 0.94f),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    isRainy -> Icons.Outlined.WaterDrop
                                    tempInt != null && tempInt >= 28 -> Icons.Outlined.WbSunny
                                    else -> Icons.Outlined.Cloud
                                },
                                contentDescription = null,
                                tint = ElectricCobalt,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = weatherPillLabel,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = ObsidianDark
                            )
                        }
                    }

                    // Bottom pills: Preview Kombinasi (left) & Kombinasi X / Y (right)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = PureWhite.copy(alpha = 0.92f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CenterFocusWeak,
                                    contentDescription = null,
                                    tint = ElectricCobalt,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Preview Kombinasi",
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = ObsidianDark
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = ObsidianDark.copy(alpha = 0.86f)
                        ) {
                            Text(
                                text = "Kombinasi ${state.combinationIndex} / ${state.totalCombinations}",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = VoltLime,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Dark Editorial Panel (#141A18, Radius 24dp)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = StudioPanelDark,
                border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.08f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Title + Pakai Volt Lime CTA
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = panelTitle,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = PureWhite
                            )
                            Text(
                                text = panelSubtitle,
                                fontFamily = PlusJakartaSans,
                                fontSize = 12.sp,
                                color = PureWhite.copy(alpha = 0.65f)
                            )
                        }

                        Button(
                            onClick = onWearOutfit,
                            enabled = hasClothes && displayedItems.isNotEmpty() && !state.isWearingOutfit,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VoltLime,
                                contentColor = ObsidianDark,
                                disabledContainerColor = PureWhite.copy(alpha = 0.14f),
                                disabledContentColor = PureWhite.copy(alpha = 0.45f)
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = FitCastDimens.MinTouchTarget)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_wear_short),
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    // Dynamic Color Palette Row
                    if (paletteItems.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                paletteItems.take(4).forEach { item ->
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(parseGarmentColor(item.colorHex))
                                            .border(2.dp, StudioPanelDark, CircleShape)
                                    )
                                }
                            }
                            Text(
                                text = "PALET ${paletteItems.size} WARNA",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.7.sp,
                                color = PureWhite.copy(alpha = 0.65f)
                            )
                        }
                    }

                    // Quick Swap Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ganti Cepat Koleksi Lemari",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = PureWhite
                        )
                        TextButton(
                            onClick = onSeeAllWardrobe,
                            modifier = Modifier.defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
                        ) {
                            Text(
                                text = "LIHAT SEMUA",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                letterSpacing = 0.6.sp,
                                color = VoltLime
                            )
                        }
                    }

                    if (hasClothes) {
                        // Slot filter chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val slots = listOf(
                                WardrobeCategory.TOP to R.string.category_top,
                                WardrobeCategory.BOTTOM to R.string.category_bottom,
                                WardrobeCategory.SHOES to R.string.category_shoes,
                                WardrobeCategory.OUTER to R.string.category_outer
                            )
                            items(slots, key = { it.first }) { (catKey, labelRes) ->
                                FitCastChip(
                                    label = stringResource(labelRes),
                                    selected = state.selectedStudioSlot == catKey,
                                    onClick = { onSelectSlot(catKey) }
                                )
                            }
                        }

                        // Carousel thumbnails
                        val activeIds = displayedItems.map { it.id }.toSet()
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(cleanItemsForSlot, key = { it.id }) { item ->
                                val isSelected = item.id in activeIds
                                StudioQuickSwapTile(
                                    item = item,
                                    isSelected = isSelected,
                                    onClick = { onQuickSwapItem(item) }
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Koleksi bajumu akan muncul di sini setelah kamu menambahkan pakaian.",
                            fontFamily = PlusJakartaSans,
                            fontSize = 12.sp,
                            color = PureWhite.copy(alpha = 0.55f)
                        )
                    }

                    // Bottom Weather/Material Strip
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PureWhite.copy(alpha = 0.06f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isRainy) Icons.Outlined.WaterDrop else Icons.Outlined.Checkroom,
                                contentDescription = null,
                                tint = ElectricCobalt,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isRainy) {
                                    "Tahan cipratan air hujan & angin • Water-Repellent"
                                } else {
                                    "Kombinasi nyaman untuk aktivitas harianmu"
                                },
                                fontFamily = PlusJakartaSans,
                                fontSize = 12.sp,
                                color = PureWhite.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Subtle studio silhouette shadow rendered behind the empty popup card
 * when the user hasn't added any clothes yet.
 */
@Composable
private fun StudioEmptyShadowBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shadowColor = Color(0xFF1A2225).copy(alpha = 0.42f)

        // Outer jacket silhouette shadow
        val jacket = Path().apply {
            moveTo(w * 0.24f, h * 0.22f)
            lineTo(w * 0.76f, h * 0.22f)
            lineTo(w * 0.84f, h * 0.48f)
            lineTo(w * 0.70f, h * 0.52f)
            lineTo(w * 0.66f, h * 0.36f)
            lineTo(w * 0.66f, h * 0.60f)
            lineTo(w * 0.34f, h * 0.60f)
            lineTo(w * 0.34f, h * 0.36f)
            lineTo(w * 0.30f, h * 0.52f)
            lineTo(w * 0.16f, h * 0.48f)
            close()
        }
        drawPath(path = jacket, color = shadowColor)

        // Inner top highlight silhouette
        drawRoundRect(
            color = PureWhite.copy(alpha = 0.14f),
            topLeft = Offset(w * 0.41f, h * 0.27f),
            size = Size(w * 0.18f, h * 0.28f),
            cornerRadius = CornerRadius(18f, 18f)
        )

        // Bottom trousers shadow silhouette
        drawRoundRect(
            color = PureWhite.copy(alpha = 0.16f),
            topLeft = Offset(w * 0.38f, h * 0.58f),
            size = Size(w * 0.24f, h * 0.30f),
            cornerRadius = CornerRadius(20f, 20f)
        )
    }
}

@Composable
private fun StudioQuickSwapTile(
    item: WardrobeItemEntity,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.size(76.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(PureWhite.copy(alpha = 0.08f))
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) VoltLime else PureWhite.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                GarmentVisualImage(
                    item = item,
                    preferThumbnail = true,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = VoltLime,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .background(StudioPanelDark, CircleShape)
                )
            }
        }
        Text(
            text = item.name,
            fontFamily = PlusJakartaSans,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) VoltLime else PureWhite.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun FirstTimeHintCard(
    title: String,
    body: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FitCastTheme.colors
    Surface(
        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
        color = colors.softIceTint,
        border = BorderStroke(1.dp, colors.electricCobalt.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(FitCastDimens.Grid2),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = colors.electricCobalt,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSoftIceTint
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
                ) {
                    Text(
                        text = stringResource(R.string.hint_dismiss),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 820)
@Composable
private fun StudioScreenEmptyPreview() {
    FitCastTheme {
        StudioScreenContent(
            state = HomeUiState(studioHintSeen = true),
            snackbarHostState = remember { SnackbarHostState() },
            onLocationClick = {},
            onRetryWeather = {},
            onNotificationClick = {},
            onProfileClick = {},
            onAddItemClick = {},
            onDismissHint = {},
            onSelectSlot = {},
            onShuffleClick = {},
            onToggleLock = { _, _ -> },
            onToggleFavorite = {},
            onQuickSwapItem = {},
            onWearOutfit = {},
            onSeeAllWardrobe = {}
        )
    }
}
