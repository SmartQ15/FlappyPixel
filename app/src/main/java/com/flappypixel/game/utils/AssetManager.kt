package com.flappypixel.game.utils

import android.content.Context
import android.graphics.*
import com.flappypixel.game.data.BirdData
import com.flappypixel.game.data.BirdShop
import kotlin.math.PI
import kotlin.math.sin

class AssetManager(private val context: Context) {

    private val birdCache = mutableMapOf<Int, List<Bitmap>>()
    private val pipeCache = mutableMapOf<Int, Pair<Bitmap, Bitmap>>()
    private var backgroundCache: Bitmap? = null
    private var groundCache: Bitmap? = null
    private var coinCache: List<Bitmap>? = null

    companion object {
        const val BIRD_WIDTH = 68
        const val BIRD_HEIGHT = 48
        const val PIPE_WIDTH = 104
        const val COIN_SIZE = 40
    }

    fun getBirdFrames(birdId: Int): List<Bitmap> {
        return birdCache.getOrPut(birdId) {
            val bird = BirdShop.getBird(birdId)
            generateBirdFrames(bird)
        }
    }

    private fun generateBirdFrames(bird: BirdData): List<Bitmap> {
        val frames = mutableListOf<Bitmap>()

        // Generate 3 animation frames (wings up, mid, down)
        for (wingState in 0..2) {
            val bitmap = Bitmap.createBitmap(BIRD_WIDTH, BIRD_HEIGHT, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            drawPixelBird(canvas, bird, wingState)

            frames.add(bitmap)
        }

        return frames
    }

    private fun drawPixelBird(canvas: Canvas, bird: BirdData, wingState: Int) {
        val paint = Paint().apply {
            isAntiAlias = false
            style = Paint.Style.FILL
        }

        val pixelSize = 4f
        val centerX = BIRD_WIDTH / 2f
        val centerY = BIRD_HEIGHT / 2f

        // Body (ellipse made of pixels)
        paint.color = bird.primaryColor
        for (y in -5..5) {
            for (x in -7..7) {
                val dx = x / 7f
                val dy = y / 5f
                if (dx * dx + dy * dy <= 1) {
                    canvas.drawRect(
                        centerX + x * pixelSize,
                        centerY + y * pixelSize,
                        centerX + (x + 1) * pixelSize,
                        centerY + (y + 1) * pixelSize,
                        paint
                    )
                }
            }
        }

        // Belly (lighter area)
        paint.color = bird.secondaryColor
        for (y in 0..3) {
            for (x in -4..2) {
                val dx = x / 4f
                val dy = y / 3f
                if (dx * dx + dy * dy <= 1) {
                    canvas.drawRect(
                        centerX + x * pixelSize,
                        centerY + y * pixelSize,
                        centerX + (x + 1) * pixelSize,
                        centerY + (y + 1) * pixelSize,
                        paint
                    )
                }
            }
        }

        // Wing
        paint.color = bird.secondaryColor
        val wingOffset = when (wingState) {
            0 -> -3  // Up
            1 -> 0   // Mid
            else -> 2 // Down
        }
        for (y in 0..2) {
            for (x in -2..2) {
                canvas.drawRect(
                    centerX + (x - 2) * pixelSize,
                    centerY + (y + wingOffset) * pixelSize,
                    centerX + (x - 1) * pixelSize,
                    centerY + (y + wingOffset + 1) * pixelSize,
                    paint
                )
            }
        }

        // Eye white
        paint.color = Color.WHITE
        canvas.drawRect(
            centerX + 3 * pixelSize,
            centerY - 3 * pixelSize,
            centerX + 6 * pixelSize,
            centerY,
            paint
        )

        // Eye pupil
        paint.color = bird.eyeColor
        canvas.drawRect(
            centerX + 4 * pixelSize,
            centerY - 2 * pixelSize,
            centerX + 6 * pixelSize,
            centerY,
            paint
        )

        // Beak
        paint.color = bird.beakColor
        canvas.drawRect(
            centerX + 6 * pixelSize,
            centerY - 1 * pixelSize,
            centerX + 9 * pixelSize,
            centerY + 2 * pixelSize,
            paint
        )

        // Beak tip
        canvas.drawRect(
            centerX + 7 * pixelSize,
            centerY,
            centerX + 10 * pixelSize,
            centerY + pixelSize,
            paint
        )
    }

    fun getPipes(themeColor: Int = 0xFF4CAF50.toInt()): Pair<Bitmap, Bitmap> {
        return pipeCache.getOrPut(themeColor) {
            generatePipes(themeColor)
        }
    }

    private fun generatePipes(baseColor: Int): Pair<Bitmap, Bitmap> {
        val pipeHeight = 800

        // Top pipe (cap at bottom)
        val topPipe = Bitmap.createBitmap(PIPE_WIDTH, pipeHeight, Bitmap.Config.ARGB_8888)
        val topCanvas = Canvas(topPipe)
        drawPipe(topCanvas, baseColor, pipeHeight, isTop = true)

        // Bottom pipe (cap at top)
        val bottomPipe = Bitmap.createBitmap(PIPE_WIDTH, pipeHeight, Bitmap.Config.ARGB_8888)
        val bottomCanvas = Canvas(bottomPipe)
        drawPipe(bottomCanvas, baseColor, pipeHeight, isTop = false)

        return Pair(topPipe, bottomPipe)
    }

    private fun drawPipe(canvas: Canvas, baseColor: Int, height: Int, isTop: Boolean) {
        val paint = Paint().apply {
            isAntiAlias = false
            style = Paint.Style.FILL
        }

        val darkerColor = darkenColor(baseColor, 0.7f)
        val lighterColor = lightenColor(baseColor, 1.3f)

        val capHeight = 52
        val capWidth = PIPE_WIDTH
        val bodyWidth = PIPE_WIDTH - 16
        val bodyOffset = 8

        if (isTop) {
            // Body (above cap)
            paint.color = baseColor
            canvas.drawRect(
                bodyOffset.toFloat(), 0f,
                (bodyOffset + bodyWidth).toFloat(), (height - capHeight).toFloat(),
                paint
            )

            // Body highlight
            paint.color = lighterColor
            canvas.drawRect(
                bodyOffset.toFloat(), 0f,
                (bodyOffset + 12).toFloat(), (height - capHeight).toFloat(),
                paint
            )

            // Body shadow
            paint.color = darkerColor
            canvas.drawRect(
                (bodyOffset + bodyWidth - 12).toFloat(), 0f,
                (bodyOffset + bodyWidth).toFloat(), (height - capHeight).toFloat(),
                paint
            )

            // Cap
            paint.color = baseColor
            canvas.drawRect(
                0f, (height - capHeight).toFloat(),
                capWidth.toFloat(), height.toFloat(),
                paint
            )

            // Cap highlight
            paint.color = lighterColor
            canvas.drawRect(
                0f, (height - capHeight).toFloat(),
                16f, height.toFloat(),
                paint
            )

            // Cap shadow
            paint.color = darkerColor
            canvas.drawRect(
                (capWidth - 16).toFloat(), (height - capHeight).toFloat(),
                capWidth.toFloat(), height.toFloat(),
                paint
            )

            // Cap top edge
            paint.color = lighterColor
            canvas.drawRect(
                0f, (height - capHeight).toFloat(),
                capWidth.toFloat(), (height - capHeight + 8).toFloat(),
                paint
            )

        } else {
            // Cap (at top)
            paint.color = baseColor
            canvas.drawRect(0f, 0f, capWidth.toFloat(), capHeight.toFloat(), paint)

            // Cap highlight
            paint.color = lighterColor
            canvas.drawRect(0f, 0f, 16f, capHeight.toFloat(), paint)

            // Cap shadow
            paint.color = darkerColor
            canvas.drawRect((capWidth - 16).toFloat(), 0f, capWidth.toFloat(), capHeight.toFloat(), paint)

            // Cap bottom edge
            paint.color = darkerColor
            canvas.drawRect(0f, (capHeight - 8).toFloat(), capWidth.toFloat(), capHeight.toFloat(), paint)

            // Body (below cap)
            paint.color = baseColor
            canvas.drawRect(
                bodyOffset.toFloat(), capHeight.toFloat(),
                (bodyOffset + bodyWidth).toFloat(), height.toFloat(),
                paint
            )

            // Body highlight
            paint.color = lighterColor
            canvas.drawRect(
                bodyOffset.toFloat(), capHeight.toFloat(),
                (bodyOffset + 12).toFloat(), height.toFloat(),
                paint
            )

            // Body shadow
            paint.color = darkerColor
            canvas.drawRect(
                (bodyOffset + bodyWidth - 12).toFloat(), capHeight.toFloat(),
                (bodyOffset + bodyWidth).toFloat(), height.toFloat(),
                paint
            )
        }
    }

    fun getBackground(screenWidth: Int, screenHeight: Int): Bitmap {
        backgroundCache?.let {
            if (it.width == screenWidth && it.height == screenHeight) return it
        }

        val bitmap = Bitmap.createBitmap(screenWidth, screenHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Sky gradient
        val skyGradient = LinearGradient(
            0f, 0f, 0f, screenHeight * 0.7f,
            intArrayOf(0xFF87CEEB.toInt(), 0xFF98D8E8.toInt(), 0xFFB0E0E6.toInt()),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )

        val paint = Paint().apply {
            shader = skyGradient
        }
        canvas.drawRect(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat(), paint)

        // Clouds
        paint.shader = null
        paint.color = 0xAAFFFFFF.toInt()

        val cloudPositions = listOf(
            Triple(100f, 150f, 1.0f),
            Triple(400f, 80f, 0.8f),
            Triple(250f, 300f, 1.2f),
            Triple(600f, 200f, 0.9f),
            Triple(50f, 450f, 0.7f),
            Triple(500f, 380f, 1.1f)
        )

        for ((cx, cy, scale) in cloudPositions) {
            drawCloud(canvas, paint, cx % screenWidth, cy, scale)
        }

        backgroundCache = bitmap
        return bitmap
    }

    private fun drawCloud(canvas: Canvas, paint: Paint, x: Float, y: Float, scale: Float) {
        val baseRadius = 30f * scale

        canvas.drawCircle(x, y, baseRadius, paint)
        canvas.drawCircle(x - baseRadius * 0.8f, y + baseRadius * 0.3f, baseRadius * 0.7f, paint)
        canvas.drawCircle(x + baseRadius * 0.8f, y + baseRadius * 0.2f, baseRadius * 0.8f, paint)
        canvas.drawCircle(x - baseRadius * 0.3f, y + baseRadius * 0.5f, baseRadius * 0.6f, paint)
        canvas.drawCircle(x + baseRadius * 0.4f, y + baseRadius * 0.6f, baseRadius * 0.5f, paint)
    }

    fun getGround(screenWidth: Int): Bitmap {
        groundCache?.let {
            if (it.width >= screenWidth) return it
        }

        val groundHeight = 112
        val bitmap = Bitmap.createBitmap(screenWidth * 2, groundHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply {
            isAntiAlias = false
        }

        // Grass top
        paint.color = 0xFF8BC34A.toInt()
        canvas.drawRect(0f, 0f, bitmap.width.toFloat(), 24f, paint)

        // Grass stripe
        paint.color = 0xFF7CB342.toInt()
        canvas.drawRect(0f, 24f, bitmap.width.toFloat(), 28f, paint)

        // Dirt
        paint.color = 0xFFDEB887.toInt()
        canvas.drawRect(0f, 28f, bitmap.width.toFloat(), groundHeight.toFloat(), paint)

        // Dirt texture
        paint.color = 0xFFD2A679.toInt()
        for (i in 0 until bitmap.width step 32) {
            for (j in 36 until groundHeight step 16) {
                canvas.drawRect(i.toFloat(), j.toFloat(), (i + 16).toFloat(), (j + 8).toFloat(), paint)
            }
        }

        groundCache = bitmap
        return bitmap
    }

    fun getCoinFrames(): List<Bitmap> {
        coinCache?.let { return it }

        val frames = mutableListOf<Bitmap>()

        for (frame in 0..7) {
            val bitmap = Bitmap.createBitmap(COIN_SIZE, COIN_SIZE, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawCoin(canvas, frame)
            frames.add(bitmap)
        }

        coinCache = frames
        return frames
    }

    private fun drawCoin(canvas: Canvas, frame: Int) {
        val paint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.FILL
        }

        val centerX = COIN_SIZE / 2f
        val centerY = COIN_SIZE / 2f
        val radius = COIN_SIZE / 2f - 4

        // Rotation effect (squeeze horizontally based on frame)
        val scaleX = kotlin.math.abs(kotlin.math.cos(frame * PI / 4)).toFloat().coerceAtLeast(0.2f)

        // Outer ring
        paint.color = 0xFFDAA520.toInt()
        canvas.drawOval(
            centerX - radius * scaleX, centerY - radius,
            centerX + radius * scaleX, centerY + radius,
            paint
        )

        // Inner bright
        paint.color = 0xFFFFD700.toInt()
        canvas.drawOval(
            centerX - (radius - 4) * scaleX, centerY - (radius - 4),
            centerX + (radius - 4) * scaleX, centerY + (radius - 4),
            paint
        )

        // Shine
        if (scaleX > 0.5f) {
            paint.color = 0x44FFFFFF
            canvas.drawOval(
                centerX - (radius - 8) * scaleX, centerY - (radius - 4),
                centerX, centerY,
                paint
            )
        }
    }

    fun getDigitBitmap(digit: Int, size: Int = 48): Bitmap {
        val bitmap = Bitmap.createBitmap(size, (size * 1.4).toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply {
            isAntiAlias = true
            textSize = size.toFloat()
            typeface = Typeface.DEFAULT_BOLD
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            setShadowLayer(4f, 2f, 2f, Color.BLACK)
        }

        canvas.drawText(digit.toString(), size / 2f, size.toFloat(), paint)
        return bitmap
    }

    private fun darkenColor(color: Int, factor: Float): Int {
        val a = Color.alpha(color)
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }

    private fun lightenColor(color: Int, factor: Float): Int {
        val a = Color.alpha(color)
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }

    fun clearCache() {
        birdCache.values.forEach { frames -> frames.forEach { it.recycle() } }
        birdCache.clear()
        pipeCache.values.forEach { (top, bottom) -> top.recycle(); bottom.recycle() }
        pipeCache.clear()
        backgroundCache?.recycle()
        backgroundCache = null
        groundCache?.recycle()
        groundCache = null
        coinCache?.forEach { it.recycle() }
        coinCache = null
    }
}