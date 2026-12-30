package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CampusZones
import com.example.model.ColorOption
import com.example.model.ItemCategory
import com.example.model.determineUrgency
import com.example.model.formatZoneWithSubLocation
import com.example.ui.ReportFormState
import com.example.ui.components.AiAutoFilledTag
import com.example.ui.components.AiIntakeCard
import com.example.ui.components.UrgencyBadge
import com.example.ui.components.categoryIcon
import com.example.ui.components.neoShadow
import com.example.ui.theme.QfAiTeal
import com.example.ui.theme.QfAiTealBorder
import com.example.ui.theme.QfAiTealBright
import com.example.ui.theme.QfAiTealGlowFill
import com.example.ui.theme.QfAiTealSoft
import com.example.ui.theme.QfBackgroundZinc
import com.example.ui.theme.QfBorderLight
import com.example.ui.theme.QfBorderStrong
import com.example.ui.theme.QfElectricAmber
import com.example.ui.theme.QfElectricAmberBorder
import com.example.ui.theme.QfElectricAmberSoft
import com.example.ui.theme.QfElectricIndigo
import com.example.ui.theme.QfElectricIndigoSoft
import com.example.ui.theme.QfObsidian
import com.example.ui.theme.QfSurfaceSubtle
import com.example.ui.theme.QfSurfaceWhite
import com.example.ui.theme.QfUrgentRed
import com.example.ui.theme.QfUrgentRedBorder
import com.example.ui.theme.QfUrgentRedSoft
import com.example.ui.theme.QfZincTextSecondary
import com.example.ui.theme.QfZincTextTertiary
import kotlin.math.roundToInt

