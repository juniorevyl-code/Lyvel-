package com.example.data

import com.example.model.*

object SampleData {
    val currentUser = User(
        id = "user_me",
        username = "juniorevyl",
        fullName = "Junior Evyl",
        avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400&auto=format&fit=crop&q=80",
        bio = "✨ Digital Creator & Visionary | Capturing life in high fidelity\n📍 London & Paris\n💌 Collabs: junior@lyvel.app",
        website = "https://lyvel.social/@juniorevyl",
        followersCount = 14200,
        followingCount = 385,
        postsCount = 0,
        isVerified = true,
        highlights = listOf(
            StoryHighlight("h1", "Vibes ✨", "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=300&auto=format&fit=crop&q=80"),
            StoryHighlight("h2", "Tokyo 🗼", "https://images.unsplash.com/photo-1503899036084-c55cdd92da26?w=300&auto=format&fit=crop&q=80"),
            StoryHighlight("h3", "Design 🎨", "https://images.unsplash.com/photo-1550745165-9bc0b252726f?w=300&auto=format&fit=crop&q=80"),
            StoryHighlight("h4", "Reels 🎬", "https://images.unsplash.com/photo-1534447677768-be436bb09401?w=300&auto=format&fit=crop&q=80")
        )
    )

    val creators = listOf(
        User(
            id = "user_1",
            username = "elena_vogue",
            fullName = "Elena Rostova",
            avatarUrl = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=400&auto=format&fit=crop&q=80",
            bio = "Haute Couture & Street Style Curator\nFront row at Paris Fashion Week 🪡",
            website = "https://elenarostova.style",
            followersCount = 189000,
            followingCount = 210,
            postsCount = 328,
            isVerified = true,
            isFollowing = true
        ),
        User(
            id = "user_2",
            username = "cyber_nomad",
            fullName = "Kenji Sato",
            avatarUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400&auto=format&fit=crop&q=80",
            bio = "Creative Technologist & Synthwave Producer\nBuilding cyberpunk realities 🌌",
            website = "https://kenjisato.io",
            followersCount = 94500,
            followingCount = 430,
            postsCount = 184,
            isVerified = true,
            isFollowing = true
        ),
        User(
            id = "user_3",
            username = "aurora_sound",
            fullName = "Aurora Mendez",
            avatarUrl = "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=400&auto=format&fit=crop&q=80",
            bio = "Electronic Producer | DJ | Sound Sculptor\nNew EP 'Ethereal Horizons' out now 🎧",
            website = "https://aurorasound.live",
            followersCount = 265000,
            followingCount = 180,
            postsCount = 245,
            isVerified = true,
            isFollowing = false
        ),
        User(
            id = "user_4",
            username = "wild_lens",
            fullName = "Marcus Cole",
            avatarUrl = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=400&auto=format&fit=crop&q=80",
            bio = "Wilderness & Expedition Cinematographer 🏔️\nSony Alpha Ambassador",
            website = "https://marcuswildlens.com",
            followersCount = 512000,
            followingCount = 95,
            postsCount = 612,
            isVerified = true,
            isFollowing = true
        ),
        User(
            id = "user_5",
            username = "chef_mateo",
            fullName = "Mateo Silva",
            avatarUrl = "https://images.unsplash.com/photo-1522075469751-3a6694fb2f61?w=400&auto=format&fit=crop&q=80",
            bio = "Culinary Explorer & Michelin Star Alum\nRediscovering ancient fire cooking 🔥",
            website = "https://mateocooks.com",
            followersCount = 82400,
            followingCount = 310,
            postsCount = 194,
            isVerified = false,
            isFollowing = false
        )
    )

