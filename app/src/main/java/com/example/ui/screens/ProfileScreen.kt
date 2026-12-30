package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ResolvedLogEntity
import com.example.model.CampusZones
import com.example.model.formatRelativeTime
import com.example.ui.ProfileFormState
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
import com.example.ui.theme.QfElectricIndigoSoft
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
import com.example.util.calculateAgeFromIsoDate
import com.example.util.epochMillisToIsoDate
import com.example.util.isoDateToDisplayDate
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: ProfileFormState,
    resolvedLogs: List<ResolvedLogEntity>,
    onAvatarPicked: (Uri) -> Unit,
    onFullNameChange: (String) -> Unit,
    onDobSelected: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onRoleChange: (String) -> Unit,
    onInstitutionChange: (String) -> Unit,
    onSaveProfile: () -> Unit,
    onAuthEmailChange: (String) -> Unit,
    onAuthPasswordChange: (String) -> Unit,
    onToggleAuthMode: () -> Unit,
    onSubmitEmailAuth: () -> Unit,
    onSendMagicLink: () -> Unit,
    onSignOut: () -> Unit,
    onRefreshSync: () -> Unit,
    onBackToFeed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBackToFeed() }

    val isInPreview = LocalInspectionMode.current
    var showDatePicker by remember { mutableStateOf(false) }
    val calculatedAge = remember(state.dobIso) { calculateAgeFromIsoDate(state.dobIso) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onAvatarPicked(uri)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(QfBackgroundZinc),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Profile Hero Card with Avatar Photo Picker
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .neoShadow(offset = 2.dp, color = QfObsidian, cornerRadius = 14.dp),
                shape = RoundedCornerShape(14.dp),
                color = QfSurfaceWhite,
                border = BorderStroke(1.dp, QfBorderLight),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clickable(enabled = !state.isCompressingAvatar) {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            }
                            .testTag("profile_avatar_picker"),
                    ) {
                        val avatarModel: Any? = when {
                            isInPreview -> null
                            !state.localAvatarPath.isNullOrBlank() && File(state.localAvatarPath).exists() -> File(state.localAvatarPath)
                            !state.avatarUrl.isNullOrBlank() -> state.avatarUrl
                            else -> null
                        }

                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(QfObsidian)
                                .border(2.dp, QfAiTealBorder, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                state.isCompressingAvatar -> {
                                    CircularProgressIndicator(
                                        color = QfSurfaceWhite,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }

                                avatarModel != null -> {
                                    AsyncImage(
                                        model = avatarModel,
                                        contentDescription = "Profile photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape),
                                    )
                                }

                                else -> {
                                    Text(
                                        text = state.fullName.trim().firstOrNull()?.uppercase() ?: "Q",
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = QfSurfaceWhite,
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(QfAiTeal)
                                .border(2.dp, QfSurfaceWhite, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "Pick profile photo",
                                tint = QfSurfaceWhite,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = state.fullName.trim().ifBlank { "SWVSM Member" },
                            style = MaterialTheme.typography.titleLarge,
                            color = QfObsidian,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = state.role,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = QfAiTeal,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (state.avatarSizeKb != null) QfVerifiedGreenSoft else QfSurfaceSubtle,
                                border = BorderStroke(
                                    1.dp,
                                    if (state.avatarSizeKb != null) QfVerifiedGreenBorder else QfBorderLight,
                                ),
                            ) {
                                Text(
                                    text = if (state.avatarSizeKb != null) {
                                        "Photo: ${state.avatarSizeKb} KB (<100 KB)"
                                    } else {
                                        "Tap photo to upload (<100 KB)"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = if (state.avatarSizeKb != null) QfVerifiedGreen else QfZincTextSecondary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Status / Error banners (only emit item when visible so vertical spacing stays uniform)
        if (state.statusMessage != null || state.errorMessage != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnimatedVisibility(visible = state.statusMessage != null) {
                        state.statusMessage?.let { msg ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 600.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = QfVerifiedGreenSoft,
                                border = BorderStroke(1.dp, QfVerifiedGreenBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = QfVerifiedGreen,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = QfVerifiedGreen,
                                    )
                                }
                            }
                        }
                    }
                    AnimatedVisibility(visible = state.errorMessage != null) {
                        state.errorMessage?.let { msg ->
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
                                        contentDescription = null,
                                        tint = QfUrgentRed,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = QfUrgentRed,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Supabase Cloud Auth & Sync Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .neoShadow(offset = 2.dp, color = QfObsidian, cornerRadius = 14.dp),
                shape = RoundedCornerShape(14.dp),
                color = QfSurfaceWhite,
                border = BorderStroke(1.dp, QfBorderLight),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (state.isCloudConfigured) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = if (state.isCloudConfigured) QfAiTeal else QfElectricAmber,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "SUPABASE CLOUD ACCOUNT",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                ),
                                color = QfObsidian,
                            )
                        }

                        if (state.isCloudConfigured) {
                            IconButton(
                                onClick = onRefreshSync,
                                enabled = !state.isSyncing,
                                modifier = Modifier.size(32.dp),
                            ) {
                                if (state.isSyncing) {
                                    CircularProgressIndicator(
                                        color = QfAiTeal,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Sync,
                                        contentDescription = "Sync with Supabase",
                                        tint = QfAiTeal,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (!state.isCloudConfigured) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = QfElectricAmberSoft,
                            border = BorderStroke(1.dp, QfElectricAmberBorder),
                        ) {
                            Text(
                                text = "Offline mode active. Paste your SUPABASE_URL and SUPABASE_ANON_KEY into local.properties and rebuild to turn on live cloud sync, Auth, and Storage.",
                                style = MaterialTheme.typography.bodySmall,
                                color = QfObsidian,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    } else if (state.authUserId != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = QfAiTealSoft,
                            border = BorderStroke(1.dp, QfAiTealBorder),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = null,
                                            tint = QfVerifiedGreen,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = state.authEmail ?: "Signed in",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = QfObsidian,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = "ID: ${state.authUserId.take(13)}…",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QfZincTextTertiary,
                                    )
                                }

                                OutlinedButton(
                                    onClick = onSignOut,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, QfBorderStrong),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = null,
                                        tint = QfObsidian,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Sign Out",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = QfObsidian,
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = state.authEmailInput,
                            onValueChange = onAuthEmailChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Email") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            shape = RoundedCornerShape(10.dp),
                            colors = profileTextFieldColors(),
                        )
                        OutlinedTextField(
                            value = state.authPasswordInput,
                            onValueChange = onAuthPasswordChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(10.dp),
                            colors = profileTextFieldColors(),
                        )
                        Button(
                            onClick = onSubmitEmailAuth,
                            enabled = !state.isAuthLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = QfObsidian,
                                contentColor = QfSurfaceWhite,
                            ),
                        ) {
                            if (state.isAuthLoading) {
                                CircularProgressIndicator(
                                    color = QfSurfaceWhite,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                            } else {
                                Text(
                                    text = if (state.isSignUpMode) "Create Account" else "Sign In",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = onToggleAuthMode) {
                                Text(
                                    text = if (state.isSignUpMode) "Have an account? Sign In" else "New here? Sign Up",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = QfAiTeal,
                                )
                            }
                            TextButton(onClick = onSendMagicLink, enabled = !state.isAuthLoading) {
                                Icon(
                                    imageVector = Icons.Filled.MarkEmailRead,
                                    contentDescription = null,
                                    tint = QfElectricIndigo,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Magic Link",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = QfElectricIndigo,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Editable User Information Form
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .neoShadow(offset = 2.dp, color = QfObsidian, cornerRadius = 14.dp),
                shape = RoundedCornerShape(14.dp),
                color = QfSurfaceWhite,
                border = BorderStroke(1.dp, QfBorderLight),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "USER INFORMATION",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        ),
                        color = QfAiTeal,
                    )

                    ProfileFieldLabel("Full Name")
                    OutlinedTextField(
                        value = state.fullName,
                        onValueChange = onFullNameChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_fullname_input"),
                        placeholder = { Text("Enter your full name", color = QfZincTextTertiary) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = profileTextFieldColors(),
                    )

                    // Date of Birth picker + Auto-calculated Age (read-only)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1.35f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            ProfileFieldLabel("Date of Birth")
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showDatePicker = true }
                                    .testTag("profile_dob_picker"),
                                shape = RoundedCornerShape(10.dp),
                                color = QfSurfaceWhite,
                                border = BorderStroke(1.dp, QfBorderStrong),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Cake,
                                        contentDescription = null,
                                        tint = QfAiTeal,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = if (state.dobIso.isNotBlank()) {
                                            isoDateToDisplayDate(state.dobIso)
                                        } else {
                                            "Select DOB"
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = if (state.dobIso.isNotBlank()) QfObsidian else QfZincTextTertiary,
                                            fontWeight = if (state.dobIso.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                                        ),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(0.65f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            ProfileFieldLabel("Age")
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = QfSurfaceSubtle,
                                border = BorderStroke(1.dp, QfBorderLight),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = calculatedAge?.let { "$it yrs" } ?: "—",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (calculatedAge != null) QfObsidian else QfZincTextTertiary,
                                        ),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    ProfileFieldLabel("Email")
                    OutlinedTextField(
                        value = state.email,
                        onValueChange = onEmailChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_email_input"),
                        placeholder = { Text("name@tkietwarana.ac.in", color = QfZincTextTertiary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(10.dp),
                        colors = profileTextFieldColors(),
                    )

                    ProfileFieldLabel("Phone Number")
                    OutlinedTextField(
                        value = state.phone,
                        onValueChange = onPhoneChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_phone_input"),
                        placeholder = { Text("+91 98765 43210", color = QfZincTextTertiary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(10.dp),
                        colors = profileTextFieldColors(),
                    )

                    ProfileFieldLabel("Role")
                    SimpleDropdownField(
                        selectedValue = state.role,
                        options = CampusZones.userRoles,
                        onSelect = onRoleChange,
                        testTag = "profile_role_dropdown",
                    )

                    ProfileFieldLabel("Educational Institution")
                    SimpleDropdownField(
                        selectedValue = state.institution,
                        options = CampusZones.institutions,
                        onSelect = onInstitutionChange,
                        testTag = "profile_institution_dropdown",
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Button(
                        onClick = onSaveProfile,
                        enabled = !state.isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("profile_save_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QfAiTeal,
                            contentColor = QfSurfaceWhite,
                        ),
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                color = QfSurfaceWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Save Profile",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }

        // Recovery History section (lightweight resolved_logs)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = QfAiTeal,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "RECOVERY HISTORY",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                        ),
                        color = QfZincTextSecondary,
                    )
                }
                Text(
                    text = "${resolvedLogs.size} RECORDED",
                    style = MaterialTheme.typography.labelSmall,
                    color = QfAiTeal,
                )
            }
        }

        if (resolvedLogs.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = QfSurfaceWhite,
                    border = BorderStroke(1.dp, QfBorderLight),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(QfAiTealSoft)
                                .border(1.dp, QfAiTealBorder, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = QfAiTeal,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = "No recovered items logged yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = QfObsidian,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "When a lost item is marked as found and handed over, a lightweight record (who lost/found it) is archived here while heavy report data and photos are purged.",
                            style = MaterialTheme.typography.bodySmall,
                            color = QfZincTextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            items(resolvedLogs, key = { it.id }) { log ->
                ResolvedLogCard(
                    log = log,
                    modifier = Modifier.widthIn(max = 600.dp),
                )
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onDobSelected(epochMillisToIsoDate(millis))
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("OK", color = QfAiTeal, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = QfZincTextSecondary)
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleDropdownField(
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    testTag: String,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = selectedValue,
            onValueChange = {},
            readOnly = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                .testTag(testTag),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = false,
            maxLines = 2,
            shape = RoundedCornerShape(10.dp),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = QfObsidian,
                fontWeight = FontWeight.Medium,
            ),
            colors = profileTextFieldColors(),
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = QfSurfaceWhite,
            modifier = Modifier.heightIn(max = 320.dp),
        ) {
            options.forEach { option ->
                val selected = option == selectedValue
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) QfAiTeal else QfObsidian,
                            ),
                        )
                    },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun ResolvedLogCard(
    log: ResolvedLogEntity,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .neoShadow(offset = 1.dp, color = QfObsidian, cornerRadius = 12.dp),
        shape = RoundedCornerShape(12.dp),
        color = QfSurfaceWhite,
        border = BorderStroke(1.dp, QfBorderLight),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(QfElectricIndigoSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = categoryIcon(log.categoryEnum),
                    contentDescription = null,
                    tint = QfElectricIndigo,
                    modifier = Modifier.size(19.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = log.itemName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = QfObsidian,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${log.categoryEnum.displayName} • ${log.campusZone ?: "Campus-Wide"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = QfAiTeal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Owner: ${log.ownerName ?: "SWVSM Member"} → Finder: ${log.finderName ?: "Verified"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = QfZincTextSecondary,
                    maxLines = 2,
                )
            }

            Text(
                text = formatRelativeTime(log.resolvedAtMillis),
                style = MaterialTheme.typography.labelSmall,
                color = QfZincTextTertiary,
            )
        }
    }
}

@Composable
private fun ProfileFieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = QfObsidian,
    )
}

@Composable
private fun profileTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = QfSurfaceWhite,
    unfocusedContainerColor = QfSurfaceWhite,
    focusedBorderColor = QfAiTeal,
    unfocusedBorderColor = QfBorderStrong,
    cursorColor = QfAiTeal,
)