@Composable
fun ReportLostScreen(
    state: ReportFormState,
    onAiPromptChange: (String) -> Unit,
    onRunAiIntake: (String?) -> Unit,
    onItemNameChange: (String) -> Unit,
    onCategoryChange: (ItemCategory) -> Unit,
    onColorChange: (String) -> Unit,
    onShapeSizeChange: (String) -> Unit,
    onTraitChange: (String) -> Unit,
    onHiddenDetailChange: (String) -> Unit,
    onKnowsAreaChange: (Boolean) -> Unit,
    onZoneChange: (String) -> Unit,
    onExactSubLocationChange: (String) -> Unit,
    onRadiusChange: (Int) -> Unit,
    onSubmit: () -> Unit,
    onBackToFeed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBackToFeed() }

    val predictedUrgency = determineUrgency(state.category, state.itemName)
    val locationHighlighted = "location" in state.highlightedFields
    val categoryHighlighted = "category" in state.highlightedFields

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(QfBackgroundZinc),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header Title Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .neoShadow(offset = 2.dp, color = QfObsidian, cornerRadius = 14.dp),
                shape = RoundedCornerShape(14.dp),
                color = QfObsidian,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.report_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = QfSurfaceWhite,
                        )
                        Text(
                            text = stringResource(R.string.report_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = QfSurfaceWhite.copy(alpha = 0.78f),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(QfAiTeal),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = null,
                            tint = QfSurfaceWhite,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        // AI Guided Intake Quick-Report Card
        item {
            AiIntakeCard(
                prompt = state.aiPrompt,
                isAnalyzing = state.isAnalyzingAi,
                followUpMessage = state.aiFollowUpMessage,
                missingFields = state.aiMissingFields,
                source = state.aiSource,
                errorMessage = state.aiErrorMessage,
                onPromptChange = onAiPromptChange,
                onAutoFillClick = { onRunAiIntake(null) },
                onVoiceResult = { spoken -> onRunAiIntake(spoken) },
                modifier = Modifier.widthIn(max = 600.dp),
            )
        }

        // Core Item Details Card
        item {
            FormSectionCard(
                stepLabel = "01 • ITEM IDENTITY",
                modifier = Modifier.widthIn(max = 600.dp),
                trailingContent = { UrgencyBadge(urgency = predictedUrgency) },
            ) {
                FieldLabel(
                    text = stringResource(R.string.label_item_name),
                    isAutoFilled = "itemName" in state.highlightedFields,
                )
                BrutalistTextField(
                    value = state.itemName,
                    onValueChange = onItemNameChange,
                    placeholder = stringResource(R.string.hint_item_name),
                    testTag = "report_item_name_input",
                    highlighted = "itemName" in state.highlightedFields,
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 2-Column Organized Category Grid (14 categories = 7 balanced rows)
                FieldLabel(
                    text = stringResource(R.string.label_category),
                    isAutoFilled = categoryHighlighted,
                )
                CategoryGridSelector(
                    selectedCategory = state.category,
                    highlighted = categoryHighlighted,
                    onSelectCategory = onCategoryChange,
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Searchable 125-Color Dropdown with Custom Input Support
                FieldLabel(
                    text = stringResource(R.string.label_primary_color),
                    isAutoFilled = "primaryColor" in state.highlightedFields,
                )
                SearchableColorDropdown(
                    value = state.primaryColor,
                    onValueChange = onColorChange,
                    highlighted = "primaryColor" in state.highlightedFields,
                )
                Text(
                    text = "Pick from ${CampusZones.colorCatalog.size} shades or type any custom color or pattern.",
                    style = MaterialTheme.typography.bodySmall,
                    color = QfZincTextTertiary,
                )

                Spacer(modifier = Modifier.height(12.dp))

                FieldLabel(
                    text = stringResource(R.string.label_shape_size),
                    isAutoFilled = "shapeSize" in state.highlightedFields,
                )
                BrutalistTextField(
                    value = state.shapeSize,
                    onValueChange = onShapeSizeChange,
                    placeholder = stringResource(R.string.hint_shape_size),
                    testTag = "report_shape_input",
                    highlighted = "shapeSize" in state.highlightedFields,
                )

                Spacer(modifier = Modifier.height(12.dp))

                FieldLabel(
                    text = stringResource(R.string.label_identifiable_trait),
                    isAutoFilled = "identifiableTrait" in state.highlightedFields,
                )
                BrutalistTextField(
                    value = state.identifiableTrait,
                    onValueChange = onTraitChange,
                    placeholder = stringResource(R.string.hint_identifiable_trait),
                    singleLine = false,
                    minLines = 2,
                    testTag = "report_trait_input",
                    highlighted = "identifiableTrait" in state.highlightedFields,
                )
            }
        }

        // Hidden Verification Detail Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .neoShadow(offset = 2.dp, color = QfObsidian, cornerRadius = 14.dp),
                shape = RoundedCornerShape(14.dp),
                color = QfElectricAmberSoft,
                border = BorderStroke(1.dp, QfElectricAmberBorder),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(QfElectricAmber),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Private verification field",
                                tint = QfSurfaceWhite,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = "02 • BLIND VERIFICATION KEY",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                            ),
                            color = QfObsidian,
                        )
                    }

                    Text(
                        text = stringResource(R.string.helper_hidden_detail),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            color = QfObsidian.copy(alpha = 0.8f),
                        ),
                    )

                    BrutalistTextField(
                        value = state.hiddenVerificationDetail,
                        onValueChange = onHiddenDetailChange,
                        placeholder = stringResource(R.string.hint_hidden_detail),
                        singleLine = false,
                        minLines = 2,
                        testTag = "report_hidden_detail_input",
                        highlighted = false,
                    )
                }
            }
        }

        // Location Scope Card
        item {
            val locBorder by animateColorAsState(
                targetValue = if (locationHighlighted) QfAiTealBright else QfBorderLight,
                animationSpec = tween(350),
                label = "loc_glow_border",
            )
            val locBg by animateColorAsState(
                targetValue = if (locationHighlighted) QfAiTealSoft else QfSurfaceWhite,
                animationSpec = tween(350),
                label = "loc_glow_bg",
            )

            FormSectionCard(
                stepLabel = "03 • ALERT SCOPE",
                modifier = Modifier.widthIn(max = 600.dp),
                borderColor = locBorder,
                containerColor = locBg,
                trailingContent = if (locationHighlighted) {
                    { AiAutoFilledTag() }
                } else {
                    null
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ScopeOptionCard(
                        title = stringResource(R.string.option_known_area),
                        subtitle = "Targeted zone radar",
                        icon = Icons.Filled.LocationOn,
                        selected = state.knowsArea,
                        highlighted = locationHighlighted && state.knowsArea,
                        onClick = { onKnowsAreaChange(true) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scope_known_area_option"),
                    )
                    ScopeOptionCard(
                        title = stringResource(R.string.option_unknown_area),
                        subtitle = "Campus-Wide Alert",
                        icon = Icons.Filled.Public,
                        selected = !state.knowsArea,
                        highlighted = locationHighlighted && !state.knowsArea,
                        onClick = { onKnowsAreaChange(false) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scope_unknown_area_option"),
                    )
                }

                AnimatedVisibility(visible = state.knowsArea) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FieldLabel(text = stringResource(R.string.label_campus_zone))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CampusZones.zones.forEach { zone ->
                                val selected = state.selectedZone == zone
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onZoneChange(zone) }
                                        .testTag("zone_chip_${zone.lowercase().replace(" ", "_")}"),
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) {
                                        if (locationHighlighted) QfAiTeal else QfObsidian
                                    } else {
                                        QfSurfaceSubtle
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) {
                                            if (locationHighlighted) QfAiTeal else QfObsidian
                                        } else {
                                            QfBorderLight
                                        },
                                    ),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = zone,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (selected) QfSurfaceWhite else QfObsidian,
                                        )
                                    }
                                }
                            }
                        }

                        // Exact Sub-Location input directly below Campus Zone selector
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FieldLabel(
                                text = stringResource(R.string.label_exact_sub_location),
                                isAutoFilled = "exactSubLocation" in state.highlightedFields,
                            )
                            BrutalistTextField(
                                value = state.exactSubLocation,
                                onValueChange = onExactSubLocationChange,
                                placeholder = stringResource(R.string.hint_exact_sub_location),
                                testTag = "report_sub_location_input",
                                highlighted = "exactSubLocation" in state.highlightedFields,
                            )
                        }

                        // Radius Slider + Radar Preview
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = QfSurfaceSubtle,
                            border = BorderStroke(1.dp, QfBorderLight),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                RadarPreviewCircle(
                                    radiusMeters = state.radiusMeters,
                                    modifier = Modifier.size(64.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.label_alert_radius),
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = QfObsidian,
                                        )
                                        Text(
                                            text = "${state.radiusMeters}m",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = QfAiTeal,
                                        )
                                    }
                                    Slider(
                                        value = state.radiusMeters.toFloat(),
                                        onValueChange = { raw ->
                                            val snapped = ((raw / 50f).roundToInt() * 50).coerceIn(50, 500)
                                            onRadiusChange(snapped)
                                        },
                                        valueRange = 50f..500f,
                                        steps = 8,
                                        colors = SliderDefaults.colors(
                                            thumbColor = QfObsidian,
                                            activeTrackColor = QfAiTeal,
                                            inactiveTrackColor = QfBorderLight,
                                        ),
                                        modifier = Modifier.testTag("radius_slider"),
                                    )
                                    Text(
                                        text = "Within ${state.radiusMeters}m of ${formatZoneWithSubLocation(state.selectedZone, state.exactSubLocation)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QfZincTextTertiary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = !state.knowsArea) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = QfElectricAmberSoft,
                        border = BorderStroke(1.dp, QfElectricAmberBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Radar,
                                contentDescription = null,
                                tint = QfElectricAmber,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.badge_campus_wide),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = QfObsidian,
                                )
                                Text(
                                    text = "Automatically dispatches across all 14 SWVSM departments, labs, canteen, and libraries.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = QfZincTextSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Validation Error Banner
        if (state.errorMessage != null) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = QfUrgentRedSoft,
                    border = BorderStroke(1.dp, QfUrgentRedBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Validation error",
                            tint = QfUrgentRed,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = QfUrgentRed,
                        )
                    }
                }
            }
        }

        // Dispatch Submit CTA
        item {
            Button(
                onClick = onSubmit,
                enabled = !state.isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .heightIn(min = 52.dp)
                    .testTag("dispatch_alert_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = QfObsidian,
                    contentColor = QfSurfaceWhite,
                ),
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(
                        color = QfSurfaceWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.button_dispatch_alert).uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.6.sp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryGridSelector(
    selectedCategory: ItemCategory,
    highlighted: Boolean,
    onSelectCategory: (ItemCategory) -> Unit,
) {
    val gridBorder by animateColorAsState(
        targetValue = if (highlighted) QfAiTealBright else Color.Transparent,
        animationSpec = tween(350),
        label = "cat_glow_border",
    )
    val gridBg by animateColorAsState(
        targetValue = if (highlighted) QfAiTealGlowFill.copy(alpha = 0.45f) else Color.Transparent,
        animationSpec = tween(350),
        label = "cat_glow_bg",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(gridBg)
            .border(if (highlighted) 1.dp else 0.dp, gridBorder, RoundedCornerShape(12.dp))
            .padding(if (highlighted) 6.dp else 0.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ItemCategory.entries.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowItems.forEach { category ->
                    val selected = selectedCategory == category
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 58.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectCategory(category) }
                            .testTag("category_chip_${category.name.lowercase()}"),
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            selected && highlighted -> QfAiTeal
                            selected -> QfAiTealSoft
                            else -> QfSurfaceSubtle
                        },
                        border = BorderStroke(
                            width = if (selected) 1.25.dp else 1.dp,
                            color = when {
                                selected && highlighted -> QfAiTeal
                                selected -> QfAiTeal
                                else -> QfBorderLight
                            },
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            selected && highlighted -> QfSurfaceWhite.copy(alpha = 0.22f)
                                            selected -> QfAiTeal
                                            else -> QfElectricIndigoSoft
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = categoryIcon(category),
                                    contentDescription = null,
                                    tint = when {
                                        selected -> QfSurfaceWhite
                                        else -> QfElectricIndigo
                                    },
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            Text(
                                text = category.displayName,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    lineHeight = 15.sp,
                                ),
                                color = when {
                                    selected && highlighted -> QfSurfaceWhite
                                    else -> QfObsidian
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Selected",
                                    tint = if (highlighted) QfSurfaceWhite else QfAiTeal,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchableColorDropdown(
    value: String,
    onValueChange: (String) -> Unit,
    highlighted: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }
    var filterByQuery by remember { mutableStateOf(false) }

    val matchedOption = remember(value) { CampusZones.findColorOption(value) }
    val trimmedQuery = value.trim()

    val filteredColors = remember(trimmedQuery, filterByQuery) {
        if (!filterByQuery || trimmedQuery.isEmpty()) {
            CampusZones.colorCatalog
        } else {
            val lower = trimmedQuery.lowercase()
            val startsWithMatches = CampusZones.colorCatalog.filter {
                it.name.lowercase().startsWith(lower)
            }
            val containsMatches = CampusZones.colorCatalog.filter {
                !it.name.lowercase().startsWith(lower) && it.name.lowercase().contains(lower)
            }
            startsWithMatches + containsMatches
        }
    }

    val containerColor by animateColorAsState(
        targetValue = if (highlighted) QfAiTealGlowFill else QfSurfaceWhite,
        animationSpec = tween(350),
        label = "color_glow_bg",
    )
    val unfocusedBorder by animateColorAsState(
        targetValue = if (highlighted) QfAiTealBright else QfBorderStrong,
        animationSpec = tween(350),
        label = "color_glow_border",
    )

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { isOpening ->
            expanded = isOpening
            if (isOpening) {
                // Show full catalog initially if the user already has a preset selected
                filterByQuery = matchedOption == null && trimmedQuery.isNotEmpty()
            }
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { newText ->
                onValueChange(newText)
                filterByQuery = newText.isNotBlank()
                if (!expanded) expanded = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, enabled = true)
                .testTag("report_color_input"),
            placeholder = {
                Text(
                    text = stringResource(R.string.hint_primary_color),
                    style = MaterialTheme.typography.bodyMedium,
                    color = QfZincTextTertiary,
                )
            },
            leadingIcon = {
                if (matchedOption != null) {
                    ColorDot(option = matchedOption, size = 18.dp)
                } else {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = null,
                        tint = if (trimmedQuery.isNotEmpty()) QfAiTeal else QfZincTextTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (value.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onValueChange("")
                                filterByQuery = false
                                expanded = true
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear color",
                                tint = QfZincTextSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = QfObsidian),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = containerColor,
                unfocusedContainerColor = containerColor,
                focusedBorderColor = QfAiTeal,
                unfocusedBorderColor = unfocusedBorder,
                cursorColor = QfAiTeal,
            ),
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = QfSurfaceWhite,
            modifier = Modifier
                .heightIn(max = 280.dp)
                .testTag("color_dropdown_menu"),
        ) {
            if (trimmedQuery.isNotEmpty() && matchedOption == null) {
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(QfAiTealSoft)
                                    .border(1.dp, QfAiTealBorder, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = null,
                                    tint = QfAiTeal,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = "Use custom: \"$trimmedQuery\"",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = QfAiTeal,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Saved exactly as typed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QfZincTextTertiary,
                                )
                            }
                        }
                    },
                    onClick = {
                        onValueChange(trimmedQuery)
                        expanded = false
                        filterByQuery = false
                    },
                )
                if (filteredColors.isNotEmpty()) {
                    HorizontalDivider(thickness = 1.dp, color = QfBorderLight)
                }
            }

            if (filteredColors.isEmpty()) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "No matching preset shades — your custom entry will be saved.",
                            style = MaterialTheme.typography.bodySmall,
                            color = QfZincTextTertiary,
                        )
                    },
                    onClick = { expanded = false },
                )
            } else {
                filteredColors.forEach { option ->
                    val isSelected = option.name.equals(trimmedQuery, ignoreCase = true)
                    DropdownMenuItem(
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    ColorDot(option = option, size = 18.dp)
                                    Text(
                                        text = option.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) QfAiTeal else QfObsidian,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected color",
                                        tint = QfAiTeal,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        },
                        onClick = {
                            onValueChange(option.name)
                            expanded = false
                            filterByQuery = false
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorDot(
    option: ColorOption,
    size: Dp = 18.dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        when {
            option.isMulticolor -> {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFFEF4444),
                            Color(0xFFF59E0B),
                            Color(0xFF10B981),
                            Color(0xFF3B82F6),
                            Color(0xFF8B5CF6),
                            Color(0xFFEC4899),
                            Color(0xFFEF4444),
                        ),
                        center = center,
                    ),
                    radius = radius - 0.5f,
                    center = center,
                )
                drawCircle(
                    color = QfObsidian.copy(alpha = 0.2f),
                    radius = radius - 0.5f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            option.isTransparent -> {
                drawCircle(
                    color = Color(option.hex).copy(alpha = 0.5f),
                    radius = radius - 0.5f,
                    center = center,
                )
                drawCircle(
                    color = QfZincTextTertiary,
                    radius = radius - 0.5f,
                    center = center,
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f),
                    ),
                )
            }

            else -> {
                drawCircle(
                    color = Color(option.hex),
                    radius = radius - 0.5f,
                    center = center,
                )
                drawCircle(
                    color = QfObsidian.copy(alpha = 0.22f),
                    radius = radius - 0.5f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun FormSectionCard(
    stepLabel: String,
    modifier: Modifier = Modifier,
    borderColor: Color = QfBorderLight,
    containerColor: Color = QfSurfaceWhite,
    trailingContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .neoShadow(offset = 2.dp, color = QfObsidian, cornerRadius = 14.dp),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stepLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                    ),
                    color = QfAiTeal,
                )
                trailingContent?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun FieldLabel(
    text: String,
    isAutoFilled: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = QfObsidian,
        )
        AnimatedVisibility(visible = isAutoFilled) {
            AiAutoFilledTag()
        }
    }
}

