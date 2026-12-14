package com.example.roguesweeper

import android.app.Application
import com.example.roguesweeper.data.file.MockProfileRepository

class RogueSweeperApp : Application() {
    override fun onCreate() {
        super.onCreate()
        MockProfileRepository.init(applicationContext)
    }
}
