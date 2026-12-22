package com.fitcast.cuacagaya.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitcast.cuacagaya.R
import com.fitcast.cuacagaya.data.local.entity.WardrobeCategory
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.ui.theme.FitCastDimens
import com.fitcast.cuacagaya.ui.theme.FitCastTheme

@Composable
fun FitCastPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    val colors = FitCastTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.voltLime,
            contentColor = colors.onVoltLime,
            disabledContainerColor = colors.elevatedSurface,
            disabledContentColor = colors.mutedText
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = FitCastDimens.MinTouchTarget)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = colors.onVoltLime
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FitCastSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val colors = FitCastTheme.colors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
        border = BorderStroke(1.dp, colors.subtleBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = FitCastDimens.MinTouchTarget)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FitCastChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    badgeText: String? = null
) {
    val colors = FitCastTheme.colors
    Surface(
        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
        color = if (selected) colors.voltLime else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colors.voltLime else colors.subtleBorder
        ),
        modifier = modifier
            .heightIn(min = FitCastDimens.MinTouchTarget)
            .clip(RoundedCornerShape(FitCastDimens.RadiusCard))
            .clickable(role = Role.Tab, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) colors.onVoltLime else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) colors.onVoltLime else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!badgeText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (selected) colors.onVoltLime.copy(alpha = 0.16f)
                            else colors.elevatedSurface
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) colors.onVoltLime else colors.mutedText,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun FitCastLoadingState(
    message: String = stringResource(R.string.state_loading),
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(FitCastDimens.RadiusHero),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, FitCastTheme.colors.subtleBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(FitCastDimens.Grid3),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(FitCastDimens.Grid2)
        ) {
            CircularProgressIndicator(
                color = FitCastTheme.colors.voltLime,
                strokeWidth = 3.dp,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = FitCastTheme.colors.mutedText,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun FitCastEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val colors = FitCastTheme.colors
    Surface(
        shape = RoundedCornerShape(FitCastDimens.RadiusHero),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.subtleBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FitCastDimens.Grid3),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(FitCastDimens.Grid1)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(FitCastDimens.RadiusCard))
                    .background(colors.elevatedSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.voltLime,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedText,
                textAlign = TextAlign.Center
            )
            if (!actionLabel.isNullOrBlank() && onActionClick != null) {
                Spacer(modifier = Modifier.height(FitCastDimens.Grid1))
                FitCastPrimaryButton(
                    text = actionLabel,
                    onClick = onActionClick
                )
            }
        }
    }
}

@Composable
fun FitCastErrorState(
    title: String,
    subtitle: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    retryLabel: String = stringResource(R.string.action_retry),
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null
) {
    val colors = FitCastTheme.colors
    Surface(
        shape = RoundedCornerShape(FitCastDimens.RadiusHero),
        color = colors.softDangerTint,
        border = BorderStroke(1.dp, colors.laundryRed.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FitCastDimens.Grid2),
            verticalArrangement = Arrangement.spacedBy(FitCastDimens.Grid1)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(FitCastDimens.Grid1)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = colors.dangerText,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedText
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(FitCastDimens.Grid1),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                FitCastPrimaryButton(
                    text = retryLabel,
                    onClick = onRetry,
                    modifier = Modifier.weight(1f)
                )
                if (!secondaryLabel.isNullOrBlank() && onSecondaryClick != null) {
                    FitCastSecondaryButton(
                        text = secondaryLabel,
                        onClick = onSecondaryClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun FitCastOfflineBanner(
    title: String = stringResource(R.string.state_offline_title),
    subtitle: String = stringResource(R.string.state_offline_subtitle),
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = FitCastTheme.colors
    Surface(
        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
        color = colors.softIceTint,
        border = BorderStroke(1.dp, colors.electricCobalt.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FitCastDimens.Grid2, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = colors.electricCobalt,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSoftIceTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onRetry != null) {
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
                ) {
                    Text(
                        text = stringResource(R.string.action_retry),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.electricCobalt
                    )
                }
            }
        }
    }
}

@Composable
fun FitCastConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false
) {
    val colors = FitCastTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = colors.mutedText,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Text(text = body, style = MaterialTheme.typography.bodyMedium)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) colors.laundryRed else colors.voltLime,
                    contentColor = if (isDestructive) MaterialTheme.colorScheme.onError else colors.onVoltLime
                ),
                modifier = Modifier.heightIn(min = FitCastDimens.MinTouchTarget)
            ) {
                Text(text = confirmLabel, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = FitCastDimens.MinTouchTarget)
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.mutedText
                )
            }
        }
    )
}

@Composable
fun FitCastGarmentCard(
    item: WardrobeItemEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMoreClick: (() -> Unit)? = null,
    isHighlighted: Boolean = false
) {
    val colors = FitCastTheme.colors
    val categoryLabel = when (item.category) {
        WardrobeCategory.TOP -> stringResource(R.string.category_top)
        WardrobeCategory.OUTER -> stringResource(R.string.category_outer)
        WardrobeCategory.BOTTOM -> stringResource(R.string.category_bottom)
        WardrobeCategory.SHOES -> stringResource(R.string.category_shoes)
        else -> stringResource(R.string.category_accessory)
    }

    Surface(
        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isHighlighted) 2.dp else 1.dp,
            color = if (isHighlighted) colors.voltLime else colors.subtleBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(FitCastDimens.RadiusCard))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(FitCastDimens.Grid1),
            verticalArrangement = Arrangement.spacedBy(FitCastDimens.Grid1)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.garmentBackdrop)
            ) {
                GarmentVisualImage(
                    item = item,
                    preferThumbnail = true,
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    shape = CircleShape,
                    color = if (item.isClean) colors.obsidianChrome.copy(alpha = 0.88f) else colors.laundryRed,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(FitCastDimens.Grid1)
                ) {
                    Text(
                        text = if (item.isClean) stringResource(R.string.status_clean) else stringResource(R.string.status_laundry),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isClean) colors.voltLime else MaterialTheme.colorScheme.onError,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (onMoreClick != null) {
                    IconButton(
                        onClick = onMoreClick,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(FitCastDimens.MinTouchTarget)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(colors.obsidianChrome.copy(alpha = 0.82f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = stringResource(R.string.garment_menu_cd, item.name),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.wear_count_ratio, item.wearCount, item.maxWearBeforeWash),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (!item.isClean) colors.dangerText else colors.mutedText,
                        maxLines = 1
                    )
                }
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(parseGarmentColor(item.colorHex, Color.Gray))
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
