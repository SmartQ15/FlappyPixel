package com.flappypixel.game.activities

import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.flappypixel.game.FlappyPixelApp
import com.flappypixel.game.R
import com.flappypixel.game.game.GameEngine
import com.flappypixel.game.utils.AssetManager
import com.flappypixel.game.utils.SoundManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class GameActivity : AppCompatActivity(), GameEngine.GameCallback {
    
    private lateinit var gameContainer: FrameLayout
    private lateinit var gameEngine: GameEngine
    private lateinit var assetManager: AssetManager
    
    private lateinit var pauseButton: ImageButton
    private lateinit var scoreText: TextView
    private lateinit var coinsText: TextView
    private lateinit var highScoreText: TextView
    
    private var isPaused = false
    private var currentHighScore = 0
    private var selectedBirdId = 0
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)
        
        initViews()
        
        lifecycleScope.launch {
            selectedBirdId = FlappyPixelApp.gameData.selectedBirdFlow.first()
            currentHighScore = FlappyPixelApp.gameData.highScoreFlow.first()
            highScoreText.text = "Best: $currentHighScore"
            
            initGame()
        }
        
        setupClickListeners()
    }
    
    private fun initViews() {
        gameContainer = findViewById(R.id.gameContainer)
        pauseButton = findViewById(R.id.pauseButton)
        scoreText = findViewById(R.id.scoreText)
        coinsText = findViewById(R.id.coinsText)
        highScoreText = findViewById(R.id.highScoreText)
        
        scoreText.text = "0"
        coinsText.text = "💰 0"
    }
    
    private fun initGame() {
        assetManager = AssetManager(this)
        
        gameEngine = GameEngine(
            context = this,
            assetManager = assetManager,
            soundManager = FlappyPixelApp.sound,
            birdId = selectedBirdId,
            callback = this
        )
        
        gameContainer.addView(gameEngine)
    }
    
    private fun setupClickListeners() {
        pauseButton.setOnClickListener {
            FlappyPixelApp.sound.playSound(SoundManager.SoundType.BUTTON)
            togglePause()
        }
    }
    
    private fun togglePause() {
        if (gameEngine.isGameOver()) return
        
        isPaused = !isPaused
        
        if (isPaused) {
            gameEngine.pause()
            showPauseDialog()
        } else {
            gameEngine.resume()
        }
    }
    
    private fun showPauseDialog() {
        val dialog = AlertDialog.Builder(this, R.style.GameDialogTheme)
            .setTitle("⏸️ Paused")
            .setPositiveButton("Resume") { d, _ ->
                d.dismiss()
                isPaused = false
                gameEngine.resume()
            }
            .setNegativeButton("Quit") { d, _ ->
                d.dismiss()
                finish()
            }
            .setCancelable(false)
            .create()
        
        dialog.show()
    }
    
    // GameEngine Callbacks
    
    override fun onScoreChanged(score: Int) {
        runOnUiThread {
            scoreText.text = score.toString()
            
            // Update high score display if beaten
            if (score > currentHighScore) {
                currentHighScore = score
                highScoreText.text = "Best: $currentHighScore ⭐"
                highScoreText.setTextColor(getColor(R.color.gold))
            }
        }
    }
    
    override fun onCoinCollected(totalCoins: Int) {
        runOnUiThread {
            coinsText.text = "💰 $totalCoins"
        }
    }
    
    override fun onGameOver(score: Int, coins: Int) {
        lifecycleScope.launch {
            // Save game results
            FlappyPixelApp.gameData.recordGame(score, coins)
            
            runOnUiThread {
                // UI updates handled by GameEngine overlay
            }
        }
    }
    
    override fun onGameReady() {
        runOnUiThread {
            scoreText.text = "0"
            coinsText.text = "💰 0"
            highScoreText.setTextColor(getColor(R.color.white))
            
            lifecycleScope.launch {
                currentHighScore = FlappyPixelApp.gameData.highScoreFlow.first()
                runOnUiThread {
                    highScoreText.text = "Best: $currentHighScore"
                }
            }
        }
    }
    
    override fun onPause() {
        super.onPause()
        if (::gameEngine.isInitialized && !isPaused) {
            gameEngine.pause()
        }
    }
    
    override fun onResume() {
        super.onResume()
        if (::gameEngine.isInitialized && !isPaused) {
            gameEngine.resume()
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        if (::assetManager.isInitialized) {
            assetManager.clearCache()
        }
    }
    
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (!isPaused && !gameEngine.isGameOver()) {
            togglePause()
        } else {
            super.onBackPressed()
        }
    }
}
