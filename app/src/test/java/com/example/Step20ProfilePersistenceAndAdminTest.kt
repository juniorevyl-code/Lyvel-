package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.LyvelSocialRepository
import com.example.model.ReportStatus
import com.example.model.isAdminIdentity
import com.example.ui.auth.AuthRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.AuthTab
import com.example.ui.auth.AuthViewModel
import com.example.ui.auth.LoginOutcome
import com.example.ui.auth.WelcomeAuthScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.LyvelTheme
import com.example.ui.viewmodel.LyvelViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class Step20ProfilePersistenceAndAdminTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun clearPrefs() {
        val ctx = RuntimeEnvironment.getApplication()
        ctx.getSharedPreferences("lyvel_profile_overrides", 0).edit().clear().commit()
        ctx.getSharedPreferences("lyvel_moderation_prefs", 0).edit().clear().commit()
    }

    @Test
    fun profileEdits_persistPermanentlyAcrossSyncAndAppRestartUntilEditedAgain() {
        val ctx = RuntimeEnvironment.getApplication()

        val firstRepo = LyvelSocialRepository()
        firstRepo.loadProfilePreferences(ctx)
        firstRepo.syncAuthenticatedUser(
            fullName = "Alex Default",
            username = "aleckamani",
            avatarUrl = "https://example.com/default.jpg",
            bio = "Initial bio",
            country = "Kenya",
            userId = "uid_alex_1"
        )

        // Edit profile
        firstRepo.updateProfile(
            fullName = "Alex Coastal Creator",
            bio = "Capturing Diani sunrise & code",
            website = "https://alexcoastal.ke",
            avatarUrl = "https://res.cloudinary.com/slja9szp/image/upload/v1/lyvel_avatars/alex_new.jpg"
        )

        // Repeated auth re-sync with stale defaults (e.g. after 5 minutes / token refresh) must NOT revert edits
        firstRepo.syncAuthenticatedUser(
            fullName = "Alex Default",
            username = "aleckamani",
            avatarUrl = "https://example.com/default.jpg",
            bio = "Initial bio",
            country = "Kenya",
            userId = "uid_alex_1"
        )
        assertEquals("Alex Coastal Creator", firstRepo.state.value.currentUser.fullName)
        assertEquals("Capturing Diani sunrise & code", firstRepo.state.value.currentUser.bio)
        assertEquals("https://alexcoastal.ke", firstRepo.state.value.currentUser.website)
        assertEquals(
            "https://res.cloudinary.com/slja9szp/image/upload/v1/lyvel_avatars/alex_new.jpg",
            firstRepo.state.value.currentUser.avatarUrl
        )

        // Simulated cold restart with brand new repository + stale auth defaults
        val restartedRepo = LyvelSocialRepository()
        restartedRepo.loadProfilePreferences(ctx)
        restartedRepo.syncAuthenticatedUser(
            fullName = "Alex Default",
            username = "aleckamani",
            avatarUrl = "https://example.com/default.jpg",
            bio = "Initial bio",
            country = "Kenya",
            userId = "uid_alex_1"
        )
        assertEquals("Alex Coastal Creator", restartedRepo.state.value.currentUser.fullName)
        assertEquals("Capturing Diani sunrise & code", restartedRepo.state.value.currentUser.bio)
        assertEquals("https://alexcoastal.ke", restartedRepo.state.value.currentUser.website)

        // Subsequent edit overwrites the persisted override permanently
        restartedRepo.updateProfile(
            fullName = "Alex Updated Again",
            bio = "Second permanent bio",
            website = "https://lyvel.app/alex",
            avatarUrl = "https://res.cloudinary.com/slja9szp/image/upload/v2/lyvel_avatars/alex_v2.jpg"
        )

        val thirdRepo = LyvelSocialRepository()
        thirdRepo.loadProfilePreferences(ctx)
        thirdRepo.syncAuthenticatedUser(
            fullName = "Alex Default",
            username = "aleckamani",
            avatarUrl = "",
            bio = "",
            country = "Kenya",
            userId = "uid_alex_1"
        )
        assertEquals("Alex Updated Again", thirdRepo.state.value.currentUser.fullName)
        assertEquals("Second permanent bio", thirdRepo.state.value.currentUser.bio)
        assertEquals("https://lyvel.app/alex", thirdRepo.state.value.currentUser.website)
    }

    @Test
    fun adminIdentityAndAuthorization_restrictedStrictlyToJuniorEvyl() {
        assertTrue(isAdminIdentity("juniorevyl", null, "uid_1"))
        assertTrue(isAdminIdentity("junior evyl", null, "uid_1"))
        assertTrue(isAdminIdentity("other", "juniorevyl@gmail.com", "uid_1"))
        assertTrue(isAdminIdentity("other", "juniorevyl@lyvel.app", "uid_1"))

        assertFalse(isAdminIdentity("lyveloficialdeveloper", "lyveloficialdeveloper@lyvel.app", "lyveloficialdeveloper"))
        assertFalse(isAdminIdentity("lyvel_official", "lyvel_official@lyvel.app", "lyvel_official"))
        assertFalse(isAdminIdentity("aleckamani", "aleckamani@gmail.com", "aleckamani"))

        // Non-admin developer or regular user cannot suspend users/posts or resolve reports
        val nonAdminRepo = LyvelSocialRepository()
        nonAdminRepo.syncAuthenticatedUser(
            fullName = "LYVEL Developer",
            username = "lyveloficialdeveloper",
            avatarUrl = "",
            bio = "",
            country = "Kenya",
            userId = "dev_uid",
            isDeveloper = true,
            isAdmin = false
        )
        assertFalse(nonAdminRepo.state.value.currentUser.isAdmin)

        val initialCreatorsCount = nonAdminRepo.state.value.creators.size
        val initialPostsCount = nonAdminRepo.state.value.posts.size
        nonAdminRepo.reportEntity("lyvel_post_1", "POST", "Post", "Spam", targetUserId = "lyvel_official")
        val reportId = nonAdminRepo.state.value.reports.first().id

        nonAdminRepo.suspendUser("aleckamani")
        nonAdminRepo.suspendPost("lyvel_post_1")
        nonAdminRepo.resolveReport(reportId)

        assertEquals(initialCreatorsCount, nonAdminRepo.state.value.creators.size)
        assertEquals(initialPostsCount, nonAdminRepo.state.value.posts.size)
        assertEquals(ReportStatus.PENDING, nonAdminRepo.state.value.reports.first { it.id == reportId }.status)
    }

    @Test
    fun profileScreen_hidesAdminButtonForNonAdmin_andShowsAdminStudioOnlyForJuniorEvyl() {
        val regularRepo = LyvelSocialRepository()
        regularRepo.syncAuthenticatedUser(
            fullName = "Alex Amani",
            username = "aleckamani",
            avatarUrl = "",
            bio = "Member",
            country = "Kenya",
            userId = "uid_alex",
            isDeveloper = false,
            isAdmin = false
        )
        val regularVm = LyvelViewModel(regularRepo)

        composeRule.setContent {
            LyvelTheme {
                ProfileScreen(
                    viewModel = regularVm,
                    onAdminClick = {},
                    onSettingsClick = {},
                    onPostClick = {},
                    onReelClick = {},
                    onOpenOfflineItem = {},
                    onNavigateToMessages = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("profile_admin_button").fetchSemanticsNodes().size)
    }

    @Test
    fun adminDashboardScreen_openedByNonAdmin_showsRestrictedState() {
        val regularRepo = LyvelSocialRepository()
        regularRepo.syncAuthenticatedUser(
            fullName = "Alex Amani",
            username = "aleckamani",
            avatarUrl = "",
            bio = "Member",
            country = "Kenya",
            userId = "uid_alex",
            isDeveloper = false,
            isAdmin = false
        )
        val regularVm = LyvelViewModel(regularRepo)

        composeRule.setContent {
            LyvelTheme {
                AdminDashboardScreen(
                    viewModel = regularVm,
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithTag("admin_restricted_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Administrator Access Only").assertIsDisplayed()
    }

    @Test
    fun juniorEvylAdmin_seesAdminButton_joinedUsersCount_andCanSuspendUsersAndPosts() {
        val ctx = RuntimeEnvironment.getApplication()
        val adminRepo = LyvelSocialRepository()
        adminRepo.loadProfilePreferences(ctx)
        adminRepo.syncAuthenticatedUser(
            fullName = "Junior Evyl",
            username = "junior evyl",
            avatarUrl = "",
            bio = "LYVEL Admin",
            country = "Kenya",
            userId = "uid_junior_evyl",
            isDeveloper = true,
            isAdmin = true
        )
        assertTrue(adminRepo.state.value.currentUser.isAdmin)
        val adminVm = LyvelViewModel(adminRepo)
        adminVm.refreshAdminMetrics()

        var openAdminDashboard = androidx.compose.runtime.mutableStateOf(false)
        composeRule.setContent {
            LyvelTheme {
                if (openAdminDashboard.value) {
                    AdminDashboardScreen(
                        viewModel = adminVm,
                        onBack = { openAdminDashboard.value = false }
                    )
                } else {
                    ProfileScreen(
                        viewModel = adminVm,
                        onAdminClick = { openAdminDashboard.value = true },
                        onSettingsClick = {},
                        onPostClick = {},
                        onReelClick = {},
                        onOpenOfflineItem = {},
                        onNavigateToMessages = {}
                    )
                }
            }
        }
        composeRule.onNodeWithTag("profile_admin_button").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_admin_button").performClick()

        // Admin dashboard displays real joined users count and moderation tabs
        composeRule.onNodeWithTag("admin_dashboard_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Users Joined").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_users_joined_count").assertIsDisplayed()
        assertTrue(adminRepo.state.value.totalJoinedUsersCount >= 4)

        // Suspend a user from Users tab
        composeRule.onNodeWithTag("admin_tab_users").performClick()
        composeRule.onNodeWithTag("admin_suspend_user_aleckamani").performClick()
        assertFalse(adminRepo.state.value.creators.any { it.id == "aleckamani" })
        assertTrue(adminRepo.state.value.suspendedUserIds.contains("aleckamani"))

        // Restore user
        composeRule.onNodeWithTag("admin_unsuspend_user_aleckamani").performClick()
        assertTrue(adminRepo.state.value.creators.any { it.id == "aleckamani" })
        assertFalse(adminRepo.state.value.suspendedUserIds.contains("aleckamani"))

        // Suspend a post from Posts tab and verify persistence across restart
        composeRule.onNodeWithTag("admin_tab_posts").performClick()
        composeRule.onNodeWithTag("admin_suspend_post_lyvel_post_1").performClick()
        assertFalse(adminRepo.state.value.posts.any { it.id == "lyvel_post_1" })

        val restartedAdminRepo = LyvelSocialRepository()
        restartedAdminRepo.loadProfilePreferences(ctx)
        restartedAdminRepo.syncAuthenticatedUser(
            fullName = "Junior Evyl",
            username = "juniorevyl",
            avatarUrl = "",
            bio = "",
            country = "Kenya",
            userId = "uid_junior_evyl",
            isAdmin = true
        )
        assertFalse(restartedAdminRepo.state.value.posts.any { it.id == "lyvel_post_1" })
    }

    @Test
    fun authScreens_haveNoHardcodedDemoPasswordButtons_andSignUpBlocksReservedNames() = kotlinx.coroutines.runBlocking {
        val authRepo = AuthRepository(null)
        val reservedAdminSignUp = authRepo.signUp("juniorevyl", "password123")
        assertTrue(reservedAdminSignUp is LoginOutcome.Error)
        assertEquals("Username already taken", (reservedAdminSignUp as LoginOutcome.Error).message)

        val authVm = AuthViewModel(RuntimeEnvironment.getApplication())
        var showLogin = androidx.compose.runtime.mutableStateOf(false)
        composeRule.setContent {
            LyvelTheme {
                if (showLogin.value) {
                    AuthScreen(
                        initialTab = AuthTab.LOGIN,
                        viewModel = authVm
                    )
                } else {
                    WelcomeAuthScreen(
                        onCreateAccount = {},
                        onLogin = { showLogin.value = true },
                        viewModel = authVm
                    )
                }
            }
        }
        composeRule.onNodeWithTag("welcome_create_account_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("welcome_login_btn").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("welcome_creator_demo_btn").fetchSemanticsNodes().size)

        composeRule.onNodeWithTag("welcome_login_btn").performClick()
        composeRule.onNodeWithTag("login_auth_screen").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("quick_login_aleckamani").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("quick_login_juniorevyl").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("quick_login_lyvel_official").fetchSemanticsNodes().size)
    }
}