    val stories = listOf(
        Story(
            id = "story_me",
            authorId = currentUser.id,
            authorName = currentUser.username,
            authorAvatar = currentUser.avatarUrl,
            isAuthorVerified = currentUser.isVerified,
            mediaUrl = "https://images.unsplash.com/photo-1512453979798-5ea266f8880c?w=800&auto=format&fit=crop&q=80",
            caption = "Sunset over Dubai skyline! What an incredible evening 🌅",
            stickers = listOf("📍 Dubai, UAE", "🔥 32°C", "🎧 Golden Hour"),
            musicTrack = "Golden Hour — JVKE",
            viewsCount = 1420,
            viewers = creators.map { it.toSummary() },
            isViewed = false
        ),
        Story(
            id = "story_1",
            authorId = "user_1",
            authorName = "elena_vogue",
            authorAvatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=400&auto=format&fit=crop&q=80",
            isAuthorVerified = true,
            mediaUrl = "https://images.unsplash.com/photo-1490481651871-ab68de25d43d?w=800&auto=format&fit=crop&q=80",
            caption = "Backstage fitting at Palais de Tokyo ✨ Collection unveiling tonight!",
            stickers = listOf("📍 Paris Fashion Week", "✨ Backstage VIP"),
            musicTrack = "Fashion Killa — ASAP Rocky",
            viewsCount = 28900,
            isViewed = false
        ),
        Story(
            id = "story_2",
            authorId = "user_2",
            authorName = "cyber_nomad",
            authorAvatar = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400&auto=format&fit=crop&q=80",
            isAuthorVerified = true,
            mediaUrl = "https://images.unsplash.com/photo-1503899036084-c55cdd92da26?w=800&auto=format&fit=crop&q=80",
            caption = "Rainy Shibuya night. The reflections are everything 🌧️ neon glow",
            stickers = listOf("📍 Shibuya Crossing, Tokyo", "⚡ Synth Mood"),
            musicTrack = "Midnight City — M83",
            viewsCount = 18400,
            isViewed = false
        ),
        Story(
            id = "story_3",
            authorId = "user_4",
            authorName = "wild_lens",
            authorAvatar = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=400&auto=format&fit=crop&q=80",
            isAuthorVerified = true,
            mediaUrl = "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=800&auto=format&fit=crop&q=80",
            caption = "First light over the Dolomites. 4AM wake up was completely worth it 🏔️",
            stickers = listOf("📍 Tre Cime, Italy", "🏔️ 2800m"),
            musicTrack = "Experience — Ludovico Einaudi",
            viewsCount = 45200,
            isViewed = true
        ),
        Story(
            id = "story_4",
            authorId = "user_3",
            authorName = "aurora_sound",
            authorAvatar = "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=400&auto=format&fit=crop&q=80",
            isAuthorVerified = true,
            mediaUrl = "https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=800&auto=format&fit=crop&q=80",
            caption = "Mainstage energy was unmatched last night! Thank you Amsterdam ⚡",
            stickers = listOf("📍 ADE Amsterdam", "🎶 Live Set"),
            musicTrack = "Horizon Drift — Aurora Mendez",
            viewsCount = 33100,
            isViewed = false
        )
    )

    val posts: List<Post> = emptyList()

    val reels: List<Reel> = emptyList()

    val chatThreads = listOf(
        ChatThread(
            id = "chat_1",
            otherUser = creators[0].toSummary(),
            lastMessage = "Looking forward to seeing your latest shots from London!",
            lastTimestamp = System.currentTimeMillis() - 1800000L,
            unreadCount = 1,
            isOnline = true
        ),
        ChatThread(
            id = "chat_2",
            otherUser = creators[1].toSummary(),
            lastMessage = "Sent the new synth preset over email. Let me know what you think 🎹",
            lastTimestamp = System.currentTimeMillis() - 7200000L,
            unreadCount = 0,
            isOnline = true
        ),
        ChatThread(
            id = "chat_3",
            otherUser = creators[3].toSummary(),
            lastMessage = "Can you share the camera settings you used in the desert?",
            lastTimestamp = System.currentTimeMillis() - 86400000L,
            unreadCount = 1,
            isOnline = false
        ),
        ChatThread(
            id = "chat_group",
            otherUser = UserSummary("group_1", "creators_circle", "Lyvel Creators Collective", "https://images.unsplash.com/photo-1522071820081-009f0129c71c?w=400&auto=format&fit=crop&q=80", true),
            isGroup = true,
            groupName = "Lyvel Creators Collective 🚀",
            participants = listOf(currentUser.toSummary()) + creators.map { it.toSummary() },
            lastMessage = "Elena: The new feature update is amazing!",
            lastTimestamp = System.currentTimeMillis() - 3600000L,
            unreadCount = 1,
            isOnline = true
        )
    )

