package app.ruhepol.sync

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import app.ruhepol.MainActivity
import app.ruhepol.R
import app.ruhepol.RuhepolApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import javax.crypto.spec.SecretKeySpec
import kotlin.coroutines.resume

/**
 * Abgleich zwischen zwei gekoppelten Geräten im selben WLAN.
 * - Läuft nur, wenn gekoppelt. Lauscht nur an der WLAN-Adresse (nie über Mobilfunk).
 * - Geräte finden sich über Android-Netzwerkdienst-Suche (mDNS), Name enthält keine Personendaten.
 * - Alles wird mit dem bei der Kopplung erzeugten Schlüssel verschlüsselt (AES-256-GCM).
 */
class SyncService : Service() {
    companion object {
        const val ACTION_SYNC = "app.ruhepol.sync.NOW"
        private const val CH_SYNC = "sync"
        private const val NOTIF_ID = 77
        private const val TYPE = "_ruhepol._tcp."
        private val MAGIC = "RPS2".toByteArray()
        private val AAD_C = "RPS2-c".toByteArray()
        private val AAD_S = "RPS2-s".toByteArray()
        private const val MAX_FRAME = 64 * 1024 * 1024
        private const val PERIOD_MS = 30 * 60 * 1000L

        private val _lastSync = MutableStateFlow(0L)
        val lastSync: StateFlow<Long> = _lastSync
        private val _running = MutableStateFlow(false)
        val running: StateFlow<Boolean> = _running

        fun isPaired(ctx: Context) = ctx.getSharedPreferences("sync", MODE_PRIVATE).getBoolean("paired", false)
        fun setPairedFlag(ctx: Context, v: Boolean) = ctx.getSharedPreferences("sync", MODE_PRIVATE).edit().putBoolean("paired", v).apply()

        fun start(ctx: Context) {
            if (!isPaired(ctx)) return
            runCatching { ContextCompat.startForegroundService(ctx, Intent(ctx, SyncService::class.java)) }
        }

        fun syncNow(ctx: Context) {
            if (!isPaired(ctx)) return
            runCatching { ContextCompat.startForegroundService(ctx, Intent(ctx, SyncService::class.java).setAction(ACTION_SYNC)) }
        }

        fun stop(ctx: Context) { ctx.stopService(Intent(ctx, SyncService::class.java)) }

        fun loadLastSync(ctx: Context) {
            _lastSync.value = ctx.getSharedPreferences("sync", MODE_PRIVATE).getLong("last", 0L)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dataLock = Mutex()
    private val clientLock = Mutex()
    private var server: ServerSocket? = null
    private var acceptJob: Job? = null
    private var registration: NsdManager.RegistrationListener? = null
    private var myName: String? = null
    private val deviceTag = ByteArray(3).also(SecureRandom()::nextBytes).joinToString("") { "%02x".format(it) }
    private var wifi: Network? = null
    private var pairId = ""
    private var key: SecretKeySpec? = null
    private val repo get() = (application as RuhepolApp).repository
    private val nsd by lazy { getSystemService(NsdManager::class.java) }
    private val cm by lazy { getSystemService(ConnectivityManager::class.java) }

    private val netCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { wifi = network; scope.launch { startServer(); delay(2000); trySync() } }
        override fun onLinkPropertiesChanged(network: Network, lp: LinkProperties) { if (server == null) scope.launch { startServer() } }
        override fun onLost(network: Network) { if (wifi == network) { wifi = null; stopServer() } }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        loadLastSync(this)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_SYNC, getString(R.string.sync_channel), NotificationManager.IMPORTANCE_MIN).apply {
            setShowBadge(false); setSound(null, null); enableVibration(false)
        })
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n: Notification = NotificationCompat.Builder(this, CH_SYNC)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.sync_notif_title))
            .setContentText(getString(R.string.sync_notif_text))
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true).setSilent(true).setContentIntent(open)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        else startForeground(NOTIF_ID, n)
        _running.value = true

        scope.launch {
            repo.open()
            val p = repo.pair()
            if (p == null) { setPairedFlag(this@SyncService, false); stopSelf(); return@launch }
            pairId = p.first; key = SecretKeySpec(p.second, "AES")
            repo.onLocalChange = { syncSoon() }
            cm.registerNetworkCallback(
                NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(), netCallback,
            )
            while (true) { delay(PERIOD_MS); trySync() }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_SYNC) syncSoon(0)
        return START_STICKY
    }

    override fun onDestroy() {
        _running.value = false
        runCatching { cm.unregisterNetworkCallback(netCallback) }
        stopServer()
        (application as RuhepolApp).repository.onLocalChange = null
        scope.cancel()
        super.onDestroy()
    }

    private var pending: Job? = null
    private fun syncSoon(delayMs: Long = 4000) {
        pending?.cancel()
        pending = scope.launch { delay(delayMs); trySync() }
    }

    private fun wifiAddress(): InetAddress? {
        val n = wifi ?: return null
        return cm.getLinkProperties(n)?.linkAddresses?.map { it.address }?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
    }

    // ---------- Server: beantwortet das andere Gerät ----------
    private fun startServer() {
        if (server != null || key == null) return
        val addr = wifiAddress() ?: return
        val ss = runCatching { ServerSocket().apply { reuseAddress = true; bind(InetSocketAddress(addr, 0), 4) } }.getOrNull() ?: return
        server = ss
        acceptJob = scope.launch {
            while (!ss.isClosed) {
                val s = runCatching { ss.accept() }.getOrNull() ?: break
                launch { runCatching { serve(s) }; runCatching { s.close() } }
            }
        }
        val info = NsdServiceInfo().apply {
            serviceName = "rp-${pairId.take(8)}-$deviceTag"; serviceType = TYPE; port = ss.localPort
        }
        val l = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(si: NsdServiceInfo) { myName = si.serviceName }
            override fun onRegistrationFailed(si: NsdServiceInfo, code: Int) {}
            override fun onServiceUnregistered(si: NsdServiceInfo) {}
            override fun onUnregistrationFailed(si: NsdServiceInfo, code: Int) {}
        }
        registration = l
        runCatching { nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, l) }
    }

    private fun stopServer() {
        registration?.let { runCatching { nsd.unregisterService(it) } }
        registration = null
        runCatching { server?.close() }
        server = null
        acceptJob?.cancel()
    }

    private suspend fun serve(s: Socket) {
        val k = key ?: return
        s.soTimeout = 30_000
        val inp = DataInputStream(s.getInputStream().buffered())
        val out = DataOutputStream(s.getOutputStream().buffered())
        val magic = ByteArray(4); inp.readFully(magic)
        if (!magic.contentEquals(MAGIC)) return
        val remote = SyncMerge.fromJson(String(SyncCrypto.open(k, AAD_C, readFrame(inp)), Charsets.UTF_8))
        val merged = dataLock.withLock { mergeAndApply(remote) }
        writeFrame(out, SyncCrypto.seal(k, AAD_S, SyncMerge.toJson(merged).toByteArray(Charsets.UTF_8)))
        out.flush()
        markSynced()
    }

    // ---------- Client: fragt das andere Gerät an ----------
    private suspend fun trySync() {
        val k = key ?: return
        if (wifi == null || !clientLock.tryLock()) return
        try {
            val peer = findPeer() ?: return
            Socket().use { s ->
                s.connect(InetSocketAddress(peer.first, peer.second), 10_000)
                s.soTimeout = 60_000
                val out = DataOutputStream(s.getOutputStream().buffered())
                val inp = DataInputStream(s.getInputStream().buffered())
                val mine = repo.snapshot()
                out.write(MAGIC)
                writeFrame(out, SyncCrypto.seal(k, AAD_C, SyncMerge.toJson(mine).toByteArray(Charsets.UTF_8)))
                out.flush()
                val theirs = SyncMerge.fromJson(String(SyncCrypto.open(k, AAD_S, readFrame(inp)), Charsets.UTF_8))
                dataLock.withLock { mergeAndApply(theirs) }
            }
            markSynced()
        } catch (_: Exception) {
            // anderes Gerät nicht erreichbar oder falscher Schlüssel: später erneut
        } finally { clientLock.unlock() }
    }

    private suspend fun mergeAndApply(remote: Snapshot): Snapshot {
        val local = repo.snapshot()
        val merged = SyncMerge.merge(local, remote)
        if (SyncMerge.toJson(merged) != SyncMerge.toJson(SyncMerge.merge(local, local))) repo.applySynced(merged)
        return merged
    }

    private fun markSynced() {
        val now = System.currentTimeMillis()
        _lastSync.value = now
        getSharedPreferences("sync", MODE_PRIVATE).edit().putLong("last", now).apply()
    }

    /** Sucht das gekoppelte Gerät im WLAN (höchstens 15 Sekunden). */
    private suspend fun findPeer(): Pair<InetAddress, Int>? = withTimeoutOrNull(15_000) {
        val prefix = "rp-${pairId.take(8)}-"
        val found = suspendCancellableCoroutine<NsdServiceInfo?> { cont ->
            val dl = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(t: String) {}
                override fun onDiscoveryStopped(t: String) {}
                override fun onStartDiscoveryFailed(t: String, e: Int) { if (cont.isActive) cont.resume(null) }
                override fun onStopDiscoveryFailed(t: String, e: Int) {}
                override fun onServiceLost(si: NsdServiceInfo) {}
                override fun onServiceFound(si: NsdServiceInfo) {
                    val name = si.serviceName
                    if (name.startsWith(prefix) && name != myName && !name.endsWith(deviceTag) && cont.isActive) {
                        runCatching { nsd.stopServiceDiscovery(this) }
                        cont.resume(si)
                    }
                }
            }
            runCatching { nsd.discoverServices(TYPE, NsdManager.PROTOCOL_DNS_SD, dl) }.onFailure { if (cont.isActive) cont.resume(null) }
            cont.invokeOnCancellation { runCatching { nsd.stopServiceDiscovery(dl) } }
        } ?: return@withTimeoutOrNull null
        suspendCancellableCoroutine<Pair<InetAddress, Int>?> { cont ->
            @Suppress("DEPRECATION")
            nsd.resolveService(found, object : NsdManager.ResolveListener {
                override fun onResolveFailed(si: NsdServiceInfo, e: Int) { if (cont.isActive) cont.resume(null) }
                override fun onServiceResolved(si: NsdServiceInfo) {
                    @Suppress("DEPRECATION") val h = si.host
                    if (cont.isActive) cont.resume(if (h != null) h to si.port else null)
                }
            })
        }
    }

    private fun writeFrame(out: DataOutputStream, b: ByteArray) { out.writeInt(b.size); out.write(b) }
    private fun readFrame(inp: DataInputStream): ByteArray {
        val n = inp.readInt()
        require(n in 1..MAX_FRAME)
        return ByteArray(n).also { inp.readFully(it) }
    }
}
