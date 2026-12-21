package app.ruhepol.reminder

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import app.ruhepol.R

/**
 * Spielt echte Miaus der Katze, abwechselnd (nie zweimal dasselbe hintereinander).
 * Respektiert lautlos/vibrieren, "Bitte nicht stören" und einen stummgeschalteten Kanal.
 */
object CatSound {
    private val MEOWS = intArrayOf(R.raw.meow_1, R.raw.meow_2, R.raw.meow_3, R.raw.meow_4, R.raw.meow_5)

    fun play(ctx: Context, channelId: String, count: Int) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val am = ctx.getSystemService(AudioManager::class.java)
        if (!nm.areNotificationsEnabled()) return
        if (nm.getNotificationChannel(channelId)?.importance?.let { it < NotificationManager.IMPORTANCE_DEFAULT } == true) return
        if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        if (nm.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL) return
        val prefs = ctx.getSharedPreferences("cat_sound", Context.MODE_PRIVATE)
        var next = prefs.getInt("next", 0)
        val order = List(count) { MEOWS[(next + it) % MEOWS.size] }
        next = (next + count) % MEOWS.size
        prefs.edit().putInt("next", next).apply()
        playChain(ctx.applicationContext, order, 0)
    }

    /**
     * Medikamente (User-Wunsch): auch wenn das Handy auf lautlos oder vibrieren steht, ertönt ein Ton –
     * über den Wecker-Kanal (Lautstärke = Wecker-Lautstärke). Im Katzen-Modus zwei Miaus, sonst der
     * normale Benachrichtigungston. Nur "Totale Stille" (Bitte nicht stören ohne Wecker) bleibt still.
     * Bei normalem Klingelmodus klingt es wie sonst auch (kein doppelter Ton).
     */
    fun playMed(ctx: Context, cat: Boolean, channelId: String) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val am = ctx.getSystemService(AudioManager::class.java)
        if (am.ringerMode == AudioManager.RINGER_MODE_NORMAL) { if (cat) play(ctx, channelId, 2); return }
        if (!nm.areNotificationsEnabled()) return
        if (nm.getNotificationChannel(channelId)?.importance?.let { it < NotificationManager.IMPORTANCE_DEFAULT } == true) return
        if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_NONE) return
        val app = ctx.applicationContext
        if (cat) {
            val prefs = ctx.getSharedPreferences("cat_sound", Context.MODE_PRIVATE)
            val next = prefs.getInt("next", 0)
            prefs.edit().putInt("next", (next + 2) % MEOWS.size).apply()
            playChain(app, List(2) { MEOWS[(next + it) % MEOWS.size] }, 0, AudioAttributes.USAGE_ALARM)
        } else {
            val uri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION) ?: return
            runCatching {
                MediaPlayer().apply {
                    setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    setDataSource(app, uri)
                    setOnCompletionListener { it.release() }
                    setOnErrorListener { p, _, _ -> p.release(); true }
                    prepare(); start()
                }
            }
        }
    }

    private fun playChain(ctx: Context, ids: List<Int>, i: Int, usage: Int = AudioAttributes.USAGE_NOTIFICATION) {
        if (i >= ids.size) return
        val attrs = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val mp = MediaPlayer.create(ctx, ids[i], attrs, ctx.getSystemService(AudioManager::class.java).generateAudioSessionId()) ?: return
        mp.setOnCompletionListener { it.release(); playChain(ctx, ids, i + 1, usage) }
        mp.setOnErrorListener { p, _, _ -> p.release(); true }
        mp.start()
    }
}
