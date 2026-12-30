package com.example

import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.AppDestination
import com.example.ui.QuantumFindViewModel
import com.example.ui.components.BlindClaimModal
import com.example.ui.components.QuantumFindTopHeader
import com.example.ui.components.ResolveItemDialog
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReportLostScreen
import com.example.ui.theme.QfAiTeal
import com.example.ui.theme.QfAiTealBorder
import com.example.ui.theme.QfAiTealSoft
import com.example.ui.theme.QfBackgroundZinc
import com.example.ui.theme.QfBorderLight
import com.example.ui.theme.QfObsidian
import com.example.ui.theme.QfSurfaceWhite
import com.example.ui.theme.QfUrgentRed
import com.example.ui.theme.QfZincTextSecondary
import com.example.ui.theme.QuantumFindTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before UI, ViewModels, or AI calls
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            QuantumFindTheme {
                QuantumFindApp()
            }
        }
    }
}

@Composable
fun QuantumFindApp(
    viewModel: QuantumFindViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val reportForm by viewModel.reportForm.collectAsStateWithLifecycle()
    val claimModal by viewModel.claimModal.collectAsStateWithLifecycle()
    val resolveModal by viewModel.resolveModal.collectAsStateWithLifecycle()
    val profileForm by viewModel.profileForm.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(QfBackgroundZinc),
        containerColor = QfBackgroundZinc,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            QuantumFindTopHeader(displayName = uiState.currentUserDisplayName)
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Surface(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = QfObsidian,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, QfObsidian),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Radar,
                            contentDescription = null,
                            tint = QfAiTealBorder,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = data.visuals.message,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = QfSurfaceWhite,
                            ),
                        )
                    }
                }
            }
        },
        bottomBar = {
            QuantumFindBottomBar(
                currentTab = uiState.currentTab,
                unreadAlerts = uiState.unreadAlertCount,
                onSelectTab = viewModel::selectTab,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            when (uiState.currentTab) {
                AppDestination.FEED -> FeedScreen(
                    state = uiState,
                    onSearchChange = viewModel::updateSearchQuery,
                    onFilterSelect = viewModel::selectFilter,
                    onFoundThisClick = viewModel::openClaimModal,
                    onReportLostClick = { viewModel.selectTab(AppDestination.REPORT) },
                    onMarkResolvedClick = viewModel::openResolveModal,
                )

                AppDestination.REPORT -> ReportLostScreen(
                    state = reportForm,
                    onAiPromptChange = viewModel::updateAiPrompt,
                    onRunAiIntake = viewModel::runAiIntake,
                    onItemNameChange = viewModel::updateItemName,
                    onCategoryChange = viewModel::updateCategory,
                    onColorChange = viewModel::updatePrimaryColor,
                    onShapeSizeChange = viewModel::updateShapeSize,
                    onTraitChange = viewModel::updateIdentifiableTrait,
                    onHiddenDetailChange = viewModel::updateHiddenDetail,
                    onKnowsAreaChange = viewModel::updateKnowsArea,
                    onZoneChange = viewModel::updateSelectedZone,
                    onExactSubLocationChange = viewModel::updateExactSubLocation,
                    onRadiusChange = viewModel::updateRadiusMeters,
                    onSubmit = viewModel::submitReport,
                    onBackToFeed = { viewModel.selectTab(AppDestination.FEED) },
                )

                AppDestination.ALERTS -> AlertsScreen(
                    state = uiState,
                    onSelectAlertTab = viewModel::selectAlertTab,
                    onMarkAllRead = viewModel::markAllAlertsRead,
                    onAlertClick = { alert -> viewModel.markAlertRead(alert.id) },
                    onBackToFeed = { viewModel.selectTab(AppDestination.FEED) },
                )

                AppDestination.PROFILE -> ProfileScreen(
                    state = profileForm,
                    resolvedLogs = uiState.resolvedLogs,
                    onAvatarPicked = viewModel::onAvatarPicked,
                    onFullNameChange = viewModel::updateProfileFullName,
                    onDobSelected = viewModel::updateProfileDobIso,
                    onEmailChange = viewModel::updateProfileEmail,
                    onPhoneChange = viewModel::updateProfilePhone,
                    onRoleChange = viewModel::updateProfileRole,
                    onInstitutionChange = viewModel::updateProfileInstitution,
                    onSaveProfile = viewModel::saveProfile,
                    onAuthEmailChange = viewModel::updateAuthEmailInput,
                    onAuthPasswordChange = viewModel::updateAuthPasswordInput,
                    onToggleAuthMode = viewModel::toggleAuthMode,
                    onSubmitEmailAuth = viewModel::submitEmailAuth,
                    onSendMagicLink = viewModel::sendMagicLink,
                    onSignOut = viewModel::signOut,
                    onRefreshSync = { viewModel.refreshCloudSync(silent = false) },
                    onBackToFeed = { viewModel.selectTab(AppDestination.FEED) },
                )
            }
        }
    }

    if (claimModal.targetItem != null) {
        val target = claimModal.targetItem!!
        BlindClaimModal(
            state = claimModal,
            onNoteChange = viewModel::updateClaimNote,
            onHandoffChange = viewModel::updateClaimHandoff,
            onSubmit = viewModel::submitClaim,
            onDismiss = viewModel::closeClaimModal,
            onMarkResolvedClick = { viewModel.openResolveModal(target) },
        )
    }

    if (resolveModal.targetItem != null) {
        ResolveItemDialog(
            state = resolveModal,
            onFinderNameChange = viewModel::updateResolveFinderName,
            onFinderIdChange = viewModel::updateResolveFinderId,
            onConfirm = viewModel::confirmResolveAndPurge,
            onDismiss = viewModel::closeResolveModal,
        )
    }
}

