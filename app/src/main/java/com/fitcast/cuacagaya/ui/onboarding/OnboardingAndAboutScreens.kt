package com.fitcast.cuacagaya.ui.onboarding

import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.fitcast.cuacagaya.R
import com.fitcast.cuacagaya.ui.auth.AuthUiState
import com.fitcast.cuacagaya.ui.components.FitCastConfirmDialog
import com.fitcast.cuacagaya.ui.components.FitCastPrimaryButton
import com.fitcast.cuacagaya.ui.components.FitCastSecondaryButton
import com.fitcast.cuacagaya.ui.home.HomeUiState
import com.fitcast.cuacagaya.ui.home.NotificationBriefingDialog
import com.fitcast.cuacagaya.ui.theme.FitCastDimens
import com.fitcast.cuacagaya.ui.theme.FitCastTheme
import kotlinx.coroutines.launch

private data class OnboardingSlideData(
    val icon: ImageVector,
    @param:StringRes val titleRes: Int,
    @param:StringRes val bodyRes: Int
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val colors = FitCastTheme.colors
    val slides = remember {
        listOf(
            OnboardingSlideData(
                icon = Icons.Outlined.AddAPhoto,
                titleRes = R.string.onboarding_slide1_title,
                bodyRes = R.string.onboarding_slide1_body
            ),
            OnboardingSlideData(
                icon = Icons.Outlined.WbSunny,
                titleRes = R.string.onboarding_slide2_title,
                bodyRes = R.string.onboarding_slide2_body
            ),
            OnboardingSlideData(
                icon = Icons.Outlined.LocalLaundryService,
                titleRes = R.string.onboarding_slide3_title,
                bodyRes = R.string.onboarding_slide3_body
            )
        )
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = FitCastDimens.Grid3, vertical = FitCastDimens.Grid2),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.topbar_brand),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.voltLime
                )
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier.defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_skip),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.mutedText
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                val slide = slides[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(FitCastDimens.RadiusHero),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, colors.subtleBorder),
                        modifier = Modifier.size(120.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = slide.icon,
                                contentDescription = null,
                                tint = colors.voltLime,
                                modifier = Modifier.size(56.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(FitCastDimens.Grid4))

                    Text(
                        text = stringResource(slide.titleRes),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(slide.bodyRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.mutedText,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(FitCastDimens.Grid2)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(slides.size) { index ->
                        val active = index == pagerState.currentPage
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 28.dp else 8.dp,
                            animationSpec = tween(200),
                            label = "onboardingDotW"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (active) colors.voltLime else colors.subtleBorder,
                            animationSpec = tween(200),
                            label = "onboardingDotColor"
                        )
                        Box(
                            modifier = Modifier
                                .width(dotWidth)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }

                val isLast = pagerState.currentPage == slides.lastIndex
                FitCastPrimaryButton(
                    text = stringResource(if (isLast) R.string.onboarding_start else R.string.onboarding_next),
                    onClick = {
                        if (isLast) {
                            onFinish()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun AuthScreen(
    authState: AuthUiState,
    onSignInWithGoogle: () -> Unit,
    onContinueAsGuest: () -> Unit,
    onClearMessage: () -> Unit
) {
    val colors = FitCastTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(authState.statusMessage) {
        authState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onClearMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(FitCastDimens.Grid3),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(FitCastDimens.Grid3))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(FitCastDimens.Grid2)
            ) {
                Surface(
                    shape = RoundedCornerShape(FitCastDimens.RadiusHero),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.subtleBorder),
                    modifier = Modifier.size(96.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Checkroom,
                            contentDescription = null,
                            tint = colors.voltLime,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.auth_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.auth_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedText,
                    textAlign = TextAlign.Center
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = FitCastDimens.Grid4),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FitCastPrimaryButton(
                    text = stringResource(if (authState.isLoading) R.string.auth_signing_in else R.string.auth_google_cta),
                    onClick = onSignInWithGoogle,
                    enabled = !authState.isLoading,
                    isLoading = authState.isLoading,
                    leadingIcon = Icons.Outlined.AccountCircle,
                    modifier = Modifier.fillMaxWidth()
                )

                FitCastSecondaryButton(
                    text = stringResource(R.string.auth_guest_cta),
                    onClick = onContinueAsGuest,
                    enabled = !authState.isLoading,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = colors.electricCobalt,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.auth_privacy_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    authState: AuthUiState,
    homeState: HomeUiState,
    onBack: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onDeleteLocalData: () -> Unit,
    onRepeatGuide: () -> Unit,
    onUpdateBriefing: (Boolean, Int, Int) -> Unit,
    onClearAuthMessage: () -> Unit
) {
    val context = LocalContext.current
    val colors = FitCastTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }

    val privacyUrl = stringResource(R.string.profile_privacy_url)
    val deleteWebUrl = stringResource(R.string.profile_delete_account_url)

    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }
    var showDeleteLocalConfirm by remember { mutableStateOf(false) }
    var showNotificationDialog by remember { mutableStateOf(false) }

    LaunchedEffect(authState.statusMessage) {
        authState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onClearAuthMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.profile_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.obsidianChrome,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(FitCastDimens.MinTouchTarget)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(FitCastDimens.Grid2),
            verticalArrangement = Arrangement.spacedBy(FitCastDimens.Grid2)
        ) {
            // Account Identity Card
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(colors.elevatedSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountCircle,
                                contentDescription = null,
                                tint = if (authState.isSignedIn) colors.voltLime else colors.electricCobalt,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = authState.user?.displayName ?: stringResource(R.string.profile_guest_name),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = authState.user?.email?.ifBlank { stringResource(R.string.profile_signed_in_badge) }
                                    ?: stringResource(R.string.profile_guest_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!authState.isSignedIn) {
                        FitCastPrimaryButton(
                            text = stringResource(if (authState.isLoading) R.string.auth_signing_in else R.string.auth_google_cta),
                            onClick = onSignInWithGoogle,
                            enabled = !authState.isLoading,
                            isLoading = authState.isLoading,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Account & Data Controls
            Text(
                text = stringResource(R.string.profile_section_account),
                style = MaterialTheme.typography.labelLarge,
                color = colors.mutedText
            )
            Surface(
                shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.subtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    ProfileActionRow(
                        icon = Icons.Outlined.NotificationsActive,
                        label = stringResource(R.string.profile_notification_settings),
                        trailingText = if (homeState.morningBriefingEnabled) {
                            "${homeState.morningBriefingHour.toString().padStart(2, '0')}.${homeState.morningBriefingMinute.toString().padStart(2, '0')}"
                        } else {
                            stringResource(R.string.profile_notification_off)
                        },
                        onClick = { showNotificationDialog = true }
                    )
                    HorizontalDivider(color = colors.subtleBorder)
                    ProfileActionRow(
                        icon = Icons.Outlined.DeleteSweep,
                        label = stringResource(R.string.profile_delete_local),
                        tint = colors.dangerText,
                        onClick = { showDeleteLocalConfirm = true }
                    )
                    if (authState.isSignedIn) {
                        HorizontalDivider(color = colors.subtleBorder)
                        ProfileActionRow(
                            icon = Icons.AutoMirrored.Outlined.Logout,
                            label = stringResource(R.string.profile_sign_out),
                            onClick = { showSignOutConfirm = true }
                        )
                        HorizontalDivider(color = colors.subtleBorder)
                        ProfileActionRow(
                            icon = Icons.Outlined.DeleteForever,
                            label = stringResource(R.string.profile_delete_account),
                            tint = colors.dangerText,
                            onClick = { showDeleteAccountConfirm = true }
                        )
                    }
                }
            }

            // Guide, Privacy & Legal Links
            Text(
                text = stringResource(R.string.profile_section_app),
                style = MaterialTheme.typography.labelLarge,
                color = colors.mutedText
            )
            Surface(
                shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.subtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    ProfileActionRow(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        label = stringResource(R.string.profile_repeat_guide),
                        onClick = onRepeatGuide
                    )
                    HorizontalDivider(color = colors.subtleBorder)
                    ProfileActionRow(
                        icon = Icons.Outlined.PrivacyTip,
                        label = stringResource(R.string.profile_privacy_policy),
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, privacyUrl.toUri()))
                            }
                        }
                    )
                    HorizontalDivider(color = colors.subtleBorder)
                    ProfileActionRow(
                        icon = Icons.Outlined.OpenInBrowser,
                        label = stringResource(R.string.profile_delete_account_web),
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, deleteWebUrl.toUri()))
                            }
                        }
                    )
                }
            }

            // Honest About & Data Transparency Card
            Surface(
                shape = RoundedCornerShape(FitCastDimens.RadiusHero),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.subtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(FitCastDimens.Grid2),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.profile_about_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.voltLime
                    )
                    Text(
                        text = stringResource(R.string.profile_about_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                }
            }
        }
    }

    if (showSignOutConfirm) {
        FitCastConfirmDialog(
            title = stringResource(R.string.profile_sign_out_confirm_title),
            body = stringResource(R.string.profile_sign_out_confirm_body),
            confirmLabel = stringResource(R.string.profile_sign_out),
            onConfirm = {
                showSignOutConfirm = false
                onSignOut()
            },
            onDismiss = { showSignOutConfirm = false }
        )
    }

    if (showDeleteAccountConfirm) {
        FitCastConfirmDialog(
            title = stringResource(R.string.profile_delete_account_confirm_title),
            body = stringResource(R.string.profile_delete_account_confirm_body),
            confirmLabel = stringResource(R.string.profile_delete_account),
            isDestructive = true,
            onConfirm = {
                showDeleteAccountConfirm = false
                onDeleteAccount()
            },
            onDismiss = { showDeleteAccountConfirm = false }
        )
    }

    if (showDeleteLocalConfirm) {
        FitCastConfirmDialog(
            title = stringResource(R.string.profile_delete_local_confirm_title),
            body = stringResource(R.string.profile_delete_local_confirm_body),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            onConfirm = {
                showDeleteLocalConfirm = false
                onDeleteLocalData()
            },
            onDismiss = { showDeleteLocalConfirm = false }
        )
    }

    if (showNotificationDialog) {
        NotificationBriefingDialog(
            weather = homeState.weather,
            laundryCount = homeState.laundryCount,
            briefingEnabled = homeState.morningBriefingEnabled,
            briefingHour = homeState.morningBriefingHour,
            briefingMinute = homeState.morningBriefingMinute,
            onUpdateBriefing = onUpdateBriefing,
            onDismiss = { showNotificationDialog = false }
        )
    }
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    trailingText: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = FitCastDimens.Grid2, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = tint,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelMedium,
                color = FitCastTheme.colors.electricCobalt
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = FitCastTheme.colors.mutedText,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun OnboardingPreview() {
    FitCastTheme {
        OnboardingScreen(onFinish = {})
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun AuthScreenPreview() {
    FitCastTheme {
        AuthScreen(
            authState = AuthUiState(),
            onSignInWithGoogle = {},
            onContinueAsGuest = {},
            onClearMessage = {}
        )
    }
}
