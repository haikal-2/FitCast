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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AutoAwesome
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.rotate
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.fitcast.cuacagaya.R
import com.fitcast.cuacagaya.data.local.entity.WardrobeCategory
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.data.local.entity.WarmthLevel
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
import java.io.File

private val StudioPanelDark = Color(0xFF141A18)
private val StudioConcreteTop = Color(0xFF566064)
private val StudioConcreteMid = Color(0xFF6F797D)
private val StudioConcreteBottom = Color(0xFF939B9E)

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
        onGenerateAiLookbook = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.generateAiStudioLookbook()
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
    onGenerateAiLookbook: () -> Unit = {},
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

    val cleanWardrobe = remember(state.wardrobeItems) { state.wardrobeItems.filter { it.isClean } }
    val outerItem = rec?.outer ?: cleanWardrobe.firstOrNull { it.category == WardrobeCategory.OUTER }
    val topItem = rec?.top ?: cleanWardrobe.firstOrNull { it.category == WardrobeCategory.TOP }
    val bottomItem = rec?.bottom ?: cleanWardrobe.firstOrNull { it.category == WardrobeCategory.BOTTOM }
    val shoesItem = rec?.shoes ?: cleanWardrobe.firstOrNull { it.category == WardrobeCategory.SHOES }

    val displayedItems = remember(outerItem, topItem, bottomItem, shoesItem, cleanWardrobe) {
        listOfNotNull(outerItem, topItem, bottomItem, shoesItem).ifEmpty { cleanWardrobe.take(4) }
    }
    val paletteItems = remember(displayedItems) {
        displayedItems.distinctBy { it.colorHex.uppercase() }
    }
    val activeSlotItem = when (state.selectedStudioSlot) {
        WardrobeCategory.OUTER -> outerItem
        WardrobeCategory.TOP -> topItem
        WardrobeCategory.BOTTOM -> bottomItem
        WardrobeCategory.SHOES -> shoesItem
        else -> topItem ?: outerItem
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

            // Editorial Concrete Studio Canvas (EXACT staggered layered flat-lay composition!)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.subtleBorder),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(430.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Concrete architectural studio wall backdrop matching the reference photo
                    ConcreteStudioBackdrop(modifier = Modifier.fillMaxSize())

                    if (!hasClothes) {
                        // Subtle shadow silhouette behind the empty popup card
                        StudioEmptyShadowBackdrop(modifier = Modifier.fillMaxSize())

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.42f))
                                .padding(22.dp),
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
                        // Populated Studio: Empty shadow & popup completely removed!
                        val lookbookFile = state.aiLookbookPath?.let(::File)?.takeIf { it.exists() }
                        AnimatedContent(
                            targetState = Triple(state.shuffleNonce, lookbookFile?.absolutePath, displayedItems),
                            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(150)) },
                            label = "studioLookbookLayer",
                            modifier = Modifier.fillMaxSize()
                        ) { (_, aiPath, _) ->
                            if (!aiPath.isNullOrBlank()) {
                                // Seamless photorealistic Nano Banana AI Lookbook flat-lay
                                AsyncImage(
                                    model = File(aiPath),
                                    contentDescription = "AI Lookbook Studio",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                // Exact staggered vertical layered flat-lay (NOT side-by-side!):
                                // Outer + Top layered upper-center, Bottom angled below, Shoes bottom-right
                                Box(modifier = Modifier.fillMaxSize()) {
                                    // 1. Bottom garment (angled lower-center, just like the chino in the reference)
                                    if (bottomItem != null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .offset(x = 18.dp, y = (-34).dp)
                                                .size(width = 195.dp, height = 180.dp)
                                                .rotate(-12f)
                                        ) {
                                            GarmentVisualImage(
                                                item = bottomItem,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }

                                    // 2. Shoes (tucked cleanly lower-right if present)
                                    if (shoesItem != null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .offset(x = (-58).dp, y = (-42).dp)
                                                .size(width = 104.dp, height = 86.dp)
                                                .rotate(-8f)
                                        ) {
                                            GarmentVisualImage(
                                                item = shoesItem,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }

                                    // 3. Outer jacket/hoodie (hero upper-center, angled slightly like reference)
                                    if (outerItem != null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .offset(x = (-8).dp, y = 42.dp)
                                                .size(width = 250.dp, height = 215.dp)
                                                .rotate(-5f)
                                        ) {
                                            GarmentVisualImage(
                                                item = outerItem,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }

                                    // 4. Inner Top shirt/tee (layered cleanly over center of Outer or hero upper-center)
                                    if (topItem != null) {
                                        val hasOuter = outerItem != null
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .offset(
                                                    x = if (hasOuter) 6.dp else 0.dp,
                                                    y = if (hasOuter) 104.dp else 52.dp
                                                )
                                                .size(
                                                    width = if (hasOuter) 142.dp else 230.dp,
                                                    height = if (hasOuter) 136.dp else 205.dp
                                                )
                                                .rotate(if (hasOuter) -2f else -3f)
                                        ) {
                                            GarmentVisualImage(
                                                item = topItem,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Subtle dark scrim only while Nano Banana AI Lookbook is rendering
                        if (state.isGeneratingLookbook) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = ObsidianDark.copy(alpha = 0.92f),
                                    border = BorderStroke(1.dp, VoltLime.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = VoltLime,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Nano Banana AI meracik lookbook…",
                                            fontFamily = PlusJakartaSans,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = PureWhite
                                        )
                                    }
                                }
                            }
                        }

                        // Floating Editorial Hotspot Pin Labels (EXACTLY positioned like reference screenshot!)
                        if (outerItem != null) {
                            EditorialHotspotPin(
                                item = outerItem,
                                traitTag = if (outerItem.suitableForRain) "Anti-Air" else warmthTraitLabel(outerItem.warmthLevel),
                                isSelectedOrLocked = state.lockedCategories.contains(WardrobeCategory.OUTER) ||
                                    state.selectedStudioSlot == WardrobeCategory.OUTER,
                                onClick = {
                                    onSelectSlot(WardrobeCategory.OUTER)
                                    onToggleLock(WardrobeCategory.OUTER, outerItem)
                                },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = 16.dp, top = 84.dp, end = 66.dp)
                            )
                        }
                        if (topItem != null) {
                            EditorialHotspotPin(
                                item = topItem,
                                traitTag = warmthTraitLabel(topItem.warmthLevel),
                                isSelectedOrLocked = state.lockedCategories.contains(WardrobeCategory.TOP) ||
                                    state.selectedStudioSlot == WardrobeCategory.TOP,
                                onClick = {
                                    onSelectSlot(WardrobeCategory.TOP)
                                    onToggleLock(WardrobeCategory.TOP, topItem)
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 42.dp, bottom = 14.dp, end = 66.dp)
                            )
                        }
                        if (bottomItem != null) {
                            EditorialHotspotPin(
                                item = bottomItem,
                                traitTag = bottomItem.style.lowercase().replaceFirstChar { it.uppercase() },
                                isSelectedOrLocked = state.lockedCategories.contains(WardrobeCategory.BOTTOM) ||
                                    state.selectedStudioSlot == WardrobeCategory.BOTTOM,
                                onClick = {
                                    onSelectSlot(WardrobeCategory.BOTTOM)
                                    onToggleLock(WardrobeCategory.BOTTOM, bottomItem)
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 22.dp, bottom = 74.dp, end = 66.dp)
                            )
                        }

                        // Right Floating Vertical Dock (Lock, Shuffle, Favorite, AI Studio Render)
                        Surface(
                            shape = CircleShape,
                            color = ObsidianDark.copy(alpha = 0.80f),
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
                                IconButton(
                                    onClick = onGenerateAiLookbook,
                                    enabled = !state.isGeneratingLookbook && displayedItems.isNotEmpty(),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = "Render AI Lookbook",
                                        tint = if (state.aiLookbookPath != null) VoltLime else PureWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Top-left white weather pill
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

            // Bottom Dark Editorial Panel (#141A18, Radius 24dp) — EXACT match to reference!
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

                    // Quick Swap Collection Header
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
                        val activeIds = displayedItems.map { it.id }.toSet()
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(cleanWardrobe, key = { it.id }) { item ->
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

private fun warmthTraitLabel(warmthLevel: String): String = when (warmthLevel) {
    WarmthLevel.LIGHT -> "Katun Ringan"
    WarmthLevel.HEAVY -> "Tebal Hangat"
    else -> "Nyaman Harian"
}

@Composable
private fun EditorialHotspotPin(
    item: WardrobeItemEntity,
    traitTag: String,
    isSelectedOrLocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Circular target pin dot (Volt Lime glowing ring when active/locked, crisp white otherwise)
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    if (isSelectedOrLocked) VoltLime.copy(alpha = 0.35f)
                    else PureWhite.copy(alpha = 0.25f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (isSelectedOrLocked) VoltLime else PureWhite),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(ObsidianDark)
                )
            }
        }

        // Dark frosted floating label pill
        Surface(
            shape = CircleShape,
            color = ObsidianDark.copy(alpha = 0.82f),
            border = BorderStroke(
                width = 1.dp,
                color = if (isSelectedOrLocked) VoltLime.copy(alpha = 0.65f) else PureWhite.copy(alpha = 0.14f)
            )
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = PureWhite, fontWeight = FontWeight.Bold)) {
                        append(item.name)
                    }
                    withStyle(SpanStyle(color = if (isSelectedOrLocked) VoltLime else PureWhite.copy(alpha = 0.68f), fontWeight = FontWeight.Medium)) {
                        append("  $traitTag")
                    }
                },
                fontFamily = PlusJakartaSans,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun ConcreteStudioBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(StudioConcreteTop, StudioConcreteMid, StudioConcreteBottom)
            )
        )
        // Subtle architectural concrete wall seams matching editorial studio background
        val seamColor = Color.Black.copy(alpha = 0.08f)
        drawLine(seamColor, Offset(size.width * 0.25f, 0f), Offset(size.width * 0.25f, size.height), strokeWidth = 1.5f)
        drawLine(seamColor, Offset(size.width * 0.68f, 0f), Offset(size.width * 0.68f, size.height), strokeWidth = 1.5f)
        drawLine(seamColor, Offset(0f, size.height * 0.48f), Offset(size.width, size.height * 0.48f), strokeWidth = 1.5f)
        // Soft studio top vignette
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.22f)),
                center = Offset(size.width * 0.5f, size.height * 0.46f),
                radius = size.maxDimension * 0.72f
            )
        )
    }
}