@Composable
private fun QuantumFindBottomBar(
    currentTab: AppDestination,
    unreadAlerts: Int,
    onSelectTab: (AppDestination) -> Unit,
) {
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = QfAiTeal,
        selectedTextColor = QfObsidian,
        indicatorColor = QfAiTealSoft,
        unselectedIconColor = QfZincTextSecondary,
        unselectedTextColor = QfZincTextSecondary,
    )

    Surface(
        color = QfSurfaceWhite,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(QfBorderLight)
            )
            NavigationBar(
                containerColor = QfSurfaceWhite,
                tonalElevation = 0.dp,
                windowInsets = NavigationBarDefaults.windowInsets,
                modifier = Modifier.fillMaxWidth(),
            ) {
                NavigationBarItem(
                    selected = currentTab == AppDestination.FEED,
                    onClick = { onSelectTab(AppDestination.FEED) },
                    modifier = Modifier.testTag("nav_feed"),
                    icon = {
                        Icon(
                            imageVector = if (currentTab == AppDestination.FEED) {
                                Icons.Filled.DynamicFeed
                            } else {
                                Icons.Outlined.DynamicFeed
                            },
                            contentDescription = stringResource(R.string.nav_feed),
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.nav_feed),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (currentTab == AppDestination.FEED) FontWeight.Bold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = itemColors,
                )

                NavigationBarItem(
                    selected = currentTab == AppDestination.REPORT,
                    onClick = { onSelectTab(AppDestination.REPORT) },
                    modifier = Modifier.testTag("nav_report"),
                    icon = {
                        Icon(
                            imageVector = if (currentTab == AppDestination.REPORT) {
                                Icons.Filled.AddCircle
                            } else {
                                Icons.Outlined.AddCircleOutline
                            },
                            contentDescription = stringResource(R.string.nav_report),
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.nav_report),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (currentTab == AppDestination.REPORT) FontWeight.Bold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = itemColors,
                )

                NavigationBarItem(
                    selected = currentTab == AppDestination.ALERTS,
                    onClick = { onSelectTab(AppDestination.ALERTS) },
                    modifier = Modifier.testTag("nav_alerts"),
                    icon = {
                        BadgedBox(
                            badge = {
                                if (unreadAlerts > 0) {
                                    Badge(
                                        containerColor = QfUrgentRed,
                                        contentColor = Color.White,
                                    ) {
                                        Text(
                                            text = if (unreadAlerts > 9) "9+" else unreadAlerts.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (currentTab == AppDestination.ALERTS) {
                                    Icons.Filled.Notifications
                                } else {
                                    Icons.Outlined.Notifications
                                },
                                contentDescription = stringResource(R.string.nav_alerts),
                            )
                        }
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.nav_alerts),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (currentTab == AppDestination.ALERTS) FontWeight.Bold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = itemColors,
                )

                NavigationBarItem(
                    selected = currentTab == AppDestination.PROFILE,
                    onClick = { onSelectTab(AppDestination.PROFILE) },
                    modifier = Modifier.testTag("nav_profile"),
                    icon = {
                        Icon(
                            imageVector = if (currentTab == AppDestination.PROFILE) {
                                Icons.Filled.Person
                            } else {
                                Icons.Outlined.Person
                            },
                            contentDescription = stringResource(R.string.nav_profile),
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.nav_profile),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (currentTab == AppDestination.PROFILE) FontWeight.Bold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = itemColors,
                )
            }
        }
    }
}
