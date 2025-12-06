package com.flappypixel.game.game

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.flappypixel.game.entities.*
import com.flappypixel.game.utils.AssetManager
import com.flappypixel.game.utils.SoundManager
import kotlin.random.Random

class GameEngine(
    context: Context,
    private val assetManager: AssetManager,
    private val soundManager: SoundManager,
    private val birdId: Int,
    private val callback: GameCallback
) : SurfaceView(context), SurfaceHolder.Callback, Runnable {
    
    interface GameCallback {
        fun onScoreChanged(score: Int)
        fun onCoinCollected(totalCoins: Int)
        fun onGameOver(score: Int, coins: Int)
        fun onGameReady()
    }
    
    private var gameThread: Thread? = null
    private var isRunning = false
    private var isPaused = false
    
    private var screenWidth = 0
    private var screenHeight = 0
    private var groundHeight = 112f
    
    // Game state
    enum class GameState { READY, PLAYING, GAME_OVER }
    private var state = GameState.READY
    
    // Entities
    private lateinit var bird: Bird
    private lateinit var ground: Ground
    private val pipes = mutableListOf<Pipe>()
    private val coins = mutableListOf<Coin>()
    
    // Assets
    private var backgroundBitmap: Bitmap? = null
    private var topPipeBitmap: Bitmap? = null
    private var bottomPipeBitmap: Bitmap? = null
    private var coinFrames: List<Bitmap> = emptyList()
    
    // Score
    private var score = 0
    private var coinsCollected = 0
    
    // Timing
    private var lastFrameTime = 0L
    private val targetFPS = 60
    private val targetFrameTime = 1000L / targetFPS
    
    // Pipe spawning
    private var pipeSpawnTimer = 0f
    private val pipeSpawnInterval = 1.8f
    private val pipeGapHeight = 200f
    private val minPipeGap = 150f
    private val maxPipeGap = 0.6f // Percentage of playable height
    
    // Coin spawning
    private val coinChance = 0.4f // 40% chance per pipe
    
    // Paints
    private val scorePaint = Paint().apply {
        color = Color.WHITE
        textSize = 72f
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
        setShadowLayer(6f, 3f, 3f, Color.BLACK)
        isAntiAlias = true
    }
    
    private val readyPaint = Paint().apply {
        color = Color.WHITE
        textSize = 48f
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
        setShadowLayer(4f, 2f, 2f, Color.BLACK)
        isAntiAlias = true
    }
    
    private val gameOverPaint = Paint().apply {
        color = Color.WHITE
        textSize = 64f
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
        setShadowLayer(6f, 3f, 3f, Color.BLACK)
        isAntiAlias = true
    }
    
    private val dimPaint = Paint().apply {
        color = 0x99000000.toInt()
    }
    
    init {
        holder.addCallback(this)
        isFocusable = true
    }
    
    override fun surfaceCreated(holder: SurfaceHolder) {
        screenWidth = width
        screenHeight = height
        initializeGame()
        
        isRunning = true
        gameThread = Thread(this)
        gameThread?.start()
    }
    
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        screenWidth = width
        screenHeight = height
    }
    
    override fun surfaceDestroyed(holder: SurfaceHolder) {
        isRunning = false
        try {
            gameThread?.join(500)
        } catch (e: InterruptedException) {
            e.printStackTrace()
        }
    }
    
    private fun initializeGame() {
        // Load assets
        backgroundBitmap = assetManager.getBackground(screenWidth, screenHeight)
        val pipePair = assetManager.getPipes()
        topPipeBitmap = pipePair.first
        bottomPipeBitmap = pipePair.second
        coinFrames = assetManager.getCoinFrames()
        
        val groundBitmap = assetManager.getGround(screenWidth)
        val groundY = screenHeight - groundHeight
        ground = Ground(groundBitmap, screenWidth.toFloat(), groundY)
        
        // Create bird
        val birdFrames = assetManager.getBirdFrames(birdId)
        val birdX = screenWidth / 4f
        val birdY = screenHeight / 2f - birdFrames[0].height / 2f
        bird = Bird(birdX, birdY, birdFrames)
        
        // Clear pipes and coins
        pipes.clear()
        coins.clear()
        
        // Reset score
        score = 0
        coinsCollected = 0
        pipeSpawnTimer = pipeSpawnInterval // Spawn first pipe immediately
        
        state = GameState.READY
        callback.onGameReady()
    }
    
    override fun run() {
        lastFrameTime = System.currentTimeMillis()
        
        while (isRunning) {
            val currentTime = System.currentTimeMillis()
            var deltaTime = (currentTime - lastFrameTime) / 1000f
            if (deltaTime > 0.05f) deltaTime = 0.05f
            lastFrameTime = currentTime
            
            if (!isPaused && state == GameState.PLAYING) {
                update(deltaTime)
            } else if (state == GameState.READY) {
                // Animate bird floating in ready state
                bird.y = screenHeight / 2f - bird.height / 2f + 
                    kotlin.math.sin(currentTime / 200.0).toFloat() * 20f
            }
            
            render()
            
            val sleepTime = targetFrameTime - (System.currentTimeMillis() - currentTime)
            if (sleepTime > 0) {
                try {
                    Thread.sleep(sleepTime)
                } catch (e: InterruptedException) {
                    e.printStackTrace()
                }
            }
        }
    }
    
    private fun update(deltaTime: Float) {
        // Update bird
        bird.update(deltaTime)
        
        // Check ceiling collision
        if (bird.y < 0) {
            bird.y = 0f
            bird.velocity = 0f
        }
        
        // Check ground collision
        if (ground.collidesWith(bird)) {
            bird.y = ground.y - bird.height
            gameOver()
            return
        }
        
        // Update ground
        ground.update(deltaTime)
        
        // Update pipes
        val pipesToRemove = mutableListOf<Pipe>()
        for (pipe in pipes) {
            pipe.update(deltaTime)
            
            // Check collision
            if (pipe.collidesWith(bird)) {
                gameOver()
                return
            }
            
            // Check score
            if (pipe.checkScore(bird)) {
                score++
                soundManager.playSound(SoundManager.SoundType.SCORE)
                callback.onScoreChanged(score)
            }
            
            if (pipe.isOffScreen()) {
                pipesToRemove.add(pipe)
            }
        }
        pipes.removeAll(pipesToRemove)
        
        // Update coins
        val coinsToRemove = mutableListOf<Coin>()
        for (coin in coins) {
            coin.update(deltaTime)
            
            if (coin.checkCollection(bird)) {
                coinsCollected++
                soundManager.playSound(SoundManager.SoundType.COIN)
                callback.onCoinCollected(coinsCollected)
            }
            
            if (coin.isOffScreen() || coin.collected) {
                coinsToRemove.add(coin)
            }
        }
        coins.removeAll(coinsToRemove)
        
        // Spawn pipes
        pipeSpawnTimer += deltaTime
        if (pipeSpawnTimer >= pipeSpawnInterval) {
            pipeSpawnTimer = 0f
            spawnPipe()
        }
    }
    
    private fun spawnPipe() {
        topPipeBitmap ?: return
        bottomPipeBitmap ?: return
        
        val playableHeight = ground.y - pipeGapHeight - 100
        val minGapY = 100f
        val maxGapY = playableHeight
        val gapY = Random.nextFloat() * (maxGapY - minGapY) + minGapY
        
        // Adjust gap based on score (gets harder)
        val difficultyMultiplier = 1f - (score * 0.005f).coerceAtMost(0.2f)
        val adjustedGap = pipeGapHeight * difficultyMultiplier
        val finalGap = adjustedGap.coerceAtLeast(minPipeGap)
        
        val pipe = Pipe(
            x = screenWidth.toFloat(),
            gapY = gapY,
            gapHeight = finalGap,
            topBitmap = topPipeBitmap!!,
            bottomBitmap = bottomPipeBitmap!!,
            screenHeight = screenHeight.toFloat(),
            groundHeight = groundHeight
        )
        pipes.add(pipe)
        
        // Maybe spawn coin
        if (Random.nextFloat() < coinChance && coinFrames.isNotEmpty()) {
            val coinX = screenWidth.toFloat() + AssetManager.PIPE_WIDTH / 2f - AssetManager.COIN_SIZE / 2f
            val coinY = gapY + finalGap / 2f - AssetManager.COIN_SIZE / 2f
            coins.add(Coin(coinX, coinY, coinFrames))
        }
    }
    
    private fun render() {
        val canvas: Canvas? = try {
            holder.lockCanvas()
        } catch (e: Exception) {
            null
        }
        
        canvas?.let {
            // Draw background
            backgroundBitmap?.let { bg ->
                it.drawBitmap(bg, 0f, 0f, null)
            } ?: it.drawColor(0xFF87CEEB.toInt())
            
            // Draw pipes
            pipes.forEach { pipe -> pipe.draw(it) }
            
            // Draw coins
            coins.forEach { coin -> coin.draw(it) }
            
            // Draw ground
            ground.draw(it)
            
            // Draw bird
            bird.draw(it)
            
            // Draw UI based on state
            when (state) {
                GameState.READY -> drawReadyUI(it)
                GameState.PLAYING -> drawPlayingUI(it)
                GameState.GAME_OVER -> drawGameOverUI(it)
            }
            
            holder.unlockCanvasAndPost(it)
        }
    }
    
    private fun drawReadyUI(canvas: Canvas) {
        canvas.drawText("Tap to Start", screenWidth / 2f, screenHeight / 3f, readyPaint)
        canvas.drawText("🐦", screenWidth / 2f, screenHeight / 3f + 80, readyPaint)
    }
    
    private fun drawPlayingUI(canvas: Canvas) {
        // Draw score at top
        canvas.drawText(score.toString(), screenWidth / 2f, 100f, scorePaint)
        
        // Draw coins collected
        val coinText = "💰 $coinsCollected"
        val coinPaint = Paint(readyPaint).apply {
            textSize = 36f
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(coinText, 20f, 60f, coinPaint)
    }
    
    private fun drawGameOverUI(canvas: Canvas) {
        // Dim background
        canvas.drawRect(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat(), dimPaint)
        
        // Game over text
        canvas.drawText("Game Over", screenWidth / 2f, screenHeight / 3f, gameOverPaint)
        
        // Score
        val scoreText = "Score: $score"
        canvas.drawText(scoreText, screenWidth / 2f, screenHeight / 2f, readyPaint)
        
        // Coins
        val coinText = "Coins: +$coinsCollected"
        canvas.drawText(coinText, screenWidth / 2f, screenHeight / 2f + 60, readyPaint)
        
        // Tap to restart
        canvas.drawText("Tap to Retry", screenWidth / 2f, screenHeight * 0.7f, readyPaint)
    }
    
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            when (state) {
                GameState.READY -> {
                    state = GameState.PLAYING
                    bird.flap()
                    soundManager.playSound(SoundManager.SoundType.FLAP)
                    soundManager.vibrate(SoundManager.VibrationType.SHORT)
                }
                GameState.PLAYING -> {
                    bird.flap()
                    soundManager.playSound(SoundManager.SoundType.FLAP)
                    soundManager.vibrate(SoundManager.VibrationType.SHORT)
                }
                GameState.GAME_OVER -> {
                    restart()
                }
            }
            return true
        }
        return super.onTouchEvent(event)
    }
    
    private fun gameOver() {
        if (state == GameState.GAME_OVER) return
        
        state = GameState.GAME_OVER
        bird.die()
        soundManager.playSound(SoundManager.SoundType.HIT)
        soundManager.playSound(SoundManager.SoundType.DIE)
        soundManager.vibrate(SoundManager.VibrationType.MEDIUM)
        
        callback.onGameOver(score, coinsCollected)
    }
    
    private fun restart() {
        pipes.clear()
        coins.clear()
        
        val birdFrames = assetManager.getBirdFrames(birdId)
        val birdX = screenWidth / 4f
        val birdY = screenHeight / 2f - birdFrames[0].height / 2f
        bird.reset(birdX, birdY)
        
        ground.reset()
        
        score = 0
        coinsCollected = 0
        pipeSpawnTimer = pipeSpawnInterval
        
        state = GameState.READY
        callback.onScoreChanged(0)
        callback.onCoinCollected(0)
        callback.onGameReady()
        
        soundManager.playSound(SoundManager.SoundType.SWOOSH)
    }
    
    fun pause() {
        isPaused = true
    }
    
    fun resume() {
        isPaused = false
        lastFrameTime = System.currentTimeMillis()
    }
    
    fun getScore(): Int = score
    fun getCoins(): Int = coinsCollected
    fun isGameOver(): Boolean = state == GameState.GAME_OVER
}
