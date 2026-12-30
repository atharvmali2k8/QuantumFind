package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.LostItemEntity
import com.example.model.ClaimStatus
import com.example.model.FeedFilter
import com.example.model.formatAlertScope
import com.example.model.formatRelativeTime
import com.example.ui.QuantumFindUiState
import com.example.ui.components.PendingReviewBadge
import com.example.ui.components.SwvsmCampusMap
import com.example.ui.components.UrgencyBadge
import com.example.ui.components.categoryIcon
import com.example.ui.components.neoShadow
import com.example.ui.theme.QfAiTeal
import com.example.ui.theme.QfAiTealBorder
import com.example.ui.theme.QfAiTealSoft
import com.example.ui.theme.QfBackgroundZinc
import com.example.ui.theme.QfBorderLight
import com.example.ui.theme.QfBorderStrong
import com.example.ui.theme.QfElectricAmber
import com.example.ui.theme.QfElectricAmberBorder
import com.example.ui.theme.QfElectricAmberSoft
import com.example.ui.theme.QfElectricIndigo
import com.example.ui.theme.QfElectricIndigoBorder
import com.example.ui.theme.QfElectricIndigoSoft
import com.example.ui.theme.QfObsidian
import com.example.ui.theme.QfSurfaceSubtle
import com.example.ui.theme.QfSurfaceWhite
import com.example.ui.theme.QfVerifiedGreen
import com.example.ui.theme.QfZincTextSecondary
import com.example.ui.theme.QfZincTextTertiary

