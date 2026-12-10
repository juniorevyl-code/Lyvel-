package com.example.data

import com.example.model.*

object SampleData {
    val currentUser = User(
        id = "user_me",
        username = "",
        fullName = "",
        avatarUrl = "",
        bio = "",
        website = "",
        followersCount = 0,
        followingCount = 0,
        postsCount = 0,
        isVerified = false,
        highlights = emptyList()
    )

    val creators: List<User> = emptyList()
    val stories: List<Story> = emptyList()
    val posts: List<Post> = emptyList()
    val reels: List<Reel> = emptyList()
    val chatThreads: List<ChatThread> = emptyList()
    val initialMessages: Map<String, List<DirectMessage>> = emptyMap()
    val notifications: List<NotificationItem> = emptyList()
    val activeLiveStream: LiveStreamSession? = null
    val initialReports: List<ReportItem> = emptyList()
}
