package app.ruhepol

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.ruhepol.reminder.Reminders
import app.ruhepol.ui.AppViewModel
import app.ruhepol.ui.RuhepolRoot
import app.ruhepol.ui.theme.RuhepolTheme
import app.ruhepol.data.ThemeMode

class MainActivity : AppCompatActivity() {
    private val vm: AppViewModel by viewModels()
    private var unlocked by mutableStateOf(false)
    private var openEntryRequest by mutableStateOf(0)
    private var backgroundSince = 0L

    companion object {
        /** Nach 60 Sekunden im Hintergrund wird die App wieder gesperrt. */
        private const val RELOCK_MS = 60_000L
        fun authenticators(): Int =
            if (Build.VERSION.SDK_INT >= 30) BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            else BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Keine Screenshots, keine Vorschau im App-Wechsler, kein Bildschirm-Mitschnitt
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)
        enableEdgeToEdge()
        if (intent?.getBooleanExtra(Reminders.EXTRA_OPEN_ENTRY, false) == true) openEntryRequest++

        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) { backgroundSince = SystemClock.elapsedRealtime() }
            override fun onStart(owner: LifecycleOwner) {
                if (backgroundSince > 0 && SystemClock.elapsedRealtime() - backgroundSince > RELOCK_MS) unlocked = false
            }
        })

        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            val s = settings
            RuhepolTheme(
                mode = s?.theme ?: ThemeMode.SYSTEM,
                calm = s?.calmMode ?: false,
                largeText = s?.largeText ?: false,
                highContrast = s?.highContrast ?: false,
            ) {
                // Alles liegt auf einer Fläche mit passender Textfarbe: so gibt es nie dunklen Text auf dunklem Grund.
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
                if (s != null) {
                    val locked = s.appLock && !unlocked
                    LaunchedEffect(locked) { if (!locked) { vm.open(); app.ruhepol.sync.SyncService.start(this@MainActivity); app.ruhepol.sync.SyncService.syncNow(this@MainActivity) } }
                    LaunchedEffect(s.allowScreenshots) { applyScreenshotPolicy(s.allowScreenshots) }
                    RuhepolRoot(
                        vm = vm,
                        settings = s,
                        locked = locked,
                        onUnlock = { promptUnlock() },
                        openEntryRequest = openEntryRequest,
                    )
                    LaunchedEffect(Unit) { if (s.appLock && !unlocked) promptUnlock() }
                }
                }
            }
        }
    }

    /** Screenshots nur, wenn man es in den Einstellungen bewusst erlaubt. Die Sperre bleibt aktiv, solange die App gesperrt ist. */
    private fun applyScreenshotPolicy(allow: Boolean) {
        if (allow) window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(allow)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(Reminders.EXTRA_OPEN_ENTRY, false)) openEntryRequest++
    }

    fun canUseLock(): Boolean = BiometricManager.from(this).canAuthenticate(authenticators()) == BiometricManager.BIOMETRIC_SUCCESS

    fun promptUnlock(onSuccess: () -> Unit = {}) {
        if (!canUseLock()) { unlocked = true; onSuccess(); return }
        val prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { unlocked = true; onSuccess() }
        })
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.lock_prompt_title))
                .setSubtitle(getString(R.string.lock_prompt_sub))
                .setAllowedAuthenticators(authenticators())
                .build()
        )
    }
}
