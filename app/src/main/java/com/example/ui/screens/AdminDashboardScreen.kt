package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ReportItem
import com.example.model.ReportStatus
import com.example.ui.theme.LyvelGreen
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.viewmodel.LyvelViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: LyvelViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    val pendingReports = remember(state.reports) {
        state.reports.filter { it.status == ReportStatus.PENDING }
    }
    val resolvedReports = remember(state.reports) {
        state.reports.filter { it.status != ReportStatus.PENDING }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Moderation Studio", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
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
                        title = "Community Users",
                        value = "${state.creators.size + 1}",
                        subtext = "+14% this week",
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Published Posts",
                        value = "${state.posts.size}",
                        subtext = "Active moderation",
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
                        value = "${pendingReports.size}",
                        subtext = "Action required",
                        isAlert = pendingReports.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Moderation Queue Header
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Reported Content Queue (${pendingReports.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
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

            // User Management Section
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Creators & Member Directory",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            items(state.creators, key = { it.id }) { creator ->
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
                        Column {
                            Text(text = "@${creator.username}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = "${creator.fullName} • ${creator.postsCount} posts", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.suspendUser(creator.id)
                                Toast.makeText(context, "Account @${creator.username} suspended", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Suspend", fontSize = 11.sp)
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
                color = if (isAlert) LyvelSunsetCoral else MaterialTheme.colorScheme.onSurface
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
                        text = if (report.entityType == "POST") "Delete Post" else "Resolve",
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
