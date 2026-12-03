package com.regina.quizisland

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.regina.quizisland.ui.QuizIslandRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as QuizIslandApp
        setContent { QuizIslandRoot(app) }
    }

    override fun onStart() {
        super.onStart()
        val app = application as QuizIslandApp
        app.music.onForeground()
        app.proStore.start()
    }

    override fun onStop() {
        super.onStop()
        (application as QuizIslandApp).music.onBackground()
    }
}
