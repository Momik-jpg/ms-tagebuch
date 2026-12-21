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

    private fun playChain(ctx: Context, ids: List<Int>, i: Int) {
        if (i >= ids.size) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val mp = MediaPlayer.create(ctx, ids[i], attrs, ctx.getSystemService(AudioManager::class.java).generateAudioSessionId()) ?: return
        mp.setOnCompletionListener { it.release(); playChain(ctx, ids, i + 1) }
        mp.setOnErrorListener { p, _, _ -> p.release(); true }
        mp.start()
    }
}
