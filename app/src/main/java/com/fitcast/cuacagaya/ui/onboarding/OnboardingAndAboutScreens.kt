package com.fitcast.cuacagaya.ui.onboarding

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.fitcast.cuacagaya.R
import com.fitcast.cuacagaya.ui.auth.AuthUiState
import com.fitcast.cuacagaya.ui.components.FitCastConfirmDialog
import com.fitcast.cuacagaya.ui.components.FitCastPrimaryButton
import com.fitcast.cuacagaya.ui.home.HomeUiState
import com.fitcast.cuacagaya.ui.home.NotificationBriefingDialog
import com.fitcast.cuacagaya.ui.theme.ElectricCobalt
import com.fitcast.cuacagaya.ui.theme.FitCastDimens
import com.fitcast.cuacagaya.ui.theme.FitCastTheme
import com.fitcast.cuacagaya.ui.theme.ObsidianDark
import com.fitcast.cuacagaya.ui.theme.PlusJakartaSans
import com.fitcast.cuacagaya.ui.theme.PureWhite
import com.fitcast.cuacagaya.ui.theme.VoltLime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SplashNavyTop = Color(0xFF0B1622)
private val SplashNavyBottom = Color(0xFF0D1114)
private val SplashCobaltRim = Color(0xFF1D4ED8)
private val IntroDarkBg = Color(0xFF121415)

/**
 * Editorial 3-screen Splash & Intro matching the user's reference designs:
 * 1. Auto-advancing midnight navy launch splash (1.8s or tap)
 * 2. Slide "Peringatan Cuaca" (lockscreen + glowing frosted notification card)
 * 3. Slide "Lemari Digital Pintar" (floating collage cards + central focus card)
 */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    var showLaunchSplash by rememberSaveable { mutableStateOf(true) }

    AnimatedContent(
        targetState = showLaunchSplash,
        transitionSpec = { fadeIn(tween(380)) togetherWith fadeOut(tween(260)) },
        label = "splashToIntro"
    ) { isSplash ->
        if (isSplash) {
            EditorialLaunchSplash(onFinished = { showLaunchSplash = false })
        } else {
            EditorialIntroPager(onFinish = onFinish)
        }
    }
}

@Composable
private fun EditorialLaunchSplash(onFinished: () -> Unit) {
    val infinite = rememberInfiniteTransition(label = "splashBar")
    val barProgress by infinite.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splashProgress"
    )

    LaunchedEffect(Unit) {
        delay(1800L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SplashNavyTop, Color(0xFF0C1824), SplashNavyBottom)
                )
            )
            .clickable(onClick = onFinished)
    ) {
        // Minimalist jacket/hoodie silhouette with soft cobalt rim
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val hoodTopY = h * 0.52f
            val shoulderY = h * 0.62f

            val silhouette = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.70f)
                quadraticTo(w * 0.14f, h * 0.64f, w * 0.33f, shoulderY)
                quadraticTo(w * 0.41f, hoodTopY, w * 0.50f, hoodTopY)
                quadraticTo(w * 0.59f, hoodTopY, w * 0.67f, shoulderY)
                quadraticTo(w * 0.86f, h * 0.64f, w, h * 0.70f)
                lineTo(w, h)
                close()
            }
            drawPath(
                path = silhouette,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF101923), Color(0xFF0A0D10)),
                    startY = hoodTopY,
                    endY = h
                )
            )

            val rimPath = Path().apply {
                moveTo(w * 0.03f, h * 0.695f)
                quadraticTo(w * 0.15f, h * 0.642f, w * 0.33f, shoulderY)
                quadraticTo(w * 0.41f, hoodTopY, w * 0.50f, hoodTopY)
                quadraticTo(w * 0.59f, hoodTopY, w * 0.67f, shoulderY)
                quadraticTo(w * 0.85f, h * 0.642f, w * 0.97f, h * 0.695f)
            }
            drawPath(
                path = rimPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        SplashCobaltRim.copy(alpha = 0.85f),
                        ElectricCobalt.copy(alpha = 0.65f),
                        SplashCobaltRim.copy(alpha = 0.35f)
                    )
                ),
                style = Stroke(width = 3.2f, cap = StrokeCap.Round)
            )

            // Subtle inner collar crease + center zipper line
            drawLine(
                color = Color.White.copy(alpha = 0.06f),
                start = Offset(w * 0.5f, h * 0.74f),
                end = Offset(w * 0.5f, h),
                strokeWidth = 2f
            )
        }

        // Center Wordmark
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-42).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.app_name),
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 44.sp,
                letterSpacing = (-1).sp,
                color = PureWhite
            )
            Text(
                text = "CUACAGAYA",
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 5.sp,
                color = VoltLime
            )
        }

        // Bottom slim animated progress pill
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .width(124.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(PureWhite.copy(alpha = 0.18f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(barProgress)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(PureWhite.copy(alpha = 0.9f))
            )
        }
    }
}

