package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Handshake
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.formatZoneWithSubLocation
import com.example.ui.ResolveModalState
import com.example.ui.theme.QfAiTeal
import com.example.ui.theme.QfAiTealBorder
import com.example.ui.theme.QfAiTealSoft
import com.example.ui.theme.QfBorderLight
import com.example.ui.theme.QfBorderStrong
import com.example.ui.theme.QfObsidian
import com.example.ui.theme.QfSurfaceWhite
import com.example.ui.theme.QfUrgentRed
import com.example.ui.theme.QfUrgentRedBorder
import com.example.ui.theme.QfUrgentRedSoft
import com.example.ui.theme.QfZincTextSecondary
import com.example.ui.theme.QfZincTextTertiary

@Composable
fun ResolveItemDialog(
    state: ResolveModalState,
    onFinderNameChange: (String) -> Unit,
    onFinderIdChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val item = state.targetItem ?: return
    val locationLabel = if (item.isCampusWide) {
        "Campus-Wide Alert (SWVSM)"
    } else {
        formatZoneWithSubLocation(item.campusZone, item.exactSubLocation)
    }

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
                .testTag("resolve_item_dialog"),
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
                                .background(QfAiTeal),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Handshake,
                                contentDescription = null,
                                tint = QfSurfaceWhite,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Mark as Found & Handed Over",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = QfObsidian,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${item.name} • $locationLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = QfAiTeal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close handover dialog",
                            tint = QfZincTextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Auto-purge info well
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = QfAiTealSoft,
                    border = BorderStroke(1.dp, QfAiTealBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = null,
                            tint = QfAiTeal,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(18.dp),
                        )
                        Text(
                            text = "Confirming archives only the item name, category, zone, owner, and finder into Recovery History, then permanently purges heavy descriptions, hidden verification details, and any stored photo.",
                            style = MaterialTheme.typography.bodySmall.copy(color = QfObsidian),
                        )
                    }
                }

                // Finder Name
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "Finder's Full Name",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = QfObsidian,
                    )
                    OutlinedTextField(
                        value = state.finderName,
                        onValueChange = onFinderNameChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("resolve_finder_name_input"),
                        placeholder = {
                            Text(
                                text = "e.g., Rohan Patil",
                                style = MaterialTheme.typography.bodyMedium,
                                color = QfZincTextTertiary,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = QfSurfaceWhite,
                            unfocusedContainerColor = QfSurfaceWhite,
                            focusedBorderColor = QfAiTeal,
                            unfocusedBorderColor = QfBorderStrong,
                            cursorColor = QfAiTeal,
                        ),
                    )
                }

                // Optional Finder UUID
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "Finder's User ID (Optional)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = QfObsidian,
                    )
                    OutlinedTextField(
                        value = state.finderId,
                        onValueChange = onFinderIdChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("resolve_finder_id_input"),
                        placeholder = {
                            Text(
                                text = "Supabase UUID if known",
                                style = MaterialTheme.typography.bodyMedium,
                                color = QfZincTextTertiary,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = QfSurfaceWhite,
                            unfocusedContainerColor = QfSurfaceWhite,
                            focusedBorderColor = QfAiTeal,
                            unfocusedBorderColor = QfBorderStrong,
                            cursorColor = QfAiTeal,
                        ),
                    )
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
                        enabled = !state.isResolving,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, QfBorderStrong),
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelLarge,
                            color = QfObsidian,
                        )
                    }

                    Button(
                        onClick = onConfirm,
                        enabled = !state.isResolving,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("confirm_resolve_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QfAiTeal,
                            contentColor = QfSurfaceWhite,
                        ),
                    ) {
                        if (state.isResolving) {
                            CircularProgressIndicator(
                                color = QfSurfaceWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            Text(
                                text = "Confirm & Purge",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