@Composable
private fun BrutalistTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    highlighted: Boolean,
    singleLine: Boolean = true,
    minLines: Int = 1,
) {
    val containerColor by animateColorAsState(
        targetValue = if (highlighted) QfAiTealGlowFill else QfSurfaceWhite,
        animationSpec = tween(350),
        label = "field_glow_bg",
    )
    val unfocusedBorder by animateColorAsState(
        targetValue = if (highlighted) QfAiTealBright else QfBorderStrong,
        animationSpec = tween(350),
        label = "field_glow_border",
    )

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = QfZincTextTertiary,
            )
        },
        singleLine = singleLine,
        minLines = minLines,
        shape = RoundedCornerShape(10.dp),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = QfObsidian),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = containerColor,
            unfocusedContainerColor = containerColor,
            focusedBorderColor = QfAiTeal,
            unfocusedBorderColor = unfocusedBorder,
            cursorColor = QfAiTeal,
        ),
    )
}

@Composable
private fun ScopeOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 80.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = when {
            highlighted -> QfAiTealGlowFill
            selected -> QfAiTealSoft
            else -> QfSurfaceSubtle
        },
        border = BorderStroke(
            width = 1.dp,
            color = when {
                highlighted || selected -> QfAiTealBorder
                else -> QfBorderLight
            },
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected || highlighted) QfAiTeal else QfZincTextSecondary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = QfObsidian,
                ),
                maxLines = 2,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected || highlighted) QfAiTeal else QfZincTextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RadarPreviewCircle(
    radiusMeters: Int,
    modifier: Modifier = Modifier,
) {
    val fraction = ((radiusMeters - 50f) / 450f).coerceIn(0.18f, 1f)
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension / 2f - 2f
        val activeR = maxR * (0.28f + 0.72f * fraction)

        drawCircle(
            color = QfBorderLight,
            radius = maxR,
            center = center,
            style = Stroke(width = 2f),
        )
        drawCircle(
            color = QfAiTeal.copy(alpha = 0.16f),
            radius = activeR,
            center = center,
        )
        drawCircle(
            color = QfAiTeal,
            radius = activeR,
            center = center,
            style = Stroke(width = 2.5f),
        )
        drawCircle(
            color = QfObsidian,
            radius = 5.5f,
            center = center,
        )
    }
}
