package com.decideit.app.core.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import com.decideit.app.R

object GameFx {
    @Volatile
    var soundEnabled: Boolean = true

    var reduceMotion = false

    private var pool: SoundPool? = null
    private var dropId = 0
    private var cheerId = 0
    private var hissId = 0
    private var coinId = 0
    private var diceId = 0
    private var loseId = 0

    fun init(context: Context) {
        if (pool != null) return
        val created = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
        pool = created
        val app = context.applicationContext
        dropId = created.load(app, R.raw.sfx_drop, 1)
        cheerId = created.load(app, R.raw.sfx_cheer, 1)
        hissId = created.load(app, R.raw.sfx_hiss, 1)
        coinId = created.load(app, R.raw.sfx_coin, 1)
        diceId = created.load(app, R.raw.sfx_dice, 1)
        loseId = created.load(app, R.raw.sfx_lose, 1)
    }

    fun drop() = play(dropId, 0.55f)

    fun cheer() = play(cheerId, 0.9f)

    fun hiss() = play(hissId, 0.7f)

    fun coin() = play(coinId, 0.7f)

    fun dice() = play(diceId, 0.7f)

    fun lose() = play(loseId, 0.95f)

    fun bounce(view: View) {
        if (reduceMotion) return
        view.animate().cancel()
        view.scaleX = 0.92f
        view.scaleY = 0.92f
        view.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(280L)
            .setInterpolator(OvershootInterpolator(2.2f))
            .start()
    }

    fun celebrate(host: View) {
        cheer()
        burst(host)
    }

    fun commiserate(host: View) {
        lose()
        burst(host)
    }

    private fun burst(host: View) {
        if (reduceMotion) return
        bounce(host)
        val root = host.rootView as? ViewGroup ?: return
        val existing = root.findViewWithTag<ConfettiView>(CONFETTI_TAG)
        val overlay = existing ?: ConfettiView(host.context).also { view ->
            view.tag = CONFETTI_TAG
            view.isClickable = false
            view.isFocusable = false
            root.addView(
                view,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
        }
        overlay.burst()
    }

    private fun play(soundId: Int, volume: Float) {
        if (!soundEnabled || soundId == 0) return
        pool?.play(soundId, volume, volume, 1, 0, 1f)
    }

    private const val CONFETTI_TAG = "decideit_confetti"
}
