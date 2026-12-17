package com.safi.business.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.StatFs
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.safi.business.BuildConfig
import com.safi.business.data.ApiClient
import com.safi.business.data.AppVersionResponse
import com.safi.business.ui.theme.SafiThemeTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

private enum class UpdateStage {
    INFO,
    DOWNLOADING,
    VERIFYING,
    INSTALLER_OPENED,
    ERROR
}

fun cleanupStaleUpdateApks(context: Context) {
    try {
        val updatesDir = File(context.cacheDir, "updates")
        if (!updatesDir.exists()) return
        val currentCode = BuildConfig.VERSION_CODE
        updatesDir.listFiles()?.forEach { file ->
            val name = file.name
            if (name == "safi_release_update.apk") {
                file.delete()
            } else if (name.startsWith("safi_update_v") && name.endsWith(".apk")) {
                val codePart = name.removePrefix("safi_update_v").removeSuffix(".apk").toIntOrNull()
                if (codePart == null || codePart <= currentCode) {
                    file.delete()
                }
            }
        }
    } catch (_: Exception) {
    }
}

@Suppress("DEPRECATION")
@Composable
fun EnterpriseUpdateModal(
    updateInfo: AppVersionResponse,
    onDismissLater: () -> Unit
) {
    val colors = SafiThemeTokens.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var stage by remember { mutableStateOf(UpdateStage.INFO) }
    var progress by remember { mutableFloatStateOf(0f) }
    var downloadedBytes by remember { mutableLongStateOf(0L) }
    var totalBytes by remember { mutableLongStateOf(updateInfo.fileSize) }
    var speedBytesPerSec by remember { mutableLongStateOf(0L) }
    var errorMessage by remember { mutableStateOf("") }
    var statusNotice by remember { mutableStateOf("") }
    var verifiedApkFile by remember { mutableStateOf<File?>(null) }
    var activeDownloadJob by remember { mutableStateOf<Job?>(null) }
    var waitingForInstallPermission by remember { mutableStateOf(false) }

    val animatedProgress by animateFloatAsState(targetValue = progress, label = "apk_progress")

    fun startUpdateFlow() {
        val cleanUrl = updateInfo.apkUrl.trim()
        if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
            errorMessage = "Invalid update download URL. Contact administrator."
            stage = UpdateStage.ERROR
            return
        }

        if (!ApiClient.isNetworkAvailable(context)) {
            errorMessage = "No internet connection detected. Connect to Wi-Fi or mobile data and tap Retry."
            stage = UpdateStage.ERROR
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            waitingForInstallPermission = true
            errorMessage = "Permission required: Enable 'Allow from this source' in Android Settings, then return to continue."
            stage = UpdateStage.ERROR
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settingsIntent)
            return
        }

        val minRequiredBytes = maxOf(updateInfo.fileSize * 2L, 25L * 1024L * 1024L)
        if (!hasEnoughStorage(context.cacheDir, minRequiredBytes)) {
            val needMb = String.format(Locale.US, "%.1f", minRequiredBytes / (1024f * 1024f))
            errorMessage = "Insufficient storage space on device. Free at least $needMb MB and tap Retry."
            stage = UpdateStage.ERROR
            return
        }

        activeDownloadJob?.cancel()
        stage = UpdateStage.DOWNLOADING
        progress = 0f
        downloadedBytes = 0L
        totalBytes = updateInfo.fileSize
        speedBytesPerSec = 0L
        errorMessage = ""
        statusNotice = ""

        activeDownloadJob = scope.launch {
            try {
                cleanupStaleUpdateApks(context)
                val cachedTarget = getVersionedApkFile(context, updateInfo.versionCode)

                // Reuse already-downloaded APK if it passes full integrity + signature + checksum validation
                val apkFile = if (cachedTarget.exists() &&
                    verifyDownloadedApk(
                        context = context,
                        apkFile = cachedTarget,
                        expectedMinVersionCode = updateInfo.versionCode,
                        expectedSha256 = updateInfo.sha256Checksum
                    ).first
                ) {
                    progress = 1f
                    downloadedBytes = cachedTarget.length()
                    totalBytes = cachedTarget.length()
                    cachedTarget
                } else {
                    if (cachedTarget.exists()) cachedTarget.delete()
                    var lastSampleTime = System.currentTimeMillis()
                    var lastSampleBytes = 0L

                    downloadApkFile(context, cleanUrl, cachedTarget) { dl, total ->
                        downloadedBytes = dl
                        if (total > 0L) {
                            totalBytes = total
                            progress = (dl.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        }
                        val now = System.currentTimeMillis()
                        val elapsedMs = now - lastSampleTime
                        if (elapsedMs >= 500L) {
                            speedBytesPerSec = ((dl - lastSampleBytes) * 1000L) / elapsedMs.coerceAtLeast(1L)
                            lastSampleTime = now
                            lastSampleBytes = dl
                        }
                    }
                }

                stage = UpdateStage.VERIFYING
                delay(300)
                val validation = withContext(Dispatchers.IO) {
                    verifyDownloadedApk(
                        context = context,
                        apkFile = apkFile,
                        expectedMinVersionCode = updateInfo.versionCode,
                        expectedSha256 = updateInfo.sha256Checksum
                    )
                }
                if (!validation.first) {
                    apkFile.delete()
                    errorMessage = validation.second
                    stage = UpdateStage.ERROR
                    return@launch
                }

                verifiedApkFile = apkFile
                statusNotice = "Tap 'Install' or 'Update' on the Android system prompt to complete the upgrade."
                stage = UpdateStage.INSTALLER_OPENED
                launchSystemApkInstaller(context, apkFile)
            } catch (_: CancellationException) {
                getVersionedApkFile(context, updateInfo.versionCode).delete()
                stage = UpdateStage.INFO
            } catch (e: Exception) {
                getVersionedApkFile(context, updateInfo.versionCode).delete()
                errorMessage = ApiClient.parseError(e)
                stage = UpdateStage.ERROR
            } finally {
                activeDownloadJob = null
            }
        }
    }

    // Re-check install permission or installer cancellation when user returns to the app
    DisposableEffect(lifecycleOwner, stage, waitingForInstallPermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (waitingForInstallPermission &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    context.packageManager.canRequestPackageInstalls()
                ) {
                    waitingForInstallPermission = false
                    startUpdateFlow()
                } else if (stage == UpdateStage.INSTALLER_OPENED &&
                    BuildConfig.VERSION_CODE < updateInfo.versionCode
                ) {
                    statusNotice = "Installation was cancelled or not finished yet. Tap below to open the Android installer again."
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Dialog(
        onDismissRequest = {
            if (!updateInfo.forceUpdate && stage == UpdateStage.INFO) {
                onDismissLater()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = !updateInfo.forceUpdate && stage == UpdateStage.INFO,
            dismissOnClickOutside = !updateInfo.forceUpdate && stage == UpdateStage.INFO,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.bgCard,
            border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.45f)),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
        ) {
            Column(
                modifier = Modifier.padding(22.dp)
            ) {
                // Header Badge & Release Date
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.emerald.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.40f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NewReleases,
                                contentDescription = null,
                                tint = colors.emerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (updateInfo.forceUpdate) "MANDATORY UPDATE" else "NEW RELEASE",
                                color = colors.emerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                        }
                    }

                    if (updateInfo.releaseDate.isNotBlank()) {
                        Text(
                            text = updateInfo.releaseDate,
                            color = colors.textSecondary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "SAFI Business v${updateInfo.versionName}",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary
                )
                Text(
                    text = "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})  →  New Build ${updateInfo.versionCode}",
                    fontSize = 11.sp,
                    color = colors.cyan,
                    fontFamily = FontFamily.Monospace
                )

                if (updateInfo.fileSize > 0L) {
                    val sizeMb = String.format(Locale.US, "%.2f MB", updateInfo.fileSize / (1024f * 1024f))
                    Text(
                        text = "Package Size: $sizeMb",
                        fontSize = 11.sp,
                        color = colors.textMuted,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(Modifier.height(16.dp))

                AnimatedContent(targetState = stage, label = "update_stage_transition") { currentStage ->
                    when (currentStage) {
                        UpdateStage.INFO -> {
                            Column {
                                Column(
                                    modifier = Modifier
                                        .heightIn(max = 260.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (updateInfo.releaseNotes.isNotBlank()) {
                                        Text(
                                            text = updateInfo.releaseNotes,
                                            color = colors.textSecondary,
                                            fontSize = 13.sp
                                        )
                                    }

                                    if (updateInfo.newFeatures.isNotBlank()) {
                                        ChangelogSectionCard(
                                            icon = Icons.Rounded.RocketLaunch,
                                            title = "New Features",
                                            accent = colors.emerald,
                                            body = updateInfo.newFeatures
                                        )
                                    }

                                    if (updateInfo.improvements.isNotBlank()) {
                                        ChangelogSectionCard(
                                            icon = Icons.Rounded.Bolt,
                                            title = "Performance & Improvements",
                                            accent = colors.cyan,
                                            body = updateInfo.improvements
                                        )
                                    }

                                    if (updateInfo.bugFixes.isNotBlank()) {
                                        ChangelogSectionCard(
                                            icon = Icons.Rounded.BugReport,
                                            title = "Bug Fixes & Stability",
                                            accent = colors.warning,
                                            body = updateInfo.bugFixes
                                        )
                                    }
                                }

                                Spacer(Modifier.height(14.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.bgElevated)
                                        .padding(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Security,
                                        contentDescription = null,
                                        tint = colors.emerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Your account, login session, settings, and history remain 100% intact.",
                                        color = colors.textSecondary,
                                        fontSize = 11.sp
                                    )
                                }

                                Spacer(Modifier.height(18.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!updateInfo.forceUpdate) {
                                        OutlinedButton(
                                            onClick = onDismissLater,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, colors.borderSubtle),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Text(
                                                text = "Later",
                                                color = colors.textSecondary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { startUpdateFlow() },
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.emerald),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1.4f)
                                            .height(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SystemUpdate,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Update Now",
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                        }

                        UpdateStage.DOWNLOADING -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val pct = (animatedProgress * 100).toInt()
                                val dlMb = String.format(Locale.US, "%.2f", downloadedBytes / (1024f * 1024f))
                                val totMb = if (totalBytes > 0L) {
                                    String.format(Locale.US, " / %.2f MB", totalBytes / (1024f * 1024f))
                                } else {
                                    ""
                                }
                                val speedLabel = if (speedBytesPerSec > 0L) {
                                    String.format(Locale.US, " • %.2f MB/s", speedBytesPerSec / (1024f * 1024f))
                                } else {
                                    ""
                                }

                                Text(
                                    text = if (totalBytes > 0L) "$pct%" else "$dlMb MB",
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.emerald,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Downloading package ($dlMb MB$totMb)$speedLabel",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(14.dp))
                                if (totalBytes > 0L) {
                                    LinearProgressIndicator(
                                        progress = { animatedProgress },
                                        color = colors.emerald,
                                        trackColor = colors.bgElevated,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        color = colors.emerald,
                                        trackColor = colors.bgElevated,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape)
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                StepStatusRow(
                                    downloadingDone = false,
                                    verifyingDone = false,
                                    installingActive = false
                                )
                                Spacer(Modifier.height(14.dp))
                                OutlinedButton(
                                    onClick = { activeDownloadJob?.cancel() },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, colors.borderSubtle),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Cancel Download", color = colors.textSecondary)
                                }
                            }
                        }

                        UpdateStage.VERIFYING -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = colors.cyan)
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = "Verifying APK Integrity & Signing Certificate...",
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    fontSize = 15.sp,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Validating com.safi.business signature, checksum, and build version",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(14.dp))
                                StepStatusRow(
                                    downloadingDone = true,
                                    verifyingDone = false,
                                    installingActive = false
                                )
                            }
                        }

                        UpdateStage.INSTALLER_OPENED -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.emerald.copy(alpha = 0.16f),
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.InstallMobile,
                                            contentDescription = null,
                                            tint = colors.emerald,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Package Verified • Confirm Install",
                                    fontWeight = FontWeight.Bold,
                                    color = colors.emerald,
                                    fontSize = 16.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = statusNotice.ifBlank {
                                        "Tap 'Install' or 'Update' on the Android system prompt to complete the upgrade."
                                    },
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(14.dp))
                                StepStatusRow(
                                    downloadingDone = true,
                                    verifyingDone = true,
                                    installingActive = true
                                )
                                Spacer(Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!updateInfo.forceUpdate) {
                                        OutlinedButton(
                                            onClick = onDismissLater,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, colors.borderSubtle),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Close", color = colors.textSecondary)
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            verifiedApkFile?.let { file ->
                                                if (file.exists()) {
                                                    launchSystemApkInstaller(context, file)
                                                } else {
                                                    startUpdateFlow()
                                                }
                                            } ?: startUpdateFlow()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.emerald),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1.4f)
                                    ) {
                                        Text(
                                            text = "Launch Installer",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        UpdateStage.ERROR -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.danger.copy(alpha = 0.15f),
                                    modifier = Modifier.size(60.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = colors.danger,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Update Could Not Complete",
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    fontSize = 16.sp
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = errorMessage,
                                    color = colors.danger,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(18.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!updateInfo.forceUpdate) {
                                        OutlinedButton(
                                            onClick = onDismissLater,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, colors.borderSubtle),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Close", color = colors.textSecondary)
                                        }
                                    }
                                    Button(
                                        onClick = { startUpdateFlow() },
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.emerald),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1.3f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = Color.White
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Retry Update",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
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

@Composable
private fun ChangelogSectionCard(
    icon: ImageVector,
    title: String,
    accent: Color,
    body: String
) {
    val colors = SafiThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.bgElevated,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, color = accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Spacer(Modifier.height(6.dp))
            Text(body, color = colors.textPrimary, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun StepStatusRow(
    downloadingDone: Boolean,
    verifyingDone: Boolean,
    installingActive: Boolean
) {
    val colors = SafiThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.bgElevated)
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        StepBadge("1. Download", downloadingDone)
        StepBadge("2. Verify", verifyingDone)
        StepBadge("3. Install", installingActive)
    }
}

@Composable
private fun StepBadge(label: String, done: Boolean) {
    val colors = SafiThemeTokens.colors
    Text(
        text = label,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = if (done) colors.emerald else colors.textSecondary
    )
}

private fun getVersionedApkFile(context: Context, versionCode: Int): File {
    val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
    return File(updatesDir, "safi_update_v${versionCode}.apk")
}

private fun hasEnoughStorage(directory: File, requiredBytes: Long): Boolean {
    return try {
        directory.mkdirs()
        val stat = StatFs(directory.absolutePath)
        stat.availableBytes >= requiredBytes
    } catch (_: Exception) {
        true
    }
}

private suspend fun downloadApkFile(
    context: Context,
    apkUrl: String,
    outFile: File,
    onProgress: (Long, Long) -> Unit
): File = withContext(Dispatchers.IO) {
    outFile.parentFile?.mkdirs()
    if (outFile.exists()) outFile.delete()

    val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    val request = Request.Builder()
        .url(apkUrl)
        .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
        .build()

    client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
            throw IllegalStateException("Download server returned HTTP ${response.code}")
        }
        val body = response.body ?: throw IllegalStateException("Empty download stream")
        val total = body.contentLength()
        if (total > 0L && !hasEnoughStorage(context.cacheDir, total + 10L * 1024L * 1024L)) {
            throw IllegalStateException("Insufficient storage space to save the update package.")
        }

        var downloaded = 0L
        body.byteStream().use { input ->
            FileOutputStream(outFile).use { output ->
                val buf = ByteArray(16 * 1024)
                var read: Int
                while (input.read(buf).also { read = it } != -1) {
                    ensureActive()
                    output.write(buf, 0, read)
                    downloaded += read
                    withContext(Dispatchers.Main) {
                        onProgress(downloaded, total)
                    }
                }
                output.flush()
            }
        }
    }
    outFile
}

@Suppress("DEPRECATION")
private fun verifyDownloadedApk(
    context: Context,
    apkFile: File,
    expectedMinVersionCode: Int,
    expectedSha256: String
): Pair<Boolean, String> {
    if (!apkFile.exists() || apkFile.length() < 100_000L) {
        return false to "Downloaded file is incomplete or invalid (not a valid APK)."
    }

    // 1. Optional SHA-256 checksum verification when supplied by backend
    val cleanExpectedHash = expectedSha256.trim().lowercase(Locale.US)
    if (cleanExpectedHash.isNotEmpty()) {
        val actualHash = computeSha256(apkFile)
        if (actualHash != cleanExpectedHash) {
            return false to "Security check failed: Downloaded APK SHA-256 checksum does not match release metadata."
        }
    }

    val pm: PackageManager = context.packageManager
    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        PackageManager.GET_SIGNING_CERTIFICATES
    } else {
        PackageManager.GET_SIGNATURES
    }

    val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
        ?: return false to "Invalid APK package: Ensure the download URL points directly to a valid .apk file."

    // 2. Verify exact application package identity
    if (archiveInfo.packageName != context.packageName) {
        return false to "Package mismatch: Expected ${context.packageName}, got ${archiveInfo.packageName}."
    }

    // 3. Verify versionCode progression (never downgrade or re-install older build)
    val archiveVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        archiveInfo.longVersionCode
    } else {
        archiveInfo.versionCode.toLong()
    }
    if (archiveVersionCode < expectedMinVersionCode.toLong() ||
        archiveVersionCode <= BuildConfig.VERSION_CODE.toLong()
    ) {
        return false to "APK build ($archiveVersionCode) is not newer than installed build (${BuildConfig.VERSION_CODE})."
    }

    // 4. Cryptographic signing certificate verification against installed app
    val installedInfo = pm.getPackageInfo(context.packageName, flags)
    val installedDigests = extractSigningCertDigests(installedInfo)
    val archiveDigests = extractSigningCertDigests(archiveInfo)

    if (installedDigests.isNotEmpty() && archiveDigests.isNotEmpty()) {
        if (installedDigests.intersect(archiveDigests).isEmpty()) {
            return false to "Security check failed: APK signing certificate does not match the installed SAFI Business app."
        }
    }

    return true to "Verified"
}

private fun computeSha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    FileInputStream(file).use { input ->
        val buffer = ByteArray(16 * 1024)
        var read: Int
        while (input.read(buffer).also { read = it } != -1) {
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

@Suppress("DEPRECATION")
private fun extractSigningCertDigests(pkgInfo: PackageInfo): Set<String> {
    val rawCerts = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val signingInfo = pkgInfo.signingInfo
        if (signingInfo != null) {
            if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
            else signingInfo.signingCertificateHistory
        } else {
            pkgInfo.signatures
        }
    } else {
        pkgInfo.signatures
    } ?: return emptySet()

    return rawCerts.mapNotNull { sig ->
        try {
            val md = MessageDigest.getInstance("SHA-256")
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            null
        }
    }.toSet()
}

private fun launchSystemApkInstaller(context: Context, apkFile: File) {
    val apkUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        apkFile
    )
    val installIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(apkUri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(installIntent)
}
