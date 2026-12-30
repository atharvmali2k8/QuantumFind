package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.PedalBike
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ItemCategory
import com.example.model.UrgencyLevel
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.QfAiTeal
import com.example.ui.theme.QfBorderLight
import com.example.ui.theme.QfElectricAmber
import com.example.ui.theme.QfElectricAmberBorder
import com.example.ui.theme.QfElectricAmberSoft
import com.example.ui.theme.QfObsidian
import com.example.ui.theme.QfStandardBlue
import com.example.ui.theme.QfStandardBlueBorder
import com.example.ui.theme.QfStandardBlueSoft
import com.example.ui.theme.QfSurfaceWhite
import com.example.ui.theme.QfUrgentRed
import com.example.ui.theme.QfUrgentRedBorder
import com.example.ui.theme.QfUrgentRedSoft
import com.example.ui.theme.QfVerifiedGreen
import com.example.ui.theme.QfVerifiedGreenBorder
import com.example.ui.theme.QfVerifiedGreenSoft

/**
 * Draws a subtle, clean offset shadow underneath Alpha cards and surfaces.
 */
fun Modifier.neoShadow(
    offset: Dp = 2.dp,
    color: Color = QfObsidian,
    cornerRadius: Dp = 14.dp,
): Modifier = drawBehind {
    val pxOffset = offset.toPx().coerceAtMost(2.5.dp.toPx())
    val pxRadius = cornerRadius.toPx()
    val shadowColor = if (color.alpha == 1f) color.copy(alpha = 0.08f) else color
    drawRoundRect(
        color = shadowColor,
        topLeft = Offset(0f, pxOffset),
        size = size,
        cornerRadius = CornerRadius(pxRadius, pxRadius),
    )
}

@Composable
fun QuantumFindTopHeader(
    modifier: Modifier = Modifier,
    displayName: String = "",
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = QfSurfaceWhite,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.statusBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Geometric navy/teal brand mark
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(QfObsidian),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(QfAiTeal),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(QfSurfaceWhite)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = stringResource(R.string.brand_wordmark),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                            ),
                            color = QfObsidian,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.brand_campus_subtitle).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                letterSpacing = 0.8.sp,
                            ),
                            color = QfAiTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Verified Member badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = QfVerifiedGreenSoft,
                    border = BorderStroke(1.dp, QfVerifiedGreenBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = "SWVSM verified member",
                            tint = QfVerifiedGreen,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (displayName.isNotBlank()) {
                                "${displayName.trim()} • SWVSM"
                            } else {
                                stringResource(R.string.verified_member_badge)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.1.sp,
                            ),
                            color = QfVerifiedGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(QfBorderLight)
            )
        }
    }
}

@Composable
fun UrgencyBadge(
    urgency: UrgencyLevel,
    modifier: Modifier = Modifier,
) {
    val isHigh = urgency == UrgencyLevel.HIGH
    val bg = if (isHigh) QfUrgentRedSoft else QfStandardBlueSoft
    val border = if (isHigh) QfUrgentRedBorder else QfStandardBlueBorder
    val content = if (isHigh) QfUrgentRed else QfStandardBlue

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(content)
            )
            Text(
                text = urgency.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                ),
                color = content,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun PendingReviewBadge(
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = QfElectricAmberSoft,
        border = BorderStroke(1.dp, QfElectricAmberBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(QfElectricAmber)
            )
            Text(
                text = stringResource(R.string.badge_pending_review),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp,
                ),
                color = QfElectricAmber,
                maxLines = 1,
            )
        }
    }
}

fun categoryIcon(category: ItemCategory): ImageVector = when (category) {
    ItemCategory.PHONES_TABLETS -> Icons.Filled.Smartphone
    ItemCategory.LAPTOPS_CHARGERS -> Icons.Filled.Laptop
    ItemCategory.EARBUDS_AUDIO -> Icons.Filled.Headphones
    ItemCategory.WALLETS_CASH -> Icons.Filled.AccountBalanceWallet
    ItemCategory.ID_CARDS_DOCUMENTS -> Icons.Filled.Badge
    ItemCategory.KEYS_KEYCHAINS -> Icons.Filled.Key
    ItemCategory.WATER_BOTTLES_TIFFINS -> Icons.Filled.LocalDrink
    ItemCategory.BAGS_BACKPACKS -> Icons.Filled.Backpack
    ItemCategory.CALCULATORS_LAB_GEAR -> Icons.Filled.Calculate
    ItemCategory.BOOKS_NOTEBOOKS -> Icons.AutoMirrored.Filled.MenuBook
    ItemCategory.WATCHES_EYEWEAR -> Icons.Filled.Watch
    ItemCategory.CLOTHING_FOOTWEAR -> Icons.Filled.Checkroom
    ItemCategory.HELMETS_CYCLES -> Icons.Filled.PedalBike
    ItemCategory.OTHER -> Icons.Filled.Category
}

@Composable
fun StatusStatChip(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = QfSurfaceWhite.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, QfObsidian.copy(alpha = 0.14f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = QfObsidian,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = QfObsidian.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
