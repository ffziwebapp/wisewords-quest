package com.wisewords.quest

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.wisewords.quest.data.Content
import com.wisewords.quest.data.Repo
import com.wisewords.quest.notify.Reminders
import com.wisewords.quest.ui.App
import com.wisewords.quest.ui.WiseWordsTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Content.load(this)
        Reminders.createChannel(this)
        Reminders.scheduleAll(this)
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                tts?.setSpeechRate(0.85f)
                ttsReady = true
            }
        }
        val repo = Repo(this)
        setContent {
            WiseWordsTheme {
                App(repo = repo, speak = { text ->
                    if (ttsReady) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ww")
                })
            }
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
