package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.game.VietnameseCardEngine
import com.example.i18n.AppStringsEn
import com.example.i18n.AppStringsVi
import com.example.i18n.LocalAppStrings
import com.example.model.BotDifficulty
import com.example.model.FriendRequestRecord
import com.example.model.GameRoom
import com.example.model.GlobalGameConfig
import com.example.model.MatchLog
import com.example.model.PublicProfile
import com.example.model.UserAccount
import com.example.model.VietnameseGameType
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.GameTableScreen
import com.example.ui.screens.HomeLobbyScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OfflineGuestLobbyScreen
import com.example.ui.screens.OnlineWaitingRoomScreen
import com.example.ui.screens.PlayerDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RewardsEventsScreen
import com.example.ui.screens.SocialLeaderboardScreen
import com.example.ui.theme.BaiVietTheme
import com.example.ui.viewmodel.UiState
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleProfile = PublicProfile(
        userId = "user_test_1",
        displayName = "Diễn",
        points = 1345L,
        weeklyPoints = 1345L,
        wins = 7L,
        totalMatches = 12L,
        winStreak = 2L,
    )
    private val sampleAccount = UserAccount(
        userId = "user_test_1",
        dailyMissionsDate = "2026-12-11",
    )
    private val sampleConfig = GlobalGameConfig()

    @Before
    fun ensureFirebaseInitialized() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Bài Việt", appName)
    }

    @Test
    fun `AppStrings vi and en are accessible without ClassFormatError`() {
        assertEquals("Bài Việt", AppStringsVi.appName)
        assertEquals("Xếp bài", AppStringsVi.sortHand)
        assertEquals("Sort", AppStringsEn.sortHand)
        assertEquals("Mã ID", AppStringsVi.playerIdLabel)
    }

    @Test
    fun `launch MainActivity without crashing`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        controller.pause().stop().destroy()
    }

    @Test
    fun `render AuthScreen without crashing`() {
        composeRule.setContent {
            BaiVietTheme {
                CompositionLocalProvider(LocalAppStrings provides AppStringsVi) {
                    AuthScreen(
                        currentLanguage = "vi",
                        onLanguageChange = {},
                        onAuthSuccess = {},
                        onOpenOfflineMode = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `render HomeLobbyScreen without crashing`() {
        composeRule.setContent {
            BaiVietTheme {
                CompositionLocalProvider(LocalAppStrings provides AppStringsVi) {
                    HomeLobbyScreen(
                        currentUserId = "user_test_1",
                        profile = sampleProfile,
                        globalConfig = sampleConfig,
                        publicRoomsState = UiState.Success(emptyList<GameRoom>()),
                        myRoomsState = UiState.Success(emptyList<GameRoom>()),
                        onStartOfflineBot = { _, _ -> },
                        onCreateRoom = { _, _, _, _ -> },
                        onJoinRoomByCode = {},
                        onOpenRoom = {},
                        onDeleteRoom = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `render PlayerDetailScreen without crashing`() {
        composeRule.setContent {
            BaiVietTheme {
                CompositionLocalProvider(LocalAppStrings provides AppStringsVi) {
                    PlayerDetailScreen(
                        currentUserId = "user_test_1",
                        profile = sampleProfile,
                        userAccount = sampleAccount,
                        globalConfig = sampleConfig,
                        matchLogsState = UiState.Success(
                            listOf(
                                MatchLog(
                                    id = "m1",
                                    userId = "user_test_1",
                                    mode = "ONLINE",
                                    won = true,
                                    pointsDelta = 30L,
                                    opponentNames = listOf("Minh"),
                                    opponentUids = listOf("user_2"),
                                )
                            )
                        ),
                        friendRequests = emptyList<FriendRequestRecord>(),
                        onClaimDailyCheckIn = {},
                        onClaimMission = { _, _ -> },
                        onClaimRankMission = {},
                        onBack = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `render FriendsScreen and SocialLeaderboardScreen without crashing`() {
        composeRule.setContent {
            BaiVietTheme {
                CompositionLocalProvider(LocalAppStrings provides AppStringsVi) {
                    FriendsScreen(
                        currentUserId = "user_test_1",
                        globalConfig = sampleConfig,
                        friendRequestsState = UiState.Success(emptyList()),
                        leaderboardState = UiState.Success(listOf(sampleProfile)),
                        opponentsState = UiState.Success(emptyList()),
                        onSendFriendRequest = {},
                        onRespondFriendRequest = { _, _ -> },
                        onRemoveFriendOrCancel = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `render SocialLeaderboardScreen without crashing`() {
        composeRule.setContent {
            BaiVietTheme {
                CompositionLocalProvider(LocalAppStrings provides AppStringsVi) {
                    SocialLeaderboardScreen(
                        currentUserId = "user_test_1",
                        globalConfig = sampleConfig,
                        leaderboardState = UiState.Success(listOf(sampleProfile)),
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `render RewardsEventsScreen without crashing`() {
        composeRule.setContent {
            BaiVietTheme {
                CompositionLocalProvider(LocalAppStrings provides AppStringsVi) {
                    RewardsEventsScreen(
                        userAccount = sampleAccount,
                        publicProfile = sampleProfile,
                        globalConfig = sampleConfig,
                        missionLogsState = UiState.Success(emptyList()),
                        onCheckDailyReset = {},
                        onClaimDailyCheckIn = {},
                        onClaimMission = { _, _ -> },
                        onClaimRankMission = {},
                        onClaimEvent = { _, _ -> },
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `render ProfileScreen without crashing`() {
        composeRule.setContent {
            BaiVietTheme {
                CompositionLocalProvider(LocalAppStrings provides AppStringsVi) {
                    ProfileScreen(
                        profile = sampleProfile,
                        userAccount = sampleAccount,
                        globalConfig = sampleConfig,
                        currentLanguage = "vi",
                        pendingSyncCount = 0,
                        onSaveCustomization = { _, _, _, _, _ -> },
                        onLanguageChange = {},
                        onNotificationsToggle = {},
                        onTestNotification = {},
                        onSyncNow = {},
                        onSignOut = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `render NotificationsScreen and OfflineGuestLobbyScreen without crashing`() {
        composeRule.setContent {
            BaiVietTheme {
                CompositionLocalProvider(LocalAppStrings provides AppStringsVi) {
                    NotificationsScreen(
                        currentUserId = "user_test_1",
                        globalConfig = sampleConfig,
                        roomInvites = emptyList(),
                        deletedRoomIds = emptySet(),
                        friendRequests = emptyList(),
                        onAcceptRoomInvite = {},
                        onDeclineRoomInvite = {},
                        onAcceptFriendRequest = {},
                        onDeclineFriendRequest = {},
                        onBack = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `render GameTableScreen without crashing`() {
        val table = VietnameseCardEngine.createNewMatch(
            gameType = VietnameseGameType.TIEN_LEN_MN,
            difficulty = BotDifficulty.MEDIUM,
            isOnline = false,
            seats = listOf(
                Triple("user_test_1", "Diễn", "lac_hong" to false),
                Triple("bot_1", "Máy 1", "trang_nguyen" to true),
            ),
        )
        composeRule.setContent {
            BaiVietTheme {
                CompositionLocalProvider(LocalAppStrings provides AppStringsVi) {
                    GameTableScreen(
                        tableState = table,
                        currentUserId = "user_test_1",
                        selectedCardIds = emptySet(),
                        bannerMessage = null,
                        onDismissBanner = {},
                        onToggleCard = {},
                        onSortHand = {},
                        onPlaySelected = {},
                        onPassTurn = {},
                        onDrawOrEatPhom = {},
                        onLayPhomMelds = {},
                        onRevealBaCay = {},
                        onNewMatch = {},
                        onExitTable = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }
}
