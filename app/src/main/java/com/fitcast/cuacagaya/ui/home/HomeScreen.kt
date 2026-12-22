package com.fitcast.cuacagaya.ui.home

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitcast.cuacagaya.R
import com.fitcast.cuacagaya.data.local.entity.ColorTone
import com.fitcast.cuacagaya.data.local.entity.OutfitStyle
import com.fitcast.cuacagaya.data.local.entity.WardrobeCategory
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.data.local.entity.WarmthLevel
import com.fitcast.cuacagaya.data.local.entity.WeatherCacheEntity
import com.fitcast.cuacagaya.data.repository.CitySearchResult
import com.fitcast.cuacagaya.domain.engine.RecommendedOutfit
import com.fitcast.cuacagaya.ui.components.FitCastChip
import com.fitcast.cuacagaya.ui.components.FitCastEmptyState
import com.fitcast.cuacagaya.ui.components.FitCastErrorState
import com.fitcast.cuacagaya.ui.components.FitCastLoadingState
import com.fitcast.cuacagaya.ui.components.FitCastOfflineBanner
import com.fitcast.cuacagaya.ui.components.FitCastPrimaryButton
import com.fitcast.cuacagaya.ui.components.FitCastTopBar
import com.fitcast.cuacagaya.ui.components.GarmentVisualImage
import com.fitcast.cuacagaya.ui.theme.ElectricCobalt
import com.fitcast.cuacagaya.ui.theme.FitCastTheme
import com.fitcast.cuacagaya.ui.theme.LaundryRed
import com.fitcast.cuacagaya.ui.theme.ObsidianDark
import com.fitcast.cuacagaya.ui.theme.PlusJakartaSans
import com.fitcast.cuacagaya.ui.theme.PureWhite
import com.fitcast.cuacagaya.ui.theme.SoftDangerTint
import com.fitcast.cuacagaya.ui.theme.SoftIceTint
import com.fitcast.cuacagaya.ui.theme.VoltLime
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAboutClick: () -> Unit,
    onNavigateToWardrobe: () -> Unit = {},
    onNavigateToStudio: () -> Unit = {},
    onNavigateToLaundry: () -> Unit = {},
    onAddItemClick: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val undoLabel = stringResource(R.string.action_undo)
    var showCityDialog by remember { mutableStateOf(false) }
    var showNotificationDialog by remember { mutableStateOf(false) }
    var locationPermissionDenied by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms.values.any { it }) {
            locationPermissionDenied = false
            viewModel.refreshWeatherByGps()
        } else {
            locationPermissionDenied = true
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

    HomeScreenContent(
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
        onStyleSelected = { style ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.setStyleFilter(style)
        },
        onNavigateToWardrobe = onNavigateToWardrobe,
        onNavigateToLaundry = onNavigateToLaundry,
        onNavigateToStudio = { slot ->
            if (slot != null) viewModel.selectStudioSlot(slot)
            onNavigateToStudio()
        },
        onAddItemClick = onAddItemClick,
        onShuffleClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.shuffleOutfit()
        },
        onWearOutfitClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.wearCurrentOutfit()
        }
    )

    if (showCityDialog) {
        CityPickerDialog(
            currentCity = state.weather?.cityName.orEmpty(),
            showSettingsShortcut = locationPermissionDenied,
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
                locationLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION)
                )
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
        val context = LocalContext.current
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
internal fun HomeScreenContent(
    state: HomeUiState,
    snackbarHostState: SnackbarHostState,
    onLocationClick: () -> Unit,
    onRetryWeather: () -> Unit,
    onNotificationClick: () -> Unit,
    onProfileClick: () -> Unit,
    onStyleSelected: (String?) -> Unit,
    onNavigateToWardrobe: () -> Unit,
    onNavigateToLaundry: () -> Unit,
    onNavigateToStudio: (String?) -> Unit,
    onAddItemClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onWearOutfitClick: () -> Unit
) {
    val weather = state.weather
    val rec = state.recommendation
    val fitColors = FitCastTheme.colors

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
                isLoadingWeather = state.isLoadingWeather,
                hasUnreadNotification = state.laundryCount > 0 || (rec?.bringUmbrella == true),
                notificationBadgeColor = ElectricCobalt
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            StyleFilterRow(
                selectedStyle = state.selectedStyle,
                onStyleSelected = onStyleSelected
            )

            // Weather loading / error / offline banner states
            if (state.isLoadingWeather && weather == null) {
                FitCastLoadingState(
                    message = stringResource(R.string.state_loading_weather),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else if (state.weatherError != null && weather == null) {
                FitCastErrorState(
                    title = stringResource(R.string.state_weather_error_title),
                    subtitle = stringResource(R.string.state_weather_error_subtitle),
                    onRetry = onRetryWeather,
                    secondaryLabel = stringResource(R.string.action_choose_city),
                    onSecondaryClick = onLocationClick,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else if (state.weatherError != null && weather != null) {
                FitCastOfflineBanner(
                    onRetry = onRetryWeather,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else if (weather == null) {
                FitCastEmptyState(
                    icon = Icons.Outlined.Cloud,
                    title = stringResource(R.string.state_weather_empty_title),
                    subtitle = stringResource(R.string.state_weather_empty_subtitle),
                    actionLabel = stringResource(R.string.action_choose_city),
                    onActionClick = onLocationClick,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // Wardrobe statistics header & 3 Bento cards
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GridView,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.home_stats_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onNavigateToWardrobe)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.action_see_all),
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCobalt
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = ElectricCobalt,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                BentoStatsRow(
                    totalCount = state.totalCount,
                    readyCount = state.readyCount,
                    laundryCount = state.laundryCount,
                    onWardrobeClick = onNavigateToWardrobe,
                    onLaundryClick = onNavigateToLaundry
                )
            }

            // Quick-start checklist until user adds at least 1 Top, 1 Bottom, and 1 Shoes
            val hasTop = state.wardrobeItems.any { it.category == WardrobeCategory.TOP }
            val hasBottom = state.wardrobeItems.any { it.category == WardrobeCategory.BOTTOM }
            val hasShoes = state.wardrobeItems.any { it.category == WardrobeCategory.SHOES }
            if (!hasTop || !hasBottom || !hasShoes) {
                StarterChecklistCard(
                    hasTop = hasTop,
                    hasBottom = hasBottom,
                    hasShoes = hasShoes,
                    onAddItemClick = onAddItemClick,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // Honest wardrobe state handling: Empty -> All Dirty -> Incomplete -> Complete Recommendation
            when {
                state.totalCount == 0 -> Unit

                state.readyCount == 0 -> {
                    AllClothesDirtyBanner(
                        laundryCount = state.laundryCount,
                        onOpenLaundry = onNavigateToLaundry,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                weather != null && rec != null && !rec.isComplete -> {
                    FitCastEmptyState(
                        icon = Icons.Outlined.Checkroom,
                        title = stringResource(R.string.home_incomplete_wardrobe_title),
                        subtitle = rec.weatherAdvice,
                        actionLabel = stringResource(R.string.action_add_item),
                        onActionClick = onAddItemClick,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                weather != null && rec != null -> {
                    DailyRecommendationCard(
                        weather = weather,
                        recommendation = rec,
                        selectedStyle = state.selectedStyle,
                        shuffleNonce = state.shuffleNonce,
                        onShuffleClick = onShuffleClick,
                        onEditMixClick = { onNavigateToStudio(null) },
                        onSlotClick = { slot -> onNavigateToStudio(slot) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    if (rec.bringUmbrella) {
                        WeatherAlertDarkBanner(
                            weather = weather,
                            recommendation = rec,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    FitCastPrimaryButton(
                        text = stringResource(R.string.action_wear_today),
                        onClick = onWearOutfitClick,
                        enabled = !state.isWearingOutfit,
                        isLoading = state.isWearingOutfit,
                        leadingIcon = Icons.Outlined.CheckCircle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StarterChecklistCard(
    hasTop: Boolean,
    hasBottom: Boolean,
    hasShoes: Boolean,
    onAddItemClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FitCastTheme.colors
    val steps = listOf(
        stringResource(R.string.checklist_step_top) to hasTop,
        stringResource(R.string.checklist_step_bottom) to hasBottom,
        stringResource(R.string.checklist_step_shoes) to hasShoes
    )
    val completed = steps.count { it.second }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.subtleBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.checklist_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$completed / 3",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.voltLime
                )
            }
            Text(
                text = stringResource(R.string.checklist_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                steps.forEach { (label, done) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (done) colors.voltLime else colors.mutedText,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (done) colors.mutedText else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            FitCastPrimaryButton(
                text = stringResource(R.string.action_add_item),
                onClick = onAddItemClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AllClothesDirtyBanner(
    laundryCount: Int,
    onOpenLaundry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fitColors = FitCastTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = fitColors.softDangerTint,
        border = BorderStroke(1.dp, fitColors.laundryRed.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocalLaundryService,
                    contentDescription = null,
                    tint = fitColors.dangerText,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "${stringResource(R.string.home_all_dirty_title)} ($laundryCount)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = stringResource(R.string.home_all_dirty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = fitColors.mutedText
            )
            FitCastPrimaryButton(
                text = stringResource(R.string.home_open_laundry),
                onClick = onOpenLaundry,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StyleFilterRow(
    selectedStyle: String?,
    onStyleSelected: (String?) -> Unit
) {
    val options: List<Pair<String?, Int>> = remember {
        listOf(
            null to R.string.style_all,
            OutfitStyle.CASUAL to R.string.style_casual,
            OutfitStyle.FORMAL to R.string.style_formal,
            OutfitStyle.SPORT to R.string.style_sport
        )
    }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(options, key = { it.first ?: "ALL" }, contentType = { "styleChip" }) { (styleKey, labelRes) ->
            FitCastChip(
                label = stringResource(labelRes),
                selected = selectedStyle == styleKey,
                onClick = { onStyleSelected(styleKey) }
            )
        }
    }
}

@Composable
private fun BentoStatsRow(
    totalCount: Int,
    readyCount: Int,
    laundryCount: Int,
    onWardrobeClick: () -> Unit,
    onLaundryClick: () -> Unit
) {
    val fitColors = FitCastTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BentoStatCard(
            label = stringResource(R.string.home_stat_total),
            value = totalCount.toString(),
            containerColor = fitColors.softIceTint,
            labelColor = fitColors.electricCobalt,
            valueColor = MaterialTheme.colorScheme.onSurface,
            unitColor = fitColors.mutedText,
            icon = Icons.Outlined.Checkroom,
            iconTint = fitColors.electricCobalt,
            iconBg = fitColors.electricCobalt.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, fitColors.electricCobalt.copy(alpha = 0.3f)),
            onClick = onWardrobeClick,
            modifier = Modifier.weight(1f)
        )

        BentoStatCard(
            label = stringResource(R.string.home_stat_ready),
            value = readyCount.toString(),
            containerColor = fitColors.darkCardSurface,
            labelColor = MaterialTheme.colorScheme.primary,
            valueColor = MaterialTheme.colorScheme.primary,
            unitColor = fitColors.mutedText,
            icon = Icons.Outlined.CheckCircle,
            iconTint = MaterialTheme.colorScheme.primary,
            iconBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, fitColors.subtleBorder),
            onClick = onWardrobeClick,
            modifier = Modifier.weight(1f)
        )

        BentoStatCard(
            label = stringResource(R.string.home_stat_laundry),
            value = laundryCount.toString(),
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = if (laundryCount > 0) fitColors.dangerText else fitColors.mutedText,
            valueColor = MaterialTheme.colorScheme.onSurface,
            unitColor = fitColors.mutedText,
            icon = Icons.Outlined.LocalLaundryService,
            iconTint = fitColors.dangerText,
            iconBg = fitColors.softDangerTint,
            border = BorderStroke(1.dp, fitColors.subtleBorder),
            showAlertDot = laundryCount > 0,
            onClick = onLaundryClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun BentoStatCard(
    label: String,
    value: String,
    containerColor: Color,
    labelColor: Color,
    valueColor: Color,
    unitColor: Color,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    border: BorderStroke?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showAlertDot: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = border,
        shadowElevation = if (border != null) 2.dp else 4.dp,
        modifier = modifier
            .heightIn(min = 114.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = label,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    letterSpacing = 0.4.sp,
                    color = labelColor,
                    maxLines = 2
                )
                Box {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (showAlertDot) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 2.dp, y = (-2).dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(LaundryRed)
                                .border(1.5.dp, containerColor, CircleShape)
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 26.sp,
                    lineHeight = 30.sp,
                    color = valueColor,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.home_stat_pcs),
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = unitColor,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun DailyRecommendationCard(
    weather: WeatherCacheEntity?,
    recommendation: RecommendedOutfit?,
    selectedStyle: String?,
    shuffleNonce: Int,
    onShuffleClick: () -> Unit,
    onEditMixClick: () -> Unit,
    onSlotClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val fitColors = FitCastTheme.colors
    val tempInt = weather?.temperature?.toInt() ?: 24
    val isRainy = recommendation?.bringUmbrella == true || (weather?.rainProbability ?: 0) >= 50
    val styleBadgeLabel = (selectedStyle ?: OutfitStyle.CASUAL).uppercase()
    val weatherTagLabel = when {
        isRainy -> stringResource(R.string.home_weather_tag_rain)
        tempInt >= 30 -> stringResource(R.string.home_weather_tag_hot)
        tempInt <= 21 -> stringResource(R.string.home_weather_tag_cool)
        else -> stringResource(R.string.home_weather_tag_cloudy)
    }
    val weatherHeadline = when {
        isRainy -> stringResource(R.string.home_weather_headline_rain)
        tempInt >= 30 -> stringResource(R.string.home_weather_headline_hot)
        tempInt <= 21 -> stringResource(R.string.home_weather_headline_cool)
        else -> stringResource(R.string.home_weather_headline_cloudy)
    }
    val footerTrait = when {
        isRainy -> stringResource(R.string.home_footer_trait_rain)
        tempInt >= 30 -> stringResource(R.string.home_footer_trait_hot)
        else -> stringResource(R.string.home_footer_trait_mild)
    }

    val animatedOutfit = remember(recommendation, shuffleNonce) {
        shuffleNonce to recommendation
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, fitColors.subtleBorder),
        shadowElevation = 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_rec_badge_label),
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.7.sp,
                    color = fitColors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = ObsidianDark
                ) {
                    Text(
                        text = "$styleBadgeLabel • $weatherTagLabel",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp,
                        color = VoltLime,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.home_rec_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = recommendation?.weatherAdvice.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = fitColors.mutedText
                )
            }

            // Soft weather sub-card with last-updated timestamp, Shuffle & Edit Mix
            val updatedTimeLabel = remember(weather?.lastUpdated) {
                weather?.lastUpdated?.let(::formatWeatherUpdatedTime).orEmpty()
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(fitColors.softIceTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isRainy -> Icons.Outlined.WaterDrop
                                tempInt >= 27 -> Icons.Outlined.WbSunny
                                else -> Icons.Outlined.Cloud
                            },
                            contentDescription = null,
                            tint = ElectricCobalt,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${tempInt}°C • $weatherHeadline",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (updatedTimeLabel.isNotBlank()) {
                                "${weather?.weatherDescription.orEmpty()} • ${stringResource(R.string.home_weather_updated, updatedTimeLabel)}"
                            } else {
                                weather?.weatherDescription.orEmpty()
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = fitColors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = stringResource(R.string.action_shuffle),
                                onClick = onShuffleClick
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(ObsidianDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = stringResource(R.string.action_shuffle),
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, fitColors.subtleBorder),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button, onClick = onEditMixClick)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.nav_studio),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Animated garment cards (Atasan + Bawahan + Sepatu + optional Outer) with labels below photo
            AnimatedContent(
                targetState = animatedOutfit,
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = tween(240))) togetherWith
                        fadeOut(tween(140))
                },
                label = "dailyOutfitShuffle"
            ) { (_, targetRec) ->
                val slots = buildList {
                    add(Triple(WardrobeCategory.TOP, stringResource(R.string.category_top), targetRec?.top))
                    add(Triple(WardrobeCategory.BOTTOM, stringResource(R.string.category_bottom), targetRec?.bottom))
                    add(Triple(WardrobeCategory.SHOES, stringResource(R.string.category_shoes), targetRec?.shoes))
                    if (targetRec?.outer != null) {
                        add(Triple(WardrobeCategory.OUTER, stringResource(R.string.category_outer), targetRec.outer))
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    slots.chunked(2).forEach { rowSlots ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSlots.forEach { (categoryKey, badgeLabel, item) ->
                                DailyOutfitItemMiniCard(
                                    badgeLabel = badgeLabel,
                                    item = item,
                                    onClick = { onSlotClick(categoryKey) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowSlots.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = fitColors.subtleBorder)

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
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(fitColors.successGreen)
                    )
                    Text(
                        text = stringResource(R.string.home_footer_match, tempInt, footerTrait),
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = fitColors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = fitColors.softIceTint,
                    border = BorderStroke(1.dp, fitColors.subtleBorder)
                ) {
                    Text(
                        text = stringResource(R.string.home_primary_pick),
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = fitColors.onSoftIceTint,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyOutfitItemMiniCard(
    badgeLabel: String,
    item: WardrobeItemEntity?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fitColors = FitCastTheme.colors
    val missingItemLabel = stringResource(R.string.home_item_missing)
    val lightLabel = stringResource(R.string.warmth_light)
    val heavyLabel = stringResource(R.string.warmth_heavy)
    val mediumLabel = stringResource(R.string.warmth_medium)
    val subtitleText = remember(item, missingItemLabel, lightLabel, heavyLabel, mediumLabel) {
        if (item == null) {
            missingItemLabel
        } else {
            val warmthText = when (item.warmthLevel) {
                WarmthLevel.LIGHT -> lightLabel
                WarmthLevel.HEAVY -> heavyLabel
                else -> mediumLabel
            }
            val colorText = item.colorName.ifBlank { item.style.lowercase().replaceFirstChar { it.uppercase() } }
            "$colorText • $warmthText"
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, fitColors.subtleBorder.copy(alpha = 0.7f)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(fitColors.garmentBackdrop)
            ) {
                GarmentVisualImage(
                    item = item,
                    preferThumbnail = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = fitColors.voltLime,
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
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = fitColors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WeatherAlertDarkBanner(
    weather: WeatherCacheEntity?,
    recommendation: RecommendedOutfit?,
    modifier: Modifier = Modifier
) {
    val fitColors = FitCastTheme.colors
    val rainProb = weather?.rainProbability ?: 60
    val isRainy = recommendation?.bringUmbrella == true || rainProb >= 50
    val tempInt = weather?.temperature?.toInt() ?: 24

    val title = when {
        isRainy -> stringResource(R.string.home_alert_rain_title)
        tempInt >= 30 -> stringResource(R.string.home_alert_hot_title)
        else -> stringResource(R.string.home_alert_mild_title)
    }

    val bodyText = buildAnnotatedString {
        when {
            isRainy -> {
                val outerName = recommendation?.outer?.name
                if (!outerName.isNullOrBlank()) {
                    withStyle(SpanStyle(color = PureWhite.copy(alpha = 0.86f))) {
                        append("Potensi hujan $rainProb% siang nanti. FitCast menambahkan ")
                    }
                    withStyle(SpanStyle(color = VoltLime, fontWeight = FontWeight.Bold)) {
                        append(outerName)
                    }
                    withStyle(SpanStyle(color = PureWhite.copy(alpha = 0.86f))) {
                        append(" ke rekomendasimu.")
                    }
                } else {
                    withStyle(SpanStyle(color = PureWhite.copy(alpha = 0.86f))) {
                        append("Potensi hujan $rainProb% siang nanti. Siapkan ")
                    }
                    withStyle(SpanStyle(color = VoltLime, fontWeight = FontWeight.Bold)) {
                        append("payung atau outer tahan hujan")
                    }
                    withStyle(SpanStyle(color = PureWhite.copy(alpha = 0.86f))) {
                        append(" agar tetap nyaman.")
                    }
                }
            }

            tempInt >= 30 -> {
                withStyle(SpanStyle(color = PureWhite.copy(alpha = 0.86f))) {
                    append("Suhu mencapai ${tempInt}°C. FitCast memprioritaskan ")
                }
                withStyle(SpanStyle(color = VoltLime, fontWeight = FontWeight.Bold)) {
                    append("bahan katun adem")
                }
                withStyle(SpanStyle(color = PureWhite.copy(alpha = 0.86f))) {
                    append(" agar tetap nyaman sepanjang hari.")
                }
            }

            else -> {
                withStyle(SpanStyle(color = PureWhite.copy(alpha = 0.86f))) {
                    append("Suhu ${tempInt}°C terasa sejuk. Kombinasi ")
                }
                withStyle(SpanStyle(color = VoltLime, fontWeight = FontWeight.Bold)) {
                    append("harmoni netral")
                }
                withStyle(SpanStyle(color = PureWhite.copy(alpha = 0.86f))) {
                    append(" siap menemani aktivitas harianmu.")
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianDark,
        border = BorderStroke(1.dp, fitColors.subtleBorder.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = VoltLime
            )
            Text(
                text = bodyText,
                fontFamily = PlusJakartaSans,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }
    }
}

internal fun formatWeatherUpdatedTime(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return ""
    val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.forLanguageTag("id-ID"))
    return fmt.format(Date(timestampMillis))
}

@Composable
internal fun CityPickerDialog(
    currentCity: String,
    onUseGps: () -> Unit,
    onCitySelected: (String) -> Unit,
    onDismiss: () -> Unit,
    showSettingsShortcut: Boolean = false,
    searchResults: List<CitySearchResult> = emptyList(),
    isSearching: Boolean = false,
    searchError: String? = null,
    onSearchQueryChange: (String) -> Unit = {},
    onSearchedCitySelected: (CitySearchResult) -> Unit = { onCitySelected(it.name) }
) {
    val context = LocalContext.current
    val colors = FitCastTheme.colors
    var query by rememberSaveable { mutableStateOf("") }
    val popularCities = remember { listOf("Bandung", "Jakarta", "Surabaya", "Yogyakarta", "Semarang", "Medan") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.city_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.city_dialog_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText
                )
                FitCastPrimaryButton(
                    text = stringResource(R.string.action_use_location),
                    onClick = onUseGps,
                    leadingIcon = Icons.Outlined.MyLocation,
                    modifier = Modifier.fillMaxWidth()
                )
                if (showSettingsShortcut) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            runCatching { context.startActivity(intent) }
                            onDismiss()
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_open_settings), style = MaterialTheme.typography.labelLarge)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onSearchQueryChange(it)
                    },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.city_dialog_manual_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                when {
                    isSearching -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colors.voltLime
                            )
                            Text(
                                text = stringResource(R.string.city_dialog_searching),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText
                            )
                        }
                    }

                    !searchError.isNullOrBlank() -> {
                        Text(
                            text = searchError,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.dangerText
                        )
                    }

                    query.trim().length >= 2 && searchResults.isEmpty() -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.city_dialog_no_results),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText
                            )
                            OutlinedButton(
                                onClick = { onCitySelected(query.trim()) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(stringResource(R.string.city_search_fallback_btn, query.trim()))
                            }
                        }
                    }

                    searchResults.isNotEmpty() -> {
                        searchResults.forEach { result ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.elevatedSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSearchedCitySelected(result) }
                            ) {
                                Text(
                                    text = result.displayLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }

                    else -> {
                        popularCities.forEach { city ->
                            val isCurrent = city.equals(currentCity, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isCurrent) colors.softIceTint else Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onCitySelected(city) }
                            ) {
                                Text(
                                    text = if (isCurrent) stringResource(R.string.city_active_label, city) else city,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCurrent) colors.electricCobalt else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.action_close), color = colors.mutedText)
            }
        }
    )
}

@Composable
internal fun NotificationBriefingDialog(
    weather: WeatherCacheEntity?,
    laundryCount: Int,
    onDismiss: () -> Unit,
    briefingEnabled: Boolean = false,
    briefingHour: Int = 6,
    briefingMinute: Int = 0,
    onUpdateBriefing: (Boolean, Int, Int) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    val colors = FitCastTheme.colors
    var enabled by remember(briefingEnabled) { mutableStateOf(briefingEnabled) }
    var hour by remember(briefingHour) { mutableStateOf(briefingHour) }
    var minute by remember(briefingMinute) { mutableStateOf(briefingMinute) }
    var permDeniedNote by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permDeniedNote = false
            enabled = true
            onUpdateBriefing(true, hour, minute)
        } else {
            permDeniedNote = true
            enabled = false
            onUpdateBriefing(false, hour, minute)
        }
    }

    fun onToggleBriefing(nextEnabled: Boolean) {
        if (!nextEnabled) {
            permDeniedNote = false
            enabled = false
            onUpdateBriefing(false, hour, minute)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                enabled = true
                onUpdateBriefing(true, hour, minute)
            } else {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            enabled = true
            onUpdateBriefing(true, hour, minute)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.notif_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (weather != null) {
                        "${weather.cityName} ${weather.temperature.toInt()}°C • Peluang hujan ${weather.rainProbability}%."
                    } else {
                        stringResource(R.string.notif_dialog_no_weather)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (laundryCount > 0) {
                    Text(
                        text = stringResource(R.string.notif_laundry_waiting_info, laundryCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                }

                HorizontalDivider(color = colors.subtleBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.notif_toggle_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.notif_toggle_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = ::onToggleBriefing,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onVoltLime,
                            checkedTrackColor = colors.voltLime
                        )
                    )
                }

                if (enabled) {
                    val timeLabel = "${hour.toString().padStart(2, '0')}.${minute.toString().padStart(2, '0')}"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.notif_time_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    hour = (hour + 23) % 24
                                    onUpdateBriefing(true, hour, minute)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = stringResource(R.string.notif_hour_minus_cd),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            TextButton(
                                onClick = {
                                    minute = if (minute == 0) 30 else 0
                                    onUpdateBriefing(true, hour, minute)
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = timeLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.voltLime
                                )
                            }
                            IconButton(
                                onClick = {
                                    hour = (hour + 1) % 24
                                    onUpdateBriefing(true, hour, minute)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.notif_hour_plus_cd),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (permDeniedNote) {
                    Text(
                        text = stringResource(R.string.notif_permission_denied),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.dangerText
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.action_close), color = colors.voltLime)
            }
        }
    )
}

@Preview(showBackground = true, widthDp = 390, heightDp = 860)
@Composable
private fun HomeScreenPreview() {
    val sampleOuter = WardrobeItemEntity(
        id = 1,
        name = "Jaket Parasut Teal",
        category = WardrobeCategory.OUTER,
        warmthLevel = WarmthLevel.HEAVY,
        style = OutfitStyle.SPORT,
        colorHex = "#0F766E",
        colorTone = ColorTone.COOL,
        suitableForRain = true,
        colorName = "Teal"
    )
    val sampleTop = WardrobeItemEntity(
        id = 2,
        name = "Kaos Katun Putih",
        category = WardrobeCategory.TOP,
        warmthLevel = WarmthLevel.LIGHT,
        style = OutfitStyle.CASUAL,
        colorHex = "#F8FAFC",
        colorTone = ColorTone.NEUTRAL,
        colorName = "Putih"
    )
    val sampleBottom = WardrobeItemEntity(
        id = 3,
        name = "Chino Relaxed",
        category = WardrobeCategory.BOTTOM,
        warmthLevel = WarmthLevel.MEDIUM,
        style = OutfitStyle.CASUAL,
        colorHex = "#C2B280",
        colorTone = ColorTone.WARM,
        colorName = "Beige"
    )
    val previewState = HomeUiState(
        weather = WeatherCacheEntity(
            cityName = "Bandung",
            temperature = 24.0,
            feelsLike = 24.0,
            humidity = 78,
            windSpeed = 3.0,
            weatherMain = "Rain",
            weatherDescription = "Berawan tebal siang ini",
            rainProbability = 60
        ),
        recommendation = RecommendedOutfit(
            top = sampleTop,
            bottom = sampleBottom,
            outer = sampleOuter,
            shoes = null,
            weatherAdvice = "Potensi hujan 60%",
            bringUmbrella = true,
            harmonyLabel = "Harmoni Netral"
        ),
        totalCount = 12,
        readyCount = 10,
        laundryCount = 2
    )

    FitCastTheme {
        HomeScreenContent(
            state = previewState,
            snackbarHostState = remember { SnackbarHostState() },
            onLocationClick = {},
            onRetryWeather = {},
            onNotificationClick = {},
            onProfileClick = {},
            onStyleSelected = {},
            onNavigateToWardrobe = {},
            onNavigateToLaundry = {},
            onNavigateToStudio = {},
            onAddItemClick = {},
            onShuffleClick = {},
            onWearOutfitClick = {}
        )
    }
}