@Composable
fun FeedScreen(
    state: QuantumFindUiState,
    onSearchChange: (String) -> Unit,
    onFilterSelect: (FeedFilter) -> Unit,
    onFoundThisClick: (LostItemEntity) -> Unit,
    onReportLostClick: () -> Unit,
    onMarkResolvedClick: (LostItemEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(QfBackgroundZinc),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Interactive SWVSM Live Campus Map (Leaflet.js / WebView)
        item {
            SwvsmCampusMap(
                items = state.allItems,
                highPriorityCount = state.highPriorityCount,
                campusWideCount = state.campusWideCount,
                modifier = Modifier.widthIn(max = 600.dp),
            )
        }

        if (state.allItems.isEmpty() && !state.isLoading) {
            // Calm Alpha Empty State (no search/filter clutter when zero reports exist)
            item {
                CampusAllClearCard(
                    onReportLostClick = onReportLostClick,
                    modifier = Modifier.widthIn(max = 600.dp),
                )
            }
        } else if (state.allItems.isNotEmpty()) {
            // Live Search Input
            item {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .testTag("feed_search_input"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = QfZincTextTertiary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search lost items",
                            tint = QfZincTextSecondary,
                        )
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    tint = QfZincTextSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = QfObsidian),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = QfSurfaceWhite,
                        unfocusedContainerColor = QfSurfaceWhite,
                        focusedBorderColor = QfAiTeal,
                        unfocusedBorderColor = QfBorderStrong,
                        cursorColor = QfAiTeal,
                    ),
                )
            }

            // Horizontal Filter Chips
            item {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(FeedFilter.entries, key = { it.name }) { filter ->
                        val selected = state.selectedFilter == filter
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onFilterSelect(filter) }
                                .testTag("filter_chip_${filter.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) QfObsidian else QfSurfaceWhite,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) QfObsidian else QfBorderLight,
                            ),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        letterSpacing = 0.2.sp,
                                    ),
                                    color = if (selected) QfSurfaceWhite else QfObsidian,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Section Label + Live Count
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "ACTIVE REPORTS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = QfZincTextSecondary,
                    )
                    Text(
                        text = "${state.filteredItems.size} SHOWN",
                        style = MaterialTheme.typography.labelMedium,
                        color = QfAiTeal,
                    )
                }
            }

            if (state.filteredItems.isEmpty()) {
                item {
                    FilteredEmptyFeedCard(
                        onReset = {
                            onSearchChange("")
                            onFilterSelect(FeedFilter.ALL)
                        },
                        modifier = Modifier.widthIn(max = 600.dp),
                    )
                }
            } else {
                items(state.filteredItems, key = { it.id }) { item ->
                    val canResolve = item.ownerId == null || item.ownerId == state.currentUserId
                    LostItemCard(
                        item = item,
                        canResolve = canResolve,
                        onFoundThisClick = { onFoundThisClick(item) },
                        onMarkResolvedClick = { onMarkResolvedClick(item) },
                        modifier = Modifier.widthIn(max = 600.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun LostItemCard(
    item: LostItemEntity,
    onFoundThisClick: () -> Unit,
    modifier: Modifier = Modifier,
    canResolve: Boolean = false,
    onMarkResolvedClick: () -> Unit = {},
) {
    val isPending = item.claimStatusEnum == ClaimStatus.PENDING_REVIEW
    val scopeLabel = formatAlertScope(
        isCampusWide = item.isCampusWide,
        campusZone = item.campusZone,
        radiusMeters = item.radiusMeters,
        exactSubLocation = item.exactSubLocation,
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .neoShadow(offset = 2.dp, color = QfObsidian, cornerRadius = 14.dp)
            .testTag("lost_item_card_${item.id}"),
        shape = RoundedCornerShape(14.dp),
        color = QfSurfaceWhite,
        border = BorderStroke(1.dp, QfBorderLight),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Row: Urgency badge + Pending badge + Relative time
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    UrgencyBadge(urgency = item.urgencyEnum)
                    if (isPending) {
                        PendingReviewBadge()
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = QfZincTextTertiary,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = formatRelativeTime(item.postedAtMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = QfZincTextTertiary,
                    )
                }
            }

            // Item Header: Category Icon + Title + Category/Color pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(QfElectricIndigoSoft)
                        .border(1.dp, QfElectricIndigoBorder, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = categoryIcon(item.categoryEnum),
                        contentDescription = item.categoryEnum.displayName,
                        tint = QfElectricIndigo,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = QfObsidian,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MetaTagPill(label = item.categoryEnum.displayName)
                        MetaTagPill(label = item.primaryColor)
                    }
                }
            }

            // Identifiable Trait Box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = QfSurfaceSubtle,
                border = BorderStroke(1.dp, QfBorderLight),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fingerprint,
                        contentDescription = null,
                        tint = QfAiTeal,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(16.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "IDENTIFIABLE TRAIT • ${item.shapeSize}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.3.sp,
                            ),
                            color = QfZincTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = item.identifiableTrait,
                            style = MaterialTheme.typography.bodyMedium.copy(color = QfObsidian),
                        )
                    }
                }
            }

            // Alert Scope & Blind Verification lock indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (item.isCampusWide) Icons.Filled.Public else Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = if (item.isCampusWide) QfElectricAmber else QfAiTeal,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = scopeLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (item.isCampusWide) QfElectricAmber else QfObsidian,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Hidden detail set",
                        tint = QfZincTextTertiary,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = "BLIND KEY",
                        style = MaterialTheme.typography.labelSmall,
                        color = QfZincTextTertiary,
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = QfBorderLight)

            // Footer: Reporter + CTA button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(QfObsidian),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = item.reporterName.take(1).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = QfSurfaceWhite,
                        )
                    }
                    Text(
                        text = item.reporterName,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            color = QfObsidian,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.reporterVerified) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = "Verified campus reporter",
                            tint = QfVerifiedGreen,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }

                Button(
                    onClick = onFoundThisClick,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("found_button_${item.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = if (isPending) BorderStroke(1.dp, QfElectricAmberBorder) else null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPending) QfElectricAmberSoft else QfAiTeal,
                        contentColor = if (isPending) QfElectricAmber else QfSurfaceWhite,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = if (isPending) {
                            stringResource(R.string.button_view_claim)
                        } else {
                            stringResource(R.string.button_found_this)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        maxLines = 1,
                    )
                }
            }

            if (canResolve) {
                androidx.compose.material3.OutlinedButton(
                    onClick = onMarkResolvedClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 42.dp)
                        .testTag("resolve_button_${item.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QfAiTealBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Handshake,
                        contentDescription = null,
                        tint = QfAiTeal,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Mark as Found & Handed Over",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = QfAiTeal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun MetaTagPill(label: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = QfSurfaceSubtle,
        border = BorderStroke(1.dp, QfBorderLight),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = QfZincTextSecondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun CampusAllClearCard(
    onReportLostClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .neoShadow(offset = 2.dp, color = QfObsidian, cornerRadius = 14.dp)
            .testTag("feed_empty_state_card"),
        shape = RoundedCornerShape(14.dp),
        color = QfSurfaceWhite,
        border = BorderStroke(1.dp, QfBorderLight),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    imageVector = Icons.Outlined.Radar,
                    contentDescription = null,
                    tint = QfAiTeal,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = stringResource(R.string.empty_feed_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = QfObsidian,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.empty_feed_body),
                style = MaterialTheme.typography.bodyMedium,
                color = QfZincTextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onReportLostClick,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("empty_feed_report_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = QfAiTeal,
                    contentColor = QfSurfaceWhite,
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.empty_feed_action_report),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun FilteredEmptyFeedCard(
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .neoShadow(offset = 2.dp, color = QfObsidian, cornerRadius = 14.dp),
        shape = RoundedCornerShape(14.dp),
        color = QfSurfaceWhite,
        border = BorderStroke(1.dp, QfBorderLight),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(QfSurfaceSubtle)
                    .border(1.dp, QfBorderLight, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.SearchOff,
                    contentDescription = null,
                    tint = QfZincTextTertiary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = stringResource(R.string.empty_feed_filtered_title),
                style = MaterialTheme.typography.titleMedium,
                color = QfObsidian,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.empty_feed_filtered_body),
                style = MaterialTheme.typography.bodyMedium,
                color = QfZincTextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Button(
                onClick = onReset,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = QfObsidian,
                    contentColor = QfSurfaceWhite,
                ),
            ) {
                Text(
                    text = stringResource(R.string.empty_feed_action_reset),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
