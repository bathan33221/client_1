package com.safi.business

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.safi.business.data.ApiClient
import com.safi.business.data.AppVersionResponse
import com.safi.business.data.MeResponse
import com.safi.business.data.SessionManager
import com.safi.business.service.OtpListenerService
import com.safi.business.ui.EnterpriseUpdateModal
import com.safi.business.ui.cleanupStaleUpdateApks
import com.safi.business.ui.screens.AdminDashboard
import com.safi.business.ui.screens.AuthScreen
import com.safi.business.ui.screens.MainDashboard
import com.safi.business.ui.screens.PendingApprovalScreen
import com.safi.business.ui.theme.SafiTheme
import com.safi.business.ui.theme.SafiThemeTokens
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        cleanupStaleUpdateApks(applicationContext)
        val session = SessionManager(applicationContext)

        setContent {
            SafiTheme {
                SystemBarsThemeSync()

                val colors = SafiThemeTokens.colors
                val lifecycleOwner = LocalLifecycleOwner.current
                var currentUser by remember { mutableStateOf<MeResponse?>(null) }
                var checkingSession by remember { mutableStateOf(session.token != null) }
                var refreshing by remember { mutableStateOf(false) }
                var serverUpdateInfo by remember { mutableStateOf<AppVersionResponse?>(null) }
                var showUpdateModal by remember { mutableStateOf(false) }
                var checkingUpdate by remember { mutableStateOf(false) }
                val scope = rememberCoroutineScope()

                fun checkForUpdates(forceNetwork: Boolean) {
                    if (checkingUpdate) return
                    if (!forceNetwork && !session.shouldCheckForUpdate()) return
                    checkingUpdate = true
                    scope.launch {
                        try {
                            val ver = ApiClient.build(session).getAppVersion()
                            session.markUpdateChecked()
                            if (ver.apkUrl.isNotBlank() && ver.versionCode > BuildConfig.VERSION_CODE) {
                                serverUpdateInfo = ver
                                if (ver.forceUpdate || session.skippedVersionCode != ver.versionCode) {
                                    showUpdateModal = true
                                }
                            } else {
                                serverUpdateInfo = null
                                if (!ver.forceUpdate) {
                                    showUpdateModal = false
                                }
                            }
                        } catch (_: Exception) {
                        } finally {
                            checkingUpdate = false
                        }
                    }
                }

                // Startup check (always runs once on fresh app process launch)
                LaunchedEffect(Unit) {
                    checkForUpdates(forceNetwork = true)

                    if (session.token != null) {
                        try {
                            val me = ApiClient.build(session).getMe()
                            currentUser = me
                            if (me.isAdmin || (me.approved && !me.suspended)) {
                                OtpListenerService.start(applicationContext)
                            }
                        } catch (_: Exception) {
                            session.clearSession()
                            currentUser = null
                        } finally {
                            checkingSession = false
                        }
                    }
                }

                // Re-check when returning to foreground after the cooldown interval (30 mins)
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            checkForUpdates(forceNetwork = false)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                if (showUpdateModal && serverUpdateInfo != null) {
                    EnterpriseUpdateModal(
                        updateInfo = serverUpdateInfo!!,
                        onDismissLater = {
                            session.skippedVersionCode = serverUpdateInfo!!.versionCode
                            showUpdateModal = false
                        }
                    )
                }

                when {
                    checkingSession -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colors.bgCanvas),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = colors.emerald)
                        }
                    }

                    currentUser == null -> {
                        AuthScreen(
                            session = session,
                            onAuthenticated = { me ->
                                currentUser = me
                                if (me.isAdmin || (me.approved && !me.suspended)) {
                                    OtpListenerService.start(applicationContext)
                                }
                            }
                        )
                    }

                    !currentUser!!.isAdmin && (!currentUser!!.approved || currentUser!!.suspended) -> {
                        PendingApprovalScreen(
                            me = currentUser!!,
                            refreshing = refreshing,
                            onRefreshStatus = {
                                refreshing = true
                                scope.launch {
                                    try {
                                        val me = ApiClient.build(session).getMe()
                                        currentUser = me
                                        if (me.approved && !me.suspended) {
                                            OtpListenerService.start(applicationContext)
                                        }
                                    } catch (_: Exception) {
                                    } finally {
                                        refreshing = false
                                    }
                                }
                            },
                            onLogout = {
                                OtpListenerService.stop(applicationContext)
                                session.clearSession()
                                currentUser = null
                            }
                        )
                    }

                    currentUser!!.isAdmin -> {
                        AdminDashboard(
                            session = session,
                            onLogout = {
                                OtpListenerService.stop(applicationContext)
                                session.clearSession()
                                currentUser = null
                            }
                        )
                    }

                    else -> {
                        MainDashboard(
                            initialMe = currentUser!!,
                            session = session,
                            pendingUpdate = serverUpdateInfo,
                            onOpenUpdateDialog = { showUpdateModal = true },
                            onLogout = {
                                OtpListenerService.stop(applicationContext)
                                session.clearSession()
                                currentUser = null
                            }
                        )
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun SystemBarsThemeSync() {
    val view = LocalView.current
    val colors = SafiThemeTokens.colors

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = colors.bgCanvas.toArgb()
            window.navigationBarColor = colors.bgCard.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !colors.isDark
            controller.isAppearanceLightNavigationBars = !colors.isDark
        }
    }
}
