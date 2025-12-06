package com.flappypixel.game.entities

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.RectF

class Bird(
    var x: Float,
    var y: Float,
    private val frames: List<Bitmap>
) {
    var velocity: Float = 0f
    var rotation: Float = 0f
    private var animationTimer: Float = 0f
    private var currentFrame: Int = 0
    var isAlive: Boolean = true
    
    val width: Float = frames[0].width.toFloat()
    val height: Float = frames[0].height.toFloat()
    
    val bounds: RectF
        get() = RectF(
            x + width * 0.15f,
            y + height * 0.15f,
            x + width * 0.85f,
            y + height * 0.85f
        )
    
    companion object {
        const val GRAVITY = 2800f
        const val FLAP_VELOCITY = -700f
        const val MAX_VELOCITY = 1200f
        const val MAX_ROTATION_UP = -30f
        const val MAX_ROTATION_DOWN = 90f
        const val ROTATION_SPEED = 400f
        const val ANIMATION_SPEED = 0.1f
    }
    
    fun update(deltaTime: Float) {
        if (!isAlive) return
        
        // Apply gravity
        velocity += GRAVITY * deltaTime
        velocity = velocity.coerceIn(-MAX_VELOCITY, MAX_VELOCITY)
        
        // Update position
        y += velocity * deltaTime
        
        // Update rotation based on velocity
        rotation = if (velocity < 0) {
            (rotation - ROTATION_SPEED * deltaTime).coerceAtLeast(MAX_ROTATION_UP)
        } else {
            (rotation + ROTATION_SPEED * 1.5f * deltaTime).coerceAtMost(MAX_ROTATION_DOWN)
        }
        
        // Update animation
        if (velocity < 300) {
            animationTimer += deltaTime
            if (animationTimer >= ANIMATION_SPEED) {
                animationTimer = 0f
                currentFrame = (currentFrame + 1) % frames.size
            }
        } else {
            currentFrame = 1 // Middle frame when falling fast
        }
    }
    
    fun flap() {
        if (isAlive) {
            velocity = FLAP_VELOCITY
            rotation = MAX_ROTATION_UP
        }
    }
    
    fun draw(canvas: Canvas) {
        val bitmap = frames[currentFrame]
        val matrix = Matrix()
        
        // Translate to center, rotate, translate back
        matrix.postTranslate(-width / 2, -height / 2)
        matrix.postRotate(rotation)
        matrix.postTranslate(x + width / 2, y + height / 2)
        
        canvas.drawBitmap(bitmap, matrix, null)
    }
    
    fun reset(startX: Float, startY: Float) {
        x = startX
        y = startY
        velocity = 0f
        rotation = 0f
        currentFrame = 0
        isAlive = true
    }
    
    fun die() {
        isAlive = false
        rotation = MAX_ROTATION_DOWN
    }
}

class Pipe(
    var x: Float,
    private val gapY: Float,
    private val gapHeight: Float,
    private val topBitmap: Bitmap,
    private val bottomBitmap: Bitmap,
    private val screenHeight: Float,
    private val groundHeight: Float
) {
    var passed: Boolean = false
    val width: Float = topBitmap.width.toFloat()
    
    companion object {
        const val SPEED = 300f
    }
    
    val topPipeBottom: Float
        get() = gapY
    
    val bottomPipeTop: Float
        get() = gapY + gapHeight
    
    val topBounds: RectF
        get() = RectF(x, topPipeBottom - topBitmap.height, x + width, topPipeBottom)
    
    val bottomBounds: RectF
        get() = RectF(x, bottomPipeTop, x + width, bottomPipeTop + bottomBitmap.height)
    
    val scoreBounds: RectF
        get() = RectF(x + width / 2 - 5, topPipeBottom, x + width / 2 + 5, bottomPipeTop)
    
    fun update(deltaTime: Float) {
        x -= SPEED * deltaTime
    }
    
    fun draw(canvas: Canvas) {
        // Draw top pipe
        val topY = topPipeBottom - topBitmap.height
        canvas.drawBitmap(topBitmap, x, topY, null)
        
        // Draw bottom pipe
        canvas.drawBitmap(bottomBitmap, x, bottomPipeTop, null)
    }
    
    fun isOffScreen(): Boolean = x + width < 0
    
    fun collidesWith(bird: Bird): Boolean {
        val birdBounds = bird.bounds
        return RectF.intersects(birdBounds, topBounds) || RectF.intersects(birdBounds, bottomBounds)
    }
    
    fun checkScore(bird: Bird): Boolean {
        if (!passed && bird.x > x + width / 2) {
            passed = true
            return true
        }
        return false
    }
}

class Coin(
    var x: Float,
    var y: Float,
    private val frames: List<Bitmap>
) {
    var collected: Boolean = false
    private var animationTimer: Float = 0f
    private var currentFrame: Int = 0
    
    val width: Float = frames[0].width.toFloat()
    val height: Float = frames[0].height.toFloat()
    
    val bounds: RectF
        get() = RectF(x, y, x + width, y + height)
    
    companion object {
        const val SPEED = 300f
        const val ANIMATION_SPEED = 0.08f
    }
    
    fun update(deltaTime: Float) {
        x -= SPEED * deltaTime
        
        animationTimer += deltaTime
        if (animationTimer >= ANIMATION_SPEED) {
            animationTimer = 0f
            currentFrame = (currentFrame + 1) % frames.size
        }
    }
    
    fun draw(canvas: Canvas) {
        if (!collected) {
            canvas.drawBitmap(frames[currentFrame], x, y, null)
        }
    }
    
    fun isOffScreen(): Boolean = x + width < 0
    
    fun checkCollection(bird: Bird): Boolean {
        if (!collected && RectF.intersects(bounds, bird.bounds)) {
            collected = true
            return true
        }
        return false
    }
}

class Ground(
    private val bitmap: Bitmap,
    private val screenWidth: Float,
    val y: Float
) {
    private var offset: Float = 0f
    
    val height: Float = bitmap.height.toFloat()
    
    val bounds: RectF
        get() = RectF(0f, y, screenWidth, y + height)
    
    companion object {
        const val SPEED = 300f
    }
    
    fun update(deltaTime: Float) {
        offset += SPEED * deltaTime
        if (offset >= bitmap.width / 2) {
            offset = 0f
        }
    }
    
    fun draw(canvas: Canvas) {
        canvas.drawBitmap(bitmap, -offset, y, null)
    }
    
    fun collidesWith(bird: Bird): Boolean {
        return bird.y + bird.height > y
    }
    
    fun reset() {
        offset = 0f
    }
}
