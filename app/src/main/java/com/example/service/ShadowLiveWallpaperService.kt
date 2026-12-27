package com.example.service

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import com.example.R
import com.example.data.LauncherPreferences
import com.example.data.LauncherSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Genuine Android Live Wallpaper rendering the Solo Leveling obsidian void,
 * animated violet-cyan edge lightning, floating mana particles, and touch ripples.
 * Live-syncs hue mode, intensity, and brightness tint with LauncherPreferences.
 */
private data class ManaParticle(
    var x: Float,
    var y: Float,
    var speedY: Float,
    var driftX: Float,
    var radius: Float,
    var alpha: Float,
    var isCyan: Boolean
)

private data class TouchRipple(
    val x: Float,
    val y: Float,
    val bornMs: Long
)

class ShadowLiveWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = ShadowWallpaperEngine()

    private inner class ShadowWallpaperEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        @Volatile
        private var settings = LauncherSettings()

        private var visible = false
        private var width = 0
        private var height = 0
        private var startTimeMs = System.currentTimeMillis()

        private var sourceBgBitmap: Bitmap? = null
        private var scaledBgBitmap: Bitmap? = null

        private val particles = mutableListOf<ManaParticle>()
        private val ripples = mutableListOf<TouchRipple>()
        private val rng = Random(77)

        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val dimPaint = Paint()
        private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        private val drawRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible) {
                    handler.postDelayed(this, 33L) // Smooth ~30 FPS, battery-conscious
                }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            sourceBgBitmap = runCatching {
                BitmapFactory.decodeResource(resources, R.drawable.img_shadow_void_bg)
            }.getOrNull()

            scope.launch {
                LauncherPreferences(applicationContext).settingsFlow.collect { updated ->
                    settings = updated
                }
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder?, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            this.width = width
            this.height = height
            prepareScaledBackground(width, height)
            initParticles(width, height)
            drawFrame()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            handler.removeCallbacks(drawRunnable)
            if (visible) {
                handler.post(drawRunnable)
            }
        }

        override fun onTouchEvent(event: MotionEvent?) {
            super.onTouchEvent(event)
            if (event?.action == MotionEvent.ACTION_DOWN) {
                synchronized(ripples) {
                    ripples.add(TouchRipple(event.x, event.y, System.currentTimeMillis()))
                    if (ripples.size > 4) ripples.removeAt(0)
                }
            }
        }

        override fun onDestroy() {
            handler.removeCallbacks(drawRunnable)
            scope.cancel()
            scaledBgBitmap?.recycle()
            scaledBgBitmap = null
            sourceBgBitmap?.recycle()
            sourceBgBitmap = null
            super.onDestroy()
        }

        private fun prepareScaledBackground(w: Int, h: Int) {
            val src = sourceBgBitmap ?: return
            if (w <= 0 || h <= 0) return
            scaledBgBitmap?.recycle()
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(0xFF05050A.toInt())

            val scale = maxOf(w.toFloat() / src.width, h.toFloat() / src.height)
            val scaledW = src.width * scale
            val scaledH = src.height * scale
            val left = (w - scaledW) / 2f
            val top = (h - scaledH) / 2f
            canvas.drawBitmap(
                src,
                Rect(0, 0, src.width, src.height),
                RectF(left, top, left + scaledW, top + scaledH),
                bgPaint
            )
            scaledBgBitmap = out
        }

        private fun initParticles(w: Int, h: Int) {
            particles.clear()
            val count = 28
            for (i in 0 until count) {
                particles.add(
                    ManaParticle(
                        x = rng.nextFloat() * w,
                        y = rng.nextFloat() * h,
                        speedY = 0.6f + rng.nextFloat() * 1.4f,
                        driftX = (rng.nextFloat() - 0.5f) * 0.55f,
                        radius = 2f + rng.nextFloat() * 4.5f,
                        alpha = 0.25f + rng.nextFloat() * 0.55f,
                        isCyan = i % 2 == 0
                    )
                )
            }
        }

        private fun drawFrame() {
            val holder = surfaceHolder ?: return
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas == null || width <= 0 || height <= 0) return

                val s = settings
                val primary = s.lightningHueMode.primaryHex.toInt()
                val secondary = s.lightningHueMode.secondaryHex.toInt()
                val elapsedSec = (System.currentTimeMillis() - startTimeMs) / 1000f

                // 1. Obsidian void artwork
                val bg = scaledBgBitmap
                if (bg != null && !bg.isRecycled) {
                    canvas.drawBitmap(bg, 0f, 0f, bgPaint)
                } else {
                    canvas.drawColor(0xFF05050A.toInt())
                }

                // 2. Subtle darkness veil tuned to brightness preference
                val dimAlpha = ((1f - s.screenBrightness) * 140f).toInt().coerceIn(0, 145)
                if (dimAlpha > 0) {
                    dimPaint.color = Color.argb(dimAlpha, 3, 3, 8)
                    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dimPaint)
                }

                // 3. Subtle pulsing Shadow System diamond reticle in upper-center
                val breath = 0.55f + 0.45f * sin(elapsedSec * 1.4f)
                val cx = width / 2f
                val cy = height * 0.46f
                val emblemRadius = min(width, height) * 0.24f
                val haloGrad = RadialGradient(
                    cx, cy, emblemRadius * 1.6f,
                    intArrayOf(withAlpha(primary, (36 * breath * s.edgeLightningIntensity).toInt()), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP
                )
                particlePaint.shader = haloGrad
                canvas.drawCircle(cx, cy, emblemRadius * 1.6f, particlePaint)
                particlePaint.shader = null

                val diamond = Path().apply {
                    moveTo(cx, cy - emblemRadius)
                    lineTo(cx + emblemRadius * 0.72f, cy)
                    lineTo(cx, cy + emblemRadius)
                    lineTo(cx - emblemRadius * 0.72f, cy)
                    close()
                }
                strokePaint.shader = null
                strokePaint.strokeWidth = 2.5f
                strokePaint.color = withAlpha(secondary, (38 * breath).toInt())
                canvas.drawPath(diamond, strokePaint)

                // 4. Floating mana particles
                for (p in particles) {
                    p.y -= p.speedY
                    p.x += p.driftX + sin(elapsedSec + p.y * 0.01f) * 0.35f
                    if (p.y < -20f) {
                        p.y = height + 20f
                        p.x = rng.nextFloat() * width
                    }
                    if (p.x < -20f) p.x = width + 20f
                    if (p.x > width + 20f) p.x = -20f

                    val baseColor = if (p.isCyan) secondary else primary
                    val flicker = 0.65f + 0.35f * sin(elapsedSec * 2.5f + p.radius * 3f)
                    particlePaint.color = withAlpha(baseColor, (255 * p.alpha * flicker * 0.6f).toInt())
                    canvas.drawCircle(p.x, p.y, p.radius, particlePaint)
                }

                // 5. Ambient animated violet-cyan edge lightning border
                if (s.edgeLightningEnabled) {
                    val alphaBase = (s.edgeLightningIntensity * (0.65f + 0.35f * sin(elapsedSec * 2.1f))).coerceIn(0f, 1f)
                    val angle = elapsedSec * 1.15f
                    val dx = cos(angle) * width * 0.55f
                    val dy = sin(angle) * height * 0.55f
                    val midX = width / 2f
                    val midY = height / 2f

                    val edgeShader = LinearGradient(
                        midX - dx, midY - dy, midX + dx, midY + dy,
                        intArrayOf(
                            withAlpha(primary, (alphaBase * 230).toInt()),
                            withAlpha(secondary, (alphaBase * 210).toInt()),
                            withAlpha(primary, (alphaBase * 90).toInt()),
                            withAlpha(secondary, (alphaBase * 230).toInt())
                        ),
                        floatArrayOf(0f, 0.35f, 0.68f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    // Diffused glow frame
                    strokePaint.shader = edgeShader
                    strokePaint.strokeWidth = 34f * s.edgeLightningIntensity
                    strokePaint.alpha = (alphaBase * 75).toInt()
                    val r = 42f
                    canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), r, r, strokePaint)

                    // Sharp inner neon line
                    strokePaint.strokeWidth = 5f
                    strokePaint.alpha = (alphaBase * 235).toInt()
                    canvas.drawRoundRect(RectF(3f, 3f, width - 3f, height - 3f), r, r, strokePaint)
                    strokePaint.shader = null

                    // Subtle flickering corner electric arcs
                    val arcAlpha = (alphaBase * 200 * (0.4f + 0.6f * sin(elapsedSec * 6.3f).coerceAtLeast(0f))).toInt()
                    if (arcAlpha > 15) {
                        strokePaint.strokeWidth = 3.2f
                        strokePaint.color = withAlpha(secondary, arcAlpha)
                        val jitter = sin(elapsedSec * 19f) * 10f
                        val topArc = Path().apply {
                            moveTo(0f, height * 0.09f)
                            lineTo(36f + jitter, height * 0.065f)
                            lineTo(22f, height * 0.038f)
                            lineTo(74f, 18f)
                        }
                        canvas.drawPath(topArc, strokePaint)

                        strokePaint.color = withAlpha(primary, arcAlpha)
                        val botArc = Path().apply {
                            moveTo(width.toFloat(), height * 0.90f)
                            lineTo(width - 42f - jitter, height * 0.93f)
                            lineTo(width - 26f, height * 0.955f)
                            lineTo(width - 80f, height - 18f)
                        }
                        canvas.drawPath(botArc, strokePaint)
                    }
                }

                // 6. Interactive touch ripples
                val now = System.currentTimeMillis()
                synchronized(ripples) {
                    val iter = ripples.iterator()
                    while (iter.hasNext()) {
                        val ripple = iter.next()
                        val age = (now - ripple.bornMs) / 700f
                        if (age >= 1f) {
                            iter.remove()
                        } else {
                            val rad = 24f + age * 210f
                            val a = ((1f - age) * 190).toInt().coerceIn(0, 255)
                            strokePaint.shader = null
                            strokePaint.strokeWidth = 4f * (1f - age * 0.5f)
                            strokePaint.color = withAlpha(secondary, a)
                            canvas.drawCircle(ripple.x, ripple.y, rad, strokePaint)
                            strokePaint.strokeWidth = 2f
                            strokePaint.color = withAlpha(primary, (a * 0.7f).toInt())
                            canvas.drawCircle(ripple.x, ripple.y, rad * 0.65f, strokePaint)
                        }
                    }
                }
            } finally {
                if (canvas != null) {
                    runCatching { holder.unlockCanvasAndPost(canvas) }
                }
            }
        }

        private fun withAlpha(color: Int, alpha: Int): Int {
            return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
        }
    }
}
