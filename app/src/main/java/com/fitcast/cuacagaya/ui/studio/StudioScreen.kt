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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.ui.draw.clip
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitcast.cuacagaya.R
import com.fitcast.cuacagaya.data.local.entity.WardrobeCategory
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.ui.components.FitCastChip
import com.fitcast.cuacagaya.ui.components.FitCastEmptyState
import com.fitcast.cuacagaya.ui.components.FitCastOfflineBanner
import com.fitcast.cuacagaya.ui.components.FitCastPrimaryButton
import com.fitcast.cuacagaya.ui.components.FitCastSecondaryButton
import com.fitcast.cuacagaya.ui.components.FitCastTopBar
import com.fitcast.cuacagaya.ui.components.GarmentVisualImage
import com.fitcast.cuacagaya.ui.components.parseGarmentColor
import com.fitcast.cuacagaya.ui.home.CityPickerDialog
import com.fitcast.cuacagaya.ui.home.HomeUiState
import com.fitcast.cuacagaya.ui.home.HomeViewModel
import com.fitcast.cuacagaya.ui.home.NotificationBriefingDialog
import com.fitcast.cuacagaya.ui.theme.FitCastDimens
import com.fitcast.cuacagaya.ui.theme.FitCastTheme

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

    val displayedItems = remember(rec) {
        listOfNotNull(rec?.top, rec?.bottom, rec?.shoes, rec?.outer)
    }
    val paletteItems = remember(displayedItems) {
        displayedItems.distinctBy { it.colorHex.uppercase() }
    }
    val cleanItemsForSlot = remember(state.wardrobeItems, state.selectedStudioSlot) {
        state.wardrobeItems.filter { it.isClean && it.category == state.selectedStudioSlot }
    }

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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.studio_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (state.favoriteOutfits.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.studio_favorites_count, state.favoriteOutfits.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText
                        )
                    }
                }

                if (state.wardrobeItems.isNotEmpty()) {
                    FitCastSecondaryButton(
                        text = stringResource(R.string.action_shuffle),
                        onClick = onShuffleClick,
                        leadingIcon = Icons.Rounded.Sync
                    )
                }
            }

            // First-time Studio Hint Banner
            if (!state.studioHintSeen) {
                FirstTimeHintCard(
                    title = stringResource(R.string.hint_studio_title),
                    body = stringResource(R.string.hint_studio_body),
                    onDismiss = onDismissHint
                )
            }

            if (state.weatherError != null) {
                FitCastOfflineBanner(onRetry = onRetryWeather)
            }

            if (state.wardrobeItems.isEmpty()) {
                FitCastEmptyState(
                    icon = Icons.Outlined.Checkroom,
                    title = stringResource(R.string.studio_empty_title),
                    subtitle = stringResource(R.string.studio_empty_subtitle),
                    actionLabel = stringResource(R.string.action_add_item),
                    onActionClick = onAddItemClick
                )
            } else {
                // Clean 2x2 Slot Grid: photos have ZERO overlapping labels or pins!
                AnimatedContent(
                    targetState = state.shuffleNonce to rec,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                    label = "studioSlotGrid"
                ) { (_, targetRec) ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StudioSlotCard(
                                slotCategory = WardrobeCategory.TOP,
                                slotLabel = stringResource(R.string.category_top),
                                item = targetRec?.top,
                                isSelectedSlot = state.selectedStudioSlot == WardrobeCategory.TOP,
                                isLocked = state.lockedCategories.contains(WardrobeCategory.TOP),
                                onCardClick = { onSelectSlot(WardrobeCategory.TOP) },
                                onToggleLock = { onToggleLock(WardrobeCategory.TOP, targetRec?.top) },
                                modifier = Modifier.weight(1f)
                            )
                            StudioSlotCard(
                                slotCategory = WardrobeCategory.BOTTOM,
                                slotLabel = stringResource(R.string.category_bottom),
                                item = targetRec?.bottom,
                                isSelectedSlot = state.selectedStudioSlot == WardrobeCategory.BOTTOM,
                                isLocked = state.lockedCategories.contains(WardrobeCategory.BOTTOM),
                                onCardClick = { onSelectSlot(WardrobeCategory.BOTTOM) },
                                onToggleLock = { onToggleLock(WardrobeCategory.BOTTOM, targetRec?.bottom) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StudioSlotCard(
                                slotCategory = WardrobeCategory.SHOES,
                                slotLabel = stringResource(R.string.category_shoes),
                                item = targetRec?.shoes,
                                isSelectedSlot = state.selectedStudioSlot == WardrobeCategory.SHOES,
                                isLocked = state.lockedCategories.contains(WardrobeCategory.SHOES),
                                onCardClick = { onSelectSlot(WardrobeCategory.SHOES) },
                                onToggleLock = { onToggleLock(WardrobeCategory.SHOES, targetRec?.shoes) },
                                modifier = Modifier.weight(1f)
                            )
                            StudioSlotCard(
                                slotCategory = WardrobeCategory.OUTER,
                                slotLabel = stringResource(R.string.category_outer),
                                item = targetRec?.outer,
                                isSelectedSlot = state.selectedStudioSlot == WardrobeCategory.OUTER,
                                isLocked = state.lockedCategories.contains(WardrobeCategory.OUTER),
                                onCardClick = { onSelectSlot(WardrobeCategory.OUTER) },
                                onToggleLock = { onToggleLock(WardrobeCategory.OUTER, targetRec?.outer) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Outfit Actions: Favorite + Wear
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, colors.subtleBorder),
                        modifier = Modifier.size(FitCastDimens.MinTouchTarget)
                    ) {
                        IconButton(
                            onClick = onToggleFavorite,
                            enabled = displayedItems.isNotEmpty()
                        ) {
                            Icon(
                                imageVector = if (state.isFavoriteOutfit) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = stringResource(
                                    if (state.isFavoriteOutfit) R.string.studio_unfavorite_cd
                                    else R.string.studio_favorite_cd
                                ),
                                tint = if (state.isFavoriteOutfit) colors.dangerText else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    FitCastPrimaryButton(
                        text = stringResource(R.string.action_wear_today),
                        onClick = onWearOutfit,
                        enabled = displayedItems.isNotEmpty() && !state.isWearingOutfit,
                        isLoading = state.isWearingOutfit,
                        leadingIcon = Icons.Outlined.CheckCircle,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Dynamic Palette: strictly derived from currently displayed items only
                if (paletteItems.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, colors.subtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(FitCastDimens.Grid2),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.studio_palette_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (!rec?.harmonyLabel.isNullOrBlank()) {
                                    Text(
                                        text = rec.harmonyLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.voltLime
                                    )
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(paletteItems, key = { it.id }) { item ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(parseGarmentColor(item.colorHex))
                                                .border(1.dp, colors.subtleBorder, CircleShape)
                                        )
                                        Text(
                                            text = item.colorName.ifBlank { item.colorHex },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.mutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Swap Per Slot Panel
                Surface(
                    shape = RoundedCornerShape(FitCastDimens.RadiusHero),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(FitCastDimens.Grid2),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.studio_quick_swap_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TextButton(
                                onClick = onSeeAllWardrobe,
                                modifier = Modifier.defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
                            ) {
                                Text(
                                    text = stringResource(R.string.action_see_all),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.electricCobalt
                                )
                            }
                        }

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

                        if (cleanItemsForSlot.isEmpty()) {
                            Text(
                                text = stringResource(R.string.studio_slot_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedText,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            val activeSlotItemId = when (state.selectedStudioSlot) {
                                WardrobeCategory.TOP -> rec?.top?.id
                                WardrobeCategory.BOTTOM -> rec?.bottom?.id
                                WardrobeCategory.SHOES -> rec?.shoes?.id
                                WardrobeCategory.OUTER -> rec?.outer?.id
                                else -> null
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                items(cleanItemsForSlot, key = { it.id }) { item ->
                                    val isSelected = item.id == activeSlotItemId
                                    StudioQuickSwapTile(
                                        item = item,
                                        isSelected = isSelected,
                                        onClick = { onQuickSwapItem(item) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSlotCard(
    slotCategory: String,
    slotLabel: String,
    item: WardrobeItemEntity?,
    isSelectedSlot: Boolean,
    isLocked: Boolean,
    onCardClick: () -> Unit,
    onToggleLock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FitCastTheme.colors
    @Suppress("UNUSED_VARIABLE")
    val categoryKey = slotCategory

    Surface(
        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelectedSlot) 2.dp else 1.dp,
            color = if (isSelectedSlot) colors.voltLime else colors.subtleBorder
        ),
        modifier = modifier
            .clip(RoundedCornerShape(FitCastDimens.RadiusCard))
            .clickable(role = Role.Button, onClick = onCardClick)
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Pure photo container — NO text labels or pins overlaid on the garment photo.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.garmentBackdrop),
                contentAlignment = Alignment.Center
            ) {
                GarmentVisualImage(
                    item = item,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                )
            }

            // Metadata & lock control positioned cleanly BELOW the photo.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slotLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelectedSlot) colors.voltLime else colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item?.name ?: stringResource(R.string.studio_slot_empty),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onToggleLock,
                    enabled = item != null,
                    modifier = Modifier.size(FitCastDimens.MinTouchTarget)
                ) {
                    Icon(
                        imageVector = if (isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                        contentDescription = stringResource(
                            if (isLocked) R.string.studio_unlock_cd else R.string.studio_lock_cd,
                            slotLabel
                        ),
                        tint = if (isLocked) colors.voltLime else colors.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioQuickSwapTile(
    item: WardrobeItemEntity,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = FitCastTheme.colors
    Column(
        modifier = Modifier
            .width(96.dp)
            .clip(RoundedCornerShape(FitCastDimens.RadiusCard))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.garmentBackdrop)
                .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) colors.voltLime else colors.subtleBorder,
                    shape = RoundedCornerShape(12.dp)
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = colors.voltLime,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) colors.voltLime else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
                        color = colors.voltLime
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun StudioScreenEmptyPreview() {
    FitCastTheme {
        StudioScreenContent(
            state = HomeUiState(studioHintSeen = false),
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