@Composable
private fun EditorialIntroPager(onFinish: () -> Unit) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = IntroDarkBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Lewati on page 0, ID pill on page 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage == 0) {
                    Surface(
                        shape = CircleShape,
                        color = PureWhite.copy(alpha = 0.08f),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onFinish)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_skip),
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite.copy(alpha = 0.78f)
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = PureWhite.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.12f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Language,
                                contentDescription = null,
                                tint = PureWhite.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "ID",
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite
                            )
                        }
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                if (page == 0) {
                    IntroWeatherAlertSlide()
                } else {
                    IntroSmartWardrobeSlide()
                }
            }

            // 3 indicator dots (index 1 active on page 0, index 2 active on page 1) + Volt Lime CTA
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                val activeDot = pagerState.currentPage + 1
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) { idx ->
                        val isActive = idx == activeDot
                        val w by animateDpAsState(
                            targetValue = if (isActive) 26.dp else 7.dp,
                            animationSpec = tween(220),
                            label = "introDotW"
                        )
                        val c by animateColorAsState(
                            targetValue = if (isActive) VoltLime else PureWhite.copy(alpha = 0.22f),
                            animationSpec = tween(220),
                            label = "introDotColor"
                        )
                        Box(
                            modifier = Modifier
                                .width(w)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(c)
                        )
                    }
                }

                val isLast = pagerState.currentPage == 1
                Button(
                    onClick = {
                        if (isLast) onFinish()
                        else scope.launch { pagerState.animateScrollToPage(1) }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VoltLime,
                        contentColor = ObsidianDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                ) {
                    Text(
                        text = stringResource(if (isLast) R.string.intro_start_cta else R.string.onboarding_next),
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                    if (isLast) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IntroWeatherAlertSlide() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Phone lockscreen mockup + glowing cobalt frosted notification overlay
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(36.dp),
                color = Color(0xFF1D2429),
                border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.14f)),
                modifier = Modifier
                    .width(230.dp)
                    .height(250.dp)
                    .align(Alignment.TopCenter)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF282E34), Color(0xFF13222A))
                            )
                        )
                ) {
                    // Dynamic island pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp)
                            .width(74.dp)
                            .height(22.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Jumat, 27 Nov",
                            fontFamily = PlusJakartaSans,
                            fontSize = 12.sp,
                            color = PureWhite.copy(alpha = 0.72f)
                        )
                        Text(
                            text = "06:30",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 46.sp,
                            color = PureWhite
                        )
                    }
                }
            }

            // Frosted-glass notification card with Electric Cobalt glow border
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF171D23).copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, ElectricCobalt.copy(alpha = 0.85f)),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(ObsidianDark),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Checkroom,
                                    contentDescription = null,
                                    tint = VoltLime,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = "FitCast Pagi",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = PureWhite
                            )
                        }
                        Text(
                            text = "Baru saja",
                            fontFamily = PlusJakartaSans,
                            fontSize = 11.sp,
                            color = PureWhite.copy(alpha = 0.55f)
                        )
                    }

                    Text(
                        text = "Bandung 24°C, peluang hujan 60%. Saran: Kaos Katun + Jaket Parasut. Jangan lupa bawa payung!",
                        fontFamily = PlusJakartaSans,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = PureWhite.copy(alpha = 0.88f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = stringResource(R.string.intro_weather_title),
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 28.sp,
            color = PureWhite,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.intro_weather_subtitle),
            fontFamily = PlusJakartaSans,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = PureWhite.copy(alpha = 0.65f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun IntroSmartWardrobeSlide() {
    val infinite = rememberInfiniteTransition(label = "wardrobeFloat")
    val floatOffset by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatY"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp),
            contentAlignment = Alignment.Center
        ) {
            // Top-left tilted card: TOP Crewneck Tee
            FloatingCollageMiniCard(
                tag = "TOP",
                name = "Crewneck Tee",
                accent = PureWhite.copy(alpha = 0.5f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 6.dp, y = (10f + floatOffset).dp)
                    .rotate(-7f)
            )
            // Top-right tilted card: OUTER Windbreaker
            FloatingCollageMiniCard(
                tag = "OUTER",
                name = "Windbreaker",
                accent = Color(0xFF34D399),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-6).dp, y = (16f - floatOffset).dp)
                    .rotate(8f)
            )
            // Bottom-left tilted card: BOTTOM Beige Chino
            FloatingCollageMiniCard(
                tag = "BOTTOM",
                name = "Beige Chino",
                accent = Color(0xFFD6C39A),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = 18.dp, y = (-14f - floatOffset).dp)
                    .rotate(-5f)
            )
            // Bottom-right tilted card: SHOES Court Low 01
            FloatingCollageMiniCard(
                tag = "SHOES",
                name = "Court Low 01",
                accent = PureWhite.copy(alpha = 0.6f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-10).dp, y = (-10f + floatOffset).dp)
                    .rotate(6f)
            )

            // Center hero focus card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1A2024),
                border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.14f)),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .width(172.dp)
                    .height(198.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = "24°",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                color = PureWhite
                            )
                            Text(
                                text = "C",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = VoltLime,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(VoltLime.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WbSunny,
                                contentDescription = null,
                                tint = VoltLime,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(PureWhite.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Checkroom,
                            contentDescription = null,
                            tint = VoltLime,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Text(
                        text = "Fit Rekomendasi",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = PureWhite
                    )

                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF13181B)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(VoltLime)
                            )
                            Text(
                                text = "Harmoni Netral",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                color = VoltLime
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.intro_wardrobe_title),
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 28.sp,
            color = PureWhite,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.intro_wardrobe_subtitle),
            fontFamily = PlusJakartaSans,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = PureWhite.copy(alpha = 0.65f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FloatingCollageMiniCard(
    tag: String,
    name: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF1B2024).copy(alpha = 0.85f),
        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.08f)),
        modifier = modifier
            .width(126.dp)
            .height(108.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tag,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = accent
                )
                Icon(
                    imageVector = Icons.Outlined.WaterDrop,
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.7f),
                    modifier = Modifier.size(12.dp)
                )
            }
            Icon(
                imageVector = Icons.Outlined.Checkroom,
                contentDescription = null,
                tint = accent,
                modifier = Modifier
                    .size(26.dp)
                    .align(Alignment.CenterHorizontally)
            )
            Text(
                text = name,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = PureWhite.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

enum class AuthTab { LOGIN, REGISTER }

/**
 * Mandatory Authentication Screen (no guest mode):
 * - Tab "Masuk": White Google Sign-In button + FitCast Email/Password login + link to Daftar tab.
 * - Tab "Daftar": FitCast Account registration stored in FitCast database + link to Masuk tab.
 */
@Composable
fun AuthScreen(
    authState: AuthUiState,
    onSignInWithGoogle: () -> Unit,
    onSignInWithEmail: (String, String) -> Unit,
    onRegisterWithEmail: (String, String, String, String) -> Unit,
    onClearMessage: () -> Unit
) {
    val colors = FitCastTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTabName by rememberSaveable { mutableStateOf(AuthTab.LOGIN.name) }
    val activeTab = if (activeTabName == AuthTab.REGISTER.name) AuthTab.REGISTER else AuthTab.LOGIN

    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(authState.statusMessage) {
        authState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onClearMessage()
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.voltLime,
        unfocusedBorderColor = colors.subtleBorder,
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        cursorColor = colors.voltLime
    )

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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Brand Emblem & Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.subtleBorder),
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Checkroom,
                            contentDescription = null,
                            tint = colors.voltLime,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(
                        if (activeTab == AuthTab.LOGIN) R.string.auth_title
                        else R.string.auth_register_title
                    ),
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

            // Segmented Tab Switcher: Masuk | Daftar
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.subtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AuthTabButton(
                        label = stringResource(R.string.auth_tab_login),
                        selected = activeTab == AuthTab.LOGIN,
                        onClick = { activeTabName = AuthTab.LOGIN.name },
                        modifier = Modifier.weight(1f)
                    )
                    AuthTabButton(
                        label = stringResource(R.string.auth_tab_register),
                        selected = activeTab == AuthTab.REGISTER,
                        onClick = { activeTabName = AuthTab.REGISTER.name },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (activeTab == AuthTab.LOGIN) {
                // White-themed Google Sign-In Button
                Button(
                    onClick = onSignInWithGoogle,
                    enabled = !authState.isLoading,
                    shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PureWhite,
                        contentColor = Color(0xFF141817),
                        disabledContainerColor = PureWhite.copy(alpha = 0.6f),
                        disabledContentColor = Color(0xFF141817).copy(alpha = 0.6f)
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                ) {
                    if (authState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF141817)
                        )
                    } else {
                        GoogleColorEmblem(modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.auth_google_cta),
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                // Divider: atau masuk dengan akun FitCast
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = colors.subtleBorder)
                    Text(
                        text = stringResource(R.string.auth_or_divider),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = colors.subtleBorder)
                }

                // FitCast Account Login Form
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(stringResource(R.string.auth_email_label)) },
                        placeholder = { Text(stringResource(R.string.auth_email_hint), color = colors.mutedText) },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null, tint = colors.mutedText) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.auth_password_label)) },
                        placeholder = { Text(stringResource(R.string.auth_password_hint), color = colors.mutedText) },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.mutedText) },
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.size(FitCastDimens.MinTouchTarget)
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = stringResource(R.string.auth_toggle_password_cd),
                                    tint = colors.mutedText
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FitCastPrimaryButton(
                        text = stringResource(if (authState.isLoading) R.string.auth_signing_in else R.string.auth_login_cta),
                        onClick = { onSignInWithEmail(email, password) },
                        enabled = !authState.isLoading && email.isNotBlank() && password.isNotBlank(),
                        isLoading = authState.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }

                // Bottom link to Register tab
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.auth_switch_to_register_prefix),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedText
                    )
                    TextButton(
                        onClick = { activeTabName = AuthTab.REGISTER.name },
                        modifier = Modifier.defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
                    ) {
                        Text(
                            text = stringResource(R.string.auth_switch_to_register_action),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.voltLime
                        )
                    }
                }
            } else {
                // FitCast Account Register Form
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text(stringResource(R.string.auth_name_label)) },
                        placeholder = { Text(stringResource(R.string.auth_name_hint), color = colors.mutedText) },
                        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null, tint = colors.mutedText) },
                        singleLine = true,
                        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(stringResource(R.string.auth_email_label)) },
                        placeholder = { Text(stringResource(R.string.auth_email_hint), color = colors.mutedText) },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null, tint = colors.mutedText) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.auth_password_label)) },
                        placeholder = { Text(stringResource(R.string.auth_password_hint), color = colors.mutedText) },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.mutedText) },
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.size(FitCastDimens.MinTouchTarget)
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = stringResource(R.string.auth_toggle_password_cd),
                                    tint = colors.mutedText
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text(stringResource(R.string.auth_confirm_password_label)) },
                        placeholder = { Text(stringResource(R.string.auth_confirm_password_hint), color = colors.mutedText) },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.mutedText) },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FitCastPrimaryButton(
                        text = stringResource(if (authState.isLoading) R.string.auth_signing_in else R.string.auth_register_cta),
                        onClick = { onRegisterWithEmail(fullName, email, password, confirmPassword) },
                        enabled = !authState.isLoading &&
                            fullName.isNotBlank() &&
                            email.isNotBlank() &&
                            password.isNotBlank() &&
                            confirmPassword.isNotBlank(),
                        isLoading = authState.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }

                // Bottom link back to Login tab
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.auth_switch_to_login_prefix),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedText
                    )
                    TextButton(
                        onClick = { activeTabName = AuthTab.LOGIN.name },
                        modifier = Modifier.defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
                    ) {
                        Text(
                            text = stringResource(R.string.auth_switch_to_login_action),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.voltLime
                        )
                    }
                }
            }

            // Local privacy note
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

