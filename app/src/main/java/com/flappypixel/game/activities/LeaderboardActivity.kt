package com.flappypixel.game.activities

import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.flappypixel.game.FlappyPixelApp
import com.flappypixel.game.R
import com.flappypixel.game.utils.SoundManager
import com.google.android.material.switchmaterial.SwitchMaterial
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class LeaderboardActivity : AppCompatActivity() {
    
    private lateinit var backButton: ImageButton
    private lateinit var highScoreValue: TextView
    private lateinit var totalCoinsValue: TextView
    private lateinit var gamesPlayedValue: TextView
    private lateinit var totalScoreValue: TextView
    private lateinit var avgScoreValue: TextView
    private lateinit var soundSwitch: SwitchMaterial
    private lateinit var vibrationSwitch: SwitchMaterial
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_leaderboard)
        
        initViews()
        setupClickListeners()
        loadData()
    }
    
    private fun initViews() {
        backButton = findViewById(R.id.backButton)
        highScoreValue = findViewById(R.id.highScoreValue)
        totalCoinsValue = findViewById(R.id.totalCoinsValue)
        gamesPlayedValue = findViewById(R.id.gamesPlayedValue)
        totalScoreValue = findViewById(R.id.totalScoreValue)
        avgScoreValue = findViewById(R.id.avgScoreValue)
        soundSwitch = findViewById(R.id.soundSwitch)
        vibrationSwitch = findViewById(R.id.vibrationSwitch)
    }
    
    private fun setupClickListeners() {
        backButton.setOnClickListener {
            FlappyPixelApp.sound.playSound(SoundManager.SoundType.BUTTON)
            finish()
            overridePendingTransition(R.anim.fade_in, R.anim.slide_down)
        }
        
        soundSwitch.setOnCheckedChangeListener { _, isChecked ->
            FlappyPixelApp.sound.setSoundEnabled(isChecked)
            lifecycleScope.launch {
                FlappyPixelApp.gameData.setSoundEnabled(isChecked)
            }
            if (isChecked) {
                FlappyPixelApp.sound.playSound(SoundManager.SoundType.BUTTON)
            }
        }
        
        vibrationSwitch.setOnCheckedChangeListener { _, isChecked ->
            FlappyPixelApp.sound.setVibrationEnabled(isChecked)
            lifecycleScope.launch {
                FlappyPixelApp.gameData.setVibrationEnabled(isChecked)
            }
            if (isChecked) {
                FlappyPixelApp.sound.vibrate(SoundManager.VibrationType.SHORT)
            }
        }
    }
    
    private fun loadData() {
        lifecycleScope.launch {
            val highScore = FlappyPixelApp.gameData.getHighScore()
            val totalCoins = FlappyPixelApp.gameData.getCoins()
            val gamesPlayed = FlappyPixelApp.gameData.getGamesPlayed()
            val totalScore = FlappyPixelApp.gameData.getTotalScore()
            val avgScore = if (gamesPlayed > 0) totalScore / gamesPlayed else 0
            val soundEnabled = FlappyPixelApp.gameData.soundEnabledFlow.first()
            val vibrationEnabled = FlappyPixelApp.gameData.vibrationEnabledFlow.first()
            
            runOnUiThread {
                highScoreValue.text = highScore.toString()
                totalCoinsValue.text = totalCoins.toString()
                gamesPlayedValue.text = gamesPlayed.toString()
                totalScoreValue.text = totalScore.toString()
                avgScoreValue.text = avgScore.toString()
                soundSwitch.isChecked = soundEnabled
                vibrationSwitch.isChecked = vibrationEnabled
            }
        }
    }
}
