package com.fitcast.cuacagaya.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DryCleaning
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DryCleaning
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.fitcast.cuacagaya.R
import com.fitcast.cuacagaya.ui.theme.FitCastDimens
import com.fitcast.cuacagaya.ui.theme.FitCastTheme
import com.fitcast.cuacagaya.ui.theme.FitCastWordmarkTextStyle
import com.fitcast.cuacagaya.ui.theme.LaundryRed
import com.fitcast.cuacagaya.ui.theme.ObsidianDark
import com.fitcast.cuacagaya.ui.theme.PureWhite
import com.fitcast.cuacagaya.ui.theme.VoltLime

enum class FitCastTab(
    val route: String,
    @param:StringRes val labelRes: Int,
    val unselectedIcon: ImageVector,
    val selectedIcon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Outlined.Home, Icons.Rounded.Home),
    STUDIO("studio", R.string.nav_studio, Icons.Outlined.DryCleaning, Icons.Rounded.DryCleaning),
    WARDROBE("wardrobe", R.string.nav_wardrobe, Icons.Outlined.Checkroom, Icons.Rounded.Checkroom),
    LAUNDRY("laundry", R.string.nav_laundry, Icons.Outlined.LocalLaundryService, Icons.Rounded.LocalLaundryService)
}

@Composable
fun FitCastTopBar(
    cityName: String?,
    temperatureCelsius: Int?,
    onLocationClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoadingWeather: Boolean = false,
    hasUnreadNotification: Boolean = false,
    notificationBadgeColor: Color = FitCastTheme.colors.electricCobalt,
    weatherIconTint: Color = FitCastTheme.colors.voltLime
) {
    val colors = FitCastTheme.colors
    val hasWeather = !cityName.isNullOrBlank() && temperatureCelsius != null
    val pillText = if (hasWeather) {
        stringResource(R.string.topbar_city_temp, cityName, temperatureCelsius)
    } else {
        stringResource(R.string.topbar_choose_city)
    }
    val pillCd = if (hasWeather) {
        stringResource(R.string.topbar_location_cd, pillText)
    } else {
        stringResource(R.string.topbar_location_empty_cd)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.obsidianChrome,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = FitCastDimens.Grid2, vertical = FitCastDimens.Grid1),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(FitCastDimens.Grid1)
            ) {
                Text(
                    text = stringResource(R.string.topbar_brand),
                    style = FitCastWordmarkTextStyle,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false
                )

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                        color = colors.darkCardSurface,
                        border = BorderStroke(1.dp, colors.subtleBorder),
                        modifier = Modifier
                            .heightIn(min = FitCastDimens.MinTouchTarget)
                            .coachmarkTarget(CoachmarkTarget.LOCATION_PILL)
                            .clip(RoundedCornerShape(FitCastDimens.RadiusCard))
                            .clickable(role = Role.Button, onClick = onLocationClick)
                            .semantics { contentDescription = pillCd }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isLoadingWeather) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.voltLime
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Cloud,
                                    contentDescription = null,
                                    tint = weatherIconTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = pillText,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.coachmarkTarget(CoachmarkTarget.TOPBAR_ACTIONS),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TopBarCircleIconButton(
                        icon = Icons.Outlined.Notifications,
                        contentDescription = stringResource(
                            if (hasUnreadNotification) R.string.topbar_notifications_unread_cd
                            else R.string.topbar_notifications_cd
                        ),
                        onClick = onNotificationClick,
                        showBadgeDot = hasUnreadNotification,
                        badgeDotColor = notificationBadgeColor
                    )

                    TopBarCircleIconButton(
                        icon = Icons.Outlined.Person,
                        contentDescription = stringResource(R.string.topbar_profile_cd),
                        onClick = onProfileClick
                    )
                }
            }
            HorizontalDivider(color = colors.subtleBorder)
        }
    }
}

@Composable
private fun TopBarCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    showBadgeDot: Boolean = false,
    badgeDotColor: Color = FitCastTheme.colors.electricCobalt
) {
    val colors = FitCastTheme.colors
    Box(
        modifier = Modifier
            .size(FitCastDimens.MinTouchTarget)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.darkCardSurface)
                .border(1.dp, colors.subtleBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
            if (showBadgeDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-7).dp, y = 7.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(badgeDotColor)
                        .border(1.5.dp, colors.obsidianChrome, CircleShape)
                )
            }
        }
    }
}

/**
 * Floating dark pill ("floating notch") bottom navigation bar.
 * Active tab expands smoothly into a Volt Lime pill with icon + dark bold label;
 * inactive tabs show muted icons with full 48dp touch targets and red Laundry badge.
 */
@Composable
fun FitCastBottomNavBar(
    selectedTab: FitCastTab,
    onTabSelected: (FitCastTab) -> Unit,
    laundryCount: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = ObsidianDark,
            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.08f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FitCastTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val badgeCount = if (tab == FitCastTab.LAUNDRY) laundryCount else 0
                    val label = stringResource(tab.labelRes)
                    val badgeCd = if (badgeCount > 0) {
                        ", " + stringResource(R.string.nav_laundry_badge_cd, badgeCount)
                    } else {
                        ""
                    }
                    val targetKey = when (tab) {
                        FitCastTab.HOME -> CoachmarkTarget.NAV_HOME
                        FitCastTab.STUDIO -> CoachmarkTarget.NAV_STUDIO
                        FitCastTab.WARDROBE -> CoachmarkTarget.NAV_WARDROBE
                        FitCastTab.LAUNDRY -> CoachmarkTarget.NAV_LAUNDRY
                    }

                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) VoltLime else Color.Transparent,
                        animationSpec = tween(220),
                        label = "floatingTabBg"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) ObsidianDark else PureWhite.copy(alpha = 0.65f),
                        animationSpec = tween(220),
                        label = "floatingTabIconTint"
                    )

                    Row(
                        modifier = Modifier
                            .defaultMinSize(minWidth = FitCastDimens.MinTouchTarget, minHeight = 52.dp)
                            .coachmarkTarget(targetKey)
                            .clip(CircleShape)
                            .background(pillBg)
                            .selectable(
                                selected = isSelected,
                                onClick = { onTabSelected(tab) },
                                role = Role.Tab
                            )
                            .semantics { contentDescription = "$label$badgeCd" }
                            .animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                            .padding(horizontal = if (isSelected) 18.dp else 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                            if (badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 8.dp, y = (-6).dp)
                                        .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                                        .clip(CircleShape)
                                        .background(LaundryRed)
                                        .border(1.5.dp, if (isSelected) VoltLime else ObsidianDark, CircleShape)
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = PureWhite,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = isSelected,
                            enter = fadeIn(tween(180)) + expandHorizontally(tween(220)),
                            exit = fadeOut(tween(120)) + shrinkHorizontally(tween(180))
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ObsidianDark,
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
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun FitCastChromePreview() {
    FitCastTheme {
        Column(
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FitCastTopBar(
                cityName = null,
                temperatureCelsius = null,
                onLocationClick = {},
                onNotificationClick = {},
                onProfileClick = {}
            )
            FitCastBottomNavBar(
                selectedTab = FitCastTab.HOME,
                onTabSelected = {},
                laundryCount = 2
            )
        }
    }
}