@Composable
private fun AuthTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FitCastTheme.colors
    Surface(
        shape = CircleShape,
        color = if (selected) colors.voltLime else Color.Transparent,
        modifier = modifier
            .heightIn(min = FitCastDimens.MinTouchTarget)
            .clip(CircleShape)
            .clickable(role = Role.Tab, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) colors.onVoltLime else colors.mutedText
            )
        }
    }
}

@Composable
private fun GoogleColorEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.22f, cap = StrokeCap.Butt)
        val inset = stroke.width / 2f
        val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
        val topLeft = Offset(inset, inset)
        // Red top-left
        drawArc(Color(0xFFEA4335), startAngle = 210f, sweepAngle = 110f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        // Yellow left
        drawArc(Color(0xFFFBBC05), startAngle = 140f, sweepAngle = 70f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        // Green bottom
        drawArc(Color(0xFF34A853), startAngle = 45f, sweepAngle = 95f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        // Blue right
        drawArc(Color(0xFF4285F4), startAngle = -15f, sweepAngle = 65f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        // Blue horizontal crossbar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.50f),
            end = Offset(size.width * 0.94f, size.height * 0.50f),
            strokeWidth = stroke.width
        )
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
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenDeleteAccountInfo: () -> Unit = {},
    onUpdateBriefing: (Boolean, Int, Int) -> Unit,
    onClearAuthMessage: () -> Unit
) {
    val colors = FitCastTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }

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
                                tint = colors.voltLime,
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
                                    ?: stringResource(R.string.profile_signed_in_badge),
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
                        onClick = onOpenPrivacyPolicy
                    )
                    HorizontalDivider(color = colors.subtleBorder)
                    ProfileActionRow(
                        icon = Icons.Outlined.OpenInBrowser,
                        label = stringResource(R.string.profile_delete_account_web),
                        onClick = onOpenDeleteAccountInfo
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentScreen(
    isDeleteAccountPage: Boolean,
    isSignedIn: Boolean,
    onBack: () -> Unit,
    onDeleteAccountNow: () -> Unit
) {
    val context = LocalContext.current
    val colors = FitCastTheme.colors
    val webUrl = stringResource(
        if (isDeleteAccountPage) R.string.profile_delete_account_url
        else R.string.profile_privacy_url
    )
    var showConfirmDelete by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (isDeleteAccountPage) R.string.profile_delete_account_web
                            else R.string.profile_privacy_policy
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
            if (!isDeleteAccountPage) {
                LegalSectionCard(
                    title = "1. Data yang Tetap 100% di Perangkat",
                    body = "Foto pakaian, daftar lemari digital, kombinasi outfit favorit, dan riwayat pakai disimpan secara lokal di penyimpanan internal perangkatmu menggunakan Room Database. Foto pakaian tidak pernah diunggah ke server mana pun dan dikecualikan dari backup cloud otomatis."
                )
                LegalSectionCard(
                    title = "2. Pemotongan Latar Belakang (ML Kit)",
                    body = "Fitur Auto-Cut AI diproses langsung di perangkat (on-device) melalui Google ML Kit Subject Segmentation. Tidak ada foto yang dikirim ke server eksternal."
                )
                LegalSectionCard(
                    title = "3. Akun Pengguna",
                    body = "Jika kamu masuk dengan Google, FitCast menggunakan Firebase Authentication untuk membaca nama, email, dan UID akun. Jika kamu mendaftar dengan akun FitCast, kata sandi dienkripsi dengan salted SHA-256 di database aplikasi."
                )
                LegalSectionCard(
                    title = "4. Lokasi & Data Cuaca",
                    body = "FitCast hanya meminta izin lokasi perkiraan (coarse location) saat kamu memilih memperbarui cuaca otomatis. Koordinat perkiraan atau nama kota dikirim melalui HTTPS ke OpenWeatherMap API hanya untuk mengambil prakiraan cuaca terkini."
                )
                LegalSectionCard(
                    title = "5. Laporan Crash & Stabilitas",
                    body = "Pada versi rilis, FitCast menggunakan Firebase Crashlytics untuk menerima laporan error teknis agar kestabilan aplikasi terjaga. Laporan crash tidak menyertakan foto lemari pribadimu."
                )
            } else {
                LegalSectionCard(
                    title = "Cara Menghapus Akun & Seluruh Data",
                    body = "Kamu dapat menghapus akun FitCast beserta seluruh data pakaian, foto lokal, padanan favorit, dan riwayat pakai secara permanen kapan saja langsung dari aplikasi ini."
                )
                LegalSectionCard(
                    title = "Data yang Akan Dihapus Permanen",
                    body = "• Profil akun di database FitCast & Firebase Authentication (jika login Google).\n• Seluruh daftar pakaian, foto asli, dan hasil potongan di perangkat.\n• Seluruh padanan tersimpan, riwayat pakai, dan cache cuaca."
                )
                if (isSignedIn) {
                    Button(
                        onClick = { showConfirmDelete = true },
                        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.laundryRed,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = FitCastDimens.MinTouchTarget)
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.profile_delete_account),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Optional link to open web version once hosted on Firebase Hosting
            TextButton(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, webUrl.toUri()))
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .defaultMinSize(minHeight = FitCastDimens.MinTouchTarget)
            ) {
                Icon(
                    imageVector = Icons.Outlined.OpenInBrowser,
                    contentDescription = null,
                    tint = colors.electricCobalt,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Buka Versi Web ($webUrl)",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.electricCobalt,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (showConfirmDelete) {
        FitCastConfirmDialog(
            title = stringResource(R.string.profile_delete_account_confirm_title),
            body = stringResource(R.string.profile_delete_account_confirm_body),
            confirmLabel = stringResource(R.string.profile_delete_account),
            isDestructive = true,
            onConfirm = {
                showConfirmDelete = false
                onDeleteAccountNow()
            },
            onDismiss = { showConfirmDelete = false }
        )
    }
}

@Composable
private fun LegalSectionCard(title: String, body: String) {
    val colors = FitCastTheme.colors
    Surface(
        shape = RoundedCornerShape(FitCastDimens.RadiusCard),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.subtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(FitCastDimens.Grid2),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedText
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun SplashPreview() {
    FitCastTheme {
        EditorialLaunchSplash(onFinished = {})
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun AuthScreenPreview() {
    FitCastTheme {
        AuthScreen(
            authState = AuthUiState(isSessionReady = true),
            onSignInWithGoogle = {},
            onSignInWithEmail = { _, _ -> },
            onRegisterWithEmail = { _, _, _, _ -> },
            onClearMessage = {}
        )
    }
}
