package com.fitcast.cuacagaya.ui.wardrobe

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitcast.cuacagaya.R
import com.fitcast.cuacagaya.data.local.entity.ColorTone
import com.fitcast.cuacagaya.data.local.entity.OutfitStyle
import com.fitcast.cuacagaya.data.local.entity.WardrobeCategory
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.data.local.entity.WarmthLevel
import com.fitcast.cuacagaya.data.local.entity.WeatherCacheEntity
import com.fitcast.cuacagaya.ui.components.FitCastChip
import com.fitcast.cuacagaya.ui.components.FitCastEmptyState
import com.fitcast.cuacagaya.ui.components.FitCastPrimaryButton
import com.fitcast.cuacagaya.ui.components.FitCastTopBar
import com.fitcast.cuacagaya.ui.components.GarmentVisualImage
import com.fitcast.cuacagaya.ui.home.CityPickerDialog
import com.fitcast.cuacagaya.ui.home.HomeUiState
import com.fitcast.cuacagaya.ui.home.NotificationBriefingDialog
import com.fitcast.cuacagaya.ui.studio.FirstTimeHintCard
import com.fitcast.cuacagaya.ui.theme.ElectricCobalt
import com.fitcast.cuacagaya.ui.theme.FitCastDimens
import com.fitcast.cuacagaya.ui.theme.FitCastTheme
import com.fitcast.cuacagaya.ui.theme.LaundryRed
import com.fitcast.cuacagaya.ui.theme.ObsidianDark
import com.fitcast.cuacagaya.ui.theme.PlusJakartaSans
import com.fitcast.cuacagaya.ui.theme.PureWhite
import com.fitcast.cuacagaya.ui.theme.SuccessGreen
import com.fitcast.cuacagaya.ui.theme.VoltLime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class LaundryFilterTab(val label: String) {
    ALL("Semua Perlu Dicuci"),
    HIGH_PRIORITY("Prioritas Tinggi"),
    DELICATE("Bahan Halus")
}

@Composable
fun LaundryScreen(
    viewModel: WardrobeViewModel,
    weather: WeatherCacheEntity? = null,
    isLoadingWeather: Boolean = false,
    onAboutClick: () -> Unit = {},
    onRefreshGps: () -> Unit = {},
    onSelectCity: (String) -> Unit = {},
    homeState: HomeUiState? = null,
    onSearchCities: (String) -> Unit = {},
    onClearCitySearch: () -> Unit = {},
    onSelectSearchedCity: (com.fitcast.cuacagaya.data.repository.CitySearchResult) -> Unit = {},
    onUpdateBriefing: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    onDismissLaundryHint: () -> Unit = {}
) {
    val dirtyItems by viewModel.dirtyItems.collectAsStateWithLifecycle()
    val recentlyWashedItems by viewModel.recentlyWashedItems.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    var showCityDialog by remember { mutableStateOf(false) }
    var showNotificationDialog by remember { mutableStateOf(false) }
    var locationDenied by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms.values.any { it }) {
            locationDenied = false
            onRefreshGps()
        } else {
            locationDenied = true
            showCityDialog = true
        }
    }

    LaundryScreenContent(
        dirtyItems = dirtyItems,
        recentlyWashedItems = recentlyWashedItems,
        weather = weather,
        isLoadingWeather = isLoadingWeather,
        showFirstTimeHint = homeState?.laundryHintSeen == false,
        snackbarHostState = snackbarHostState,
        onLocationClick = { showCityDialog = true },
        onNotificationClick = { showNotificationDialog = true },
        onProfileClick = onAboutClick,
        onDismissHint = onDismissLaundryHint,
        onMarkItemWashed = { item ->
            viewModel.washItem(item.id)
            scope.launch {
                snackbarHostState.showSnackbar(
                    resources.getString(R.string.laundry_toast_item_washed, item.name)
                )
            }
        },
        onMarkAllWashed = {
            viewModel.washAll()
            scope.launch {
                snackbarHostState.showSnackbar(resources.getString(R.string.laundry_toast_all_washed))
            }
        }
    )

    if (showCityDialog) {
        CityPickerDialog(
            currentCity = weather?.cityName.orEmpty(),
            showSettingsShortcut = locationDenied,
            searchResults = homeState?.citySearchResults.orEmpty(),
            isSearching = homeState?.isSearchingCities == true,
            searchError = homeState?.citySearchError,
            onSearchQueryChange = onSearchCities,
            onSearchedCitySelected = { city ->
                onSelectSearchedCity(city)
                showCityDialog = false
            },
            onUseGps = {
                showCityDialog = false
                locationLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            },
            onCitySelected = { city ->
                onSelectCity(city)
                showCityDialog = false
            },
            onDismiss = {
                onClearCitySearch()
                showCityDialog = false
            }
        )
    }

    if (showNotificationDialog) {
        NotificationBriefingDialog(
            weather = weather,
            laundryCount = dirtyItems.size,
            briefingEnabled = homeState?.morningBriefingEnabled == true,
            briefingHour = homeState?.morningBriefingHour ?: 6,
            briefingMinute = homeState?.morningBriefingMinute ?: 0,
            onUpdateBriefing = onUpdateBriefing,
            onDismiss = { showNotificationDialog = false }
        )
    }
}

