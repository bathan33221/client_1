package com.safi.business.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.gson.Gson
import com.safi.business.BuildConfig
import com.safi.business.data.AllocationDto
import com.safi.business.data.ApiClient
import com.safi.business.data.AppVersionResponse
import com.safi.business.data.AssignRequest
import com.safi.business.data.AssignResponse
import com.safi.business.data.DeleteAllocationsRequest
import com.safi.business.data.InventoryItemDto
import com.safi.business.data.LinkPanelRequest
import com.safi.business.data.MeResponse
import com.safi.business.data.OtpMessageDto
import com.safi.business.data.PrefixDto
import com.safi.business.data.PrefixesResponse
import com.safi.business.data.PublishUpdateRequest
import com.safi.business.data.RangeDto
import com.safi.business.data.SafiApi
import com.safi.business.data.SessionManager
import com.safi.business.data.UnassignRequest
import com.safi.business.service.OtpListenerService
import com.safi.business.ui.components.SafiCard
import com.safi.business.ui.components.SafiConfirmDialog
import com.safi.business.ui.components.SafiEmptyState
import com.safi.business.ui.components.SafiErrorBanner
import com.safi.business.ui.components.SafiLoadingState
import com.safi.business.ui.components.SafiPrimaryButton
import com.safi.business.ui.components.SafiSearchField
import com.safi.business.ui.components.SafiSecondaryButton
import com.safi.business.ui.components.SafiSectionHeader
import com.safi.business.ui.components.SafiStatCard
import com.safi.business.ui.components.SafiStatusPill
import com.safi.business.ui.components.SafiTopBar
import com.safi.business.ui.theme.SafiThemeTokens
import com.safi.business.ui.theme.countryFlagForPrefix
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboard(
    initialMe: MeResponse,
    session: SessionManager,
    pendingUpdate: AppVersionResponse?,
    onOpenUpdateDialog: () -> Unit,
    onLogout: () -> Unit
) {
    val colors = SafiThemeTokens.colors
    var me by remember { mutableStateOf(initialMe) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showReleaseSheet by remember { mutableStateOf(false) }
    var showAdminDashboard by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var syncingProfile by remember { mutableStateOf(false) }

    val api = remember(session.baseUrl, session.token) { ApiClient.build(session) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun refreshProfile(showToast: Boolean = false) {
        if (syncingProfile) return
        syncingProfile = true
        scope.launch {
            try {
                me = api.getMe()
                if (showToast) {
                    Toast.makeText(context, "Workspace synced", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                if (showToast) {
                    Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_SHORT).show()
                }
            } finally {
                syncingProfile = false
            }
        }
    }

    if (showAdminDashboard && me.isAdmin) {
        AdminDashboard(
            session = session,
            onLogout = { showAdminDashboard = false }
        )
        return
    }

    Scaffold(
        containerColor = colors.bgCanvas,
        topBar = {
            SafiTopBar(
                title = "GUJJAR BUSINESS",
                subtitle = if (me.panelUsername != null) "Panel: ${me.panelUsername}" else "Panel Not Linked",
                subtitleColor = if (me.panelUsername != null) colors.emerald else colors.warning,
                indicatorColor = if (me.panelUsername != null) colors.emerald else colors.warning,
                showThemeToggle = true,
                actions = {
                    if (me.isAdmin) {
                        IconButton(onClick = { showAdminDashboard = true }) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = "Master Admin",
                                tint = colors.gold
                            )
                        }
                        IconButton(onClick = { showReleaseSheet = true }) {
                            Icon(
                                imageVector = Icons.Rounded.NewReleases,
                                contentDescription = "Publish OTA Update",
                                tint = colors.gold
                            )
                        }
                    }
                    if (pendingUpdate != null) {
                        IconButton(onClick = onOpenUpdateDialog) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = "Update Available",
                                tint = colors.emerald
                            )
                        }
                    }
                    IconButton(onClick = { refreshProfile(showToast = true) }) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = "Refresh",
                            tint = colors.textSecondary
                        )
                    }
                    IconButton(onClick = { showLogoutConfirm = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Logout,
                            contentDescription = "Logout",
                            tint = colors.textSecondary
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = colors.bgCard,
                tonalElevation = 4.dp
            ) {
                val navItems = listOf(
                    Triple("Home", Icons.Rounded.Dashboard, 0),
                    Triple("Add Num", Icons.Rounded.Dialpad, 1),
                    Triple("OTPs", Icons.Rounded.MarkEmailUnread, 2),
                    Triple("History", Icons.Rounded.History, 3),
                    Triple("Catalog", Icons.Rounded.Inventory2, 4)
                )
                val navColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.emerald,
                    selectedTextColor = colors.emerald,
                    indicatorColor = colors.emerald.copy(alpha = 0.14f),
                    unselectedIconColor = colors.textSecondary,
                    unselectedTextColor = colors.textSecondary
                )
                navItems.forEach { (label, icon, index) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 10.sp, maxLines = 1) },
                        colors = navColors
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Crossfade(
                targetState = selectedTab,
                animationSpec = tween(durationMillis = 160),
                label = "client_tab_transition"
            ) { tab ->
                when (tab) {
                    0 -> HomeOverviewTab(
                        me = me,
                        api = api,
                        pendingUpdate = pendingUpdate,
                        onOpenUpdateDialog = onOpenUpdateDialog,
                        onOpenReleaseManager = { showReleaseSheet = true },
                        onOpenMasterAdmin = { showAdminDashboard = true },
                        onProfileUpdated = { me = it },
                        onNavigateTab = { selectedTab = it }
                    )
                    1 -> AddNumbersTab(
                        me = me,
                        api = api,
                        onOrderSuccess = { refreshProfile(false) },
                        onGoLink = { selectedTab = 0 }
                    )
                    2 -> LiveOtpsTab(api = api)
                    3 -> AllocationsHistoryTab(
                        api = api,
                        onUnassignSuccess = { refreshProfile(false) }
                    )
                    4 -> InventoryCatalogTab(api = api)
                }
            }
        }
    }

    if (showReleaseSheet && me.isAdmin) {
        AdminOtaPublisherSheet(
            api = api,
            onDismiss = { showReleaseSheet = false }
        )
    }

    if (showLogoutConfirm) {
        SafiConfirmDialog(
            title = "Sign Out",
            message = "Sign out of ${me.firstName}'s workspace? Background OTP alerts will pause until you sign back in.",
            confirmText = "Sign Out",
            isDestructive = true,
            onConfirm = {
                showLogoutConfirm = false
                onLogout()
            },
            onDismiss = { showLogoutConfirm = false }
        )
    }
}

