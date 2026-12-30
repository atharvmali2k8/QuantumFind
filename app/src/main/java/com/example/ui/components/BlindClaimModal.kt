package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.CampusZones
import com.example.model.formatAlertScope
import com.example.ui.ClaimModalState
import com.example.ui.theme.QfAiTeal
import com.example.ui.theme.QfBorderLight
import com.example.ui.theme.QfBorderStrong
import com.example.ui.theme.QfElectricAmber
import com.example.ui.theme.QfElectricAmberBorder
import com.example.ui.theme.QfElectricAmberSoft
import com.example.ui.theme.QfElectricIndigo
import com.example.ui.theme.QfObsidian
import com.example.ui.theme.QfSurfaceSubtle
import com.example.ui.theme.QfSurfaceWhite
import com.example.ui.theme.QfUrgentRed
import com.example.ui.theme.QfUrgentRedBorder
import com.example.ui.theme.QfUrgentRedSoft
import com.example.ui.theme.QfVerifiedGreen
import com.example.ui.theme.QfVerifiedGreenBorder
import com.example.ui.theme.QfVerifiedGreenSoft
import com.example.ui.theme.QfZincTextSecondary
import com.example.ui.theme.QfZincTextTertiary

@Composable
fun BlindClaimModal(
    state: ClaimModalState,
    onNoteChange: (String) -> Unit,
    onHandoffChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
    onMarkResolvedClick: () -> Unit = {},
) {
    val item = state.targetItem ?: return

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .neoShadow(offset = 3.dp, color = QfObsidian, cornerRadius = 16.dp)
                .testTag("blind_claim_modal"),
            shape = RoundedCornerShape(16.dp),
            color = QfSurfaceWhite,
            border = BorderStroke(1.dp, QfBorderLight),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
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
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(QfObsidian),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = QfSurfaceWhite,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = stringResource(R.string.modal_claim_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = QfObsidian,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = QfAiTeal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("claim_modal_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close verification modal",
                            tint = QfZincTextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                when {
                    state.submittedSuccessfully || state.isViewOnlyStatus -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = QfElectricAmberSoft,
                            border = BorderStroke(1.dp, QfElectricAmberBorder),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(QfVerifiedGreenSoft)
                                        .border(1.dp, QfVerifiedGreenBorder, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Claim submitted",
                                        tint = QfVerifiedGreen,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                                PendingReviewBadge()
                                Text(
                                    text = stringResource(R.string.modal_claim_success_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = QfObsidian,
                                )
                                Text(
                                    text = stringResource(R.string.modal_claim_success_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = QfZincTextSecondary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        if (state.finderNote.isNotBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = QfSurfaceSubtle,
                                border = BorderStroke(1.dp, QfBorderLight),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "YOUR SUBMITTED NOTE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = QfZincTextTertiary,
                                    )
                                    Text(
                                        text = state.finderNote,
                                        style = MaterialTheme.typography.bodyMedium.copy(color = QfObsidian),
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Suggested handoff: ${state.selectedHandoff}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = QfElectricIndigo,
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onMarkResolvedClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("claim_modal_resolve_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, QfAiTeal),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Handshake,
                                contentDescription = null,
                                tint = QfAiTeal,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "Mark as Found & Handed Over",
                                style = MaterialTheme.typography.labelLarge,
                                color = QfAiTeal,
                                maxLines = 1,
                            )
                        }

                        Button(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("claim_modal_done_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = QfObsidian,
                                contentColor = QfSurfaceWhite,
                            ),
                        ) {
                            Text(
                                text = stringResource(R.string.modal_claim_done),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    else -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = QfElectricAmberSoft,
                            border = BorderStroke(1.dp, QfElectricAmberBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = QfElectricAmber,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(16.dp),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = stringResource(R.string.modal_claim_subtitle),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.Medium,
                                            color = QfObsidian,
                                        ),
                                    )
                                    Text(
                                        text = formatAlertScope(
                                            isCampusWide = item.isCampusWide,
                                            campusZone = item.campusZone,
                                            radiusMeters = item.radiusMeters,
                                            exactSubLocation = item.exactSubLocation,
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = QfElectricAmber,
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.modal_claim_input_label),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = QfObsidian,
                            )
                            OutlinedTextField(
                                value = state.finderNote,
                                onValueChange = onNoteChange,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("claim_note_input"),
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.modal_claim_input_hint),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = QfZincTextTertiary,
                                    )
                                },
                                minLines = 3,
                                maxLines = 5,
                                shape = RoundedCornerShape(10.dp),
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

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.modal_claim_handoff_label),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = QfObsidian,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CampusZones.handoffSpots.forEach { spot ->
                                    val selected = state.selectedHandoff == spot
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onHandoffChange(spot) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) QfObsidian else QfSurfaceSubtle,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) QfObsidian else QfBorderLight,
                                        ),
                                    ) {
                                        Text(
                                            text = spot,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (selected) QfSurfaceWhite else QfObsidian,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (state.errorMessage != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = QfUrgentRedSoft,
                                border = BorderStroke(1.dp, QfUrgentRedBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = QfUrgentRed,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = state.errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = QfUrgentRed,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, QfBorderStrong),
                            ) {
                                Text(
                                    text = stringResource(R.string.modal_cancel),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = QfObsidian,
                                )
                            }

                            Button(
                                onClick = onSubmit,
                                enabled = !state.isSubmitting,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("submit_match_button"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = QfAiTeal,
                                    contentColor = QfSurfaceWhite,
                                ),
                            ) {
                                if (state.isSubmitting) {
                                    CircularProgressIndicator(
                                        color = QfSurfaceWhite,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp),
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.modal_claim_submit),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
