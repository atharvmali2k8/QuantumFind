package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.ExtractionSource
import com.example.ui.theme.QfAiTeal
import com.example.ui.theme.QfAiTealBorder
import com.example.ui.theme.QfAiTealBright
import com.example.ui.theme.QfAiTealGlowFill
import com.example.ui.theme.QfAiTealSoft
import com.example.ui.theme.QfObsidian
import com.example.ui.theme.QfSurfaceWhite
import com.example.ui.theme.QfUrgentRed
import com.example.ui.theme.QfUrgentRedBorder
import com.example.ui.theme.QfUrgentRedSoft
import com.example.ui.theme.QfZincTextSecondary
import com.example.ui.theme.QfZincTextTertiary

@Composable
fun AiIntakeCard(
    prompt: String,
    isAnalyzing: Boolean,
    followUpMessage: String?,
    missingFields: List<String>,
    source: ExtractionSource?,
    errorMessage: String?,
    onPromptChange: (String) -> Unit,
    onAutoFillClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .neoShadow(offset = 2.dp, color = QfAiTeal, cornerRadius = 14.dp)
            .testTag("ai_intake_card"),
        shape = RoundedCornerShape(14.dp),
        color = QfAiTealSoft,
        border = BorderStroke(1.dp, QfAiTealBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Badge + calming header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(QfAiTeal),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = QfSurfaceWhite,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.ai_intake_badge),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                    ),
                    color = QfAiTeal,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.ai_intake_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = QfObsidian,
                )
                Text(
                    text = stringResource(R.string.ai_intake_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = QfZincTextSecondary,
                )
            }

            // Natural-language input box
            OutlinedTextField(
                value = prompt,
                onValueChange = onPromptChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_intake_input"),
                placeholder = {
                    Text(
                        text = stringResource(R.string.ai_intake_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = QfZincTextTertiary,
                    )
                },
                enabled = !isAnalyzing,
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(10.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = QfObsidian),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = QfSurfaceWhite,
                    unfocusedContainerColor = QfSurfaceWhite,
                    disabledContainerColor = QfSurfaceWhite.copy(alpha = 0.85f),
                    focusedBorderColor = QfAiTeal,
                    unfocusedBorderColor = QfAiTealBorder,
                    cursorColor = QfAiTeal,
                ),
            )

            // Auto-Fill CTA Button
            Button(
                onClick = onAutoFillClick,
                enabled = !isAnalyzing,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("ai_autofill_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = QfAiTeal,
                    contentColor = QfSurfaceWhite,
                    disabledContainerColor = QfAiTeal.copy(alpha = 0.65f),
                    disabledContentColor = QfSurfaceWhite,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(
                        color = QfSurfaceWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.ai_intake_loading),
                        style = MaterialTheme.typography.labelLarge,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.ai_intake_button),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            // Validation error
            AnimatedVisibility(visible = errorMessage != null) {
                if (errorMessage != null) {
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
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = QfUrgentRed,
                            )
                        }
                    }
                }
            }

            // Calming AI Follow-Up Response Bubble
            AnimatedVisibility(
                visible = followUpMessage != null && !isAnalyzing,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                if (followUpMessage != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_followup_bubble"),
                        shape = RoundedCornerShape(10.dp),
                        color = QfSurfaceWhite,
                        border = BorderStroke(1.dp, QfAiTealBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Psychology,
                                        contentDescription = null,
                                        tint = QfAiTeal,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "QUANTUMFIND ASSISTANT",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.4.sp,
                                        ),
                                        color = QfAiTeal,
                                    )
                                }

                                if (source != null) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = QfAiTealGlowFill,
                                        border = BorderStroke(1.dp, QfAiTealBorder),
                                    ) {
                                        Text(
                                            text = if (source == ExtractionSource.GEMINI) {
                                                stringResource(R.string.ai_source_gemini)
                                            } else {
                                                stringResource(R.string.ai_source_local)
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = QfAiTeal,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }

                            Text(
                                text = followUpMessage,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = QfObsidian,
                                    fontWeight = FontWeight.Medium,
                                ),
                            )

                            if (missingFields.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    missingFields.forEach { field ->
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = QfAiTealSoft,
                                            border = BorderStroke(1.dp, QfAiTealBorder),
                                        ) {
                                            Text(
                                                text = "Check: $field",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = QfAiTeal,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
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
    }
}

@Composable
fun AiAutoFilledTag(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .border(1.dp, QfAiTealBright, RoundedCornerShape(4.dp)),
        shape = RoundedCornerShape(4.dp),
        color = QfAiTealGlowFill,
    ) {
        Text(
            text = stringResource(R.string.ai_filled_badge),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
            ),
            color = QfAiTeal,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
        )
    }
}