    val initialMessages = mapOf(
        "chat_1" to listOf(
            DirectMessage("m1", "chat_1", "user_1", "elena_vogue", "Hey Junior! Loved your latest carousel post ✨", timestamp = System.currentTimeMillis() - 3600000L, isRead = true),
            DirectMessage("m2", "chat_1", "user_me", "Junior Evyl", "Thanks so much Elena! How was the Palais de Tokyo show?", timestamp = System.currentTimeMillis() - 3000000L, isRead = true),
            DirectMessage("m3", "chat_1", "user_1", "elena_vogue", "Exhilarating! We had an incredible crowd.", timestamp = System.currentTimeMillis() - 2400000L, isRead = true),
            DirectMessage("m4", "chat_1", "user_1", "elena_vogue", "Looking forward to seeing your latest shots from London!", timestamp = System.currentTimeMillis() - 1800000L, isRead = false)
        ),
        "chat_2" to listOf(
            DirectMessage("m20", "chat_2", "user_2", "cyber_nomad", "Yo! Did you check out the new Lyvel dark mode?", timestamp = System.currentTimeMillis() - 14400000L, isRead = true),
            DirectMessage("m21", "chat_2", "user_me", "Junior Evyl", "Yes! The radiant violet gradient is gorgeous.", timestamp = System.currentTimeMillis() - 10800000L, isRead = true),
            DirectMessage("m22", "chat_2", "user_2", "cyber_nomad", "Sent the new synth preset over email. Let me know what you think 🎹", timestamp = System.currentTimeMillis() - 7200000L, isRead = true)
        ),
        "chat_3" to listOf(
            DirectMessage("m30", "chat_3", "user_4", "wild_lens", "Can you share the camera settings you used in the desert?", timestamp = System.currentTimeMillis() - 86400000L, isRead = false)
        ),
        "chat_group" to listOf(
            DirectMessage("mg1", "chat_group", "user_1", "elena_vogue", "The new feature update is amazing!", timestamp = System.currentTimeMillis() - 3600000L, isRead = false)
        )
    )

    val notifications = listOf(
        NotificationItem(
            id = "notif_1",
            type = NotificationType.LIKE,
            actor = creators[0].toSummary(),
            targetPostId = "post_1",
            targetMediaUrl = "https://images.unsplash.com/photo-1512453979798-5ea266f8880c?w=200&auto=format&fit=crop&q=80",
            message = "liked your story.",
            timestamp = System.currentTimeMillis() - 600000L
        ),
        NotificationItem(
            id = "notif_2",
            type = NotificationType.COMMENT,
            actor = creators[1].toSummary(),
            targetPostId = "post_3",
            targetMediaUrl = "https://images.unsplash.com/photo-1550745165-9bc0b252726f?w=200&auto=format&fit=crop&q=80",
            message = "commented: 'That ambient purple glow is unmatched! 👾'",
            timestamp = System.currentTimeMillis() - 1800000L
        ),
        NotificationItem(
            id = "notif_3",
            type = NotificationType.FOLLOW,
            actor = creators[2].toSummary(),
            message = "started following you.",
            timestamp = System.currentTimeMillis() - 7200000L
        ),
        NotificationItem(
            id = "notif_4",
            type = NotificationType.LIVE,
            actor = creators[3].toSummary(),
            message = "started a live broadcast: 'Yosemite Sunset Q&A 🏔️'",
            timestamp = System.currentTimeMillis() - 14400000L
        ),
        NotificationItem(
            id = "notif_5",
            type = NotificationType.REPOST,
            actor = creators[4].toSummary(),
            targetPostId = "post_1",
            targetMediaUrl = "https://images.unsplash.com/photo-1515886657613-9f3515b0c78f?w=200&auto=format&fit=crop&q=80",
            message = "reposted your photo to their profile.",
            timestamp = System.currentTimeMillis() - 28800000L
        )
    )

    val activeLiveStream: LiveStreamSession? = null

    val initialReports = listOf(
        ReportItem(
            id = "rep_1",
            entityId = "post_spam_99",
            entityType = "POST",
            entityPreview = "Claim your free crypto gifts now at spamlink.xyz ...",
            reportedByUserId = "user_1",
            reportedByUserName = "elena_vogue",
            reason = "Spam / Unauthorized commercial promotion",
            timestamp = System.currentTimeMillis() - 7200000L
        ),
        ReportItem(
            id = "rep_2",
            entityId = "user_fake_02",
            entityType = "USER",
            entityPreview = "Account impersonating celebrity with fraudulent profile picture",
            reportedByUserId = "user_2",
            reportedByUserName = "cyber_nomad",
            reason = "Impersonation and deceptive identity",
            timestamp = System.currentTimeMillis() - 14400000L
        )
    )
}
