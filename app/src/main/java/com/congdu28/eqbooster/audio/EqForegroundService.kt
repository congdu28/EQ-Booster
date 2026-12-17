package com.congdu28.eqbooster.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.audiofx.AudioEffect
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.congdu28.eqbooster.MainActivity
import com.congdu28.eqbooster.R
import com.congdu28.eqbooster.data.DeviceProfileCatalog
import com.congdu28.eqbooster.data.EqRepository
import com.congdu28.eqbooster.model.AudioBrandTuningsCatalog
import com.congdu28.eqbooster.model.BoostModesCatalog
import com.congdu28.eqbooster.model.HardwareAudioInfo
import com.congdu28.eqbooster.model.OutputRoute
import com.congdu28.eqbooster.model.ServiceRuntimeState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

class EqForegroundService : Service() {
    // Dedicated sequential worker thread keeps native AudioFlinger IPC off Main Thread and avoids race conditions
    private val dspExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "EqDspWorker").apply { priority = Thread.NORM_PRIORITY }
    }
    private val dspDispatcher = dspExecutor.asCoroutineDispatcher()
    private val serviceScope = CoroutineScope(SupervisorJob() + dspDispatcher)

    private lateinit var repository: EqRepository
    private val sessionManager = AudioSessionManager { sessionId ->
        onDspControlLost(sessionId)
    }
    private lateinit var outputMonitor: OutputRouteMonitor
    private lateinit var audioManager: AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var playbackCallbackRegistered = false
    private var idleSuspendJob: Job? = null
    private var healJob: Job? = null

    @Volatile
    private var needsHealOnPlayback = false

    @Volatile
    private var lastHealAtMs = 0L

    @Volatile
    private var lastPlaybackActive = true

    @Volatile
    private var currentRouteSnapshot = OutputRouteSnapshot(OutputRoute.SPEAKER, "Loa điện thoại")

    @Volatile
    private var currentHardwareInfo: HardwareAudioInfo? = null

    @Volatile
    private var isBypassed = false
    private var receiverRegistered = false
    private var lastNotificationKey: String? = null

    private val audioSessionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            val sessionId = intent.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, AudioEffect.ERROR)
            val action = intent.action ?: return
            if (sessionId <= 0) return

            serviceScope.launch {
                val snapshot = when (action) {
                    AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION ->
                        sessionManager.onSessionOpened(sessionId)
                    AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION ->
                        sessionManager.onSessionClosed(sessionId)
                    else -> return@launch
                }
                publishRuntimeState(snapshot)
            }
        }
    }

    private val playbackCallback = object : AudioManager.AudioPlaybackCallback() {
        override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
            val activeNow = !configs.isNullOrEmpty() || runCatching { audioManager.isMusicActive }.getOrDefault(false)
            handlePlaybackStateChange(activeNow)
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = EqRepository.getInstance(this)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        createNotificationChannel()
        promoteToForeground()

        outputMonitor = OutputRouteMonitor(this) { routeSnap ->
            serviceScope.launch {
                currentRouteSnapshot = routeSnap
                refreshHardwareSnapshot(routeSnap.route)
                val cur = repository.settings.value
                if (cur.activeOutputRoute != routeSnap.route ||
                    cur.activeDeviceKey != routeSnap.deviceKey ||
                    cur.activeDeviceDisplayName != routeSnap.deviceName
                ) {
                    repository.setActiveOutputRoute(
                        route = routeSnap.route,
                        deviceKey = routeSnap.deviceKey,
                        deviceDisplayName = routeSnap.deviceName
                    )
                } else {
                    applyRepositorySettings()
                }
            }
        }
        outputMonitor.start()

        runCatching {
            audioManager.registerAudioPlaybackCallback(playbackCallback, mainHandler)
            playbackCallbackRegistered = true
        }
        val initiallyActive = runCatching {
            audioManager.isMusicActive || audioManager.activePlaybackConfigurations.isNotEmpty()
        }.getOrDefault(true)
        lastPlaybackActive = initiallyActive
        if (!initiallyActive) {
            scheduleIdleSuspendIfEligible()
        }

        val filter = IntentFilter().apply {
            addAction(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
            addAction(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
        }
        ContextCompat.registerReceiver(
            this,
            audioSessionReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        receiverRegistered = true

        serviceScope.launch {
            // StateFlow is natively conflated; pacing collects at ~50Hz max during slider drags
            repository.settings.collect {
                applyRepositorySettings()
                delay(20L)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        promoteToForeground()
        when (intent?.action) {
            ACTION_TOGGLE_MASTER -> {
                val next = !repository.settings.value.isMasterEnabled
                repository.setMasterEnabled(next)
                if (!next) {
                    idleSuspendJob?.cancel()
                    healJob?.cancel()
                    needsHealOnPlayback = false
                    serviceScope.launch {
                        sessionManager.releaseAll()
                        publishRuntimeState(
                            ServiceRuntimeState(
                                isServiceRunning = false,
                                isMasterEnabled = false,
                                activeEngineLabel = "Đang tạm nghỉ",
                                activeOutputRoute = currentRouteSnapshot.route,
                                outputDeviceName = currentRouteSnapshot.deviceName,
                                statusMessage = "EQ đang tắt"
                            )
                        )
                        EqQuickSettingsTileService.requestSync(this@EqForegroundService)
                        stopSelf()
                    }
                    return START_NOT_STICKY
                }
                EqQuickSettingsTileService.requestSync(this)
            }
            ACTION_BYPASS_ON -> {
                serviceScope.launch {
                    isBypassed = true
                    publishRuntimeState(sessionManager.setBypassed(true))
                }
            }
            ACTION_BYPASS_OFF -> {
                serviceScope.launch {
                    isBypassed = false
                    publishRuntimeState(sessionManager.setBypassed(false))
                }
            }
            ACTION_STOP_SERVICE -> {
                repository.setMasterEnabled(false)
                EqQuickSettingsTileService.requestSync(this)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                serviceScope.launch {
                    applyRepositorySettings()
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            runCatching { unregisterReceiver(audioSessionReceiver) }
            receiverRegistered = false
        }
        if (playbackCallbackRegistered) {
            runCatching { audioManager.unregisterAudioPlaybackCallback(playbackCallback) }
            playbackCallbackRegistered = false
        }
        mainHandler.removeCallbacksAndMessages(null)
        idleSuspendJob?.cancel()
        healJob?.cancel()
        if (::outputMonitor.isInitialized) {
            outputMonitor.stop()
        }
        serviceScope.cancel()
        runCatching { sessionManager.releaseAll() }
        runCatching { dspDispatcher.close() }
        dspExecutor.shutdownNow()
        _runtimeState.value = _runtimeState.value.copy(
            isServiceRunning = false,
            attachedSessionsCount = 0,
            globalSessionAttached = false,
            statusMessage = "Dịch vụ âm thanh đã dừng"
        )
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun handlePlaybackStateChange(activeNow: Boolean) {
        val wasActive = lastPlaybackActive
        lastPlaybackActive = activeNow

        if (activeNow) {
            idleSuspendJob?.cancel()
            serviceScope.launch {
                if (!repository.settings.value.isMasterEnabled) return@launch
                if (_runtimeState.value.isIdleSuspended) {
                    val woke = sessionManager.setIdleSuspended(false)
                    publishRuntimeState(woke)
                    val brandTuning = AudioBrandTuningsCatalog.findById(
                        repository.settings.value.currentProfile().audioBrandTuningId
                    )
                    val devModel = DeviceProfileCatalog.findById(
                        repository.deviceProfiles,
                        repository.settings.value.currentProfile().deviceProfileId
                    ).modelName
                    updateNotification(true, brandTuning.brandName, devModel)
                } else if (needsHealOnPlayback || !wasActive) {
                    val now = System.currentTimeMillis()
                    val modeNormal = runCatching { audioManager.mode == AudioManager.MODE_NORMAL }.getOrDefault(true)
                    if (modeNormal && (now - lastHealAtMs >= HEAL_COOLDOWN_MS || needsHealOnPlayback)) {
                        val healed = sessionManager.healIfControlLost()
                        if (healed != null) {
                            lastHealAtMs = now
                            publishRuntimeState(healed)
                        }
                        needsHealOnPlayback = false
                    }
                }
            }
        } else {
            scheduleIdleSuspendIfEligible()
        }
    }

    private fun scheduleIdleSuspendIfEligible() {
        idleSuspendJob?.cancel()
        val settings = repository.settings.value
        if (!settings.smartIdleEnabled || !settings.isMasterEnabled) return

        idleSuspendJob = serviceScope.launch {
            delay(IDLE_SUSPEND_DELAY_MS)
            val latest = repository.settings.value
            if (!latest.smartIdleEnabled || !latest.isMasterEnabled) return@launch
            val stillSilent = runCatching {
                !audioManager.isMusicActive && audioManager.activePlaybackConfigurations.isEmpty()
            }.getOrDefault(false)
            if (stillSilent && !_runtimeState.value.isIdleSuspended) {
                val idleSnapshot = sessionManager.setIdleSuspended(true)
                publishRuntimeState(idleSnapshot)
            }
        }
    }

    private fun onDspControlLost(@Suppress("UNUSED_PARAMETER") sessionId: Int) {
        needsHealOnPlayback = true
        healJob?.cancel()
        healJob = serviceScope.launch {
            delay(SELF_HEAL_DEBOUNCE_MS)
            val settings = repository.settings.value
            if (!settings.isMasterEnabled || _runtimeState.value.isIdleSuspended) return@launch
            val modeNormal = runCatching { audioManager.mode == AudioManager.MODE_NORMAL }.getOrDefault(true)
            if (!modeNormal) return@launch
            val now = System.currentTimeMillis()
            if (now - lastHealAtMs < HEAL_COOLDOWN_MS) return@launch

            val healed = sessionManager.healIfControlLost()
            if (healed != null) {
                lastHealAtMs = now
                needsHealOnPlayback = false
                publishRuntimeState(healed)
            }
        }
    }

    private fun refreshHardwareSnapshot(route: OutputRoute) {
        val inspected = runCatching { HardwareAudioInspector.inspect(this, route) }.getOrNull()
        if (inspected != null) {
            currentHardwareInfo = inspected
            _hardwareInfo.value = inspected
        }
    }

    private fun applyRepositorySettings() {
        val settings = repository.settings.value
        val profile = settings.currentProfile()
        val deviceProfile = DeviceProfileCatalog.findById(
            repository.deviceProfiles,
            profile.deviceProfileId
        )
        val boostMode = BoostModesCatalog.findById(profile.boostModeId)
        val brandTuning = AudioBrandTuningsCatalog.findById(profile.audioBrandTuningId)
        val hw = currentHardwareInfo ?: HardwareAudioInspector.inspect(this, currentRouteSnapshot.route).also {
            currentHardwareInfo = it
            _hardwareInfo.value = it
        }

        val snapshot = sessionManager.applyConfiguration(
            settings = settings,
            profile = profile,
            deviceProfile = deviceProfile,
            boostMode = boostMode,
            brandTuning = brandTuning,
            dspProfile = hw.dspProfile,
            activeRoute = currentRouteSnapshot.route,
            bypassed = isBypassed
        )
        publishRuntimeState(snapshot)
        updateNotification(
            isMasterEnabled = settings.isMasterEnabled,
            brandTitle = brandTuning.brandName,
            deviceModelTitle = deviceProfile.modelName
        )
        EqQuickSettingsTileService.requestSync(this)
    }

    private fun publishRuntimeState(snapshot: SessionApplySnapshot) {
        val settings = repository.settings.value
        val hw = currentHardwareInfo
        val formatLabel = hw?.let {
            "${it.outputCaps.maxSampleRateHz / 1000}kHz / ${it.outputCaps.bitDepthLabel}"
        } ?: ""

        _runtimeState.value = ServiceRuntimeState(
            isServiceRunning = settings.isMasterEnabled,
            isMasterEnabled = settings.isMasterEnabled,
            isBypassed = isBypassed,
            activeEngineLabel = snapshot.activeEngineLabel,
            attachedSessionsCount = snapshot.attachedSessionsCount,
            globalSessionAttached = snapshot.globalSessionAttached,
            activeOutputRoute = currentRouteSnapshot.route,
            outputDeviceName = currentRouteSnapshot.deviceName,
            chipsetSummary = hw?.socName ?: "",
            outputFormatLabel = formatLabel,
            appliedBandsDb = snapshot.appliedBandsDb,
            effectivePreAmpDb = snapshot.effectivePreAmpDb,
            isIdleSuspended = snapshot.isIdleSuspended,
            selfHealCount = snapshot.selfHealCount,
            statusMessage = snapshot.statusMessage,
            lastError = snapshot.lastError
        )
    }

    private fun publishRuntimeState(state: ServiceRuntimeState) {
        _runtimeState.value = state
    }

    private fun promoteToForeground() {
        val profile = repository.settings.value.currentProfile()
        val brandTuning = AudioBrandTuningsCatalog.findById(profile.audioBrandTuningId)
        val notification = buildNotification(
            isMasterEnabled = repository.settings.value.isMasterEnabled,
            brandTitle = brandTuning.brandName,
            deviceModelTitle = DeviceProfileCatalog.findById(
                repository.deviceProfiles,
                profile.deviceProfileId
            ).modelName
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(
        isMasterEnabled: Boolean,
        brandTitle: String,
        deviceModelTitle: String
    ) {
        val key = "$isMasterEnabled|$brandTitle|$deviceModelTitle|${currentRouteSnapshot.route}|${currentRouteSnapshot.deviceName}"
        if (key == lastNotificationKey) return
        lastNotificationKey = key

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(
            NOTIFICATION_ID,
            buildNotification(isMasterEnabled, brandTitle, deviceModelTitle)
        )
    }

    private fun buildNotification(
        isMasterEnabled: Boolean,
        brandTitle: String,
        deviceModelTitle: String
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, EqForegroundService::class.java).setAction(ACTION_TOGGLE_MASTER),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, EqForegroundService::class.java).setAction(ACTION_STOP_SERVICE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isMasterEnabled) {
            "EQ Booster • $brandTitle"
        } else {
            "EQ Booster • Đang tạm tắt"
        }
        val subtitle = "${currentRouteSnapshot.route.label}: ${currentRouteSnapshot.deviceName} • $deviceModelTitle"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_eq)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, if (isMasterEnabled) "Tắt EQ" else "Bật EQ", toggleIntent)
            .addAction(0, "Dừng", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_desc)
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "eq_booster_service"
        private const val NOTIFICATION_ID = 2026
        private const val IDLE_SUSPEND_DELAY_MS = 90_000L
        private const val SELF_HEAL_DEBOUNCE_MS = 1_500L
        private const val HEAL_COOLDOWN_MS = 5_000L

        const val ACTION_START_OR_UPDATE = "com.congdu28.eqbooster.ACTION_START_OR_UPDATE"
        const val ACTION_TOGGLE_MASTER = "com.congdu28.eqbooster.ACTION_TOGGLE_MASTER"
        const val ACTION_BYPASS_ON = "com.congdu28.eqbooster.ACTION_BYPASS_ON"
        const val ACTION_BYPASS_OFF = "com.congdu28.eqbooster.ACTION_BYPASS_OFF"
        const val ACTION_STOP_SERVICE = "com.congdu28.eqbooster.ACTION_STOP_SERVICE"

        private val _runtimeState = MutableStateFlow(ServiceRuntimeState())
        val runtimeState: StateFlow<ServiceRuntimeState> = _runtimeState.asStateFlow()

        private val _hardwareInfo = MutableStateFlow<HardwareAudioInfo?>(null)
        val hardwareInfo: StateFlow<HardwareAudioInfo?> = _hardwareInfo.asStateFlow()

        fun startOrUpdate(context: Context) {
            runCatching {
                val intent = Intent(context, EqForegroundService::class.java).setAction(ACTION_START_OR_UPDATE)
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun setBypassed(context: Context, bypassed: Boolean) {
            if (!_runtimeState.value.isServiceRunning) return
            val action = if (bypassed) ACTION_BYPASS_ON else ACTION_BYPASS_OFF
            val intent = Intent(context, EqForegroundService::class.java).setAction(action)
            runCatching { context.startService(intent) }
        }

        fun stopService(context: Context) {
            runCatching { context.stopService(Intent(context, EqForegroundService::class.java)) }
        }
    }
}
