package com.fitcast.cuacagaya.ui.wardrobe

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
import com.fitcast.cuacagaya.ui.components.FitCastConfirmDialog
import com.fitcast.cuacagaya.ui.components.FitCastEmptyState
import com.fitcast.cuacagaya.ui.components.FitCastTopBar
import com.fitcast.cuacagaya.ui.components.GarmentVisualImage
import com.fitcast.cuacagaya.ui.components.parseGarmentColor
import com.fitcast.cuacagaya.ui.home.CityPickerDialog
import com.fitcast.cuacagaya.ui.home.HomeUiState
import com.fitcast.cuacagaya.ui.home.NotificationBriefingDialog
import com.fitcast.cuacagaya.ui.theme.ElectricCobalt
import com.fitcast.cuacagaya.ui.theme.FitCastDimens
import com.fitcast.cuacagaya.ui.theme.FitCastTheme
import com.fitcast.cuacagaya.ui.theme.LaundryRed
import com.fitcast.cuacagaya.ui.theme.ObsidianDark
import com.fitcast.cuacagaya.ui.theme.PlusJakartaSans
import com.fitcast.cuacagaya.ui.theme.PureWhite
import com.fitcast.cuacagaya.ui.theme.VoltLime
import kotlinx.coroutines.launch

private val AiBannerDark = Color(0xFF1E262B)

private enum class WardrobeSortOption(@param:androidx.annotation.StringRes val labelRes: Int) {
    RECENT(R.string.wardrobe_sort_recent),
    LAUNDRY_FIRST(R.string.wardrobe_sort_laundry),
    MOST_WORN(R.string.wardrobe_sort_worn),
    NAME_ASC(R.string.wardrobe_sort_name)
}

private enum class CleanFilterOption(@param:androidx.annotation.StringRes val labelRes: Int) {
    ALL(R.string.wardrobe_filter_all_status),
    CLEAN_ONLY(R.string.wardrobe_filter_clean_only),
    LAUNDRY_ONLY(R.string.wardrobe_filter_laundry_only)
}

@Composable
fun WardrobeScreen(
    viewModel: WardrobeViewModel,
    onAddClick: () -> Unit,
    onEditClick: (Long) -> Unit = {},
    weather: WeatherCacheEntity? = null,
    isLoadingWeather: Boolean = false,
    onAboutClick: () -> Unit = {},
    onRefreshGps: () -> Unit = {},
    onSelectCity: (String) -> Unit = {},
    homeState: HomeUiState? = null,
    onSearchCities: (String) -> Unit = {},
    onClearCitySearch: () -> Unit = {},
    onSelectSearchedCity: (com.fitcast.cuacagaya.data.repository.CitySearchResult) -> Unit = {},
    onUpdateBriefing: (Boolean, Int, Int) -> Unit = { _, _, _ -> }
) {
    val items by viewModel.allItems.collectAsStateWithLifecycle()
    val recentlyAdded by viewModel.recentlyAdded.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val resources = LocalResources.current

    var showCityDialog by remember { mutableStateOf(false) }
    var showNotificationDialog by remember { mutableStateOf(false) }
    var locationDenied by remember { mutableStateOf(false) }
    var pendingDeleteItem by remember { mutableStateOf<WardrobeItemEntity?>(null) }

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

    WardrobeScreenContent(
        items = items,
        recentlyAdded = recentlyAdded,
        weather = weather,
        isLoadingWeather = isLoadingWeather,
        snackbarHostState = snackbarHostState,
        onAddClick = onAddClick,
        onDismissRecentlyAdded = viewModel::clearRecentlyAdded,
        onLocationClick = { showCityDialog = true },
        onNotificationClick = { showNotificationDialog = true },
        onProfileClick = onAboutClick,
        onToggleLaundry = { item ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.toggleLaundryStatus(item)
            scope.launch {
                val msg = if (item.isClean) {
                    resources.getString(R.string.wardrobe_toast_moved_laundry, item.name)
                } else {
                    resources.getString(R.string.wardrobe_toast_marked_clean, item.name)
                }
                snackbarHostState.showSnackbar(msg)
            }
        },
        onEditItem = { item -> onEditClick(item.id) },
        onDeleteItem = { item -> pendingDeleteItem = item },
        onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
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
            laundryCount = items.count { !it.isClean },
            briefingEnabled = homeState?.morningBriefingEnabled == true,
            briefingHour = homeState?.morningBriefingHour ?: 6,
            briefingMinute = homeState?.morningBriefingMinute ?: 0,
            onUpdateBriefing = onUpdateBriefing,
            onDismiss = { showNotificationDialog = false }
        )
    }

    pendingDeleteItem?.let { item ->
        FitCastConfirmDialog(
            title = stringResource(R.string.wardrobe_delete_confirm_title),
            body = stringResource(R.string.wardrobe_delete_confirm_body, item.name),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            onConfirm = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.deleteItem(item)
                pendingDeleteItem = null
                scope.launch {
                    snackbarHostState.showSnackbar(resources.getString(R.string.wardrobe_toast_deleted, item.name))
                }
            },
            onDismiss = { pendingDeleteItem = null }
        )
    }
}