@Composable
internal fun LaundryScreenContent(
    dirtyItems: List<WardrobeItemEntity>,
    recentlyWashedItems: List<WardrobeItemEntity>,
    weather: WeatherCacheEntity?,
    isLoadingWeather: Boolean,
    showFirstTimeHint: Boolean = false,
    snackbarHostState: SnackbarHostState,
    onLocationClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onProfileClick: () -> Unit,
    onDismissHint: () -> Unit = {},
    onMarkItemWashed: (WardrobeItemEntity) -> Unit,
    onMarkAllWashed: () -> Unit
) {
    val fitColors = FitCastTheme.colors
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var selectedFilterName by rememberSaveable { mutableStateOf(LaundryFilterTab.ALL.name) }
    val selectedFilter = remember(selectedFilterName) {
        LaundryFilterTab.entries.firstOrNull { it.name == selectedFilterName } ?: LaundryFilterTab.ALL
    }
    var showFullHistory by rememberSaveable { mutableStateOf(false) }
    var confirmingIds by remember { mutableStateOf(emptySet<Long>()) }
    var collapsingIds by remember { mutableStateOf(emptySet<Long>()) }

    val filteredDirty = remember(dirtyItems, selectedFilter) {
        when (selectedFilter) {
            LaundryFilterTab.ALL -> dirtyItems
            LaundryFilterTab.HIGH_PRIORITY -> dirtyItems.filter {
                it.maxWearBeforeWash <= 2 || it.wearCount >= it.maxWearBeforeWash
            }

            LaundryFilterTab.DELICATE -> dirtyItems.filter { item ->
                item.warmthLevel == WarmthLevel.HEAVY || item.category == WardrobeCategory.OUTER
            }
        }
    }

    val visibleRecentlyWashed = remember(recentlyWashedItems, showFullHistory) {
        if (showFullHistory) recentlyWashedItems else recentlyWashedItems.take(4)
    }

    fun triggerAnimatedWash(item: WardrobeItemEntity) {
        if (confirmingIds.contains(item.id) || collapsingIds.contains(item.id)) return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            confirmingIds = confirmingIds + item.id
            delay(280L)
            collapsingIds = collapsingIds + item.id
            delay(300L)
            onMarkItemWashed(item)
            confirmingIds = confirmingIds - item.id
            collapsingIds = collapsingIds - item.id
        }
    }

    fun triggerAnimatedWashAll() {
        if (dirtyItems.isEmpty() || confirmingIds.isNotEmpty() || collapsingIds.isNotEmpty()) return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val targets = dirtyItems.map { it.id }.toSet()
        scope.launch {
            confirmingIds = confirmingIds + targets
            delay(280L)
            collapsingIds = collapsingIds + targets
            delay(320L)
            onMarkAllWashed()
            confirmingIds = confirmingIds - targets
            collapsingIds = collapsingIds - targets
        }
    }

    val isWashingBatch = confirmingIds.isNotEmpty() || collapsingIds.isNotEmpty()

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
                temperatureCelsius = weather?.temperature?.toInt(),
                onLocationClick = onLocationClick,
                onNotificationClick = onNotificationClick,
                onProfileClick = onProfileClick,
                isLoadingWeather = isLoadingWeather,
                hasUnreadNotification = dirtyItems.isNotEmpty(),
                notificationBadgeColor = LaundryRed,
                weatherIconTint = PureWhite.copy(alpha = 0.85f)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header: Cucian + Cuci Semua CTA
            item(key = "laundry_header", contentType = "header") {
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
                            text = stringResource(R.string.laundry_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.laundry_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = fitColors.mutedText
                        )
                    }

                    FitCastPrimaryButton(
                        text = stringResource(R.string.laundry_wash_all),
                        onClick = { triggerAnimatedWashAll() },
                        enabled = dirtyItems.isNotEmpty() && !isWashingBatch,
                        leadingIcon = Icons.Outlined.LocalLaundryService
                    )
                }
            }

            if (showFirstTimeHint) {
                item(key = "laundry_first_hint", contentType = "hint") {
                    FirstTimeHintCard(
                        title = stringResource(R.string.hint_laundry_title),
                        body = stringResource(R.string.hint_laundry_body),
                        onDismiss = onDismissHint
                    )
                }
            }

            // Status row: • PERLU TINDAKAN SEGERA | 2 Item Menunggu
            item(key = "laundry_status_bar", contentType = "statusBar") {
                val hasDirty = dirtyItems.isNotEmpty()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (hasDirty) LaundryRed else SuccessGreen)
                        )
                        Text(
                            text = stringResource(
                                if (hasDirty) R.string.laundry_status_urgent
                                else R.string.laundry_status_all_clean
                            ),
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            letterSpacing = 0.6.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (hasDirty) fitColors.softDangerTint else fitColors.elevatedSurface
                    ) {
                        Text(
                            text = stringResource(R.string.laundry_waiting_pill, dirtyItems.size),
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (hasDirty) fitColors.dangerText else fitColors.voltLime,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Filter Chips Row
            item(key = "laundry_filter_chips", contentType = "filterChips") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        items = LaundryFilterTab.entries,
                        key = { it.name },
                        contentType = { "laundryChip" }
                    ) { tab ->
                        val label = when (tab) {
                            LaundryFilterTab.ALL -> stringResource(R.string.laundry_filter_all)
                            LaundryFilterTab.HIGH_PRIORITY -> stringResource(R.string.laundry_filter_priority)
                            LaundryFilterTab.DELICATE -> stringResource(R.string.laundry_filter_heavy)
                        }
                        FitCastChip(
                            label = label,
                            selected = selectedFilter == tab,
                            badgeText = if (tab == LaundryFilterTab.ALL) dirtyItems.size.toString() else null,
                            onClick = { selectedFilterName = tab.name }
                        )
                    }
                }
            }

            // Section header: Antrean Cucian
            item(key = "queue_section_header", contentType = "sectionHeader") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.laundry_queue_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.laundry_waiting_count, filteredDirty.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = fitColors.mutedText
                    )
                }
            }

            // Laundry Queue Items or Empty State
            if (filteredDirty.isEmpty()) {
                item(key = "empty_laundry_queue", contentType = "emptyQueue") {
                    FitCastEmptyState(
                        icon = Icons.Filled.CheckCircle,
                        title = stringResource(R.string.laundry_empty_title),
                        subtitle = stringResource(R.string.laundry_empty_subtitle)
                    )
                }
            } else {
                items(
                    items = filteredDirty,
                    key = { "dirty_${it.id}" },
                    contentType = { "laundryQueueCard" }
                ) { item ->
                    val isConfirming = confirmingIds.contains(item.id)
                    val isVisible = !collapsingIds.contains(item.id)

                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(tween(220)),
                        exit = shrinkVertically(animationSpec = tween(300)) + fadeOut(animationSpec = tween(220))
                    ) {
                        LaundryQueueCard(
                            item = item,
                            isConfirmingDone = isConfirming,
                            onCompleteWash = { triggerAnimatedWash(item) }
                        )
                    }
                }
            }

            // Section header: Baru Saja Dicuci (hanya tampil jika ada riwayat cuci nyata)
            if (recentlyWashedItems.isNotEmpty()) {
                item(key = "clean_section_header", contentType = "sectionHeader") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.laundry_recent_title),
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Surface(
                                shape = CircleShape,
                                color = fitColors.softIceTint
                            ) {
                                Text(
                                    text = stringResource(R.string.laundry_recent_done_pill, recentlyWashedItems.size),
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = fitColors.onSoftIceTint,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (recentlyWashedItems.size > 4) {
                            Row(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) { showFullHistory = !showFullHistory }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (showFullHistory) R.string.laundry_history_collapse
                                        else R.string.laundry_history_expand
                                    ),
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = ElectricCobalt
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = ElectricCobalt,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                items(
                    items = visibleRecentlyWashed,
                    key = { "clean_${it.id}" },
                    contentType = { "cleanItemCard" }
                ) { item ->
                    RecentlyWashedCompactCard(
                        item = item,
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun LaundryQueueCard(
    item: WardrobeItemEntity,
    isConfirmingDone: Boolean,
    onCompleteWash: () -> Unit
) {
    val fitColors = FitCastTheme.colors
    val categoryDisplay = when (item.category) {
        WardrobeCategory.TOP -> stringResource(R.string.category_top)
        WardrobeCategory.OUTER -> stringResource(R.string.category_outer)
        WardrobeCategory.BOTTOM -> stringResource(R.string.category_bottom)
        WardrobeCategory.SHOES -> stringResource(R.string.category_shoes)
        else -> stringResource(R.string.category_accessory)
    }
    val warmthDisplay = when (item.warmthLevel) {
        WarmthLevel.LIGHT -> stringResource(R.string.warmth_light)
        WarmthLevel.HEAVY -> stringResource(R.string.warmth_heavy)
        else -> stringResource(R.string.warmth_medium)
    }
    val reasonText = stringResource(R.string.laundry_limit_reached, item.wearCount, item.maxWearBeforeWash)
    val progressFraction = (item.wearCount.toFloat() / item.maxWearBeforeWash.coerceAtLeast(1)).coerceIn(0f, 1f)

    val buttonBg by animateColorAsState(
        targetValue = if (isConfirmingDone) SuccessGreen else VoltLime,
        animationSpec = tween(200),
        label = "laundryDoneBtnBg"
    )
    val buttonContentColor by animateColorAsState(
        targetValue = if (isConfirmingDone) PureWhite else ObsidianDark,
        animationSpec = tween(200),
        label = "laundryDoneBtnText"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isConfirmingDone) SuccessGreen.copy(alpha = 0.5f) else fitColors.subtleBorder
        ),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Left photo box with red LAUNDRY badge
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(fitColors.garmentBackdrop)
                ) {
                    GarmentVisualImage(
                        item = item,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                    Surface(
                        shape = CircleShape,
                        color = LaundryRed,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.wardrobe_badge_laundry_caps),
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.sp,
                            letterSpacing = 0.4.sp,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                // Right details, progress bar & reason
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = item.name,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$categoryDisplay • $warmthDisplay",
                        fontFamily = PlusJakartaSans,
                        fontSize = 12.sp,
                        color = fitColors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    // Full red progress bar + 1x / 1x label
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(fitColors.softDangerTint)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressFraction)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(if (isConfirmingDone) SuccessGreen else LaundryRed)
                            )
                        }
                        Text(
                            text = "${item.wearCount}x / ${item.maxWearBeforeWash}x",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            color = if (isConfirmingDone) SuccessGreen else LaundryRed
                        )
                    }

                    Text(
                        text = if (isConfirmingDone) stringResource(R.string.laundry_marking_clean) else reasonText,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = if (isConfirmingDone) SuccessGreen else LaundryRed
                    )
                }
            }

            // Bottom row: wash care tip + Selesai Cuci Volt Lime pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Checkroom,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = item.colorName.ifBlank { categoryDisplay },
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onCompleteWash,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = buttonBg,
                        contentColor = buttonContentColor
                    ),
                    contentPadding = PaddingValues(horizontal = 15.dp, vertical = 10.dp),
                    modifier = Modifier.defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
                ) {
                    Icon(
                        imageVector = if (isConfirmingDone) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (isConfirmingDone) R.string.laundry_done_confirm
                            else R.string.laundry_mark_done
                        ),
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentlyWashedCompactCard(
    item: WardrobeItemEntity,
    modifier: Modifier = Modifier
) {
    val fitColors = FitCastTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, fitColors.subtleBorder),
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(fitColors.garmentBackdrop)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                GarmentVisualImage(
                    item = item,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.name,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.colorName.ifBlank { item.category },
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    color = fitColors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = fitColors.successGreen,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = stringResource(R.string.laundry_ready_to_wear),
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = fitColors.successGreen
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun LaundryScreenEmptyPreview() {
    FitCastTheme(darkTheme = true) {
        LaundryScreenContent(
            dirtyItems = emptyList(),
            recentlyWashedItems = emptyList(),
            weather = null,
            isLoadingWeather = false,
            snackbarHostState = remember { SnackbarHostState() },
            onLocationClick = {},
            onNotificationClick = {},
            onProfileClick = {},
            onMarkItemWashed = {},
            onMarkAllWashed = {}
        )
    }
}
