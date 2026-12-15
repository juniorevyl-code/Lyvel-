package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ReportItem
import com.example.model.ReportStatus
import com.example.model.isAdminIdentity
import com.example.ui.theme.LyvelGreen
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.viewmodel.LyvelViewModel

private enum class AdminTab(val label: String) {
    REPORTS("Reports"),
    USERS("Users"),
    POSTS("Posts")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: LyvelViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    if (!state.currentUser.isAdmin) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Admin Access Restricted", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("admin_restricted_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            },
            modifier = modifier.testTag("admin_restricted_screen")
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Restricted",
                            tint = LyvelSunsetCoral,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Administrator Access Only",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Only administrator junior evyl can suspend users, suspend posts, and view joined member analytics.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onBack,
                            colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Text("Go Back", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        return
    }

    LaunchedEffect(state.currentUser.isAdmin) {
        if (state.currentUser.isAdmin) {
            viewModel.refreshAdminMetrics()
        }
    }

    var selectedTab by remember { mutableStateOf(AdminTab.REPORTS) }
    var searchQuery by remember { mutableStateOf("") }

    val pendingReports = remember(state.reports, searchQuery) {
        val q = searchQuery.trim().lowercase()
        state.reports
            .filter { it.status == ReportStatus.PENDING }
            .filter {
                q.isBlank() ||
                    it.reason.lowercase().contains(q) ||
                    it.entityPreview.lowercase().contains(q) ||
                    it.reportedByUserName.lowercase().contains(q)
            }
    }

    val distinctUsers = remember(
        state.adminUsersDirectory,
        state.creators,
        state.currentUser,
        state.suspendedUserIds
    ) {
        (state.adminUsersDirectory + state.creators + state.currentUser)
            .filterNot { it.id == "user_me" && it.username == "lyvel_user" }
            .distinctBy { it.id }
            .groupBy { it.username.lowercase().ifBlank { it.id.lowercase() } }
            .values
            .map { group ->
                group.firstOrNull {
                    it.id != "aleckamani" && it.id != "lyveloficialdeveloper" && it.id != "juniorevyl"
                } ?: group.first()
            }
            .map { u -> u.copy(isSuspended = u.isSuspended || u.id in state.suspendedUserIds) }
            .sortedWith(compareByDescending<com.example.model.User> { it.isSuspended }.thenBy { it.username.lowercase() })
    }

    val filteredUsers = remember(distinctUsers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) distinctUsers
        else distinctUsers.filter {
            it.username.lowercase().contains(q) || it.fullName.lowercase().contains(q)
        }
    }

    val filteredPosts = remember(state.posts, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) state.posts
        else state.posts.filter {
            it.authorName.lowercase().contains(q) ||
                it.caption.lowercase().contains(q) ||
                it.location.orEmpty().lowercase().contains(q)
        }
    }

    val joinedCount = maxOf(state.totalJoinedUsersCount, distinctUsers.size)
    val suspendedUsersCount = distinctUsers.count { it.isSuspended }
    val activeUsersCount = (joinedCount - suspendedUsersCount).coerceAtLeast(0)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Admin Moderation Studio", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Signed in as @${state.currentUser.username}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        modifier = modifier.testTag("admin_dashboard_screen")
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            // Stats Grid Cards
            item {
                Text(
                    text = "Platform Health & Metrics",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        title = "Users Joined",
                        value = "$joinedCount",
                        subtext = "$activeUsersCount active • $suspendedUsersCount suspended",
                        valueTestTag = "admin_users_joined_count",
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Published Posts",
                        value = "${state.posts.size}",
                        subtext = "${state.suspendedPostIds.size} suspended",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        title = "Active Stories",
                        value = "${state.stories.size}",
                        subtext = "24h cycle",
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Pending Reports",
                        value = "${state.reports.count { it.status == ReportStatus.PENDING }}",
                        subtext = "Action required",
                        isAlert = state.reports.any { it.status == ReportStatus.PENDING },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Tab Switcher + Search
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminTab.entries.forEach { tab ->
                        val countLabel = when (tab) {
                            AdminTab.REPORTS -> "${tab.label} (${pendingReports.size})"
                            AdminTab.USERS -> "${tab.label} ($joinedCount)"
                            AdminTab.POSTS -> "${tab.label} (${state.posts.size})"
                        }
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text(countLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search users, posts, or reports...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_search_input")
                )
            }

            when (selectedTab) {
                AdminTab.REPORTS -> {
                    item {
                        Text(
                            text = "Reported Content Queue (${pendingReports.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    if (pendingReports.isEmpty()) {
                        item {
                            ElevatedCard(
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = LyvelGreen, modifier = Modifier.size(36.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("All clear! Zero pending flags.", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("Community guidelines are respected.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                }
                            }
                        }
                    } else {
                        items(pendingReports, key = { it.id }) { report ->
                            ReportCard(
                                report = report,
                                onResolve = {
                                    viewModel.resolveReport(report.id)
                                    Toast.makeText(context, "Report flagged content removed", Toast.LENGTH_SHORT).show()
                                },
                                onDismiss = {
                                    viewModel.dismissReport(report.id)
                                    Toast.makeText(context, "Report dismissed", Toast.LENGTH_SHORT).show()
                                },
                                onSuspendUser = {
                                    val targetUid = report.targetUserId ?: report.reportedByUserId
                                    viewModel.suspendUser(targetUid)
                                    Toast.makeText(context, "Account suspended & report resolved", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }

                AdminTab.USERS -> {
                    item {
                        Text(
                            text = "Joined Members ($joinedCount total)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    items(filteredUsers, key = { it.id }) { member ->
                        val isAdminAccount = isAdminIdentity(member.username, null, member.id) ||
                            member.id == state.currentUser.id
                        ElevatedCard(
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "@${member.username}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isAdminAccount) {
                                            AssistChip(
                                                onClick = {},
                                                label = { Text("Admin", fontSize = 10.sp) }
                                            )
                                        } else if (member.isSuspended) {
                                            AssistChip(
                                                onClick = {},
                                                label = { Text("Suspended", fontSize = 10.sp, color = MaterialTheme.colorScheme.error) }
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${member.fullName} • ${member.postsCount} posts",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (!isAdminAccount) {
                                    if (member.isSuspended) {
                                        FilledTonalButton(
                                            onClick = {
                                                viewModel.unsuspendUser(member.id)
                                                Toast.makeText(context, "Account @${member.username} restored", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.testTag("admin_unsuspend_user_${member.id}")
                                        ) {
                                            Text("Restore", fontSize = 11.sp)
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.suspendUser(member.id)
                                                Toast.makeText(context, "Account @${member.username} suspended", Toast.LENGTH_SHORT).show()
                                            },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            modifier = Modifier.testTag("admin_suspend_user_${member.id}")
                                        ) {
                                            Text("Suspend", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AdminTab.POSTS -> {
                    item {
                        Text(
                            text = "Published Posts Moderation (${filteredPosts.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    items(filteredPosts, key = { it.id }) { post ->
                        ElevatedCard(
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(
                                        text = post.authorName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = post.caption.ifBlank { "(Media post)" },
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!post.location.isNullOrBlank()) {
                                        Text(
                                            text = post.location,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        viewModel.suspendPost(post.id)
                                        Toast.makeText(context, "Post suspended", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.testTag("admin_suspend_post_${post.id}")
                                ) {
                                    Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Suspend Post", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    subtext: String,
    isAlert: Boolean = false,
    valueTestTag: String? = null,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isAlert) LyvelSunsetCoral.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = if (isAlert) LyvelSunsetCoral else MaterialTheme.colorScheme.onSurface,
                modifier = if (valueTestTag != null) Modifier.testTag(valueTestTag) else Modifier
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtext, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ReportCard(
    report: ReportItem,
    onResolve: () -> Unit,
    onDismiss: () -> Unit,
    onSuspendUser: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = LyvelSunsetCoral, modifier = Modifier.size(16.dp))
                Text(
                    text = "Flagged ${report.entityType}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = LyvelSunsetCoral
                )
            }

            Text(
                text = "Reason: ${report.reason}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = "Preview: \"${report.entityPreview}\"",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Reported by @${report.reportedByUserName}",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!report.chatId.isNullOrBlank()) {
                Text(
                    text = "Chat ID: ${report.chatId}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onResolve,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f).height(34.dp)
                ) {
                    Text(
                        text = if (report.entityType == "POST") "Suspend Post" else "Resolve",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (!report.targetUserId.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = onSuspendUser,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f).height(34.dp)
                    ) {
                        Text("Suspend", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                FilledTonalButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f).height(34.dp)
                ) {
                    Text("Dismiss", fontSize = 11.sp)
                }
            }
        }
    }
}
