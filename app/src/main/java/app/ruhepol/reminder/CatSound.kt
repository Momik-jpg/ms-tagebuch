package app.ruhepol.reminder

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import app.ruhepol.R

/**
 * Ton für Erinnerungen (User-Wunsch: Erinnerungen sind IMMER hörbar, auch wenn das Handy auf lautlos
 * oder vibrieren steht). Gespielt wird über den Wecker-Kanal, die Lautstärke ist also die Wecker-Lautstärke.
 * Katzen-Modus: echte Miaus der Katze, abwechselnd (nie zweimal dasselbe hintereinander).
 * Sonst: bei normalem Klingelmodus klingt der Kanal selbst; auf lautlos spielt die App den Standardton.
 */
object CatSound {
    val MEOWS = intArrayOf(R.raw.meow_1, R.raw.meow_2, R.raw.meow_3, R.raw.meow_4, R.raw.meow_5)

    private val ALARM: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    fun remind(ctx: Context, cat: Boolean, count: Int) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (!nm.areNotificationsEnabled()) return
        val app = ctx.applicationContext
        if (cat) {
            val prefs = ctx.getSharedPreferences("cat_sound", Context.MODE_PRIVATE)
            val next = prefs.getInt("next", 0)
            prefs.edit().putInt("next", (next + count) % MEOWS.size).apply()
            playChain(app, List(count) { MEOWS[(next + it) % MEOWS.size] }, 0)
        } else {
            val am = ctx.getSystemService(AudioManager::class.java)
            if (am.ringerMode == AudioManager.RINGER_MODE_NORMAL) return // Kanal klingt selbst
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) ?: return
            runCatching {
                MediaPlayer().apply {
                    setAudioAttributes(ALARM)
                    setDataSource(app, uri)
                    setOnCompletionListener { it.release() }
                    setOnErrorListener { p, _, _ -> p.release(); true }
                    prepare(); start()
                }
            }
        }
    }

    /** Für das Easter Egg: ein bestimmtes Miau abspielen (normaler Medien-Ton). */
    private var preview: MediaPlayer? = null
    fun preview(ctx: Context, res: Int) {
        preview?.release()
        val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        val am = ctx.getSystemService(AudioManager::class.java)
        preview = MediaPlayer.create(ctx.applicationContext, res, attrs, am.generateAudioSessionId())?.apply {
            setOnCompletionListener { it.release(); if (preview === it) preview = null }
            start()
        }
    }

    /** Easter Egg: alle Miaus nacheinander. */
    fun previewAll(ctx: Context) {
        preview?.release(); preview = null
        playChain(ctx.applicationContext, MEOWS.toList(), 0, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(), gapMs = 350)
    }

    private fun playChain(ctx: Context, ids: List<Int>, i: Int, attrs: AudioAttributes = ALARM, gapMs: Long = 0) {
        if (i >= ids.size) return
        val am = ctx.getSystemService(AudioManager::class.java)
        val mp = MediaPlayer.create(ctx, ids[i], attrs, am.generateAudioSessionId()) ?: return
        mp.setOnCompletionListener {
            it.release()
            if (gapMs > 0) android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ playChain(ctx, ids, i + 1, attrs, gapMs) }, gapMs)
            else playChain(ctx, ids, i + 1, attrs, gapMs)
        }
        mp.setOnErrorListener { p, _, _ -> p.release(); true }
        mp.start()
    }
}
