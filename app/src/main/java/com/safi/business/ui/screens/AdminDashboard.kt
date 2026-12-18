package com.safi.business.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.AssignmentReturn
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.gson.Gson
import com.safi.business.BuildConfig
import com.safi.business.data.ActiveSummaryResponse
import com.safi.business.data.AdminAddInventoryRequest
import com.safi.business.data.AdminClientDto
import com.safi.business.data.AdminDecisionRequest
import com.safi.business.data.AdminDeleteUsersRequest
import com.safi.business.data.AdminFlexibleReturnNumbersRequest
import com.safi.business.data.AdminOverviewResponse
import com.safi.business.data.AdminPanelLinkDecisionRequest
import com.safi.business.data.AdminSetLimitRequest
import com.safi.business.data.ApiClient
import com.safi.business.data.AppVersionResponse
import com.safi.business.data.InventoryItemDto
import com.safi.business.data.OtpMessageDto
import com.safi.business.data.PanelLinkRequestDto
import com.safi.business.data.PublishUpdateRequest
import com.safi.business.data.SafiApi
import com.safi.business.data.SessionManager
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboard(
    session: SessionManager,
    onLogout: () -> Unit
) {
    val colors = SafiThemeTokens.colors
    var selectedTab by remember { mutableIntStateOf(0) }
    var usersInitialFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Pending, 2=Approved, 3=Suspended
    var showOtaSheet by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var roleVerified by remember { mutableStateOf(false) }

    val api = remember(session.baseUrl, session.token) { ApiClient.build(session) }
    val context = LocalContext.current

    // Verify admin authority with backend on entry; start live OTP listener
    LaunchedEffect(session.token, session.baseUrl) {
        if (session.token.isNullOrBlank()) {
            onLogout()
            return@LaunchedEffect
        }
        try {
            val me = api.getMe()
            if (!me.isAdmin) {
                Toast.makeText(context, "Unauthorized: Admin privileges required", Toast.LENGTH_SHORT).show()
                onLogout()
            } else {
                roleVerified = true
                OtpListenerService.start(context)
            }
        } catch (_: Exception) {
            roleVerified = true
            OtpListenerService.start(context)
        }
    }

    if (!roleVerified) {
        Surface(modifier = Modifier.fillMaxSize(), color = colors.bgCanvas) {
            SafiLoadingState(message = "Verifying Master Admin session...", accent = colors.gold)
        }
        return
    }

    Scaffold(
        containerColor = colors.bgCanvas,
        topBar = {
            SafiTopBar(
                title = "GUJJAR MASTER ADMIN",
                subtitle = "Enterprise Control • v${BuildConfig.VERSION_NAME}",
                subtitleColor = colors.gold,
                indicatorColor = colors.gold,
                showThemeToggle = true,
                actions = {
                    IconButton(onClick = { showOtaSheet = true }) {
                        Icon(
                            imageVector = Icons.Rounded.NewReleases,
                            contentDescription = "OTA Release Publisher",
                            tint = colors.gold
                        )
                    }
                    IconButton(onClick = {
                        refreshTrigger++
                        Toast.makeText(context, "Refreshing control center...", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = "Refresh",
                            tint = colors.textSecondary
                        )
                    }
                    IconButton(onClick = { showExitConfirm = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Logout,
                            contentDescription = "Exit Admin",
                            tint = colors.danger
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
                    Triple("OTPs", Icons.Rounded.MarkEmailRead, 6),
                    Triple("Users", Icons.Rounded.Group, 1),
                    Triple("Links", Icons.Rounded.AddLink, 2),
                    Triple("Active", Icons.Rounded.VerifiedUser, 3),
                    Triple("Trash", Icons.Rounded.DeleteOutline, 4),
                    Triple("Catalog", Icons.Rounded.Inventory2, 5)
                )
                val navColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.emerald,
                    selectedTextColor = colors.emerald,
                    indicatorColor = colors.emerald.copy(alpha = 0.15f),
                    unselectedIconColor = colors.textSecondary,
                    unselectedTextColor = colors.textSecondary
                )
                navItems.forEach { (label, icon, idx) ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = {
                            if (idx == 1) usersInitialFilter = 0
                            selectedTab = idx
                        },
                        icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(19.dp)) },
                        label = { Text(label, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                label = "admin_tab_transition"
            ) { tab ->
                when (tab) {
                    0 -> AdminOverviewTab(
                        api = api,
                        session = session,
                        refreshKey = refreshTrigger,
                        onOpenUsersWithFilter = { filterIdx ->
                            usersInitialFilter = filterIdx
                            selectedTab = 1
                        },
                        onNavigateTab = { selectedTab = it },
                        onOpenOtaPublisher = { showOtaSheet = true }
                    )
                    1 -> AdminUsersManagementTab(
                        api = api,
                        initialFilter = usersInitialFilter,
                        refreshKey = refreshTrigger
                    )
                    2 -> AdminPanelLinksTab(
                        api = api,
                        refreshKey = refreshTrigger
                    )
                    3 -> AdminActiveNumbersTab(
                        api = api,
                        refreshKey = refreshTrigger
                    )
                    4 -> AdminTrashClientsTab(
                        api = api,
                        refreshKey = refreshTrigger
                    )
                    5 -> AdminCatalogManagerTab(
                        api = api,
                        refreshKey = refreshTrigger
                    )
                    6 -> AdminAllOtpsTab(
                        api = api,
                        refreshKey = refreshTrigger
                    )
                }
            }
        }
    }

    if (showOtaSheet) {
        AdminOtaReleaseSheet(
            api = api,
            onDismiss = { showOtaSheet = false }
        )
    }

    if (showExitConfirm) {
        SafiConfirmDialog(
            title = "Exit Master Admin?",
            message = "Confirm whether you want to exit or sign out of the Master Admin session.",
            confirmText = "Confirm",
            isDestructive = true,
            onConfirm = {
                showExitConfirm = false
                onLogout()
            },
            onDismiss = { showExitConfirm = false }
        )
    }
}

// ============================================================================
// DEDICATED TAB: ALL CLIENTS LIVE OTPs (GLOBAL MONITOR)
// ============================================================================

@Composable
private fun AdminAllOtpsTab(
    api: SafiApi,
    refreshKey: Int
) {
    val colors = SafiThemeTokens.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val gson = remember { Gson() }

    var otps by remember { mutableStateOf<List<OtpMessageDto>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun load() {
        loading = otps.isEmpty()
        errorMessage = null
        scope.launch {
            try {
                otps = api.getOtps().otps.distinctBy { it.id }
            } catch (e: Exception) {
                errorMessage = ApiClient.parseError(e)
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(refreshKey) { load() }

    // Real-time SSE broadcast listener so every new OTP appears immediately
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val raw = intent?.getStringExtra(OtpListenerService.EXTRA_OTP_JSON) ?: return
                try {
                    val incoming = gson.fromJson(raw, OtpMessageDto::class.java)
                    if (otps.none { it.id == incoming.id }) {
                        otps = listOf(incoming) + otps
                    }
                } catch (_: Exception) {
                }
            }
        }
        val filter = IntentFilter(OtpListenerService.ACTION_NEW_OTP)
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }

    val filtered = remember(otps, search) {
        if (search.isBlank()) otps
        else {
            val q = search.trim()
            otps.filter {
                it.phoneNumber.contains(q, ignoreCase = true) ||
                    it.sender.contains(q, ignoreCase = true) ||
                    it.otpCode.contains(q, ignoreCase = true) ||
                    it.messageText.contains(q, ignoreCase = true)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ALL CLIENTS LIVE OTPs (${otps.size})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.emerald,
                letterSpacing = 0.8.sp
            )
            IconButton(onClick = { load() }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh OTPs", tint = colors.textSecondary)
            }
        }

        SafiSearchField(
            query = search,
            onQueryChange = { search = it },
            placeholder = "Search number, sender, code or message...",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        if (!errorMessage.isNullOrBlank()) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                SafiErrorBanner(message = errorMessage!!, onRetry = { load() })
            }
        }

        when {
            loading -> {
                SafiLoadingState(message = "Loading all client OTPs...", accent = colors.emerald)
            }
            filtered.isEmpty() -> {
                SafiEmptyState(
                    title = "No OTPs Yet",
                    subtitle = "Incoming OTPs across all registered client panels will appear here instantly.",
                    icon = Icons.Rounded.MarkEmailRead,
                    actionText = "Refresh OTPs",
                    onAction = { load() }
                )
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        SafiCard(
                            contentPadding = PaddingValues(14.dp),
                            onClick = {
                                val copyVal = item.otpCode.ifBlank { item.messageText }
                                clipboard.setText(AnnotatedString(copyVal))
                                Toast.makeText(context, "Copied: $copyVal", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.sender} • ${item.phoneNumber}",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.cyan,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.otpCode.isNotBlank()) {
                                    Spacer(Modifier.width(8.dp))
                                    SafiStatusPill(text = item.otpCode, accent = colors.emerald)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = item.messageText,
                                color = colors.textPrimary,
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.receivedAt,
                                    color = colors.textMuted,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy",
                                        tint = colors.emerald,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Tap to copy",
                                        color = colors.emerald,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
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

// ============================================================================
// TAB 1: ENTERPRISE OVERVIEW & SYSTEM HEALTH
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminOverviewTab(
    api: SafiApi,
    session: SessionManager,
    refreshKey: Int,
    onOpenUsersWithFilter: (Int) -> Unit,
    onNavigateTab: (Int) -> Unit,
    onOpenOtaPublisher: () -> Unit
) {
    val colors = SafiThemeTokens.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var overview by remember { mutableStateOf<AdminOverviewResponse?>(null) }
    var serverVersion by remember { mutableStateOf<AppVersionResponse?>(null) }
    var recentOtps by remember { mutableStateOf<List<OtpMessageDto>>(emptyList()) }
    var catalogCount by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var syncing by remember { mutableStateOf(false) }

    var showGlobalReturnSheet by remember { mutableStateOf(false) }
    var globalReturnMode by remember { mutableIntStateOf(0) }
    var globalSummary by remember { mutableStateOf<ActiveSummaryResponse?>(null) }
    var globalSelectedRangeId by remember { mutableStateOf<Int?>(null) }
    var confirmGlobalReturn by remember { mutableStateOf(false) }
    var returningAllGlobal by remember { mutableStateOf(false) }

    var gatewayUrlInput by remember { mutableStateOf(session.baseUrl) }
    var showGatewayConfirm by remember { mutableStateOf(false) }

    fun loadDashboard() {
        loading = overview == null
        errorMessage = null
        scope.launch {
            try {
                overview = api.getAdminOverview()
                try {
                    serverVersion = api.getAppVersion()
                } catch (_: Exception) {
                }
                try {
                    recentOtps = api.getOtps().otps.take(5)
                } catch (_: Exception) {
                }
                try {
                    catalogCount = api.getInventory().items.size
                } catch (_: Exception) {
                }
            } catch (e: Exception) {
                errorMessage = ApiClient.parseError(e)
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(refreshKey) { loadDashboard() }

    if (loading && overview == null) {
        SafiLoadingState(message = "Loading enterprise telemetry...", accent = colors.gold)
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!errorMessage.isNullOrBlank()) {
            item {
                SafiErrorBanner(message = errorMessage!!, onRetry = { loadDashboard() })
            }
        }

        item {
            SafiCard(
                borderColor = colors.gold.copy(alpha = 0.42f),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lamix SMS & System Core",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Term: ${overview?.payoutTerm ?: "7/1"}  •  Rate: ${overview?.payoutRate ?: "0.00"}",
                            color = colors.cyan,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                    }
                    SafiStatusPill(
                        text = if (overview != null) "BACKEND ONLINE" else "DEGRADED",
                        accent = if (overview != null) colors.emerald else colors.danger
                    )
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.bgElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Live OTA Release",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                        Text(
                            text = "v${serverVersion?.versionName ?: BuildConfig.VERSION_NAME} (Build ${serverVersion?.versionCode ?: BuildConfig.VERSION_CODE})",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = colors.gold
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                SafiPrimaryButton(
                    text = "Sync Ranges & Numbers Now",
                    loading = syncing,
                    icon = Icons.Rounded.Sync,
                    containerColor = colors.gold,
                    contentColor = Color(0xFF140D02),
                    onClick = {
                        syncing = true
                        scope.launch {
                            try {
                                val res = api.syncLamixApi()
                                Toast.makeText(
                                    context,
                                    "Synced ${res.activeRanges} ranges (${res.numbersCached} nums)",
                                    Toast.LENGTH_LONG
                                ).show()
                                loadDashboard()
                            } catch (e: Exception) {
                                Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_LONG).show()
                            } finally {
                                syncing = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SafiSecondaryButton(
                        text = "OTA Release",
                        icon = Icons.Rounded.NewReleases,
                        accentColor = colors.gold,
                        onClick = onOpenOtaPublisher,
                        modifier = Modifier.weight(1f)
                    )
                    if ((overview?.assignedNumbers ?: 0) > 0) {
                        SafiSecondaryButton(
                            text = "Return (${overview?.assignedNumbers ?: 0})",
                            icon = Icons.Rounded.AssignmentReturn,
                            accentColor = colors.danger,
                            onClick = {
                                scope.launch {
                                    try {
                                        val res = api.getAdminActiveSummary(userId = null)
                                        globalSummary = res
                                        globalSelectedRangeId = res.ranges.firstOrNull()?.rangeId
                                        globalReturnMode = 0
                                        showGlobalReturnSheet = true
                                    } catch (e: Exception) {
                                        Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (overview != null) {
            val o = overview!!
            val totalUsers = o.pendingClients + o.approvedClients + o.suspendedClients

            item {
                SafiSectionHeader(
                    title = "Platform Metrics",
                    badgeText = "LIVE",
                    badgeColor = colors.emerald
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SafiStatCard(
                        title = "TOTAL USERS",
                        value = totalUsers.toString(),
                        accent = colors.cyan,
                        icon = Icons.Rounded.Group,
                        subtitle = "All registered accounts",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenUsersWithFilter(0) }
                    )
                    SafiStatCard(
                        title = "APPROVED USERS",
                        value = o.approvedClients.toString(),
                        accent = colors.emerald,
                        icon = Icons.Rounded.CheckCircle,
                        subtitle = "Active clients",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenUsersWithFilter(2) }
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SafiStatCard(
                        title = "PENDING USERS",
                        value = o.pendingClients.toString(),
                        accent = colors.gold,
                        icon = Icons.Rounded.HourglassTop,
                        subtitle = "Awaiting approval",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenUsersWithFilter(1) }
                    )
                    SafiStatCard(
                        title = "SUSPENDED",
                        value = o.suspendedClients.toString(),
                        accent = colors.danger,
                        icon = Icons.Rounded.Block,
                        subtitle = "In Trash folder",
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(4) }
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SafiStatCard(
                        title = "ACTIVE NUMBERS",
                        value = o.assignedNumbers.toString(),
                        accent = colors.emerald,
                        icon = Icons.Rounded.PhoneAndroid,
                        subtitle = "Assigned to panels",
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(3) }
                    )
                    SafiStatCard(
                        title = "AVAILABLE POOL",
                        value = o.unassignedNumbers.toString(),
                        accent = colors.textPrimary,
                        icon = Icons.Rounded.SimCard,
                        subtitle = "Ready in ranges",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SafiStatCard(
                        title = "PANEL LINK REQS",
                        value = o.pendingPanelLinks.toString(),
                        accent = colors.cyan,
                        icon = Icons.Rounded.AddLink,
                        subtitle = "Pending links",
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(2) }
                    )
                    SafiStatCard(
                        title = "CATALOG ITEMS",
                        value = catalogCount.toString(),
                        accent = colors.gold,
                        icon = Icons.Rounded.Inventory2,
                        subtitle = "Published inventory",
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(5) }
                    )
                }
            }
        }

        item {
            SafiCard(
                contentPadding = PaddingValues(16.dp),
                onClick = { onNavigateTab(6) }
            ) {
                SafiSectionHeader(
                    title = "Recent System OTP Activity",
                    badgeText = "VIEW ALL",
                    badgeColor = colors.emerald
                )
                Spacer(Modifier.height(10.dp))

                if (recentOtps.isEmpty()) {
                    Text(
                        text = "No recent OTP messages recorded on the server yet.",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recentOtps.forEach { otp ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.bgElevated,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${otp.sender} • ${otp.phoneNumber}",
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = otp.receivedAt.ifBlank { otp.messageText },
                                            fontSize = 11.sp,
                                            color = colors.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (otp.otpCode.isNotBlank()) {
                                        Spacer(Modifier.width(8.dp))
                                        SafiStatusPill(text = otp.otpCode, accent = colors.emerald)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            SafiCard(contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Dns, contentDescription = null, tint = colors.cyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Gateway Server Endpoint",
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        fontSize = 14.sp
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Configure the Enzonic FastAPI backend URL used by this device.",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = gatewayUrlInput,
                    onValueChange = { gatewayUrlInput = it },
                    label = { Text("Enzonic API Endpoint URL") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                SafiSecondaryButton(
                    text = "Update Endpoint",
                    accentColor = colors.cyan,
                    enabled = gatewayUrlInput.trim().startsWith("http"),
                    onClick = { showGatewayConfirm = true },
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }

    if (showGatewayConfirm) {
        SafiConfirmDialog(
            title = "Update Gateway Endpoint?",
            message = "Change API server URL to:\n${gatewayUrlInput.trim()}",
            confirmText = "Save URL",
            isDestructive = false,
            onConfirm = {
                session.baseUrl = gatewayUrlInput.trim()
                showGatewayConfirm = false
                Toast.makeText(context, "Gateway URL updated!", Toast.LENGTH_SHORT).show()
                loadDashboard()
            },
            onDismiss = { showGatewayConfirm = false }
        )
    }

    if (showGlobalReturnSheet && globalSummary != null) {
        val summary = globalSummary!!
        ModalBottomSheet(
            onDismissRequest = { if (!returningAllGlobal) showGlobalReturnSheet = false },
            containerColor = colors.bgCard
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("Return Client Numbers (Global)", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = colors.textPrimary)
                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = globalReturnMode == 0,
                        onClick = { globalReturnMode = 0 },
                        label = { Text("By Specific Range") }
                    )
                    FilterChip(
                        selected = globalReturnMode == 1,
                        onClick = { globalReturnMode = 1 },
                        label = { Text("Return All (${overview?.assignedNumbers ?: 0})") }
                    )
                }

                Spacer(Modifier.height(14.dp))

                if (globalReturnMode == 0) {
                    Text("Choose Range to Reclaim from All Clients:", fontSize = 12.sp, color = colors.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    summary.ranges.forEach { r ->
                        val isSel = globalSelectedRangeId == r.rangeId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) colors.danger.copy(alpha = 0.14f) else colors.bgElevated,
                            border = BorderStroke(1.dp, if (isSel) colors.danger else colors.borderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { globalSelectedRangeId = r.rangeId }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${countryFlagForPrefix(r.prefix)} ${r.rangeName}",
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "${r.activeCount} assigned",
                                    color = colors.danger,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        color = colors.danger.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.4f))
                    ) {
                        Text(
                            "This will unassign ALL active numbers across ALL clients on Lamix Panel immediately.",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                SafiPrimaryButton(
                    text = "Review & Confirm Return",
                    enabled = !returningAllGlobal && (globalReturnMode == 1 || globalSelectedRangeId != null),
                    containerColor = colors.danger,
                    contentColor = Color.White,
                    onClick = { confirmGlobalReturn = true },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (confirmGlobalReturn) {
        SafiConfirmDialog(
            title = "Confirm Global Number Return",
            message = if (globalReturnMode == 0) {
                "Reclaim all active numbers in the selected range back to Lamix Panel?"
            } else {
                "Reclaim ALL ${overview?.assignedNumbers ?: 0} active numbers across every client immediately?"
            },
            confirmText = "Return to Panel",
            isDestructive = true,
            loading = returningAllGlobal,
            onConfirm = {
                returningAllGlobal = true
                scope.launch {
                    try {
                        val req = if (globalReturnMode == 0) {
                            AdminFlexibleReturnNumbersRequest(userId = null, rangeId = globalSelectedRangeId)
                        } else {
                            AdminFlexibleReturnNumbersRequest(userId = null, returnAll = true)
                        }
                        val res = api.adminReturnNumbers(req)
                        confirmGlobalReturn = false
                        showGlobalReturnSheet = false
                        loadDashboard()
                        Toast.makeText(
                            context,
                            "Returned ${res.returnedCount} number(s) to Lamix Panel!",
                            Toast.LENGTH_LONG
                        ).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_LONG).show()
                    } finally {
                        returningAllGlobal = false
                    }
                }
            },
            onDismiss = { confirmGlobalReturn = false }
        )
    }
}

// ============================================================================
// TAB 2: COMPLETE USERS MANAGEMENT (ALL / PENDING / APPROVED / SUSPENDED)
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminUsersManagementTab(
    api: SafiApi,
    initialFilter: Int,
    refreshKey: Int
) {
    val colors = SafiThemeTokens.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var clients by remember { mutableStateOf<List<AdminClientDto>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableIntStateOf(initialFilter) }
    var loading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var inspectedClient by remember { mutableStateOf<AdminClientDto?>(null) }

    var limitTargetClient by remember { mutableStateOf<AdminClientDto?>(null) }
    var customLimitInput by remember { mutableStateOf("30") }
    var savingLimit by remember { mutableStateOf(false) }

    var pendingConfirmAction by remember { mutableStateOf<Pair<AdminClientDto, String>?>(null) }
    var executingAction by remember { mutableStateOf(false) }

    fun load() {
        loading = true
        errorMessage = null
        scope.launch {
            try {
                clients = api.getAdminClients().clients
                if (inspectedClient != null) {
                    inspectedClient = clients.firstOrNull { it.userId == inspectedClient!!.userId }
                }
            } catch (e: Exception) {
                errorMessage = ApiClient.parseError(e)
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(initialFilter) { statusFilter = initialFilter }
    LaunchedEffect(refreshKey) { load() }

    val pendingCount = remember(clients) { clients.count { !it.approved && !it.suspended } }
    val approvedCount = remember(clients) { clients.count { it.approved && !it.suspended } }
    val suspendedCount = remember(clients) { clients.count { it.suspended } }

    val filtered = remember(clients, search, statusFilter) {
        val byStatus = when (statusFilter) {
            1 -> clients.filter { !it.approved && !it.suspended }
            2 -> clients.filter { it.approved && !it.suspended }
            3 -> clients.filter { it.suspended }
            else -> clients
        }
        if (search.isBlank()) byStatus
        else {
            val q = search.trim()
            byStatus.filter {
                it.firstName.contains(q, ignoreCase = true) ||
                    it.username.contains(q, ignoreCase = true) ||
                    (it.panelUsername?.contains(q, ignoreCase = true) == true) ||
                    it.userId.toString().contains(q)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SafiSearchField(
            query = search,
            onQueryChange = { search = it },
            placeholder = "Search name, username, panel or ID...",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = statusFilter == 0,
                onClick = { statusFilter = 0 },
                label = { Text("All (${clients.size})", fontSize = 12.sp) }
            )
            FilterChip(
                selected = statusFilter == 1,
                onClick = { statusFilter = 1 },
                label = { Text("Pending ($pendingCount)", fontSize = 12.sp) }
            )
            FilterChip(
                selected = statusFilter == 2,
                onClick = { statusFilter = 2 },
                label = { Text("Approved ($approvedCount)", fontSize = 12.sp) }
            )
            FilterChip(
                selected = statusFilter == 3,
                onClick = { statusFilter = 3 },
                label = { Text("Suspended ($suspendedCount)", fontSize = 12.sp) }
            )
        }

        if (!errorMessage.isNullOrBlank()) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                SafiErrorBanner(message = errorMessage!!, onRetry = { load() })
            }
        }

        when {
            loading -> {
                SafiLoadingState(message = "Loading registered clients...", accent = colors.gold)
            }
            filtered.isEmpty() -> {
                SafiEmptyState(
                    title = "No Clients Found",
                    subtitle = "No accounts match the current filter or search query.",
                    icon = Icons.Rounded.Group,
                    actionText = "Refresh Users",
                    onAction = { load() }
                )
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.userId }) { c ->
                        val statusLabel = when {
                            c.suspended -> "SUSPENDED"
                            c.approved -> "APPROVED"
                            else -> "PENDING"
                        }
                        val statusColor = when {
                            c.suspended -> colors.danger
                            c.approved -> colors.emerald
                            else -> colors.gold
                        }

                        SafiCard(
                            borderColor = if (!c.approved && !c.suspended) colors.gold.copy(alpha = 0.45f) else colors.borderSubtle,
                            contentPadding = PaddingValues(14.dp),
                            onClick = { inspectedClient = c }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = c.firstName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${c.username} • ID: ${c.userId} • ${c.authSource.uppercase()}",
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = colors.textSecondary
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                SafiStatusPill(text = statusLabel, accent = statusColor)
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Panel: ${c.panelUsername ?: "Unlinked"}",
                                    fontSize = 12.sp,
                                    color = if (c.panelUsername != null) colors.emerald else colors.textMuted
                                )
                                Text(
                                    text = "Active: ${c.activeNumbersCount} • Limit: ${c.dailyRangeLimit}/24h",
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = colors.cyan
                                )
                            }

                            Spacer(Modifier.height(12.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                when {
                                    !c.approved && !c.suspended -> {
                                        SafiPrimaryButton(
                                            text = "Approve",
                                            containerColor = colors.emerald,
                                            onClick = {
                                                scope.launch {
                                                    try {
                                                        api.decideUser(AdminDecisionRequest(c.userId, "approve"))
                                                        Toast.makeText(context, "${c.firstName} approved!", Toast.LENGTH_SHORT).show()
                                                        load()
                                                    } catch (e: Exception) {
                                                        Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        SafiSecondaryButton(
                                            text = "Reject",
                                            accentColor = colors.danger,
                                            onClick = { pendingConfirmAction = c to "suspend" },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    c.suspended -> {
                                        SafiSecondaryButton(
                                            text = "Reactivate",
                                            icon = Icons.Rounded.Restore,
                                            accentColor = colors.emerald,
                                            onClick = {
                                                scope.launch {
                                                    try {
                                                        api.decideUser(AdminDecisionRequest(c.userId, "activate"))
                                                        Toast.makeText(context, "${c.firstName} reactivated!", Toast.LENGTH_SHORT).show()
                                                        load()
                                                    } catch (e: Exception) {
                                                        Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        SafiSecondaryButton(
                                            text = "Remove",
                                            icon = Icons.Rounded.DeleteForever,
                                            accentColor = colors.danger,
                                            onClick = { pendingConfirmAction = c to "delete_permanent" },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    else -> {
                                        SafiSecondaryButton(
                                            text = "Quota (${c.dailyRangeLimit})",
                                            icon = Icons.Rounded.Tune,
                                            accentColor = colors.cyan,
                                            onClick = {
                                                customLimitInput = c.dailyRangeLimit.toString()
                                                limitTargetClient = c
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        SafiSecondaryButton(
                                            text = "Suspend",
                                            accentColor = colors.danger,
                                            onClick = { pendingConfirmAction = c to "suspend" },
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
    }

    if (inspectedClient != null) {
        val client = inspectedClient!!
        ModalBottomSheet(
            onDismissRequest = { inspectedClient = null },
            containerColor = colors.bgCard
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = colors.gold, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(client.firstName, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = colors.textPrimary)
                            Text("@${client.username} • ID ${client.userId}", fontSize = 12.sp, color = colors.textSecondary)
                        }
                    }
                    SafiStatusPill(
                        text = when {
                            client.suspended -> "SUSPENDED"
                            client.approved -> "APPROVED"
                            else -> "PENDING"
                        },
                        accent = when {
                            client.suspended -> colors.danger
                            client.approved -> colors.emerald
                            else -> colors.gold
                        }
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.bgElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Registration Source: ${client.authSource}", fontSize = 13.sp, color = colors.textPrimary)
                        Text(
                            "Linked Lamix Panel: ${client.panelUsername ?: "Not Linked"}",
                            fontSize = 13.sp,
                            color = if (client.panelUsername != null) colors.emerald else colors.textSecondary
                        )
                        Text("Active Allocated Numbers: ${client.activeNumbersCount}", fontSize = 13.sp, color = colors.textPrimary)
                        Text(
                            "24h Range Quota: ${client.dailyRangeLimit} numbers (${if (client.isCustomLimit) "Custom Override" else "System Default"})",
                            fontSize = 13.sp,
                            color = colors.cyan
                        )
                    }
                }

                SafiSecondaryButton(
                    text = "Configure Custom 24h Quota",
                    icon = Icons.Rounded.Tune,
                    accentColor = colors.cyan,
                    onClick = {
                        customLimitInput = client.dailyRangeLimit.toString()
                        limitTargetClient = client
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (!client.suspended) {
                    SafiSecondaryButton(
                        text = "Suspend Account",
                        icon = Icons.Rounded.Block,
                        accentColor = colors.danger,
                        onClick = { pendingConfirmAction = client to "suspend" },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    SafiPrimaryButton(
                        text = "Reactivate Account",
                        icon = Icons.Rounded.Restore,
                        containerColor = colors.emerald,
                        onClick = {
                            scope.launch {
                                try {
                                    api.decideUser(AdminDecisionRequest(client.userId, "activate"))
                                    Toast.makeText(context, "Account reactivated!", Toast.LENGTH_SHORT).show()
                                    load()
                                } catch (e: Exception) {
                                    Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (limitTargetClient != null) {
        val target = limitTargetClient!!
        AlertDialog(
            onDismissRequest = { if (!savingLimit) limitTargetClient = null },
            containerColor = colors.bgCard,
            title = { Text("Configure 24h Range Quota", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Client: ${target.firstName} (@${target.username})", color = colors.textSecondary, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("15", "30", "40", "50").forEach { preset ->
                            FilterChip(
                                selected = customLimitInput == preset,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    customLimitInput = preset
                                },
                                label = { Text(preset) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = customLimitInput,
                        onValueChange = { customLimitInput = it },
                        label = { Text("Numbers per range / 24h (1 - 1000)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !savingLimit,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.gold),
                    onClick = {
                        val parsed = customLimitInput.trim().toIntOrNull()
                        if (parsed == null || parsed !in 1..1000) {
                            Toast.makeText(context, "Enter a value between 1 and 1000", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        savingLimit = true
                        scope.launch {
                            try {
                                api.setUserLimit(AdminSetLimitRequest(target.userId, parsed))
                                Toast.makeText(context, "Quota updated to $parsed / range!", Toast.LENGTH_SHORT).show()
                                limitTargetClient = null
                                load()
                            } catch (e: Exception) {
                                Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_LONG).show()
                            } finally {
                                savingLimit = false
                            }
                        }
                    }
                ) {
                    Text(if (savingLimit) "Saving..." else "Save Limit", color = Color(0xFF140D02), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(enabled = !savingLimit, onClick = { limitTargetClient = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    if (pendingConfirmAction != null) {
        val (target, action) = pendingConfirmAction!!
        val isPermanent = action == "delete_permanent"
        SafiConfirmDialog(
            title = if (isPermanent) "Permanently Remove Client?" else "Suspend Client Account?",
            message = if (isPermanent) {
                "Remove ${target.firstName} (@${target.username}) from the client directory? Historical allocation & audit logs remain preserved on the server."
            } else {
                "Suspend ${target.firstName} (@${target.username}) and move to Trash? They will immediately lose API access until restored."
            },
            confirmText = if (isPermanent) "Remove Permanently" else "Suspend Account",
            isDestructive = true,
            loading = executingAction,
            onConfirm = {
                executingAction = true
                scope.launch {
                    try {
                        if (isPermanent) {
                            api.deleteUsers(AdminDeleteUsersRequest(userIds = listOf(target.userId)))
                            Toast.makeText(context, "Client removed", Toast.LENGTH_SHORT).show()
                        } else {
                            api.decideUser(AdminDecisionRequest(target.userId, "suspend"))
                            Toast.makeText(context, "Client suspended & moved to Trash", Toast.LENGTH_SHORT).show()
                        }
                        pendingConfirmAction = null
                        inspectedClient = null
                        load()
                    } catch (e: Exception) {
                        Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_LONG).show()
                    } finally {
                        executingAction = false
                    }
                }
            },
            onDismiss = { pendingConfirmAction = null }
        )
    }
}

// ============================================================================
// TAB 3: PANEL LINKS MANAGEMENT & CONFLICT TRANSFERS
// ============================================================================

@Composable
private fun AdminPanelLinksTab(
    api: SafiApi,
    refreshKey: Int
) {
    val colors = SafiThemeTokens.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var linkRequests by remember { mutableStateOf<List<PanelLinkRequestDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var confirmLinkAction by remember { mutableStateOf<Pair<PanelLinkRequestDto, String>?>(null) }
    var processing by remember { mutableStateOf(false) }

    fun load() {
        loading = true
        scope.launch {
            try {
                linkRequests = api.getAdminPanelLinks().requests
            } catch (_: Exception) {
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(refreshKey) { load() }

    when {
        loading -> {
            SafiLoadingState(message = "Loading panel link requests...", accent = colors.cyan)
        }
        linkRequests.isEmpty() -> {
            SafiEmptyState(
                title = "No Pending Link Requests",
                subtitle = "All Lamix panel link and transfer requests have been processed.",
                icon = Icons.Rounded.Link,
                actionText = "Refresh",
                onAction = { load() }
            )
        }
        else -> {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(linkRequests, key = { it.id }) { req ->
                    val hasConflict = req.existingOwnerLabel.isNotBlank()
                    SafiCard(
                        borderColor = if (hasConflict) colors.danger.copy(alpha = 0.6f) else colors.cyan.copy(alpha = 0.4f),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = req.requesterName,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f)
                            )
                            SafiStatusPill(
                                text = req.requesterSource.uppercase(),
                                accent = colors.cyan
                            )
                        }
                        Text(
                            text = "Account ID: ${req.requesterUserId} • @${req.requesterUsername}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = colors.textSecondary
                        )

                        Spacer(Modifier.height(10.dp))

                        Surface(
                            color = colors.bgElevated,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Requested Panel: ${req.requestedPanelUsername}",
                                    color = colors.emerald,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                if (hasConflict) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Currently linked to: ${req.existingOwnerLabel}",
                                        color = colors.danger,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SafiPrimaryButton(
                                text = if (hasConflict) "Approve & Transfer" else "Approve Link",
                                containerColor = colors.emerald,
                                onClick = { confirmLinkAction = req to "approve" },
                                modifier = Modifier.weight(1f)
                            )
                            SafiSecondaryButton(
                                text = "Reject",
                                accentColor = colors.danger,
                                onClick = { confirmLinkAction = req to "reject" },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmLinkAction != null) {
        val (req, decision) = confirmLinkAction!!
        val isApprove = decision == "approve"
        SafiConfirmDialog(
            title = if (isApprove) "Approve Panel Link?" else "Reject Panel Link?",
            message = if (isApprove) {
                if (req.existingOwnerLabel.isNotBlank()) {
                    "Transfer ${req.requestedPanelUsername} from ${req.existingOwnerLabel} to ${req.requesterName}?"
                } else {
                    "Link panel username ${req.requestedPanelUsername} to ${req.requesterName}?"
                }
            } else {
                "Reject ${req.requesterName}'s request for ${req.requestedPanelUsername}?"
            },
            confirmText = if (isApprove) "Approve" else "Reject",
            isDestructive = !isApprove || req.existingOwnerLabel.isNotBlank(),
            loading = processing,
            onConfirm = {
                processing = true
                scope.launch {
                    try {
                        api.decidePanelLink(AdminPanelLinkDecisionRequest(req.id, decision))
                        Toast.makeText(
                            context,
                            if (isApprove) "Panel link approved!" else "Link request rejected",
                            Toast.LENGTH_SHORT
                        ).show()
                        confirmLinkAction = null
                        load()
                    } catch (e: Exception) {
                        Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_SHORT).show()
                    } finally {
                        processing = false
                    }
                }
            },
            onDismiss = { confirmLinkAction = null }
        )
    }
}

// ============================================================================
// TAB 4: ACTIVE NUMBERS & GRANULAR / BULK RECLAMATION
// ============================================================================

@Composable
private fun AdminActiveNumbersTab(
    api: SafiApi,
    refreshKey: Int
) {
    val colors = SafiThemeTokens.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var clientsWithActive by remember { mutableStateOf<List<AdminClientDto>>(emptyList()) }
    var selectedClientId by remember { mutableStateOf<Long?>(null) }
    var summary by remember { mutableStateOf<ActiveSummaryResponse?>(null) }
    var selectedRangeFilter by remember { mutableStateOf<Int?>(null) }
    var selectedNumbers by remember { mutableStateOf<Set<String>>(emptySet()) }
    var loading by remember { mutableStateOf(true) }
    var confirmReturnSelected by remember { mutableStateOf(false) }
    var confirmReturnAllScope by remember { mutableStateOf(false) }
    var returning by remember { mutableStateOf(false) }

    fun loadSummary(targetUserId: Long?) {
        loading = true
        scope.launch {
            try {
                if (clientsWithActive.isEmpty()) {
                    clientsWithActive = api.getAdminClients().clients.filter { it.activeNumbersCount > 0 }
                }
                summary = api.getAdminActiveSummary(userId = targetUserId)
                selectedRangeFilter = null
                selectedNumbers = emptySet()
            } catch (e: Exception) {
                Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_SHORT).show()
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(refreshKey) {
        clientsWithActive = emptyList()
        loadSummary(selectedClientId)
    }

    val allNums = summary?.activeNumbers.orEmpty()
    val visibleNums = remember(allNums, selectedRangeFilter) {
        if (selectedRangeFilter == null) allNums
        else allNums.filter { it.rangeId == selectedRangeFilter }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedClientId == null,
                onClick = {
                    selectedClientId = null
                    loadSummary(null)
                },
                label = { Text("All Clients", fontSize = 12.sp) }
            )
            clientsWithActive.forEach { c ->
                FilterChip(
                    selected = selectedClientId == c.userId,
                    onClick = {
                        selectedClientId = c.userId
                        loadSummary(c.userId)
                    },
                    label = { Text("${c.firstName} (${c.activeNumbersCount})", fontSize = 12.sp) }
                )
            }
        }

        val ranges = summary?.ranges.orEmpty()
        if (ranges.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedRangeFilter == null,
                    onClick = {
                        selectedRangeFilter = null
                        selectedNumbers = emptySet()
                    },
                    label = { Text("All Ranges (${allNums.size})", fontSize = 11.sp) }
                )
                ranges.forEach { r ->
                    FilterChip(
                        selected = selectedRangeFilter == r.rangeId,
                        onClick = {
                            selectedRangeFilter = r.rangeId
                            selectedNumbers = emptySet()
                        },
                        label = {
                            Text(
                                "${countryFlagForPrefix(r.prefix)} ${r.rangeName} (${r.activeCount})",
                                fontSize = 11.sp
                            )
                        }
                    )
                }
            }
        }

        if (visibleNums.isNotEmpty()) {
            SafiCard(
                borderColor = colors.danger.copy(alpha = 0.35f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedNumbers = if (selectedNumbers.size == visibleNums.size) {
                                emptySet()
                            } else {
                                visibleNums.map { it.number }.toSet()
                            }
                        }
                    ) {
                        Text(
                            text = if (selectedNumbers.size == visibleNums.size) "Clear Selection" else "Select All (${visibleNums.size})",
                            color = colors.cyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (selectedNumbers.isNotEmpty()) {
                        Button(
                            colors = ButtonDefaults.buttonColors(containerColor = colors.danger),
                            shape = RoundedCornerShape(10.dp),
                            onClick = { confirmReturnSelected = true }
                        ) {
                            Text("Return (${selectedNumbers.size})", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            onClick = { confirmReturnAllScope = true }
                        ) {
                            Text("Return Scope (${visibleNums.size})", color = colors.danger, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        when {
            loading -> {
                SafiLoadingState(message = "Loading active panel allocations...", accent = colors.emerald)
            }
            visibleNums.isEmpty() -> {
                SafiEmptyState(
                    title = "No Active Numbers",
                    subtitle = "No active numbers are currently assigned in this scope.",
                    icon = Icons.Rounded.VerifiedUser,
                    actionText = "Refresh",
                    onAction = { loadSummary(selectedClientId) }
                )
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visibleNums, key = { it.number }) { item ->
                        val checked = selectedNumbers.contains(item.number)
                        SafiCard(
                            borderColor = if (checked) colors.danger else colors.borderSubtle,
                            backgroundColor = if (checked) colors.danger.copy(alpha = 0.08f) else colors.bgCard,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedNumbers = if (checked) selectedNumbers - item.number else selectedNumbers + item.number
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            selectedNumbers = if (isChecked) selectedNumbers + item.number else selectedNumbers - item.number
                                        }
                                    )
                                    Column {
                                        Text(
                                            text = item.number,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = item.rangeName,
                                            fontSize = 11.sp,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                                SafiStatusPill(text = "ASSIGNED", accent = colors.emerald)
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmReturnSelected) {
        SafiConfirmDialog(
            title = "Return ${selectedNumbers.size} Selected Number(s)?",
            message = "Unassign the selected numbers from client panel(s) and return them to Lamix pool?",
            confirmText = "Return Selected",
            isDestructive = true,
            loading = returning,
            onConfirm = {
                returning = true
                scope.launch {
                    try {
                        val res = api.adminReturnNumbers(
                            AdminFlexibleReturnNumbersRequest(
                                userId = selectedClientId,
                                numbers = selectedNumbers.toList()
                            )
                        )
                        confirmReturnSelected = false
                        clientsWithActive = emptyList()
                        loadSummary(selectedClientId)
                        Toast.makeText(context, "Returned ${res.returnedCount} number(s)!", Toast.LENGTH_LONG).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_LONG).show()
                    } finally {
                        returning = false
                    }
                }
            },
            onDismiss = { confirmReturnSelected = false }
        )
    }

    if (confirmReturnAllScope) {
        SafiConfirmDialog(
            title = "Bulk Return ${visibleNums.size} Number(s)?",
            message = "Return all ${visibleNums.size} filtered active number(s) back to Lamix Panel immediately?",
            confirmText = "Return All (${visibleNums.size})",
            isDestructive = true,
            loading = returning,
            onConfirm = {
                returning = true
                scope.launch {
                    try {
                        val res = api.adminReturnNumbers(
                            AdminFlexibleReturnNumbersRequest(
                                userId = selectedClientId,
                                rangeId = selectedRangeFilter,
                                returnAll = selectedClientId == null && selectedRangeFilter == null
                            )
                        )
                        confirmReturnAllScope = false
                        clientsWithActive = emptyList()
                        loadSummary(selectedClientId)
                        Toast.makeText(context, "Returned ${res.returnedCount} number(s)!", Toast.LENGTH_LONG).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_LONG).show()
                    } finally {
                        returning = false
                    }
                }
            },
            onDismiss = { confirmReturnAllScope = false }
        )
    }
}

// ============================================================================
// TAB 5: TRASH & SUSPENDED RECORDS (RESTORE / PERMANENT DELETE)
// ============================================================================

@Composable
private fun AdminTrashClientsTab(
    api: SafiApi,
    refreshKey: Int
) {
    val colors = SafiThemeTokens.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var trashList by remember { mutableStateOf<List<AdminClientDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var confirmPermanentDelete by remember { mutableStateOf<Boolean?>(null) }
    var deleting by remember { mutableStateOf(false) }

    fun load() {
        loading = true
        scope.launch {
            try {
                trashList = api.getAdminClients().clients.filter { it.suspended }
                selectedIds = emptySet()
            } catch (_: Exception) {
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(refreshKey) { load() }

    Column(modifier = Modifier.fillMaxSize()) {
        if (trashList.isNotEmpty()) {
            SafiCard(
                borderColor = colors.danger.copy(alpha = 0.4f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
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
                                selectionMode = !selectionMode
                                selectedIds = emptySet()
                            },
                            label = { Text(if (selectionMode) "Cancel" else "Select", fontSize = 12.sp) }
                        )
                        if (selectionMode) {
                            Spacer(Modifier.width(4.dp))
                            TextButton(
                                onClick = {
                                    selectedIds = if (selectedIds.size == trashList.size) {
                                        emptySet()
                                    } else {
                                        trashList.map { it.userId }.toSet()
                                    }
                                }
                            ) {
                                Text("All (${trashList.size})", color = colors.cyan, fontSize = 12.sp)
                            }
                        }
                    }

                    if (selectionMode && selectedIds.isNotEmpty()) {
                        Button(
                            colors = ButtonDefaults.buttonColors(containerColor = colors.danger),
                            shape = RoundedCornerShape(10.dp),
                            onClick = { confirmPermanentDelete = false }
                        ) {
                            Text("Delete (${selectedIds.size})", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            colors = ButtonDefaults.buttonColors(containerColor = colors.danger),
                            shape = RoundedCornerShape(10.dp),
                            onClick = { confirmPermanentDelete = true }
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Empty Trash", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        when {
            loading -> {
                SafiLoadingState(message = "Loading suspended records...", accent = colors.danger)
            }
            trashList.isEmpty() -> {
                SafiEmptyState(
                    title = "Trash Is Empty",
                    subtitle = "No suspended or rejected client records are currently in Trash.",
                    icon = Icons.Rounded.DeleteOutline,
                    actionText = "Refresh",
                    onAction = { load() }
                )
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(trashList, key = { it.userId }) { c ->
                        val isChecked = selectedIds.contains(c.userId)
                        SafiCard(
                            borderColor = if (isChecked) colors.danger else colors.borderSubtle,
                            backgroundColor = if (isChecked) colors.danger.copy(alpha = 0.08f) else colors.bgCard,
                            contentPadding = PaddingValues(14.dp),
                            onClick = if (selectionMode) {
                                {
                                    selectedIds = if (isChecked) selectedIds - c.userId else selectedIds + c.userId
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
                                                selectedIds = if (checked) selectedIds + c.userId else selectedIds - c.userId
                                            }
                                        )
                                    }
                                    Column {
                                        Text(c.firstName, fontWeight = FontWeight.Bold, color = colors.textPrimary, fontSize = 15.sp)
                                        Text(
                                            "ID: ${c.userId} • @${c.username}",
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                                SafiStatusPill(text = "SUSPENDED", accent = colors.danger)
                            }

                            if (!selectionMode) {
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SafiSecondaryButton(
                                        text = "Restore",
                                        icon = Icons.Rounded.Restore,
                                        accentColor = colors.emerald,
                                        onClick = {
                                            scope.launch {
                                                try {
                                                    api.decideUser(AdminDecisionRequest(c.userId, "activate"))
                                                    Toast.makeText(context, "Restored to Approved!", Toast.LENGTH_SHORT).show()
                                                    load()
                                                } catch (e: Exception) {
                                                    Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SafiSecondaryButton(
                                        text = "Delete Forever",
                                        icon = Icons.Rounded.DeleteForever,
                                        accentColor = colors.danger,
                                        onClick = {
                                            selectedIds = setOf(c.userId)
                                            confirmPermanentDelete = false
                                        },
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

    if (confirmPermanentDelete != null) {
        val deleteAll = confirmPermanentDelete!!
        SafiConfirmDialog(
            title = "Permanent Server Removal",
            message = if (deleteAll) {
                "Permanently delete ALL ${trashList.size} suspended client records? Historical allocation & audit logs remain preserved."
            } else {
                "Permanently delete ${selectedIds.size} selected client record(s)? Historical allocation & audit logs remain preserved."
            },
            confirmText = "Delete Permanently",
            isDestructive = true,
            loading = deleting,
            onConfirm = {
                deleting = true
                scope.launch {
                    try {
                        api.deleteUsers(
                            AdminDeleteUsersRequest(
                                userIds = if (deleteAll) emptyList() else selectedIds.toList(),
                                deleteAllSuspended = deleteAll
                            )
                        )
                        confirmPermanentDelete = null
                        selectionMode = false
                        load()
                        Toast.makeText(context, "Deleted from client directory!", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_LONG).show()
                    } finally {
                        deleting = false
                    }
                }
            },
            onDismiss = { confirmPermanentDelete = null }
        )
    }
}

// ============================================================================
// TAB 6: CATALOG MANAGER (PUBLISH & INSPECT LIVE INVENTORY)
// ============================================================================

@Composable
private fun AdminCatalogManagerTab(
    api: SafiApi,
    refreshKey: Int
) {
    val colors = SafiThemeTokens.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var name by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var publishedItems by remember { mutableStateOf<List<InventoryItemDto>>(emptyList()) }
    var loadingCatalog by remember { mutableStateOf(true) }

    fun loadCatalog() {
        loadingCatalog = true
        scope.launch {
            try {
                publishedItems = api.getInventory().items
            } catch (_: Exception) {
            } finally {
                loadingCatalog = false
            }
        }
    }

    LaunchedEffect(refreshKey) { loadCatalog() }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SafiCard(
                borderColor = colors.gold.copy(alpha = 0.4f),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AddBox, contentDescription = null, tint = colors.gold)
                    Spacer(Modifier.width(8.dp))
                    Text("Publish New Catalog Item", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = colors.textPrimary)
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = qty,
                        onValueChange = { qty = it },
                        label = { Text("Stock Qty") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text("Price (PKR)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(14.dp))
                SafiPrimaryButton(
                    text = "Publish to Client Catalog",
                    loading = saving,
                    enabled = name.isNotBlank() && qty.isNotBlank() && price.isNotBlank(),
                    containerColor = colors.gold,
                    contentColor = Color(0xFF140D02),
                    onClick = {
                        val q = qty.trim().toIntOrNull()
                        val p = price.trim().toDoubleOrNull()
                        if (name.isBlank() || q == null || q < 0 || p == null || p < 0.0) {
                            Toast.makeText(context, "Enter valid name, quantity & price", Toast.LENGTH_SHORT).show()
                            return@SafiPrimaryButton
                        }
                        saving = true
                        scope.launch {
                            try {
                                api.addInventoryItem(AdminAddInventoryRequest(name.trim(), q, p))
                                name = ""
                                qty = ""
                                price = ""
                                loadCatalog()
                                Toast.makeText(context, "Item published to catalog!", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, ApiClient.parseError(e), Toast.LENGTH_LONG).show()
                            } finally {
                                saving = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            SafiSectionHeader(
                title = "Published Catalog Items",
                badgeText = "${publishedItems.size} ACTIVE",
                badgeColor = colors.emerald
            )
        }

        if (loadingCatalog) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.gold)
                }
            }
        } else if (publishedItems.isEmpty()) {
            item {
                SafiCard(contentPadding = PaddingValues(16.dp)) {
                    Text("No catalog items published yet.", color = colors.textSecondary, fontSize = 13.sp)
                }
            }
        } else {
            items(publishedItems, key = { it.id }) { item ->
                SafiCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, fontWeight = FontWeight.Bold, color = colors.textPrimary, fontSize = 14.sp)
                            Spacer(Modifier.height(4.dp))
                            SafiStatusPill(
                                text = "STOCK: ${item.quantity}",
                                accent = if (item.quantity > 0) colors.cyan else colors.danger
                            )
                        }
                        Text(
                            text = "PKR ${item.price}",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.emerald,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// INTEGRATED ENTERPRISE OTA RELEASE PUBLISHER SHEET
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminOtaReleaseSheet(
    api: SafiApi,
    onDismiss: () -> Unit
) {
    val colors = SafiThemeTokens.colors
    var vCodeInput by remember { mutableStateOf((BuildConfig.VERSION_CODE + 1).toString()) }
    var vNameInput by remember { mutableStateOf("2.1.0") }
    var releaseDateInput by remember { mutableStateOf("") }
    var apkUrlInput by remember { mutableStateOf("") }
    var summaryNotesInput by remember { mutableStateOf("Enterprise Light/Dark UI, Master Admin Control Center, and performance upgrades.") }
    var newFeaturesInput by remember { mutableStateOf("• Adaptive Light & Dark Theme Toggle\n• Redesigned Client & Master Admin Dashboards") }
    var improvementsInput by remember { mutableStateOf("• Instant push-driven OTP updates\n• Enhanced device responsiveness") }
    var bugFixesInput by remember { mutableStateOf("• Stability & session persistence improvements") }
    var forceUpdate by remember { mutableStateOf(false) }
    var publishing by remember { mutableStateOf(false) }
    var currentLiveRelease by remember { mutableStateOf<AppVersionResponse?>(null) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        try {
            val ver = api.getAppVersion()
            currentLiveRelease = ver
            if (ver.apkUrl.isNotBlank()) {
                apkUrlInput = ver.apkUrl
                vNameInput = ver.versionName
                vCodeInput = ver.versionCode.toString()
                releaseDateInput = ver.releaseDate
                summaryNotesInput = ver.releaseNotes
                newFeaturesInput = ver.newFeatures
                improvementsInput = ver.improvements
                bugFixesInput = ver.bugFixes
                forceUpdate = ver.forceUpdate
            }
        } catch (_: Exception) {
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!publishing) onDismiss() },
        containerColor = colors.bgCard
    ) {
        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("Enterprise OTA Release Publisher", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = colors.gold)
                Text(
                    text = "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})" +
                        (currentLiveRelease?.let { " • Server Live: v${it.versionName} (Build ${it.versionCode})" } ?: ""),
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
                    value = apkUrlInput,
                    onValueChange = { apkUrlInput = it },
                    label = { Text("Direct Signed APK Download URL") },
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
                    enabled = apkUrlInput.isNotBlank(),
                    loading = publishing,
                    containerColor = colors.emerald,
                    onClick = {
                        val codeInt = vCodeInput.trim().toIntOrNull()
                        if (codeInt == null || codeInt < 1) {
                            Toast.makeText(context, "Invalid build code", Toast.LENGTH_SHORT).show()
                            return@SafiPrimaryButton
                        }
                        if (!apkUrlInput.trim().startsWith("http")) {
                            Toast.makeText(context, "APK URL must start with http:// or https://", Toast.LENGTH_SHORT).show()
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
                                        forceUpdate = forceUpdate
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