@Composable
internal fun WardrobeScreenContent(
    items: List<WardrobeItemEntity>,
    recentlyAdded: RecentlyAddedHighlight?,
    weather: WeatherCacheEntity?,
    isLoadingWeather: Boolean,
    snackbarHostState: SnackbarHostState,
    onAddClick: () -> Unit,
    onDismissRecentlyAdded: () -> Unit,
    onLocationClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onProfileClick: () -> Unit,
    onToggleLaundry: (WardrobeItemEntity) -> Unit,
    onEditItem: (WardrobeItemEntity) -> Unit,
    onDeleteItem: (WardrobeItemEntity) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val fitColors = FitCastTheme.colors
    val haptic = LocalHapticFeedback.current
    val resources = LocalResources.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("ALL") }
    var sortOptionName by rememberSaveable { mutableStateOf(WardrobeSortOption.RECENT.name) }
    var cleanFilterName by rememberSaveable { mutableStateOf(CleanFilterOption.ALL.name) }
    val sortOption = remember(sortOptionName) {
        WardrobeSortOption.entries.firstOrNull { it.name == sortOptionName } ?: WardrobeSortOption.RECENT
    }
    val cleanFilter = remember(cleanFilterName) {
        CleanFilterOption.entries.firstOrNull { it.name == cleanFilterName } ?: CleanFilterOption.ALL
    }

    // Auto-select newly saved item's category when returning from AddItemScreen
    LaunchedEffect(recentlyAdded?.itemId) {
        if (recentlyAdded != null) {
            selectedCategory = recentlyAdded.category
            searchQuery = ""
            cleanFilterName = CleanFilterOption.ALL.name
        }
    }

    val filtered = remember(items, searchQuery, selectedCategory, sortOption, cleanFilter, recentlyAdded) {
        items
            .asSequence()
            .filter { item ->
                selectedCategory == "ALL" || item.category == selectedCategory
            }
            .filter { item ->
                when (cleanFilter) {
                    CleanFilterOption.ALL -> true
                    CleanFilterOption.CLEAN_ONLY -> item.isClean
                    CleanFilterOption.LAUNDRY_ONLY -> !item.isClean
                }
            }
            .filter { item ->
                if (searchQuery.isBlank()) true
                else item.name.contains(searchQuery, ignoreCase = true) ||
                    item.colorName.contains(searchQuery, ignoreCase = true) ||
                    item.styleTags.contains(searchQuery, ignoreCase = true) ||
                    item.style.contains(searchQuery, ignoreCase = true)
            }
            .let { seq ->
                val sorted = when (sortOption) {
                    WardrobeSortOption.RECENT -> seq.toList()
                    WardrobeSortOption.LAUNDRY_FIRST -> seq.sortedBy { it.isClean }.toList()
                    WardrobeSortOption.MOST_WORN -> seq.sortedByDescending { it.wearCount }.toList()
                    WardrobeSortOption.NAME_ASC -> seq.sortedBy { it.name.lowercase() }.toList()
                }
                if (recentlyAdded != null) {
                    sorted.sortedByDescending { it.id == recentlyAdded.itemId }
                } else {
                    sorted
                }
            }
    }

    val categoryOptions = remember {
        listOf(
            "ALL" to R.string.category_all,
            WardrobeCategory.TOP to R.string.category_top,
            WardrobeCategory.OUTER to R.string.category_outer,
            WardrobeCategory.BOTTOM to R.string.category_bottom,
            WardrobeCategory.SHOES to R.string.category_shoes,
            WardrobeCategory.ACCESSORY to R.string.category_accessory
        )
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
                temperatureCelsius = weather?.temperature?.toInt(),
                onLocationClick = onLocationClick,
                onNotificationClick = onNotificationClick,
                onProfileClick = onProfileClick,
                isLoadingWeather = isLoadingWeather,
                hasUnreadNotification = items.any { !it.isClean },
                notificationBadgeColor = LaundryRed,
                weatherIconTint = PureWhite.copy(alpha = 0.85f)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 88.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header: LEMARI + • N ITEM + Sort button
                item(span = { GridItemSpan(maxLineSpan) }, key = "header_title", contentType = "header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.wardrobe_header_caps),
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 28.sp,
                                letterSpacing = (-0.5).sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Surface(
                                shape = CircleShape,
                                color = fitColors.softIceTint
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(ElectricCobalt)
                                    )
                                    Text(
                                        text = stringResource(R.string.wardrobe_item_count_caps, items.size),
                                        fontFamily = PlusJakartaSans,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.4.sp,
                                        color = ElectricCobalt
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(FitCastDimens.MinTouchTarget)
                                .clip(CircleShape)
                                .background(fitColors.softIceTint)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = stringResource(R.string.wardrobe_sort_cd)
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val entries = WardrobeSortOption.entries
                                    val next = entries[(sortOption.ordinal + 1) % entries.size]
                                    sortOptionName = next.name
                                    onShowMessage(resources.getString(R.string.wardrobe_toast_sort, resources.getString(next.labelRes)))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = stringResource(R.string.wardrobe_sort_cd),
                                tint = fitColors.onSoftIceTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Auto-filter banner when a new garment was just added
                if (recentlyAdded != null) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "auto_added_banner", contentType = "autoBanner") {
                        val catLabel = when (recentlyAdded.category) {
                            WardrobeCategory.TOP -> stringResource(R.string.category_top)
                            WardrobeCategory.OUTER -> stringResource(R.string.category_outer)
                            WardrobeCategory.BOTTOM -> stringResource(R.string.category_bottom)
                            WardrobeCategory.SHOES -> stringResource(R.string.category_shoes)
                            else -> stringResource(R.string.category_accessory)
                        }
                        val addedPrefix = stringResource(R.string.wardrobe_banner_added_prefix)
                        val addedSuffix = stringResource(R.string.wardrobe_banner_added_suffix, catLabel)
                        AnimatedVisibility(
                            visible = true,
                            enter = slideInVertically() + fadeIn(tween(240)),
                            exit = fadeOut()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = ObsidianDark,
                                border = BorderStroke(1.dp, VoltLime.copy(alpha = 0.35f)),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .clickable { onDismissRecentlyAdded() }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(VoltLime)
                                        )
                                        Text(
                                            text = buildAnnotatedString {
                                                withStyle(SpanStyle(color = VoltLime, fontWeight = FontWeight.Bold)) {
                                                    append(addedPrefix)
                                                }
                                                withStyle(SpanStyle(color = PureWhite.copy(alpha = 0.88f))) {
                                                    append(addedSuffix)
                                                }
                                            },
                                            fontFamily = PlusJakartaSans,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(shape = CircleShape, color = VoltLime) {
                                        Text(
                                            text = stringResource(R.string.wardrobe_badge_auto),
                                            fontFamily = PlusJakartaSans,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.sp,
                                            color = ObsidianDark,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Search pill bar
                item(span = { GridItemSpan(maxLineSpan) }, key = "search_bar", contentType = "search") {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, fitColors.subtleBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 16.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = fitColors.mutedText,
                                modifier = Modifier.size(20.dp)
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.wardrobe_search_hint),
                                        fontFamily = PlusJakartaSans,
                                        fontSize = 14.sp,
                                        color = fitColors.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontFamily = PlusJakartaSans,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(ElectricCobalt),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(FitCastDimens.MinTouchTarget)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.wardrobe_clear_search_cd),
                                        tint = fitColors.mutedText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(FitCastDimens.MinTouchTarget)
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val entries = CleanFilterOption.entries
                                        val next = entries[(cleanFilter.ordinal + 1) % entries.size]
                                        cleanFilterName = next.name
                                        onShowMessage(resources.getString(R.string.wardrobe_toast_filter, resources.getString(next.labelRes)))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (cleanFilter == CleanFilterOption.ALL) fitColors.softIceTint
                                            else ObsidianDark
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = stringResource(R.string.wardrobe_filter_cd),
                                        tint = if (cleanFilter == CleanFilterOption.ALL) fitColors.onSoftIceTint else VoltLime,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Category filter chips (with BARU badge on newly added category)
                item(span = { GridItemSpan(maxLineSpan) }, key = "category_chips", contentType = "chips") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            items = categoryOptions,
                            key = { it.first },
                            contentType = { "categoryChip" }
                        ) { (key, labelRes) ->
                            val isSelected = selectedCategory == key
                            val isNewlyAddedCategory = recentlyAdded?.category == key
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) ObsidianDark else MaterialTheme.colorScheme.surface,
                                border = when {
                                    isSelected && isNewlyAddedCategory -> BorderStroke(1.5.dp, VoltLime.copy(alpha = 0.65f))
                                    isSelected -> null
                                    else -> BorderStroke(1.dp, fitColors.subtleBorder)
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
                                    .clip(CircleShape)
                                    .clickable(role = Role.Tab) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedCategory = key
                                        if (key != recentlyAdded?.category) {
                                            onDismissRecentlyAdded()
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(VoltLime)
                                        )
                                    }
                                    Text(
                                        text = stringResource(labelRes),
                                        fontFamily = PlusJakartaSans,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = if (isSelected) PureWhite else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isNewlyAddedCategory) {
                                        Surface(shape = CircleShape, color = VoltLime) {
                                            Text(
                                                text = stringResource(R.string.wardrobe_badge_new),
                                                fontFamily = PlusJakartaSans,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 9.sp,
                                                color = ObsidianDark,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Dark ML Kit Auto-Cut Promo Banner
                item(span = { GridItemSpan(maxLineSpan) }, key = "ai_banner", contentType = "banner") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = AiBannerDark,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(PureWhite.copy(alpha = 0.10f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoFixHigh,
                                    contentDescription = null,
                                    tint = VoltLime,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.wardrobe_ai_banner_title),
                                        fontFamily = PlusJakartaSans,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = PureWhite,
                                        maxLines = 1
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = VoltLime
                                    ) {
                                        Text(
                                            text = stringResource(R.string.wardrobe_ai_banner_badge),
                                            fontFamily = PlusJakartaSans,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp,
                                            color = ObsidianDark,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.wardrobe_ai_banner_subtitle),
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = Color(0xFFB4C0C5)
                                )
                            }

                            Button(
                                onClick = onAddClick,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VoltLime,
                                    contentColor = ObsidianDark
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
                            ) {
                                Text(
                                    text = stringResource(R.string.wardrobe_ai_banner_cta),
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Empty state or 2-column garment grid
                if (filtered.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "empty_wardrobe", contentType = "empty") {
                        if (items.isEmpty()) {
                            FitCastEmptyState(
                                icon = Icons.Outlined.Checkroom,
                                title = stringResource(R.string.wardrobe_empty_title),
                                subtitle = stringResource(R.string.wardrobe_empty_subtitle),
                                actionLabel = stringResource(R.string.action_add_item),
                                onActionClick = onAddClick,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            FitCastEmptyState(
                                icon = Icons.Outlined.Search,
                                title = stringResource(R.string.wardrobe_search_empty_title),
                                subtitle = stringResource(R.string.wardrobe_search_empty_subtitle),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                } else {
                    items(
                        items = filtered,
                        key = { it.id },
                        contentType = { it.category }
                    ) { item ->
                        WardrobeItemCard(
                            item = item,
                            isNewlyAdded = recentlyAdded?.itemId == item.id,
                            onToggleLaundry = { onToggleLaundry(item) },
                            onEdit = { onEditItem(item) },
                            onDelete = { onDeleteItem(item) }
                        )
                    }
                }
            }

            // Circular Volt Lime FAB cleanly positioned above docked bottom navigation bar
            FloatingActionButton(
                onClick = onAddClick,
                shape = CircleShape,
                containerColor = VoltLime,
                contentColor = ObsidianDark,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .size(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.wardrobe_add_fab_cd),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
fun WardrobeItemCard(
    item: WardrobeItemEntity,
    isNewlyAdded: Boolean = false,
    onToggleLaundry: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val fitColors = FitCastTheme.colors
    val parsedColor = remember(item.colorHex) { parseGarmentColor(item.colorHex) }
    var menuExpanded by remember { mutableStateOf(false) }

    val statusScale = remember { Animatable(1f) }
    LaunchedEffect(item.isClean) {
        statusScale.animateTo(0.96f, tween(90))
        statusScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
    }

    val badgeContainerColor by animateColorAsState(
        targetValue = if (item.isClean) ObsidianDark.copy(alpha = 0.88f) else LaundryRed,
        animationSpec = tween(240),
        label = "wardrobeBadgeBg"
    )
    val cardBorderColor by animateColorAsState(
        targetValue = when {
            isNewlyAdded && item.isClean -> VoltLime
            !item.isClean -> LaundryRed.copy(alpha = 0.45f)
            else -> fitColors.subtleBorder
        },
        animationSpec = tween(240),
        label = "wardrobeCardBorder"
    )

    val reachedLimit = !item.isClean || item.wearCount >= item.maxWearBeforeWash
    val categoryDisplay = when (item.category) {
        WardrobeCategory.TOP -> stringResource(R.string.category_top)
        WardrobeCategory.BOTTOM -> stringResource(R.string.category_bottom)
        WardrobeCategory.OUTER -> stringResource(R.string.category_outer)
        WardrobeCategory.SHOES -> stringResource(R.string.category_shoes)
        else -> stringResource(R.string.category_accessory)
    }.uppercase()
    val styleDisplay = item.style.lowercase().replaceFirstChar { it.uppercase() }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isNewlyAdded) 2.dp else 1.dp, cardBorderColor),
        shadowElevation = if (isNewlyAdded) 5.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = statusScale.value
                scaleY = statusScale.value
            }
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(fitColors.garmentBackdrop)
            ) {
                GarmentVisualImage(
                    item = item,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                )

                // Top-left status pill (BARU • BERSIH / BERSIH / LAUNDRY)
                Surface(
                    shape = CircleShape,
                    color = badgeContainerColor,
                    border = if (isNewlyAdded && item.isClean) BorderStroke(1.dp, VoltLime.copy(alpha = 0.65f)) else null,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (item.isClean) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(VoltLime)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.LocalLaundryService,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        Text(
                            text = when {
                                !item.isClean -> stringResource(R.string.wardrobe_badge_laundry_caps)
                                isNewlyAdded -> stringResource(R.string.wardrobe_badge_new_clean)
                                else -> stringResource(R.string.wardrobe_badge_clean_caps)
                            },
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.sp,
                            letterSpacing = 0.4.sp,
                            color = if (item.isClean) VoltLime else PureWhite
                        )
                    }
                }

                // Top-right circular overflow menu with full 48dp touch target
                Box(
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(FitCastDimens.MinTouchTarget)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(ObsidianDark.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = stringResource(R.string.garment_menu_cd, item.name),
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(
                                        if (item.isClean) R.string.wardrobe_mark_laundry
                                        else R.string.wardrobe_mark_clean
                                    )
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (item.isClean) Icons.Outlined.LocalLaundryService else Icons.Outlined.CheckCircle,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onToggleLaundry()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_edit)) },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_delete), color = LaundryRed) },
                            leadingIcon = {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = LaundryRed)
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = categoryDisplay,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.5.sp,
                    color = fitColors.mutedText
                )
                Text(
                    text = stringResource(R.string.wear_count_ratio, item.wearCount, item.maxWearBeforeWash),
                    fontFamily = PlusJakartaSans,
                    fontWeight = if (reachedLimit) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.sp,
                    color = if (reachedLimit) LaundryRed else fitColors.mutedText
                )
            }

            Text(
                text = item.name,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(parsedColor)
                            .border(1.dp, fitColors.subtleBorder, CircleShape)
                    )
                    Text(
                        text = item.colorName.ifBlank { stringResource(R.string.wardrobe_color_neutral) },
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = fitColors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    shape = CircleShape,
                    color = fitColors.softIceTint
                ) {
                    Text(
                        text = styleDisplay,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = ElectricCobalt,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 860)
@Composable
private fun WardrobeScreenEmptyPreview() {
    FitCastTheme(darkTheme = true) {
        WardrobeScreenContent(
            items = emptyList(),
            recentlyAdded = null,
            weather = null,
            isLoadingWeather = false,
            snackbarHostState = remember { SnackbarHostState() },
            onAddClick = {},
            onDismissRecentlyAdded = {},
            onLocationClick = {},
            onNotificationClick = {},
            onProfileClick = {},
            onToggleLaundry = {},
            onEditItem = {},
            onDeleteItem = {},
            onShowMessage = {}
        )
    }
}
