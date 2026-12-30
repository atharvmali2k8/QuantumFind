package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CampusAlertEntity
import com.example.model.AlertTab
import com.example.model.AlertType
import com.example.model.formatRelativeTime
import com.example.ui.QuantumFindUiState
import com.example.ui.components.PendingReviewBadge
import com.example.ui.components.neoShadow
import com.example.ui.theme.QfAiTeal
import com.example.ui.theme.QfAiTealBorder
import com.example.ui.theme.QfAiTealSoft
import com.example.ui.theme.QfBackgroundZinc
import com.example.ui.theme.QfBorderLight
import com.example.ui.theme.QfElectricAmber
import com.example.ui.theme.QfElectricAmberSoft
import com.example.ui.theme.QfObsidian
import com.example.ui.theme.QfSurfaceWhite
import com.example.ui.theme.QfUrgentRed
import com.example.ui.theme.QfUrgentRedSoft
import com.example.ui.theme.QfZincTextSecondary
import com.example.ui.theme.QfZincTextTertiary

@Composable
fun AlertsScreen(
    state: QuantumFindUiState,
    onSelectAlertTab: (AlertTab) -> Unit,
    onMarkAllRead: () -> Unit,
    onAlertClick: (CampusAlertEntity) -> Unit,
    onBackToFeed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBackToFeed() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(QfBackgroundZinc),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.alerts_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = QfObsidian,
                    )
                    Text(
                        text = if (state.allAlerts.isEmpty()) {
                            "No active alerts"
                        } else {
                            "${state.unreadAlertCount} unread • ${state.pendingReviewCount} pending claims"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = QfZincTextSecondary,
                    )
                }

                if (state.unreadAlertCount > 0) {
                    TextButton(
                        onClick = onMarkAllRead,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("alerts_mark_all_read"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = null,
                            tint = QfAiTeal,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = " ${stringResource(R.string.alerts_mark_all_read)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            color = QfAiTeal,
                        )
                    }
                }
            }
        }

        // Segmented Filter Tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AlertTab.entries.forEach { tab ->
                    val selected = state.selectedAlertTab == tab
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectAlertTab(tab) }
                            .testTag("alerts_tab_${tab.name.lowercase()}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) QfObsidian else QfSurfaceWhite,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) QfObsidian else QfBorderLight,
                        ),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    letterSpacing = 0.2.sp,
                                ),
                                color = if (selected) QfSurfaceWhite else QfObsidian,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        if (state.filteredAlerts.isEmpty() && !state.isLoading) {
            val (emptyTitleRes, emptyBodyRes) = when {
                state.allAlerts.isEmpty() -> R.string.empty_alerts_title to R.string.empty_alerts_body
                state.selectedAlertTab == AlertTab.CLAIMS ->
                    R.string.empty_alerts_claims_title to R.string.empty_alerts_claims_body
                state.selectedAlertTab == AlertTab.DISPATCHED ->
                    R.string.empty_alerts_dispatched_title to R.string.empty_alerts_dispatched_body
                else -> R.string.empty_alerts_title to R.string.empty_alerts_body
            }
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .neoShadow(offset = 2.dp, color = QfObsidian, cornerRadius = 14.dp)
                        .testTag("alerts_empty_state_card"),
                    shape = RoundedCornerShape(14.dp),
                    color = QfSurfaceWhite,
                    border = BorderStroke(1.dp, QfBorderLight),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(QfAiTealSoft)
                                .border(1.dp, QfAiTealBorder, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsNone,
                                contentDescription = null,
                                tint = QfAiTeal,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Text(
                            text = stringResource(emptyTitleRes),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = QfObsidian,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(emptyBodyRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = QfZincTextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            items(state.filteredAlerts, key = { it.id }) { alert ->
                AlertCard(
                    alert = alert,
                    onClick = { onAlertClick(alert) },
                    modifier = Modifier.widthIn(max = 600.dp),
                )
            }
        }
    }
}

@Composable
private fun AlertCard(
    alert: CampusAlertEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val icon = when (alert.typeEnum) {
        AlertType.CLAIM_SUBMITTED -> Icons.Filled.GppGood
        AlertType.CAMPUS_BROADCAST -> Icons.Filled.Public
        AlertType.DISPATCHED -> Icons.Filled.NotificationsActive
    }
    val iconTint = when (alert.typeEnum) {
        AlertType.CLAIM_SUBMITTED -> QfElectricAmber
        AlertType.CAMPUS_BROADCAST -> if (alert.isHighPriority) QfUrgentRed else QfElectricAmber
        AlertType.DISPATCHED -> QfAiTeal
    }
    val iconBg = when (alert.typeEnum) {
        AlertType.CLAIM_SUBMITTED -> QfElectricAmberSoft
        AlertType.CAMPUS_BROADCAST -> if (alert.isHighPriority) QfUrgentRedSoft else QfElectricAmberSoft
        AlertType.DISPATCHED -> QfAiTealSoft
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .neoShadow(offset = 2.dp, color = QfObsidian, cornerRadius = 14.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag("alert_card_${alert.id}"),
        shape = RoundedCornerShape(14.dp),
        color = QfSurfaceWhite,
        border = BorderStroke(1.dp, if (!alert.isRead) QfAiTealBorder else QfBorderLight),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = alert.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = QfObsidian,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (!alert.isRead) {
                        Box(
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(QfAiTeal)
                        )
                    }
                }

                if (alert.typeEnum == AlertType.CLAIM_SUBMITTED) {
                    PendingReviewBadge()
                }

                Text(
                    text = alert.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = QfZincTextSecondary,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = alert.scopeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = QfAiTeal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = QfZincTextTertiary,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = formatRelativeTime(alert.createdAtMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = QfZincTextTertiary,
                        )
                    }
                }
            }
        }
    }
}
