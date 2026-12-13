package com.example

import com.example.data.LyvelSocialRepository
import com.example.model.ChatFormatUtils
import com.example.model.NotificationType
import com.example.model.PresenceUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class Step14ChatProfileNotificationsTest {

    @Test
    fun chatFormatUtils_daySeparatorsAndVoiceDurations() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 13, 15, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayMorning = Calendar.getInstance().apply {
            timeInMillis = nowCal.timeInMillis
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 5)
        }.timeInMillis
        val yesterdayEvening = Calendar.getInstance().apply {
            timeInMillis = nowCal.timeInMillis
            add(Calendar.DAY_OF_YEAR, -1)
            set(Calendar.HOUR_OF_DAY, 21)
        }.timeInMillis
        val olderDate = Calendar.getInstance().apply {
            timeInMillis = nowCal.timeInMillis
            add(Calendar.DAY_OF_YEAR, -5)
        }.timeInMillis

        assertTrue(ChatFormatUtils.isSameCalendarDay(todayMorning, nowCal.timeInMillis))
        assertFalse(ChatFormatUtils.isSameCalendarDay(yesterdayEvening, nowCal.timeInMillis))

        assertEquals("Today", ChatFormatUtils.formatChatDayLabel(todayMorning, nowCal.timeInMillis))
        assertEquals("Yesterday", ChatFormatUtils.formatChatDayLabel(yesterdayEvening, nowCal.timeInMillis))
        val olderLabel = ChatFormatUtils.formatChatDayLabel(olderDate, nowCal.timeInMillis)
        assertFalse(olderLabel == "Today" || olderLabel == "Yesterday")
        assertTrue(olderLabel.isNotBlank())

        assertTrue(ChatFormatUtils.formatChatMessageTime(todayMorning).isNotBlank())
        assertEquals("0:00", ChatFormatUtils.formatVoiceDuration(0))
        assertEquals("0:09", ChatFormatUtils.formatVoiceDuration(9))
        assertEquals("1:25", ChatFormatUtils.formatVoiceDuration(85))
    }

    @Test
    fun presenceStatus_showsSingleOnlineOrLastSeen() {
        val now = 1_700_000_000_000L
        val online = PresenceUtils.formatChatPresence(true, now - 10_000L, now)
        assertEquals("Online", online)
        assertFalse(online.contains("Last seen"))

        val staleOnline = PresenceUtils.formatChatPresence(true, now - 8 * 60_000L, now)
        assertEquals("Last seen 8m ago", staleOnline)
        assertFalse(staleOnline.contains("Online"))
    }

    @Test
    fun notifications_sortedNewestFirstAndMarkAllReadClearsUnreadCount() {
        val repo = LyvelSocialRepository()
        repo.syncAuthenticatedUser(
            fullName = "Test User",
            username = "testuser",
            avatarUrl = "",
            bio = "",
            country = "US",
            userId = "user_me"
        )
        val post = repo.createPost(
            caption = "Sunset shot",
            mediaUrl = "https://example.com/photo.jpg",
            hashtags = listOf("#sunset"),
            location = null
        )

        // Add comment & like & mark read
        repo.addComment(post.id, "Great photo!")
        val initialNotifs = repo.state.value.notifications
        val timestamps = initialNotifs.map { it.timestamp }
        assertEquals(timestamps.sortedDescending(), timestamps)

        repo.markAllNotificationsRead()
        assertEquals(0, repo.state.value.notifications.count { !it.isRead })
    }

    @Test
    fun followCreator_updatesFollowStateAndCountsWithoutStickyFalsePositives() {
        val repo = LyvelSocialRepository()
        val initialFollowing = repo.state.value.currentUser.followingCount

        // Create a creator in state via existing creators or post author if empty
        val creators = repo.state.value.creators
        if (creators.isNotEmpty()) {
            val target = creators.first()
            val wasFollowing = target.isFollowing
            repo.toggleFollowCreator(target.id)
            val afterToggle = repo.state.value.creators.first { it.id == target.id }
            assertEquals(!wasFollowing, afterToggle.isFollowing)
            assertEquals(
                if (wasFollowing) initialFollowing - 1 else initialFollowing + 1,
                repo.state.value.currentUser.followingCount
            )
            // Toggle back
            repo.toggleFollowCreator(target.id)
            assertEquals(wasFollowing, repo.state.value.creators.first { it.id == target.id }.isFollowing)
        } else {
            assertEquals(0, initialFollowing)
        }
    }
}
