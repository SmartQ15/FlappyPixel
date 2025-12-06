package com.flappypixel.game.activities

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.flappypixel.game.FlappyPixelApp
import com.flappypixel.game.R
import com.flappypixel.game.data.BirdShop
import com.flappypixel.game.utils.AssetManager
import com.flappypixel.game.utils.SoundManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    
    private lateinit var assetManager: AssetManager
    
    private lateinit var highScoreText: TextView
    private lateinit var coinsText: TextView
    private lateinit var birdPreview: ImageView
    private lateinit var playButton: Button
    private lateinit var shopButton: Button
    private lateinit var leaderboardButton: Button
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        assetManager = AssetManager(this)
        
        initViews()
        setupClickListeners()
        loadData()
        
        // Pulse animation for play button
        animatePlayButton()
    }
    
    private fun animatePlayButton() {
        playButton.animate()
            .scaleX(1.05f)
            .scaleY(1.05f)
            .setDuration(600)
            .withEndAction {
                if (!isFinishing) {
                    playButton.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(600)
                        .withEndAction {
                            if (!isFinishing) {
                                animatePlayButton()
                            }
                        }
                        .start()
                }
            }
            .start()
    }
    
    private fun initViews() {
        highScoreText = findViewById(R.id.highScoreText)
        coinsText = findViewById(R.id.coinsText)
        birdPreview = findViewById(R.id.birdPreview)
        playButton = findViewById(R.id.playButton)
        shopButton = findViewById(R.id.shopButton)
        leaderboardButton = findViewById(R.id.leaderboardButton)
    }
    
    private fun setupClickListeners() {
        playButton.setOnClickListener {
            FlappyPixelApp.sound.playSound(SoundManager.SoundType.BUTTON)
            startActivity(Intent(this, GameActivity::class.java))
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }
        
        shopButton.setOnClickListener {
            FlappyPixelApp.sound.playSound(SoundManager.SoundType.BUTTON)
            startActivity(Intent(this, ShopActivity::class.java))
            overridePendingTransition(R.anim.slide_up, R.anim.fade_out)
        }
        
        leaderboardButton.setOnClickListener {
            FlappyPixelApp.sound.playSound(SoundManager.SoundType.BUTTON)
            startActivity(Intent(this, LeaderboardActivity::class.java))
            overridePendingTransition(R.anim.slide_up, R.anim.fade_out)
        }
    }
    
    private fun loadData() {
        lifecycleScope.launch {
            val highScore = FlappyPixelApp.gameData.highScoreFlow.first()
            val coins = FlappyPixelApp.gameData.coinsFlow.first()
            val selectedBird = FlappyPixelApp.gameData.selectedBirdFlow.first()
            
            highScoreText.text = "Best: $highScore"
            coinsText.text = "💰 $coins"
            
            // Show selected bird
            updateBirdPreview(selectedBird)
        }
    }
    
    private fun updateBirdPreview(birdId: Int) {
        val frames = assetManager.getBirdFrames(birdId)
        if (frames.isNotEmpty()) {
            // Scale up for preview
            val scale = 3
            val original = frames[1] // Middle frame
            val scaled = Bitmap.createScaledBitmap(
                original,
                original.width * scale,
                original.height * scale,
                false
            )
            birdPreview.setImageBitmap(scaled)
        }
    }
    
    override fun onResume() {
        super.onResume()
        loadData()
        
        // Update sound settings
        lifecycleScope.launch {
            val soundEnabled = FlappyPixelApp.gameData.soundEnabledFlow.first()
            val vibrationEnabled = FlappyPixelApp.gameData.vibrationEnabledFlow.first()
            FlappyPixelApp.sound.setSoundEnabled(soundEnabled)
            FlappyPixelApp.sound.setVibrationEnabled(vibrationEnabled)
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        assetManager.clearCache()
    }
}
