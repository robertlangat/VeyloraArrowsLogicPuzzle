package com.mobitech.arrovexa

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.mobitech.arrovexa.audio.AudioManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class ArrovexaApp : Application() {
    @Inject lateinit var audio: AudioManager

    override fun onCreate() {
        super.onCreate()
        // Music plays only while the app is visible; nothing runs in the background.
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = audio.onForeground()
            override fun onStop(owner: LifecycleOwner) = audio.onBackground()
        })
    }
}