// ============================================================================
// TAB 1: HOME DASHBOARD
// ============================================================================

@Composable
private fun HomeOverviewTab(
    me: MeResponse,
    api: SafiApi,
    pendingUpdate: AppVersionResponse?,
    onOpenUpdateDialog: () -> Unit,
    onOpenReleaseManager: () -> Unit,
    onOpenMasterAdmin: () -> Unit,
    onProfileUpdated: (MeResponse) -> Unit,
    onNavigateTab: (Int) -> Unit
) {
    val colors = SafiThemeTokens.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var showLinkDialog by remember { mutableStateOf(false) }
    var showUnlinkConfirm by remember { mutableStateOf(false) }
    var panelInput by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var latestOtp by remember { mutableStateOf<OtpMessageDto?>(null) }

    LaunchedEffect(Unit) {
        try {
            latestOtp = api.getOtps().otps.firstOrNull()
        } catch (_: Exception) {
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SafiCard(
                borderColor = colors.emerald.copy(alpha = 0.30f),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Welcome back,",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                        Text(
                            text = me.firstName,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "@${me.appUsername} • ID ${me.userId}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = colors.textMuted
                        )
                    }
                    SafiStatusPill(
                        text = if (me.isAdmin) "MASTER ADMIN" else "VERIFIED CLIENT",
                        accent = if (me.isAdmin) colors.gold else colors.emerald
                    )
                }
            }
        }

        if (me.isAdmin) {
            item {
                SafiCard(
                    backgroundColor = colors.gold.copy(alpha = 0.10f),
                    borderColor = colors.gold.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(14.dp),
                    onClick = onOpenMasterAdmin
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = colors.gold,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Master Admin Control Center",
                                    color = colors.gold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Approvals, quotas, returns & system controls",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.gold)
                    }
                }
            }
        }

        if (pendingUpdate != null) {
            item {
                SafiCard(
                    backgroundColor = colors.emerald.copy(alpha = 0.12f),
                    borderColor = colors.emerald.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(14.dp),
                    onClick = onOpenUpdateDialog
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = colors.emerald)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "App Update Available • v${pendingUpdate.versionName}",
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Tap to view release notes & install",
                                    color = colors.emerald,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.emerald)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SafiStatCard(
                    title = "ACTIVE NUMBERS",
                    value = me.activeAssignedCount.toString(),
                    accent = colors.emerald,
                    icon = Icons.Rounded.PhoneAndroid,
                    subtitle = "Assigned to panel",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(3) }
                )
                SafiStatCard(
                    title = "24H RANGE QUOTA",
                    value = "${me.dailyLimitPerRange}",
                    accent = colors.cyan,
                    icon = Icons.Rounded.Bolt,
                    subtitle = "Max per range / 24h",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(1) }
                )
            }
        }

        item {
            SafiCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (me.panelUsername != null) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                            contentDescription = null,
                            tint = if (me.panelUsername != null) colors.emerald else colors.warning
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Lamix Panel Account",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = colors.textPrimary
                        )
                    }
                    SafiStatusPill(
                        text = if (me.panelUsername != null) "CONNECTED" else "UNLINKED",
                        accent = if (me.panelUsername != null) colors.emerald else colors.warning
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (me.panelUsername != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.bgElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = me.panelUsername,
                                color = colors.emerald,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Ready for allocations",
                                color = colors.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SafiPrimaryButton(
                            text = "Add Numbers",
                            onClick = { onNavigateTab(1) },
                            icon = Icons.Rounded.Add,
                            modifier = Modifier.weight(1f)
                        )
                        SafiSecondaryButton(
                            text = "Unlink",
                            onClick = { showUnlinkConfirm = true },
                            enabled = !busy,
                            accentColor = colors.danger
                        )
                    }
                } else {
                    Text(
                        text = "Connect your Lamix panel username to request and assign numbers automatically.",
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    SafiPrimaryButton(
                        text = "Link Panel Account",
                        onClick = { showLinkDialog = true },
                        icon = Icons.Rounded.Link,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            SafiCard(contentPadding = PaddingValues(16.dp)) {
                SafiSectionHeader(
                    title = "Recent OTP Activity",
                    badgeText = if (latestOtp != null) "LATEST" else null,
                    badgeColor = colors.emerald,
                    trailing = {
                        TextButton(onClick = { onNavigateTab(2) }) {
                            Text("View All", color = colors.cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )

                Spacer(Modifier.height(8.dp))

                if (latestOtp == null) {
                    Text(
                        text = "No recent OTP messages yet. Incoming SMS codes will appear here and trigger lock-screen alerts.",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                } else {
                    val otp = latestOtp!!
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.bgElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val copyVal = otp.otpCode.ifBlank { otp.messageText }
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                clipboard.setText(AnnotatedString(copyVal))
                                Toast.makeText(context, "Copied: $copyVal", Toast.LENGTH_SHORT).show()
                            }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${otp.sender} • ${otp.phoneNumber}",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (otp.otpCode.isNotBlank()) {
                                    Spacer(Modifier.width(8.dp))
                                    SafiStatusPill(text = otp.otpCode, accent = colors.emerald)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = otp.messageText,
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SafiSecondaryButton(
                    text = "Live OTPs",
                    onClick = { onNavigateTab(2) },
                    icon = Icons.Rounded.MarkEmailUnread,
                    accentColor = colors.cyan,
                    modifier = Modifier.weight(1f)
                )
                SafiSecondaryButton(
                    text = "History",
                    onClick = { onNavigateTab(3) },
                    icon = Icons.Rounded.History,
                    accentColor = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (me.isAdmin) {
            item {
                SafiSecondaryButton(
                    text = "Publish OTA App Update",
                    onClick = onOpenReleaseManager,
                    icon = Icons.Rounded.NewReleases,
                    accentColor = colors.gold,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Text(
                text = "GUJJAR BUSINESS Enterprise • v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                color = colors.textMuted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }

    if (showLinkDialog) {
        AlertDialog(
            onDismissRequest = { if (!busy) showLinkDialog = false },
            containerColor = colors.bgCard,
            title = { Text("Link Panel Username", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "Enter your exact Lamix panel username to verify and connect your account.",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = panelInput,
                        onValueChange = { panelInput = it },
                        label = { Text("Panel Username") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !busy && panelInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.emerald),
                    onClick = {
                        busy = true
                        scope.launch {
                            try {
                                api.linkPanel(LinkPanelRequest(panelInput.trim()))
                                onProfileUpdated(api.getMe())
                                showLinkDialog = false
                                panelInput = ""
                                Toast.makeText(context, "Panel linked successfully!", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_LONG).show()
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) {
                    Text(if (busy) "Verifying..." else "Verify & Link", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { showLinkDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    if (showUnlinkConfirm) {
        SafiConfirmDialog(
            title = "Unlink Panel Account?",
            message = "Disconnect ${me.panelUsername} from this profile? You can link it again later.",
            confirmText = "Unlink",
            isDestructive = true,
            loading = busy,
            onConfirm = {
                busy = true
                scope.launch {
                    try {
                        api.unlinkPanel()
                        onProfileUpdated(api.getMe())
                        showUnlinkConfirm = false
                        Toast.makeText(context, "Panel unlinked", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_LONG).show()
                    } finally {
                        busy = false
                    }
                }
            },
            onDismiss = { showUnlinkConfirm = false }
        )
    }
}

// ============================================================================
// TAB 2: ADD NUMBERS (FIXED ASSIGN PANEL + INDEPENDENT SCROLLABLE NUMBER LIST)
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddNumbersTab(
    me: MeResponse,
    api: SafiApi,
    onOrderSuccess: () -> Unit,
    onGoLink: () -> Unit
) {
    val colors = SafiThemeTokens.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current

    var allRanges by remember { mutableStateOf<List<RangeDto>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var loadingRanges by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var activePrefixesData by remember { mutableStateOf<PrefixesResponse?>(null) }
    var selectedPrefix by remember { mutableStateOf<PrefixDto?>(null) }
    var orderQty by remember { mutableIntStateOf(1) }
    var ordering by remember { mutableStateOf(false) }
    var loadingRangeId by remember { mutableStateOf<Int?>(null) }
    var lastAssignedResult by remember { mutableStateOf<AssignResponse?>(null) }

    fun loadRanges(force: Boolean = false) {
        loadingRanges = true
        loadError = null
        scope.launch {
            try {
                allRanges = api.getRanges(search = "", forceSync = force).ranges
            } catch (e: Exception) {
                loadError = ApiClient.parseError(e)
            } finally {
                loadingRanges = false
            }
        }
    }

    LaunchedEffect(Unit) { loadRanges(false) }

    val filteredRanges = remember(allRanges, searchQuery) {
        if (searchQuery.isBlank()) allRanges
        else allRanges.filter {
            it.name.contains(searchQuery.trim(), ignoreCase = true) ||
                it.prefix.contains(searchQuery.trim(), ignoreCase = true)
        }
    }

    if (me.panelUsername == null) {
        SafiEmptyState(
            title = "Panel Account Required",
            subtitle = "Connect your Lamix panel username first to browse ranges and allocate numbers.",
            icon = Icons.Rounded.LinkOff,
            actionText = "Go to Link Account",
            onAction = onGoLink
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SafiSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search country or dial prefix (e.g. 213)...",
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            FilledTonalIconButton(
                onClick = { loadRanges(true) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Sync Ranges", tint = colors.emerald)
            }
        }

        if (!loadError.isNullOrBlank()) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                SafiErrorBanner(message = loadError!!, onRetry = { loadRanges(false) })
            }
        }

        when {
            loadingRanges -> {
                SafiLoadingState(message = "Loading available ranges...")
            }
            filteredRanges.isEmpty() -> {
                SafiEmptyState(
                    title = "No Ranges Found",
                    subtitle = if (searchQuery.isNotBlank()) "No country or prefix matches \"$searchQuery\"." else "No active number ranges available right now.",
                    actionText = "Sync Ranges",
                    onAction = { loadRanges(true) }
                )
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredRanges, key = { it.id }) { rng ->
                        val isLoadingThis = loadingRangeId == rng.id
                        SafiCard(
                            contentPadding = PaddingValues(14.dp),
                            onClick = {
                                if (loadingRangeId != null) return@SafiCard
                                loadingRangeId = rng.id
                                scope.launch {
                                    try {
                                        val res = api.getRangePrefixes(rng.id)
                                        activePrefixesData = res
                                        selectedPrefix = res.prefixes.firstOrNull()
                                        orderQty = 1
                                    } catch (e: Exception) {
                                        Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_LONG).show()
                                    } finally {
                                        loadingRangeId = null
                                    }
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Text(countryFlagForPrefix(rng.prefix), fontSize = 24.sp)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = rng.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "+${rng.prefix}xxxx",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            color = colors.textSecondary
                                        )
                                    }
                                }

                                if (isLoadingThis) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.emerald
                                    )
                                } else {
                                    SafiStatusPill(
                                        text = "Avail: ${rng.available}",
                                        accent = colors.emerald
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            val progress = (rng.used24h.toFloat() / rng.limit24h.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val quotaExhausted = rng.used24h >= rng.limit24h
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("24h Quota Usage", fontSize = 11.sp, color = colors.textMuted)
                                Text(
                                    text = "${rng.used24h} / ${rng.limit24h}",
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (quotaExhausted) colors.danger else colors.cyan
                                )
                            }
                            Spacer(Modifier.height(5.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                color = if (quotaExhausted) colors.danger else colors.emerald,
                                trackColor = colors.bgElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            }
        }
    }

    if (activePrefixesData != null) {
        val data = activePrefixesData!!
        val maxCanOrder = selectedPrefix?.maxOrder ?: 0
        val safeOrderQty = if (maxCanOrder > 0) orderQty.coerceIn(1, maxCanOrder) else 1

        ModalBottomSheet(
            onDismissRequest = { if (!ordering) activePrefixesData = null },
            containerColor = colors.bgCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = data.range.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "24h Remaining Quota: ${data.range.remainingQuota} of ${data.range.limit24h}",
                                color = colors.cyan,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        SafiStatusPill(
                            text = "+${data.range.prefix}",
                            accent = colors.emerald
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Select Code / Sub-Prefix (${data.prefixes.size}):",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                }

                if (data.prefixes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        Text(
                            text = "No sub-prefixes currently have unassigned stock.",
                            color = colors.danger,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 2.dp,
                            bottom = 18.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(data.prefixes, key = { it.subPrefix }) { pfx ->
                            val isSel = selectedPrefix?.subPrefix == pfx.subPrefix
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSel) colors.emerald.copy(alpha = 0.14f) else colors.bgElevated,
                                border = BorderStroke(1.dp, if (isSel) colors.emerald else colors.borderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !ordering) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedPrefix = pfx
                                        orderQty = 1
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(if (isSel) colors.emerald else colors.textMuted.copy(alpha = 0.4f))
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "+${pfx.subPrefix}xxxx",
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        )
                                    }
                                    Text(
                                        text = "Available: ${pfx.available}",
                                        color = colors.emerald,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.borderSubtle)
                )

                Surface(
                    color = colors.bgCard,
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        if (maxCanOrder > 0) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                val presets = listOf(1, 5, 10, maxCanOrder)
                                    .distinct()
                                    .filter { it in 1..maxCanOrder }
                                presets.forEach { preset ->
                                    FilterChip(
                                        selected = safeOrderQty == preset,
                                        enabled = !ordering,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            orderQty = preset
                                        },
                                        label = {
                                            Text(
                                                text = if (preset == maxCanOrder && preset > 1) "Max ($preset)" else "$preset",
                                                fontSize = 12.sp,
                                                fontWeight = if (safeOrderQty == preset) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Quantity (Max $maxCanOrder)",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = colors.textPrimary
                                    )
                                    selectedPrefix?.let { pfx ->
                                        Text(
                                            text = "Prefix +${pfx.subPrefix}xxxx • Avail ${pfx.available}",
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    FilledTonalIconButton(
                                        onClick = {
                                            if (safeOrderQty > 1) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                orderQty = safeOrderQty - 1
                                            }
                                        },
                                        enabled = !ordering && safeOrderQty > 1
                                    ) { Icon(Icons.Rounded.Remove, contentDescription = "Decrease") }

                                    Text(
                                        text = safeOrderQty.toString(),
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp,
                                        color = colors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )

                                    FilledTonalIconButton(
                                        onClick = {
                                            if (safeOrderQty < maxCanOrder) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                orderQty = safeOrderQty + 1
                                            }
                                        },
                                        enabled = !ordering && safeOrderQty < maxCanOrder
                                    ) { Icon(Icons.Rounded.Add, contentDescription = "Increase") }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            SafiPrimaryButton(
                                text = "Assign $safeOrderQty Number(s) to Panel",
                                enabled = !ordering && selectedPrefix != null,
                                loading = ordering,
                                icon = Icons.Rounded.CheckCircle,
                                onClick = {
                                    if (ordering) return@SafiPrimaryButton
                                    val pfx = selectedPrefix ?: return@SafiPrimaryButton
                                    val finalQty = safeOrderQty.coerceIn(1, pfx.maxOrder.coerceAtLeast(1))
                                    ordering = true
                                    scope.launch {
                                        try {
                                            val res = api.assignNumbers(
                                                AssignRequest(data.range.id, pfx.subPrefix, finalQty)
                                            )
                                            lastAssignedResult = res
                                            activePrefixesData = null
                                            onOrderSuccess()
                                            loadRanges(false)
                                        } catch (e: Exception) {
                                            Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_LONG).show()
                                        } finally {
                                            ordering = false
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text(
                                text = "24-hour quota limit reached or no numbers available for this prefix.",
                                color = colors.danger,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (lastAssignedResult != null) {
        val res = lastAssignedResult!!
        AlertDialog(
            onDismissRequest = { lastAssignedResult = null },
            containerColor = colors.bgCard,
            title = {
                Text(
                    text = "Assigned ${res.numbers.size} Number(s)",
                    color = colors.emerald,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text("Panel: ${res.panelUsername} • ${res.rangeName}", fontSize = 12.sp, color = colors.textSecondary)
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = colors.bgElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(12.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            res.numbers.forEach { num ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            clipboard.setText(AnnotatedString(num))
                                            Toast.makeText(context, "Copied $num", Toast.LENGTH_SHORT).show()
                                        }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = num,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 14.sp,
                                        color = colors.textPrimary
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = colors.emerald),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        clipboard.setText(AnnotatedString(res.numbers.joinToString("\n")))
                        Toast.makeText(context, "Copied all ${res.numbers.size} numbers!", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy All", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { lastAssignedResult = null }) {
                    Text("Done", color = colors.textSecondary)
                }
            }
        )
    }
}

// ============================================================================
// TAB 3: LIVE OTP STREAM DASHBOARD
// ============================================================================

@Suppress("DEPRECATION")
@Composable
private fun LiveOtpsTab(api: SafiApi) {
    val colors = SafiThemeTokens.colors
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var otps by remember { mutableStateOf<List<OtpMessageDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var copiedOtpId by remember { mutableStateOf<Int?>(null) }

    fun fetchOtps() {
        scope.launch {
            try {
                otps = api.getOtps().otps.distinctBy { it.id }
            } catch (_: Exception) {
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        fetchOtps()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                fetchOtps()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(context) {
        val gson = Gson()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    OtpListenerService.ACTION_NEW_OTP -> {
                        val raw = intent.getStringExtra(OtpListenerService.EXTRA_OTP_JSON) ?: return
                        try {
                            val incoming = gson.fromJson(raw, OtpMessageDto::class.java)
                            if (otps.none { it.id == incoming.id }) {
                                otps = (listOf(incoming) + otps).distinctBy { it.id }
                            }
                            loading = false
                        } catch (_: Exception) {
                        }
                    }
                    OtpListenerService.ACTION_SSE_CONNECTED -> {
                        fetchOtps()
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(OtpListenerService.ACTION_NEW_OTP)
            addAction(OtpListenerService.ACTION_SSE_CONNECTED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(colors.emerald)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "LIVE OTP STREAM",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.emerald,
                    letterSpacing = 0.8.sp
                )
            }
            IconButton(onClick = {
                fetchOtps()
                Toast.makeText(context, "Refreshing OTPs...", Toast.LENGTH_SHORT).show()
            }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh OTPs", tint = colors.textSecondary)
            }
        }

        when {
            loading -> {
                SafiLoadingState(message = "Connecting to live OTP feed...")
            }
            otps.isEmpty() -> {
                SafiEmptyState(
                    title = "Waiting for Incoming OTPs",
                    subtitle = "Assign numbers to your panel and send an SMS. Incoming codes appear here automatically.",
                    icon = Icons.Rounded.MarkEmailRead,
                    actionText = "Refresh Feed",
                    onAction = { fetchOtps() }
                )
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(otps, key = { it.id }) { item ->
                        val isLatest = otps.firstOrNull()?.id == item.id
                        val isCopied = copiedOtpId == item.id
                        SafiCard(
                            borderColor = if (isLatest) colors.emerald.copy(alpha = 0.55f) else colors.borderSubtle,
                            contentPadding = PaddingValues(14.dp),
                            onClick = {
                                val copyVal = item.otpCode.ifBlank { item.messageText }
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                clipboard.setText(AnnotatedString(copyVal))
                                copiedOtpId = item.id
                                Toast.makeText(context, "Copied: $copyVal", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.sender,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.cyan,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isLatest) {
                                        Spacer(Modifier.width(8.dp))
                                        SafiStatusPill(text = "NEW", accent = colors.emerald)
                                    }
                                }
                                if (item.receivedAt.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccessTime,
                                            contentDescription = null,
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = item.receivedAt,
                                            fontSize = 10.sp,
                                            color = colors.textMuted
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.phoneNumber,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    fontSize = 13.sp
                                )

                                if (item.otpCode.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.emerald.copy(alpha = 0.15f),
                                        border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.4f))
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = item.otpCode,
                                                color = colors.emerald,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.sp
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Icon(
                                                imageVector = if (isCopied) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy OTP",
                                                tint = colors.emerald,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = item.messageText,
                                color = colors.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// TAB 4: ALLOCATION HISTORY (SELECT TO DELETE, DELETE ALL & UNASSIGN)
// ============================================================================

@Composable
private fun AllocationsHistoryTab(
    api: SafiApi,
    onUnassignSuccess: () -> Unit
) {
    val colors = SafiThemeTokens.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current

    var items by remember { mutableStateOf<List<AllocationDto>>(emptyList()) }
    var statusFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Active, 2 = Removed
    var loading by remember { mutableStateOf(true) }

    var unassignTarget by remember { mutableStateOf<AllocationDto?>(null) }
    var unassigning by remember { mutableStateOf(false) }

    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var confirmDeleteMode by remember { mutableStateOf<String?>(null) } // "selected" or "all"
    var deletingHistory by remember { mutableStateOf(false) }

    fun load() {
        loading = true
        scope.launch {
            try {
                items = api.getAllocations().allocations
                selectedIds = selectedIds.intersect(items.map { it.id }.toSet())
                if (items.isEmpty()) selectionMode = false
            } catch (_: Exception) {
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    val filtered = remember(items, statusFilter) {
        when (statusFilter) {
            1 -> items.filter { it.status == "active" }
            2 -> items.filter { it.status != "active" }
            else -> items
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val activeCnt = items.count { it.status == "active" }
            val removedCnt = items.count { it.status != "active" }
            FilterChip(
                selected = statusFilter == 0,
                onClick = { statusFilter = 0 },
                label = { Text("All (${items.size})", fontSize = 12.sp) }
            )
            FilterChip(
                selected = statusFilter == 1,
                onClick = { statusFilter = 1 },
                label = { Text("Active ($activeCnt)", fontSize = 12.sp) }
            )
            FilterChip(
                selected = statusFilter == 2,
                onClick = { statusFilter = 2 },
                label = { Text("Removed ($removedCnt)", fontSize = 12.sp) }
            )
        }

        if (items.isNotEmpty()) {
            SafiCard(
                borderColor = colors.danger.copy(alpha = 0.35f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = selectionMode,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectionMode = !selectionMode
                                selectedIds = emptySet()
                            },
                            label = {
                                Text(
                                    text = if (selectionMode) "Cancel" else "Select",
                                    fontSize = 12.sp
                                )
                            }
                        )
                        if (selectionMode && filtered.isNotEmpty()) {
                            Spacer(Modifier.width(4.dp))
                            TextButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val visibleIds = filtered.map { it.id }.toSet()
                                    selectedIds = if (selectedIds.containsAll(visibleIds)) {
                                        selectedIds - visibleIds
                                    } else {
                                        selectedIds + visibleIds
                                    }
                                }
                            ) {
                                Text(
                                    text = if (filtered.isNotEmpty() && selectedIds.containsAll(filtered.map { it.id })) {
                                        "Unselect All"
                                    } else {
                                        "Select All (${filtered.size})"
                                    },
                                    color = colors.cyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (selectionMode && selectedIds.isNotEmpty()) {
                        Button(
                            colors = ButtonDefaults.buttonColors(containerColor = colors.danger),
                            shape = RoundedCornerShape(10.dp),
                            onClick = { confirmDeleteMode = "selected" }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete (${selectedIds.size})", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else if (!selectionMode) {
                        Button(
                            colors = ButtonDefaults.buttonColors(containerColor = colors.danger),
                            shape = RoundedCornerShape(10.dp),
                            onClick = { confirmDeleteMode = "all" }
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete All", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        when {
            loading -> {
                SafiLoadingState(message = "Loading allocation history...")
            }
            filtered.isEmpty() -> {
                SafiEmptyState(
                    title = "No Allocations Found",
                    subtitle = "Your assigned number batches and history will appear here.",
                    icon = Icons.Rounded.History,
                    actionText = "Refresh",
                    onAction = { load() }
                )
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { it.id }) { alloc ->
                        val isActive = alloc.status == "active"
                        val isChecked = selectedIds.contains(alloc.id)

                        SafiCard(
                            borderColor = if (isChecked) colors.danger else colors.borderSubtle,
                            backgroundColor = if (isChecked) colors.danger.copy(alpha = 0.08f) else colors.bgCard,
                            contentPadding = PaddingValues(14.dp),
                            onClick = if (selectionMode) {
                                {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedIds = if (isChecked) selectedIds - alloc.id else selectedIds + alloc.id
                                }
                            } else null
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    if (selectionMode) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { checked ->
                                                selectedIds = if (checked) selectedIds + alloc.id else selectedIds - alloc.id
                                            }
                                        )
                                    }
                                    Text(
                                        text = alloc.rangeName,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SafiStatusPill(
                                        text = if (isActive) "ACTIVE" else "REMOVED",
                                        accent = if (isActive) colors.emerald else colors.textMuted
                                    )
                                    if (!selectionMode) {
                                        IconButton(
                                            onClick = {
                                                selectedIds = setOf(alloc.id)
                                                confirmDeleteMode = "selected"
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete History Item",
                                                tint = colors.danger,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Panel: ${alloc.panelUsername} • ${alloc.createdAt}",
                                fontSize = 11.sp,
                                color = colors.textSecondary
                            )

                            Spacer(Modifier.height(10.dp))

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.bgElevated,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    alloc.numbers.forEach { num ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(enabled = !selectionMode) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    clipboard.setText(AnnotatedString(num))
                                                    Toast.makeText(context, "Copied $num", Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = num,
                                                fontFamily = FontFamily.Monospace,
                                                color = colors.textPrimary,
                                                fontSize = 13.sp
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (isActive && !selectionMode) {
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SafiSecondaryButton(
                                        text = "Copy All",
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            clipboard.setText(AnnotatedString(alloc.numbers.joinToString("\n")))
                                            Toast.makeText(context, "Copied ${alloc.numbers.size} numbers", Toast.LENGTH_SHORT).show()
                                        },
                                        icon = Icons.Rounded.ContentCopy,
                                        accentColor = colors.cyan,
                                        modifier = Modifier.weight(1f)
                                    )
                                    SafiSecondaryButton(
                                        text = "Remove +${alloc.rangePrefix}",
                                        onClick = { unassignTarget = alloc },
                                        accentColor = colors.danger,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (unassignTarget != null) {
        val target = unassignTarget!!
        SafiConfirmDialog(
            title = "Unassign ${target.quantity} Number(s)?",
            message = "Remove these ${target.rangeName} numbers from ${target.panelUsername} and return them to the pool? (Your 24h quota usage will remain unchanged.)",
            confirmText = "Remove Numbers",
            isDestructive = true,
            loading = unassigning,
            onConfirm = {
                unassigning = true
                scope.launch {
                    try {
                        api.unassignNumbers(UnassignRequest(target.id))
                        unassignTarget = null
                        onUnassignSuccess()
                        load()
                        Toast.makeText(context, "Numbers removed from panel", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_LONG).show()
                    } finally {
                        unassigning = false
                    }
                }
            },
            onDismiss = { unassignTarget = null }
        )
    }

    if (confirmDeleteMode != null) {
        val isDeleteAll = confirmDeleteMode == "all"
        SafiConfirmDialog(
            title = if (isDeleteAll) "Delete All History?" else "Delete ${selectedIds.size} History Item(s)?",
            message = if (isDeleteAll) {
                "Clear all ${items.size} history record(s)? Any active numbers will be returned to your panel, and your 24h range quota will remain unchanged."
            } else {
                "Delete ${selectedIds.size} selected history record(s)? Any active numbers in this selection will be returned to your panel, and your 24h range quota will remain unchanged."
            },
            confirmText = if (isDeleteAll) "Delete All" else "Delete (${selectedIds.size})",
            isDestructive = true,
            loading = deletingHistory,
            onConfirm = {
                deletingHistory = true
                scope.launch {
                    try {
                        val req = if (isDeleteAll) {
                            DeleteAllocationsRequest(deleteAll = true)
                        } else {
                            DeleteAllocationsRequest(allocationIds = selectedIds.toList(), deleteAll = false)
                        }
                        val res = api.deleteAllocations(req)
                        confirmDeleteMode = null
                        selectionMode = false
                        selectedIds = emptySet()
                        onUnassignSuccess()
                        load()
                        Toast.makeText(context, "Deleted ${res.deletedCount} history item(s)", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_LONG).show()
                    } finally {
                        deletingHistory = false
                    }
                }
            },
            onDismiss = {
                confirmDeleteMode = null
                if (!selectionMode) selectedIds = emptySet()
            }
        )
    }
}

// ============================================================================
// TAB 5: INVENTORY CATALOG
// ============================================================================

@Composable
private fun InventoryCatalogTab(api: SafiApi) {
    val colors = SafiThemeTokens.colors
    val scope = rememberCoroutineScope()

    var items by remember { mutableStateOf<List<InventoryItemDto>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }

    fun load() {
        loading = true
        scope.launch {
            try {
                items = api.getInventory().items
            } catch (_: Exception) {
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    val filtered = remember(items, search) {
        if (search.isBlank()) items
        else items.filter { it.name.contains(search.trim(), ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SafiSearchField(
            query = search,
            onQueryChange = { search = it },
            placeholder = "Search catalog items...",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )

        when {
            loading -> {
                SafiLoadingState(message = "Loading catalog...")
            }
            filtered.isEmpty() -> {
                SafiEmptyState(
                    title = "No Catalog Items",
                    subtitle = if (search.isNotBlank()) "No items match \"$search\"." else "No inventory items published yet.",
                    icon = Icons.Rounded.Inventory2,
                    actionText = "Refresh",
                    onAction = { load() }
                )
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        val inStock = item.quantity > 0
                        SafiCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = colors.textPrimary
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    SafiStatusPill(
                                        text = if (inStock) "STOCK: ${item.quantity}" else "OUT OF STOCK",
                                        accent = if (inStock) colors.cyan else colors.danger
                                    )
                                }
                                Text(
                                    text = "PKR ${item.price}",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = colors.emerald
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// BACKWARD-COMPATIBLE STAT TILE
// ============================================================================

@Composable
fun StatTile(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    SafiStatCard(
        title = title,
        value = value,
        accent = accent,
        modifier = modifier,
        onClick = onClick
    )
}

// ============================================================================
// ADMIN OTA RELEASE PUBLISHER BOTTOM SHEET (WITH DIRECT ENZONIC APK UPLOAD)
// ============================================================================

private fun queryDisplayName(context: Context, uri: Uri): String {
    var result = "SAFI-Business-update.apk"
    try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0 && cursor.moveToFirst()) {
                val found = cursor.getString(nameIdx)
                if (!found.isNullOrBlank()) result = found
            }
        }
    } catch (_: Exception) {
    }
    return if (result.endsWith(".apk", ignoreCase = true)) result else "$result.apk"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminOtaPublisherSheet(
    api: SafiApi,
    onDismiss: () -> Unit
) {
    val colors = SafiThemeTokens.colors
    var vCodeInput by remember { mutableStateOf(BuildConfig.VERSION_CODE.toString()) }
    var vNameInput by remember { mutableStateOf(BuildConfig.VERSION_NAME) }
    var serverLiveLabel by remember { mutableStateOf("Checking...") }
    var releaseDateInput by remember { mutableStateOf("") }
    var apkUrlInput by remember { mutableStateOf("") }
    var uploadedFileSize by remember { mutableLongStateOf(0L) }
    var uploadedSha256 by remember { mutableStateOf("") }
    var summaryNotesInput by remember { mutableStateOf("Enterprise Light/Dark UI, Master Admin Control Center, and performance upgrades.") }
    var newFeaturesInput by remember { mutableStateOf("• Adaptive Light & Dark Theme Toggle\n• Redesigned Client & Master Admin Dashboards") }
    var improvementsInput by remember { mutableStateOf("• Instant push-driven OTP updates\n• Enhanced device responsiveness") }
    var bugFixesInput by remember { mutableStateOf("• Stability & session persistence improvements") }
    var forceUpdate by remember { mutableStateOf(false) }
    var uploadingApk by remember { mutableStateOf(false) }
    var publishing by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val displayName = queryDisplayName(context, uri)
        uploadingApk = true
        scope.launch {
            try {
                val reqBody = ApiClient.uriToRequestBody(context, uri)
                val uploaded = api.uploadAdminApk(filename = displayName, body = reqBody)
                apkUrlInput = uploaded.apkUrl
                uploadedFileSize = uploaded.fileSize
                uploadedSha256 = uploaded.sha256Checksum
                val mb = String.format(Locale.US, "%.2f MB", uploaded.fileSize / (1024f * 1024f))
                Toast.makeText(context, "Uploaded ${uploaded.filename} ($mb) to Enzonic!", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_LONG).show()
            } finally {
                uploadingApk = false
            }
        }
    }

    LaunchedEffect(Unit) {
        try {
            val ver = api.getAppVersion()
            serverLiveLabel = "v${ver.versionName} (Build ${ver.versionCode})"
            if (ver.apkUrl.isNotBlank()) {
                apkUrlInput = ver.apkUrl
            }
            uploadedFileSize = ver.fileSize
            uploadedSha256 = ver.sha256Checksum
            if (ver.releaseDate.isNotBlank()) releaseDateInput = ver.releaseDate
            if (ver.releaseNotes.isNotBlank()) summaryNotesInput = ver.releaseNotes
            if (ver.newFeatures.isNotBlank()) newFeaturesInput = ver.newFeatures
            if (ver.improvements.isNotBlank()) improvementsInput = ver.improvements
            if (ver.bugFixes.isNotBlank()) bugFixesInput = ver.bugFixes
            forceUpdate = ver.forceUpdate
        } catch (_: Exception) {
            serverLiveLabel = "Offline"
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!publishing && !uploadingApk) onDismiss() },
        containerColor = colors.bgCard
    ) {
        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("Enterprise OTA Release Publisher", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = colors.gold)
                Text(
                    "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Server Live: $serverLiveLabel",
                    fontSize = 11.sp,
                    color = colors.cyan
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = vCodeInput,
                        onValueChange = { vCodeInput = it },
                        label = { Text("Build Code", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = vNameInput,
                        onValueChange = { vNameInput = it },
                        label = { Text("Version Name", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                SafiSecondaryButton(
                    text = if (uploadingApk) "Uploading APK to Enzonic Server..." else "Select & Upload .apk from Phone",
                    onClick = {
                        apkPickerLauncher.launch(
                            arrayOf(
                                "application/vnd.android.package-archive",
                                "application/octet-stream",
                                "*/*"
                            )
                        )
                    },
                    enabled = !uploadingApk && !publishing,
                    icon = Icons.Rounded.CloudUpload,
                    accentColor = colors.cyan,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = apkUrlInput,
                    onValueChange = {
                        apkUrlInput = it
                        uploadedFileSize = 0L
                        uploadedSha256 = ""
                    },
                    label = { Text("Direct Signed APK Download URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (uploadedFileSize > 0L) {
                    val mb = String.format(Locale.US, "%.2f MB", uploadedFileSize / (1024f * 1024f))
                    Text(
                        text = "Hosted on Enzonic • Size: $mb • SHA-256 Verified",
                        fontSize = 11.sp,
                        color = colors.emerald,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = releaseDateInput,
                    onValueChange = { releaseDateInput = it },
                    label = { Text("Release Date (blank = Today)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = summaryNotesInput,
                    onValueChange = { summaryNotesInput = it },
                    label = { Text("Release Summary") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = newFeaturesInput,
                    onValueChange = { newFeaturesInput = it },
                    label = { Text("New Features") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = improvementsInput,
                    onValueChange = { improvementsInput = it },
                    label = { Text("Improvements") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = bugFixesInput,
                    onValueChange = { bugFixesInput = it },
                    label = { Text("Bug Fixes") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mandatory Update (Force)", color = colors.textPrimary, fontSize = 13.sp)
                    Switch(checked = forceUpdate, onCheckedChange = { forceUpdate = it })
                }
            }
            item {
                SafiPrimaryButton(
                    text = "Publish Update to All Users",
                    enabled = apkUrlInput.isNotBlank() && !uploadingApk,
                    loading = publishing,
                    containerColor = colors.emerald,
                    onClick = {
                        val codeInt = vCodeInput.trim().toIntOrNull()
                        if (codeInt == null || codeInt < 1) {
                            Toast.makeText(context, "Invalid build code", Toast.LENGTH_SHORT).show()
                            return@SafiPrimaryButton
                        }
                        publishing = true
                        scope.launch {
                            try {
                                val res = api.publishAppUpdate(
                                    PublishUpdateRequest(
                                        versionCode = codeInt,
                                        versionName = vNameInput.trim(),
                                        releaseDate = releaseDateInput.trim(),
                                        apkUrl = apkUrlInput.trim(),
                                        releaseNotes = summaryNotesInput.trim(),
                                        newFeatures = newFeaturesInput.trim(),
                                        improvements = improvementsInput.trim(),
                                        bugFixes = bugFixesInput.trim(),
                                        forceUpdate = forceUpdate,
                                        fileSize = uploadedFileSize,
                                        sha256Checksum = uploadedSha256
                                    )
                                )
                                Toast.makeText(context, "Release v${res.versionName} Published!", Toast.LENGTH_LONG).show()
                                onDismiss()
                            } catch (e: Exception) {
                                Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_LONG).show()
                            } finally {
                                publishing = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