@Composable
private fun StudioEmptyShadowBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shadowColor = Color(0xFF1A2225).copy(alpha = 0.45f)

        val jacket = Path().apply {
            moveTo(w * 0.24f, h * 0.18f)
            lineTo(w * 0.76f, h * 0.18f)
            lineTo(w * 0.86f, h * 0.42f)
            lineTo(w * 0.72f, h * 0.46f)
            lineTo(w * 0.66f, h * 0.32f)
            lineTo(w * 0.66f, h * 0.56f)
            lineTo(w * 0.34f, h * 0.56f)
            lineTo(w * 0.34f, h * 0.32f)
            lineTo(w * 0.28f, h * 0.46f)
            lineTo(w * 0.14f, h * 0.42f)
            close()
        }
        drawPath(path = jacket, color = shadowColor)

        drawRoundRect(
            color = PureWhite.copy(alpha = 0.16f),
            topLeft = Offset(w * 0.41f, h * 0.23f),
            size = Size(w * 0.18f, h * 0.28f),
            cornerRadius = CornerRadius(18f, 18f)
        )

        drawRoundRect(
            color = PureWhite.copy(alpha = 0.18f),
            topLeft = Offset(w * 0.39f, h * 0.54f),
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

@Preview(showBackground = true, widthDp = 360, heightDp = 880)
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
