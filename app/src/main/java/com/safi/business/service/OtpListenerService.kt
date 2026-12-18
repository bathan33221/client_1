package com.safi.business.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.gson.Gson
import com.safi.business.MainActivity
import com.safi.business.data.OtpMessageDto
import com.safi.business.data.SessionManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class OtpListenerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var streamJob: Job? = null

    @Volatile
    private var activeCall: Call? = null

    @Volatile
    private var isNetworkAvailable: Boolean = true

    @Volatile
    private var networkAvailableSignal = CompletableDeferred<Unit>()

    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private val recentProcessedIds = object : LinkedHashSet<Int>() {
        override fun add(element: Int): Boolean {
            if (size >= 200) {
                val oldest = iterator().next()
                remove(oldest)
            }
            return super.add(element)
        }
    }

    companion object {
        const val ACTION_NEW_OTP = "com.safi.business.NEW_OTP_EVENT"
        const val ACTION_SSE_CONNECTED = "com.safi.business.SSE_CONNECTED_EVENT"
        const val EXTRA_OTP_JSON = "otp_json"

        private const val FG_CHANNEL_ID = "gujjar_bg_listener_channel"
        private const val ALERT_CHANNEL_ID = "gujjar_live_otp_alerts_v2"
        private const val FG_NOTIF_ID = 9091
        private val BACKOFF_DELAYS_MS = longArrayOf(2_000L, 5_000L, 15_000L, 30_000L)

        fun start(context: Context) {
            val appCtx = context.applicationContext
            val session = SessionManager(appCtx)
            if (session.token.isNullOrBlank()) return
            val intent = Intent(appCtx, OtpListenerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appCtx.startForegroundService(intent)
            } else {
                appCtx.startService(intent)
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            appCtx.stopService(Intent(appCtx, OtpListenerService::class.java))
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannels()
        startForeground(FG_NOTIF_ID, buildPersistentNotification())
        registerNetworkMonitor()
        startListeningLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val session = SessionManager(this)
        if (session.token.isNullOrBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (streamJob?.isActive != true) {
            startListeningLoop()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterNetworkMonitor()
        try {
            activeCall?.cancel()
        } catch (_: Exception) {
        }
        streamJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun hasActiveInternet(): Boolean {
        val cm = connectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun registerNetworkMonitor() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        connectivityManager = cm
        isNetworkAvailable = hasActiveInternet()
        if (isNetworkAvailable) {
            networkAvailableSignal.complete(Unit)
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                isNetworkAvailable = true
                networkAvailableSignal.complete(Unit)
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val connected = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                isNetworkAvailable = connected
                if (connected) {
                    networkAvailableSignal.complete(Unit)
                }
            }

            override fun onLost(network: Network) {
                val stillOnline = hasActiveInternet()
                isNetworkAvailable = stillOnline
                if (!stillOnline) {
                    if (networkAvailableSignal.isCompleted) {
                        networkAvailableSignal = CompletableDeferred()
                    }
                    try {
                        activeCall?.cancel()
                    } catch (_: Exception) {
                    }
                }
            }
        }
        networkCallback = callback

        try {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, callback)
        } catch (_: Exception) {
            isNetworkAvailable = true
            networkAvailableSignal.complete(Unit)
        }
    }

    private fun unregisterNetworkMonitor() {
        val cm = connectivityManager
        val cb = networkCallback
        if (cm != null && cb != null) {
            try {
                cm.unregisterNetworkCallback(cb)
            } catch (_: Exception) {
            }
        }
        networkCallback = null
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val fgChannel = NotificationChannel(
                FG_CHANNEL_ID,
                "GUJJAR Live OTP Background Connection",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Keeps live OTP alerts active even when app is closed"
                setShowBadge(false)
            }
            nm.createNotificationChannel(fgChannel)

            val alertChannel = NotificationChannel(
                ALERT_CHANNEL_ID,
                "Instant OTP Pop-up Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Heads-up lock-screen notifications when a new OTP arrives"
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(alertChannel)
        }
    }

    private fun buildPersistentNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, FG_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle("GUJJAR Live OTP Active")
            .setContentText("Listening for incoming OTPs in background")
            .setContentIntent(pi)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }

    private fun startListeningLoop() {
        streamJob?.cancel()
        streamJob = serviceScope.launch {
            val gson = Gson()
            val prefs = getSharedPreferences("gujjar_otp_dedup", Context.MODE_PRIVATE)
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .retryOnConnectionFailure(false)
                .build()

            var backoffIndex = 0

            while (isActive) {
                val session = SessionManager(this@OtpListenerService)
                val token = session.token
                if (token.isNullOrBlank()) {
                    stopSelf()
                    break
                }

                if (!isNetworkAvailable && !hasActiveInternet()) {
                    if (networkAvailableSignal.isCompleted) {
                        networkAvailableSignal = CompletableDeferred()
                    }
                    networkAvailableSignal.await()
                    backoffIndex = 0
                }

                var authRejected = false

                try {
                    val streamUrl = "${session.baseUrl.trimEnd('/')}/api/otps/stream?token=$token"
                    val req = Request.Builder()
                        .url(streamUrl)
                        .addHeader("Accept", "text/event-stream")
                        .addHeader("Cache-Control", "no-cache")
                        .build()

                    val call = client.newCall(req)
                    activeCall = call

                    call.execute().use { response ->
                        if (response.code == 401 || response.code == 403) {
                            authRejected = true
                        } else if (response.isSuccessful) {
                            backoffIndex = 0
                            sendBroadcast(
                                Intent(ACTION_SSE_CONNECTED).apply {
                                    setPackage(packageName)
                                }
                            )

                            val source = response.body?.source()
                            var currentEvent = ""
                            while (isActive && source != null && !source.exhausted()) {
                                val line = source.readUtf8Line() ?: break
                                if (line.startsWith("event:")) {
                                    currentEvent = line.removePrefix("event:").trim()
                                } else if (line.startsWith("data:") && currentEvent == "otp") {
                                    val rawJson = line.removePrefix("data:").trim()
                                    val otp = gson.fromJson(rawJson, OtpMessageDto::class.java)
                                    val lastSeenId = prefs.getInt("last_alerted_otp_id", 0)
                                    val isDuplicate = synchronized(recentProcessedIds) {
                                        otp.id <= lastSeenId || !recentProcessedIds.add(otp.id)
                                    }
                                    if (!isDuplicate) {
                                        prefs.edit().putInt("last_alerted_otp_id", otp.id).apply()
                                        showHeadsUpPopup(otp)
                                        val bcast = Intent(ACTION_NEW_OTP).apply {
                                            setPackage(packageName)
                                            putExtra(EXTRA_OTP_JSON, rawJson)
                                        }
                                        sendBroadcast(bcast)
                                    }
                                    currentEvent = ""
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                } finally {
                    activeCall = null
                }

                if (authRejected) {
                    stopSelf()
                    break
                }

                if (!isActive) break

                if (isNetworkAvailable || hasActiveInternet()) {
                    val baseDelay = BACKOFF_DELAYS_MS[backoffIndex.coerceAtMost(BACKOFF_DELAYS_MS.lastIndex)]
                    val jitter = Random.nextLong(250L, 1_250L)
                    delay(baseDelay + jitter)
                    if (backoffIndex < BACKOFF_DELAYS_MS.lastIndex) {
                        backoffIndex++
                    }
                }
            }
        }
    }

    private fun showHeadsUpPopup(otp: OtpMessageDto) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            otp.id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (otp.otpCode.isNotBlank()) {
            "OTP: ${otp.otpCode} • ${otp.sender}"
        } else {
            "New SMS • ${otp.sender}"
        }

        val notif = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle(title)
            .setContentText("${otp.phoneNumber}: ${otp.messageText}")
            .setStyle(NotificationCompat.BigTextStyle().bigText("${otp.phoneNumber}\n${otp.messageText}"))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(otp.id, notif)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        OtpListenerService.start(context)
    }
}
