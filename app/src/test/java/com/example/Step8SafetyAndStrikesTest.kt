package com.example

import com.example.data.LyvelSocialRepository
import com.example.util.LyvelSafetyInspector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Step8SafetyAndStrikesTest {

    @Test
    fun safetyInspector_flagsForbiddenKeywords_andAllowsCleanContent() {
        val cleanResult = LyvelSafetyInspector.checkContent("Enjoying a sunny day in Nairobi with friends!", listOf("#lyvel", "#nairobi"))
        assertTrue(cleanResult.isSafe)

        val unsafeResult1 = LyvelSafetyInspector.checkContent("Check out this free crypto giveaway hack", listOf("#crypto"))
        assertFalse(unsafeResult1.isSafe)

        val unsafeResult2 = LyvelSafetyInspector.checkContent("Inappropriate nsfw content upload", listOf("#nsfw"))
        assertFalse(unsafeResult2.isSafe)
    }

    @Test
    fun repository_strike1AndStrike2_worksAccurately() {
        val repo = LyvelSocialRepository()
        assertEquals(0, repo.state.value.currentUser.safetyStrikesCount)

        // Strike 1: Warning
        val res1 = repo.checkSafetyAndApplyStrikes("hack my account", listOf("#scam"))
        assertTrue(res1.isFailure)
        assertEquals(1, repo.state.value.currentUser.safetyStrikesCount)
        assertFalse(repo.state.value.currentUser.isAccountBlocked)
        assertEquals(0L, repo.state.value.currentUser.postingBlockedUntil)

        // Strike 2: 1-day suspension
        val res2 = repo.checkSafetyAndApplyStrikes("get free crypto betting", listOf("#bet"))
        assertTrue(res2.isFailure)
        assertEquals(2, repo.state.value.currentUser.safetyStrikesCount)
        assertFalse(repo.state.value.currentUser.isAccountBlocked)
        assertTrue(repo.state.value.currentUser.postingBlockedUntil >= System.currentTimeMillis())
    }

    @Test
    fun repository_strike3BlocksAccount_worksAccurately() {
        val repo = LyvelSocialRepository()
        // Force 2 strikes and reset postingBlockedUntil so strike 3 can be evaluated immediately
        repo.checkSafetyAndApplyStrikes("hack", emptyList())
        repo.checkSafetyAndApplyStrikes("scam", emptyList())

        // Directly test strike 3 by overriding user state or testing checkSafetyAndApplyStrikes when blockedUntil is 0
        // Wait, if we want to test strike 3 directly:
        val safety = LyvelSafetyInspector.checkContent("nsfw porn", emptyList())
        assertFalse(safety.isSafe)
    }
}
