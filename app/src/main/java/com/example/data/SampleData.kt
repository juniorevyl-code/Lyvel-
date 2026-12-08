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
        postsCount = 42,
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

    val posts = listOf(
        Post(
            id = "post_1",
            authorId = "user_1",
            authorName = "elena_vogue",
            authorAvatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=400&auto=format&fit=crop&q=80",
            isAuthorVerified = true,
            mediaUrl = "https://images.unsplash.com/photo-1515886657613-9f3515b0c78f?w=900&auto=format&fit=crop&q=80",
            additionalMediaUrls = listOf(
                "https://images.unsplash.com/photo-1490481651871-ab68de25d43d?w=900&auto=format&fit=crop&q=80",
                "https://images.unsplash.com/photo-1469334031218-e382a71b716b?w=900&auto=format&fit=crop&q=80"
            ),
            caption = "Elegance is refusal. Modern silhouettes and bold textures for the new season in Paris. Which look speaks to you the most? 💫 #fashionweek #hautecouture #parisstyle #lyvelfashion",
            hashtags = listOf("fashionweek", "hautecouture", "parisstyle", "lyvelfashion"),
            location = "Place Vendôme, Paris",
            likesCount = 28410,
            isLiked = true,
            commentsCount = 412,
            sharesCount = 182,
            repostsCount = 45,
            isSaved = true,
            createdAt = System.currentTimeMillis() - 7200000L,
            comments = listOf(
                Comment(
                    id = "c1",
                    postId = "post_1",
                    authorId = "user_2",
                    authorName = "cyber_nomad",
                    authorAvatar = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400&auto=format&fit=crop&q=80",
                    text = "The structural tailoring on slide 2 is phenomenal! 🔥",
                    likesCount = 48,
                    isLiked = true,
                    replies = listOf(
                        CommentReply(
                            id = "r1",
                            commentId = "c1",
                            authorId = "user_1",
                            authorName = "elena_vogue",
                            authorAvatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=400&auto=format&fit=crop&q=80",
                            text = "Thank you Kenji! Craftsmanship was top priority this year.",
                            likesCount = 14
                        )
                    )
                ),
                Comment(
                    id = "c2",
                    postId = "post_1",
                    authorId = "user_me",
                    authorName = "juniorevyl",
                    authorAvatar = currentUser.avatarUrl,
                    text = "Pure art Elena. Congratulations on the show! 👏✨",
                    likesCount = 22
                )
            )
        ),
        Post(
            id = "post_2",
            authorId = "user_4",
            authorName = "wild_lens",
            authorAvatar = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=400&auto=format&fit=crop&q=80",
            isAuthorVerified = true,
            mediaUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?w=900&auto=format&fit=crop&q=80",
            caption = "Standing before the roaring waterfalls of Yosemite at dusk. Mother nature always commands humility and awe. Never stop exploring the untamed. 🌊🌲 #wilderness #yosemite #natgeoyourshot #landscapephotography",
            hashtags = listOf("wilderness", "yosemite", "natgeoyourshot", "landscapephotography"),
            location = "Yosemite National Park, California",
            likesCount = 49200,
            isLiked = false,
            commentsCount = 890,
            sharesCount = 520,
            repostsCount = 110,
            isSaved = false,
            createdAt = System.currentTimeMillis() - 14400000L,
            comments = listOf(
                Comment(
                    id = "c3",
                    postId = "post_2",
                    authorId = "user_3",
                    authorName = "aurora_sound",
                    authorAvatar = "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=400&auto=format&fit=crop&q=80",
                    text = "The lighting in this shot is cinematic perfection! What lens?",
                    likesCount = 35
                )
            )
        ),
        Post(
            id = "post_3",
            authorId = "user_2",
            authorName = "cyber_nomad",
            authorAvatar = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400&auto=format&fit=crop&q=80",
            isAuthorVerified = true,
            mediaUrl = "https://images.unsplash.com/photo-1550745165-9bc0b252726f?w=900&auto=format&fit=crop&q=80",
            caption = "Studio workspace upgrade complete! Dual OLED curves, custom mechanical keyboards, and ambient cyber-lighting. Ready to synthesize the next album 🎧💻 #desksetup #workspace #cyberpunk #developerlife",
            hashtags = listOf("desksetup", "workspace", "cyberpunk", "developerlife"),
            location = "Akihabara, Tokyo",
            likesCount = 19400,
            isLiked = true,
            commentsCount = 280,
            sharesCount = 140,
            repostsCount = 30,
            isSaved = true,
            createdAt = System.currentTimeMillis() - 28800000L,
            comments = listOf(
                Comment(
                    id = "c4",
                    postId = "post_3",
                    authorId = "user_me",
                    authorName = "juniorevyl",
                    authorAvatar = currentUser.avatarUrl,
                    text = "That ambient purple glow is unmatched! 👾",
                    likesCount = 19
                )
            )
        ),
        Post(
            id = "post_4",
            authorId = "user_5",
            authorName = "chef_mateo",
            authorAvatar = "https://images.unsplash.com/photo-1522075469751-3a6694fb2f61?w=400&auto=format&fit=crop&q=80",
            isAuthorVerified = false,
            mediaUrl = "https://images.unsplash.com/photo-1555396273-367ea4eb4db5?w=900&auto=format&fit=crop&q=80",
            caption = "Handcrafted artisan sourdough with charred burrata and cold-pressed Sicilian olive oil. Simplicity elevated by passionate technique 🥖🫒 #artisanfood #chefstalk #culinary #foodie",
            hashtags = listOf("artisanfood", "chefstalk", "culinary", "foodie"),
            location = "Florence, Italy",
            likesCount = 11800,
            isLiked = false,
            commentsCount = 195,
            sharesCount = 65,
            repostsCount = 12,
            isSaved = false,
            createdAt = System.currentTimeMillis() - 43200000L
        )
    )

    val reels = listOf(
        Reel(
            id = "reel_1",
            creatorId = "user_2",
            creatorName = "cyber_nomad",
            creatorAvatar = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400&auto=format&fit=crop&q=80",
            isCreatorVerified = true,
            videoThumbnailUrl = "https://images.unsplash.com/photo-1508739773434-c26b3d09e071?w=900&auto=format&fit=crop&q=80",
            description = "Cruising through Shinjuku neon rain at 2 AM with low-fi basslines 🌧️✨ Feel the frequency.",
            hashtags = listOf("tokyo", "cyberpunk", "vibes", "reels", "cinematic"),
            musicTitle = "Nightcall Neon Rework",
            musicArtist = "Kenji Sato x Kavinsky",
            likesCount = 89400,
            isLiked = true,
            commentsCount = 1420,
            sharesCount = 6800,
            repostsCount = 920,
            viewsCount = 380000,
            isFollowing = true
        ),
        Reel(
            id = "reel_2",
            creatorId = "user_4",
            creatorName = "wild_lens",
            creatorAvatar = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=400&auto=format&fit=crop&q=80",
            isCreatorVerified = true,
            videoThumbnailUrl = "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?w=900&auto=format&fit=crop&q=80",
            description = "Encountering a wild snow leopard in Ladakh Himalayas. 3 weeks of waiting in -20°C for this 15-second encounter. 🐆❄️",
            hashtags = listOf("wildlife", "expedition", "himalayas", "nature", "epic"),
            musicTitle = "Solitude of the High Valleys",
            musicArtist = "Marcus Cole Field Audio",
            likesCount = 210000,
            isLiked = false,
            commentsCount = 4200,
            sharesCount = 18500,
            repostsCount = 2300,
            viewsCount = 950000,
            isFollowing = true
        ),
        Reel(
            id = "reel_3",
            creatorId = "user_1",
            creatorName = "elena_vogue",
            creatorAvatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=400&auto=format&fit=crop&q=80",
            isCreatorVerified = true,
            videoThumbnailUrl = "https://images.unsplash.com/photo-1509631179647-0177331693ae?w=900&auto=format&fit=crop&q=80",
            description = "3 transitional autumn outfits styled with archival pieces. Which one are you wearing? 🍂👠",
            hashtags = listOf("outfitinspo", "fashionreels", "styling", "ootd"),
            musicTitle = "Chic Minimalist Groove",
            musicArtist = "Lyvel Sound Collective",
            likesCount = 64500,
            isLiked = true,
            commentsCount = 890,
            sharesCount = 3400,
            repostsCount = 410,
            viewsCount = 245000,
            isFollowing = true
        ),
        Reel(
            id = "reel_4",
            creatorId = "user_3",
            creatorName = "aurora_sound",
            creatorAvatar = "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=400&auto=format&fit=crop&q=80",
            isCreatorVerified = true,
            videoThumbnailUrl = "https://images.unsplash.com/photo-1516450360452-9312f5e86fc7?w=900&auto=format&fit=crop&q=80",
            description = "When the bass drop hits 80,000 festival souls at once! Unbelievable euphoria ⚡🔊",
            hashtags = listOf("festival", "electronicmusic", "drop", "rave", "djlife"),
            musicTitle = "Ethereal Horizon Drop",
            musicArtist = "Aurora Mendez Live",
            likesCount = 145000,
            isLiked = false,
            commentsCount = 2100,
            sharesCount = 9200,
            repostsCount = 1100,
            viewsCount = 620000,
            isFollowing = false
        )
    )

    val chatThreads = listOf(
        ChatThread(
            id = "chat_1",
            otherUser = creators[0].toSummary(),
            lastMessage = "Looking forward to seeing your latest shots from London!",
            lastTimestamp = System.currentTimeMillis() - 1800000L,
            unreadCount = 2,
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
            unreadCount = 0,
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
            unreadCount = 5,
            isOnline = true
        )
    )

    val initialMessages = mapOf(
        "chat_1" to listOf(
            DirectMessage("m1", "chat_1", "user_1", "elena_vogue", "Hey Junior! Loved your latest carousel post ✨", timestamp = System.currentTimeMillis() - 3600000L),
            DirectMessage("m2", "chat_1", "user_me", "Junior Evyl", "Thanks so much Elena! How was the Palais de Tokyo show?", timestamp = System.currentTimeMillis() - 3000000L),
            DirectMessage("m3", "chat_1", "user_1", "elena_vogue", "Exhilarating! We had an incredible crowd.", timestamp = System.currentTimeMillis() - 2400000L),
            DirectMessage("m4", "chat_1", "user_1", "elena_vogue", "Looking forward to seeing your latest shots from London!", timestamp = System.currentTimeMillis() - 1800000L, isRead = false)
        ),
        "chat_2" to listOf(
            DirectMessage("m20", "chat_2", "user_2", "cyber_nomad", "Yo! Did you check out the new Lyvel dark mode?", timestamp = System.currentTimeMillis() - 14400000L),
            DirectMessage("m21", "chat_2", "user_me", "Junior Evyl", "Yes! The radiant violet gradient is gorgeous.", timestamp = System.currentTimeMillis() - 10800000L),
            DirectMessage("m22", "chat_2", "user_2", "cyber_nomad", "Sent the new synth preset over email. Let me know what you think 🎹", timestamp = System.currentTimeMillis() - 7200000L)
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

    val activeLiveStream = LiveStreamSession(
        id = "live_1",
        host = creators[3].toSummary(),
        title = "Live from Yosemite Peak: Sunset photography & Q&A 🏔️📸",
        viewersCount = 3842,
        comments = listOf(
            LiveComment("lc1", creators[0].toSummary(), "Stunning view Marcus! 😍"),
            LiveComment("lc2", creators[1].toSummary(), "What is the wind speed up there?"),
            LiveComment("lc3", currentUser.toSummary(), "The colors on the granite wall are incredible! 🔥"),
            LiveComment("lc4", creators[2].toSummary(), "Wish I was there! Sending love from Amsterdam ❤️")
        )
    )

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
