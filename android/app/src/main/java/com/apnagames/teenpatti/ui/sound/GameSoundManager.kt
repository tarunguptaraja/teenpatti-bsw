package com.apnagames.teenpatti.ui.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION
import android.media.AudioAttributes.USAGE_GAME
import android.media.SoundPool

/**
 * Soft, weighted sound layer for table events. All sounds short (&lt;1s).
 * Respect system volume; optional in-game mute.
 * Add OGG/MP3 to res/raw: deal, chip, bet, win/winning, pot_big.
 */
class GameSoundManager(context: Context) {

    private val appContext = context.applicationContext
    private var soundPool: SoundPool? = null
    private val loadedIds = mutableMapOf<String, Int>()
    private val pendingBySampleId = mutableMapOf<Int, String>()
    private var muted = false

    @Volatile
    private var timerStreamId: Int = 0

    init {
        try {
            val attrs = AudioAttributes.Builder().setUsage(USAGE_GAME)
                .setContentType(CONTENT_TYPE_SONIFICATION).build()
            soundPool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build()
            soundPool?.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) pendingBySampleId.remove(sampleId)
                    ?.let { name -> loadedIds[name] = sampleId }
            }
            loadSounds()
        } catch (t: Throwable) {
            // SoundPool.Builder or AudioAttributes might not be available in some environments like IDE Preview
            soundPool = null
        }
    }

    private fun loadSounds() {
        listOf(
            "deal",
            "chip",
            "bet",
            "win",
            "winning",
            "pot_big",
            "timer_tick",
            "timer",
            "blind_voiceover_sfx",
            "card_move_sfx",
            "chaal_voiceover_sfx",
            "lose_sfx",
            "pack_voiceover_sfx",
            "poker_chips_collect_sfx",
            "show_voiceover_sfx",
            "turn_change_sfx",
            "win_sfx",
            "timetick"
        ).forEach { name ->
            val resId = appContext.resources.getIdentifier(name, "raw", appContext.packageName)
            if (resId != 0) {
                val sampleId = soundPool?.load(appContext, resId, 1) ?: 0
                if (sampleId != 0) pendingBySampleId[sampleId] = name
            }
        }
    }

    fun setMuted(muted: Boolean) {
        this.muted = muted
    }

    fun playBlindVoiceover() = play("blind_voiceover_sfx")
    fun playCardMove() = play("card_move_sfx")
    fun playChaalVoiceover() = play("chaal_voiceover_sfx")
    fun playLose() = play("lose_sfx")
    fun playPackVoiceover() = play("pack_voiceover_sfx")
    fun playPokerChipsCollect() = play("poker_chips_collect_sfx")
    fun playShowVoiceover() = play("show_voiceover_sfx")
    fun playTurnChange() = play("turn_change_sfx")

    fun playDeal() = play("deal")
    fun playChip() = play("chip")
    fun playBet() = play("bet")
    fun playWin() = play("win_sfx")
    fun playPotBig() = play("pot_big")
    fun playTimerTick() {
        play("timetick")
    }

    fun stopTimerTick() {
        val streamId = timerStreamId
        if (streamId != 0) {
            soundPool?.stop(streamId)
            timerStreamId = 0
        }
    }

    private fun play(name: String) {
        if (muted) return
        val soundId = loadedIds[name] ?: return
        val volume = volumeFor(name)
        soundPool?.play(soundId, volume, volume, 1, 0, 1f)
    }

    private fun playIfLoaded(name: String): Boolean {
        if (muted) return false
        val soundId = loadedIds[name] ?: return false
        val volume = volumeFor(name)
        soundPool?.play(soundId, volume, volume, 1, 0, 1f)
        return true
    }

    private fun playTimerTickIfLoaded(name: String): Boolean {
        if (muted) return false
        val soundId = loadedIds[name] ?: return false
        val volume = volumeFor(name)
        timerStreamId = soundPool?.play(soundId, volume, volume, 1, 0, 1f) ?: 0
        return timerStreamId != 0
    }

    private fun playTimerTickFallback(name: String) {
        if (muted) return
        val soundId = loadedIds[name] ?: return
        val volume = volumeFor(name)
        timerStreamId = soundPool?.play(soundId, volume, volume, 1, 0, 1f) ?: 0
    }

    private fun volumeFor(name: String): Float = when (name) {
        "timer_tick", "timer" -> 0.22f
        "deal" -> 0.32f
        "chip", "bet" -> 0.36f
        "pot_big" -> 0.42f
        "winning", "win" -> 0.50f
        "card_move_sfx" -> 0.99f
        "timetick" -> 0.8f
        else -> 0.35f
    }

    fun release() {
        stopTimerTick()
        soundPool?.release()
        soundPool = null
        loadedIds.clear()
    }
}
