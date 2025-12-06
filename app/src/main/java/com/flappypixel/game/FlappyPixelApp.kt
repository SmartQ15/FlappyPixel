package com.flappypixel.game

import android.app.Application
import com.flappypixel.game.data.GameDataManager
import com.flappypixel.game.utils.SoundManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FlappyPixelApp : Application() {
    
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    
    companion object {
        lateinit var instance: FlappyPixelApp
            private set
        
        lateinit var gameData: GameDataManager
            private set
        
        lateinit var sound: SoundManager
            private set
    }
    
    override fun onCreate() {
        super.onCreate()
        instance = this
        
        gameData = GameDataManager(this)
        sound = SoundManager(this)
        
        applicationScope.launch {
            gameData.loadData()
        }
    }
    
    override fun onTerminate() {
        super.onTerminate()
        sound.release()
    }
}
