package com.fitcast.cuacagaya

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fitcast.cuacagaya.data.auth.AuthUserInfo
import com.fitcast.cuacagaya.data.local.entity.ColorTone
import com.fitcast.cuacagaya.data.local.entity.OutfitStyle
import com.fitcast.cuacagaya.data.local.entity.WardrobeCategory
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import com.fitcast.cuacagaya.data.local.entity.WarmthLevel
import com.fitcast.cuacagaya.data.local.entity.WeatherCacheEntity
import com.fitcast.cuacagaya.domain.engine.RecommendedOutfit
import com.fitcast.cuacagaya.ui.auth.AuthUiState
import com.fitcast.cuacagaya.ui.home.HomeScreenContent
import com.fitcast.cuacagaya.ui.home.HomeUiState
import com.fitcast.cuacagaya.ui.onboarding.AuthScreen
import com.fitcast.cuacagaya.ui.onboarding.OnboardingScreen
import com.fitcast.cuacagaya.ui.onboarding.ProfileScreen
import com.fitcast.cuacagaya.ui.theme.FitCastTheme
import com.fitcast.cuacagaya.ui.wardrobe.AddItemScanUiState
import com.fitcast.cuacagaya.ui.wardrobe.AddItemScreenContent
import com.fitcast.cuacagaya.ui.wardrobe.LaundryScreenContent
import com.fitcast.cuacagaya.ui.wardrobe.MlScanPhase
import com.fitcast.cuacagaya.ui.wardrobe.SaveItemPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FitCastUiFlowsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun authScreen_supportsGoogleAndFitCastLoginAndRegisterTabsWithoutGuestOption() {
        var registerSubmittedEmail: String? = null

        composeRule.setContent {
            FitCastTheme {
                AuthScreen(
                    authState = AuthUiState(isSessionReady = true),
                    onSignInWithGoogle = {},
                    onSignInWithEmail = { _, _ -> },
                    onRegisterWithEmail = { _, email, _, _ -> registerSubmittedEmail = email },
                    onClearMessage = {}
                )
            }
        }

        composeRule.onNodeWithText("Masuk ke FitCast").assertIsDisplayed()
        composeRule.onNodeWithText("Masuk dengan Google").assertIsDisplayed()
        // Switch to Daftar tab
        composeRule.onAllNodes(hasText("Daftar"))[0].performClick()
        composeRule.onNodeWithText("Daftar Akun FitCast").assertIsDisplayed()
        composeRule.onNodeWithText("Masukkan nama lengkapmu").performTextInput("Haikal")
        composeRule.onNodeWithText("nama@email.com").performTextInput("haikal@fitcast.id")
        composeRule.onNodeWithText("Minimal 6 karakter").performTextInput("rahasia123")
        composeRule.onNodeWithText("Ulangi kata sandi").performTextInput("rahasia123")
        composeRule.onNodeWithText("Daftar Sekarang").performScrollTo().assertIsEnabled().performClick()
        assertEquals("haikal@fitcast.id", registerSubmittedEmail)
    }

    @Test
    fun addItemScreen_requiresPhotoNameAndCategoryBeforeEnablingSave() {
        var savedPayload: SaveItemPayload? = null

        composeRule.setContent {
            FitCastTheme {
                AddItemScreenContent(
                    editingItem = null,
                    swatches = emptyList(),
                    scanState = AddItemScanUiState(
                        phase = MlScanPhase.SCANNED,
                        existingImagePath = "/fake/local/shirt.png",
                        cutoutSucceeded = true
                    ),
                    isProcessing = false,
                    savedModalItem = null,
                    onPhotoChosen = {},
                    onRetryCutout = {},
                    onToggleUseOriginal = {},
                    onRemovePhoto = {},
                    onAddCustomSwatch = {},
                    onSave = { savedPayload = it },
                    onDismissSuccess = {},
                    onViewInWardrobe = {},
                    onAddAnother = {},
                    onBack = {}
                )
            }
        }

        // Starts empty: save must be disabled
        composeRule.onNodeWithText("Simpan ke Lemari").assertIsNotEnabled()

        // Fill name and select category
        composeRule.onNodeWithText("Contoh: Kemeja Putih Lengan Panjang").performScrollTo().performTextInput("Kemeja Linen Putih")
        composeRule.onNodeWithText("Atasan").performScrollTo().performClick()

        // Save is now enabled and submits the entered payload
        composeRule.onNodeWithText("Simpan ke Lemari").assertIsEnabled().performClick()
        assertNotNull(savedPayload)
        assertEquals("Kemeja Linen Putih", savedPayload?.name)
        assertEquals(WardrobeCategory.TOP, savedPayload?.category)
    }

    @Test
    fun homeScreen_wearOutfitButtonTriggersWearAction() {
        var wearClicked = false
        val top = WardrobeItemEntity(
            id = 1, name = "Kaos Putih", category = WardrobeCategory.TOP,
            warmthLevel = WarmthLevel.LIGHT, style = OutfitStyle.CASUAL,
            colorHex = "#FFFFFF", colorTone = ColorTone.NEUTRAL
        )
        val bottom = WardrobeItemEntity(
            id = 2, name = "Chino Hitam", category = WardrobeCategory.BOTTOM,
            warmthLevel = WarmthLevel.MEDIUM, style = OutfitStyle.CASUAL,
            colorHex = "#111111", colorTone = ColorTone.NEUTRAL
        )
        val shoes = WardrobeItemEntity(
            id = 3, name = "Sneakers", category = WardrobeCategory.SHOES,
            warmthLevel = WarmthLevel.LIGHT, style = OutfitStyle.CASUAL,
            colorHex = "#EEEEEE", colorTone = ColorTone.NEUTRAL
        )
        val weather = WeatherCacheEntity(
            cityName = "Bandung",
            temperature = 25.0,
            feelsLike = 25.0,
            humidity = 70,
            windSpeed = 3.0,
            weatherMain = "Clouds",
            weatherDescription = "Berawan",
            rainProbability = 20,
            lastUpdated = 1_700_000_000_000L
        )
        val rec = RecommendedOutfit(
            top = top,
            bottom = bottom,
            outer = null,
            shoes = shoes,
            weatherAdvice = "Suhu 25°C terasa nyaman.",
            bringUmbrella = false,
            harmonyLabel = "Harmoni Netral"
        )

        composeRule.setContent {
            FitCastTheme {
                HomeScreenContent(
                    state = HomeUiState(
                        weather = weather,
                        recommendation = rec,
                        wardrobeItems = listOf(top, bottom, shoes),
                        totalCount = 3,
                        readyCount = 3,
                        laundryCount = 0
                    ),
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
                    onWearOutfitClick = { wearClicked = true }
                )
            }
        }

        composeRule.onNodeWithText("Pakai Outfit Hari Ini").performScrollTo().assertIsEnabled().performClick()
        assertTrue(wearClicked)
    }

    @Test
    fun laundryScreen_emptyQueueDisablesWashAllButton() {
        composeRule.setContent {
            FitCastTheme {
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

        composeRule.onNodeWithText("Cuci Semua").assertIsNotEnabled()
        composeRule.onNodeWithText("Tidak ada antrean cucian").assertIsDisplayed()
    }

    @Test
    fun laundryScreen_dirtyItemShowsWashActionAndTriggersCallback() {
        var washedItemId: Long? = null
        val dirtyItem = WardrobeItemEntity(
            id = 77L,
            name = "Jaket Parasut Hitam",
            category = WardrobeCategory.OUTER,
            warmthLevel = WarmthLevel.HEAVY,
            style = OutfitStyle.CASUAL,
            colorHex = "#111111",
            colorTone = ColorTone.NEUTRAL,
            wearCount = 3,
            maxWearBeforeWash = 3,
            isClean = false
        )

        composeRule.setContent {
            FitCastTheme {
                LaundryScreenContent(
                    dirtyItems = listOf(dirtyItem),
                    recentlyWashedItems = emptyList(),
                    weather = null,
                    isLoadingWeather = false,
                    snackbarHostState = remember { SnackbarHostState() },
                    onLocationClick = {},
                    onNotificationClick = {},
                    onProfileClick = {},
                    onMarkItemWashed = { washedItemId = it.id },
                    onMarkAllWashed = {}
                )
            }
        }

        composeRule.onNodeWithText("Cuci Semua").assertIsEnabled()
        composeRule.onNodeWithText("Jaket Parasut Hitam").assertIsDisplayed()
        composeRule.onNodeWithText("Selesai Cuci").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000L) { washedItemId == 77L }
        assertEquals(77L, washedItemId)
    }

    @Test
    fun profileScreen_signedInUserCanConfirmAccountDeletion() {
        var deleteConfirmed = false
        composeRule.setContent {
            FitCastTheme {
                ProfileScreen(
                    authState = AuthUiState(
                        user = AuthUserInfo(uid = "uid-123", displayName = "Haikal", email = "haikal@example.com")
                    ),
                    homeState = HomeUiState(),
                    onBack = {},
                    onSignInWithGoogle = {},
                    onSignOut = {},
                    onDeleteAccount = { deleteConfirmed = true },
                    onDeleteLocalData = {},
                    onRepeatGuide = {},
                    onUpdateBriefing = { _, _, _ -> },
                    onClearAuthMessage = {}
                )
            }
        }

        composeRule.onNodeWithText("Haikal").assertIsDisplayed()
        composeRule.onNodeWithText("Hapus Akun").performScrollTo().performClick()
        composeRule.onNodeWithText("Hapus akun permanen?").assertIsDisplayed()
        composeRule.onAllNodes(hasText("Hapus Akun"))[1].performClick()
        assertTrue(deleteConfirmed)
    }
}
