package com.regina.quizisland

import android.app.Application
import com.regina.quizisland.audio.AudioSettings
import com.regina.quizisland.audio.Music
import com.regina.quizisland.audio.Sound
import com.regina.quizisland.billing.ProStore
import com.regina.quizisland.data.Content
import com.regina.quizisland.data.DailyChallenge
import com.regina.quizisland.data.GameProgress
import com.regina.quizisland.data.Onboarding
import com.regina.quizisland.data.PrefsStore
import com.regina.quizisland.data.QuizResume
import com.regina.quizisland.data.Island
import com.regina.quizisland.data.Level
import com.regina.quizisland.data.ProMode
import com.regina.quizisland.game.ProQuestions
import com.regina.quizisland.game.ProSession
import com.regina.quizisland.game.QuizSession

/** Holds the one-per-app objects: content, saved progress, audio and billing. */
class QuizIslandApp : Application() {
    fun newQuizSession(island: Island, level: Level) = QuizSession(island, level, content, progress.resume)

    fun newProSession(mode: ProMode, islandId: Int? = null) = ProSession(mode, islandId?.let { content.island(it) }) {
        ProQuestions.draw(mode, content, progress.daily, islandId)
    }

    lateinit var content: Content; private set
    lateinit var progress: GameProgress; private set
    lateinit var audioSettings: AudioSettings; private set
    lateinit var sound: Sound; private set
    lateinit var music: Music; private set
    lateinit var proStore: ProStore; private set
    lateinit var onboarding: Onboarding; private set

    override fun onCreate() {
        super.onCreate()
        val store = PrefsStore(this)
        content = Content.load(this)
        val daily = DailyChallenge(store, content.islands)
        progress = GameProgress(store, content, daily, QuizResume(store))
        audioSettings = AudioSettings(store)
        sound = Sound(this, audioSettings)
        music = Music(this, audioSettings)
        proStore = ProStore(this, progress)
        onboarding = Onboarding(store)
    }
}
