package com.example.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object IconPackEngine {

    private val bitmapCache = LruCache<String, Bitmap>(160)

    fun clearCache() {
        bitmapCache.evictAll()
    }

    suspend fun getOrRenderIcon(
        app: InstalledAppInfo,
        frameStyle: IconFrameStyle,
        hueMode: LightningHueMode,
        skinMode: IconSkinMode,
        sizePx: Int = 192
    ): Bitmap = withContext(Dispatchers.Default) {
        val key = "${app.packageName}|${frameStyle.name}|${hueMode.name}|${skinMode.name}|$sizePx"
        bitmapCache.get(key)?.let { return@withContext it }

        val rendered = renderIconBitmap(
            app = app,
            frameStyle = frameStyle,
            hueMode = hueMode,
            skinMode = skinMode,
            sizePx = sizePx
        )
        bitmapCache.put(key, rendered)
        rendered
    }

    fun renderIconBitmap(
        app: InstalledAppInfo,
        frameStyle: IconFrameStyle,
        hueMode: LightningHueMode,
        skinMode: IconSkinMode,
        sizePx: Int = 192
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Original mode draws the raw launcher icon without System frame
        if (skinMode == IconSkinMode.ORIGINAL && app.originalIcon != null) {
            app.originalIcon.setBounds(
                (sizePx * 0.08f).toInt(),
                (sizePx * 0.08f).toInt(),
                (sizePx * 0.92f).toInt(),
                (sizePx * 0.92f).toInt()
            )
            app.originalIcon.draw(canvas)
            return bitmap
        }

        val primaryColor = hueMode.primaryHex.toInt()
        val secondaryColor = hueMode.secondaryHex.toInt()
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val inset = sizePx * 0.06f

        val outerPath = buildFramePath(sizePx.toFloat(), inset, frameStyle)
        val innerPath = buildFramePath(sizePx.toFloat(), inset + sizePx * 0.045f, frameStyle)

        // 1. Subtle outer violet-cyan aura bloom
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.055f
            color = primaryColor
            alpha = 65
        }
        canvas.drawPath(outerPath, glowPaint)

        // 2. Obsidian interior fill clipped cleanly to frame
        canvas.save()
        canvas.clipPath(outerPath)
        val bgGrad = RadialGradient(
            cx,
            cy * 0.85f,
            sizePx * 0.62f,
            intArrayOf(
                blendColor(0xFF151933.toInt(), primaryColor, 0.25f),
                0xFF0A0B15.toInt(),
                0xFF05050A.toInt()
            ),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = bgGrad })

        // Faint holographic HUD grid lines inside icon
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            alpha = 24
            strokeWidth = 1.5f
        }
        val step = sizePx / 6f
        for (i in 1..5) {
            canvas.drawLine(0f, i * step, sizePx.toFloat(), i * step, gridPaint)
            canvas.drawLine(i * step, 0f, i * step, sizePx.toFloat(), gridPaint)
        }

        // Micro electric lightning arcs at opposite corners
        drawMicroLightning(canvas, sizePx.toFloat(), secondaryColor, primaryColor, app.packageName.hashCode())

        // 3. Draw center symbol: Special crafted vector skin OR auto-generated tinted badge from original icon
        val useSpecial = app.specialSkin != null && (skinMode == IconSkinMode.SPECIAL || skinMode == IconSkinMode.AUTO)
        if (useSpecial && app.specialSkin != null) {
            drawSpecialSkinGlyph(canvas, app.specialSkin, sizePx.toFloat(), primaryColor, secondaryColor)
        } else if (app.originalIcon != null) {
            drawAutoBadgedOriginalIcon(canvas, app.originalIcon, sizePx, primaryColor, secondaryColor)
        } else {
            drawMonogramGlyph(canvas, app.label.take(2).uppercase(), sizePx.toFloat(), primaryColor, secondaryColor)
        }
        canvas.restore()

        // 4. Crisp outer electric violet-cyan gradient border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.032f
            shader = LinearGradient(
                0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                intArrayOf(secondaryColor, primaryColor, secondaryColor),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(outerPath, borderPaint)

        // 5. Inner delicate cyan hair-frame
        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.011f
            color = secondaryColor
            alpha = 115
        }
        canvas.drawPath(innerPath, innerBorder)

        // 6. Angular holographic corner brackets for SYSTEM_OCTAGON
        if (frameStyle == IconFrameStyle.SYSTEM_OCTAGON) {
            val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.022f
                strokeCap = Paint.Cap.ROUND
                color = secondaryColor
                alpha = 235
            }
            val pad = inset * 0.72f
            val len = sizePx * 0.12f
            canvas.drawLine(pad, pad + len, pad, pad, tickPaint)
            canvas.drawLine(pad, pad, pad + len, pad, tickPaint)
            canvas.drawLine(sizePx - pad - len, sizePx - pad, sizePx - pad, sizePx - pad, tickPaint)
            canvas.drawLine(sizePx - pad, sizePx - pad, sizePx - pad, sizePx - pad - len, tickPaint)
        }

        return bitmap
    }

    fun renderPreviewGlyphBitmap(
        skin: SpecialAppSkin,
        frameStyle: IconFrameStyle,
        hueMode: LightningHueMode,
        sizePx: Int = 180
    ): Bitmap {
        return renderIconBitmap(
            app = InstalledAppInfo(
                packageName = "preview.${skin.name.lowercase()}",
                activityName = "PreviewActivity",
                label = skin.displayName,
                specialSkin = skin,
                originalIcon = null
            ),
            frameStyle = frameStyle,
            hueMode = hueMode,
            skinMode = IconSkinMode.SPECIAL,
            sizePx = sizePx
        )
    }

    private fun buildFramePath(size: Float, inset: Float, style: IconFrameStyle): Path {
        val path = Path()
        val l = inset
        val t = inset
        val r = size - inset
        val b = size - inset
        val cx = size / 2f
        val cy = size / 2f
        when (style) {
            IconFrameStyle.SYSTEM_OCTAGON -> {
                val ch = size * 0.15f
                path.moveTo(l + ch, t)
                path.lineTo(r - ch, t)
                path.lineTo(r, t + ch)
                path.lineTo(r, b - ch)
                path.lineTo(r - ch, b)
                path.lineTo(l + ch, b)
                path.lineTo(l, b - ch)
                path.lineTo(l, t + ch)
                path.close()
            }
            IconFrameStyle.MONARCH_DIAMOND -> {
                path.moveTo(cx, t)
                path.lineTo(r, cy)
                path.lineTo(cx, b)
                path.lineTo(l, cy)
                path.close()
            }
            IconFrameStyle.ARCANE_HEX -> {
                val rad = min(r - l, b - t) / 2f
                for (i in 0 until 6) {
                    val angle = Math.toRadians((60 * i - 30).toDouble())
                    val px = cx + rad * cos(angle).toFloat()
                    val py = cy + rad * sin(angle).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
        }
        return path
    }

    private fun drawMicroLightning(
        canvas: Canvas,
        size: Float,
        cyan: Int,
        violet: Int,
        seed: Int
    ) {
        val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val j1 = ((seed and 7) - 3) * (size * 0.012f)
        val p1 = Path().apply {
            moveTo(size * 0.08f, size * 0.24f)
            lineTo(size * 0.19f + j1, size * 0.18f)
            lineTo(size * 0.23f, size * 0.26f)
            lineTo(size * 0.34f, size * 0.15f)
        }
        boltPaint.color = cyan
        boltPaint.alpha = 140
        boltPaint.strokeWidth = size * 0.014f
        canvas.drawPath(p1, boltPaint)

        val p2 = Path().apply {
            moveTo(size * 0.92f, size * 0.72f)
            lineTo(size * 0.80f - j1, size * 0.79f)
            lineTo(size * 0.76f, size * 0.72f)
            lineTo(size * 0.66f, size * 0.84f)
        }
        boltPaint.color = violet
        boltPaint.alpha = 175
        boltPaint.strokeWidth = size * 0.016f
        canvas.drawPath(p2, boltPaint)
    }

    private fun drawAutoBadgedOriginalIcon(
        canvas: Canvas,
        drawable: Drawable,
        sizePx: Int,
        primaryColor: Int,
        secondaryColor: Int
    ) {
        val innerSize = (sizePx * 0.56f).toInt()
        val temp = Bitmap.createBitmap(innerSize, innerSize, Bitmap.Config.ARGB_8888)
        val tc = Canvas(temp)
        drawable.setBounds(0, 0, innerSize, innerSize)
        drawable.draw(tc)

        // Subtle cool violet-indigo color harmonization while keeping app recognizable!
        val cm = ColorMatrix().apply { setSaturation(0.72f) }
        val offset = (sizePx - innerSize) / 2f

        // Halo under icon
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            alpha = 55
        }
        canvas.drawCircle(sizePx / 2f, sizePx / 2f, innerSize * 0.56f, halo)

        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(temp, offset, offset, iconPaint)

        // Thin luminous rim around the nested badge
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.016f
            color = secondaryColor
            alpha = 160
        }
        canvas.drawRoundRect(
            RectF(offset - 3f, offset - 3f, offset + innerSize + 3f, offset + innerSize + 3f),
            sizePx * 0.12f,
            sizePx * 0.12f,
            rimPaint
        )
        temp.recycle()
    }

    private fun drawMonogramGlyph(
        canvas: Canvas,
        text: String,
        size: Float,
        primaryColor: Int,
        secondaryColor: Int
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = size * 0.34f
            isFakeBoldText = true
            shader = LinearGradient(
                size * 0.3f, size * 0.3f, size * 0.7f, size * 0.7f,
                secondaryColor, primaryColor, Shader.TileMode.CLAMP
            )
        }
        val baseline = size / 2f - (paint.descent() + paint.ascent()) / 2f
        canvas.drawText(text, size / 2f, baseline, paint)
    }

    private fun drawSpecialSkinGlyph(
        canvas: Canvas,
        skin: SpecialAppSkin,
        size: Float,
        primaryColor: Int,
        secondaryColor: Int
    ) {
        val cx = size / 2f
        val cy = size / 2f
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = size * 0.068f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = primaryColor
            alpha = 90
        }
        val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = size * 0.036f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            shader = LinearGradient(
                cx - size * 0.25f, cy - size * 0.25f, cx + size * 0.25f, cy + size * 0.25f,
                0xFFF1F5FF.toInt(), secondaryColor, Shader.TileMode.CLAMP
            )
        }
        val fillAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                cx - size * 0.2f, cy - size * 0.2f, cx + size * 0.2f, cy + size * 0.2f,
                secondaryColor, primaryColor, Shader.TileMode.CLAMP
            )
        }

        // Subtle backing sigil circle
        canvas.drawCircle(cx, cy, size * 0.29f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = size * 0.01f
            color = primaryColor
            alpha = 90
        })

        when (skin) {
            SpecialAppSkin.YOUTUBE -> {
                val frame = RectF(size * 0.24f, size * 0.31f, size * 0.76f, size * 0.69f)
                val r = size * 0.09f
                // Crimson-violet hybrid aura for YouTube
                val ytGlow = Paint(glow).apply { color = 0xFFF43F5E.toInt(); alpha = 95 }
                canvas.drawRoundRect(frame, r, r, ytGlow)
                canvas.drawRoundRect(frame, r, r, core)
                val play = Path().apply {
                    moveTo(size * 0.44f, size * 0.40f)
                    lineTo(size * 0.63f, cy)
                    lineTo(size * 0.44f, size * 0.60f)
                    close()
                }
                canvas.drawPath(play, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFF43F5E.toInt()
                    style = Paint.Style.FILL
                })
                canvas.drawPath(play, Paint(core).apply { strokeWidth = size * 0.018f })
            }
            SpecialAppSkin.WHATSAPP -> {
                val bubble = Path().apply {
                    addCircle(cx, cy - size * 0.02f, size * 0.23f, Path.Direction.CW)
                }
                val waGlow = Paint(glow).apply { color = 0xFF10B981.toInt(); alpha = 85 }
                canvas.drawPath(bubble, waGlow)
                canvas.drawPath(bubble, core)
                val tail = Path().apply {
                    moveTo(size * 0.33f, size * 0.62f)
                    lineTo(size * 0.27f, size * 0.75f)
                    lineTo(size * 0.43f, size * 0.69f)
                }
                canvas.drawPath(tail, waGlow)
                canvas.drawPath(tail, core)
                val handset = Path().apply {
                    moveTo(size * 0.42f, size * 0.40f)
                    quadTo(size * 0.42f, size * 0.56f, size * 0.58f, size * 0.57f)
                }
                canvas.drawPath(handset, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = size * 0.045f
                    strokeCap = Paint.Cap.ROUND
                    color = 0xFF34D399.toInt()
                })
            }
            SpecialAppSkin.GALLERY -> {
                val frame = RectF(size * 0.25f, size * 0.28f, size * 0.75f, size * 0.72f)
                canvas.drawRoundRect(frame, size * 0.07f, size * 0.07f, glow)
                canvas.drawRoundRect(frame, size * 0.07f, size * 0.07f, core)
                val mtn = Path().apply {
                    moveTo(size * 0.29f, size * 0.64f)
                    lineTo(size * 0.44f, size * 0.46f)
                    lineTo(size * 0.54f, size * 0.58f)
                    lineTo(size * 0.62f, size * 0.50f)
                    lineTo(size * 0.72f, size * 0.64f)
                    close()
                }
                canvas.drawPath(mtn, fillAccent)
                canvas.drawCircle(size * 0.61f, size * 0.39f, size * 0.048f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = secondaryColor
                })
            }
            SpecialAppSkin.FILES -> {
                val folder = Path().apply {
                    moveTo(size * 0.24f, size * 0.32f)
                    lineTo(size * 0.44f, size * 0.32f)
                    lineTo(size * 0.50f, size * 0.39f)
                    lineTo(size * 0.76f, size * 0.39f)
                    lineTo(size * 0.76f, size * 0.70f)
                    lineTo(size * 0.24f, size * 0.70f)
                    close()
                }
                canvas.drawPath(folder, glow)
                canvas.drawPath(folder, core)
                canvas.drawLine(size * 0.34f, size * 0.52f, size * 0.66f, size * 0.52f, core)
                canvas.drawLine(size * 0.34f, size * 0.60f, size * 0.54f, size * 0.60f, core)
            }
            SpecialAppSkin.CAMERA -> {
                val body = RectF(size * 0.23f, size * 0.34f, size * 0.77f, size * 0.69f)
                canvas.drawRoundRect(body, size * 0.07f, size * 0.07f, glow)
                canvas.drawRoundRect(body, size * 0.07f, size * 0.07f, core)
                canvas.drawLine(size * 0.40f, size * 0.34f, size * 0.44f, size * 0.28f, core)
                canvas.drawLine(size * 0.44f, size * 0.28f, size * 0.56f, size * 0.28f, core)
                canvas.drawLine(size * 0.56f, size * 0.28f, size * 0.60f, size * 0.34f, core)
                canvas.drawCircle(cx, size * 0.515f, size * 0.11f, glow)
                canvas.drawCircle(cx, size * 0.515f, size * 0.11f, core)
                canvas.drawCircle(cx, size * 0.515f, size * 0.045f, fillAccent)
            }
            SpecialAppSkin.PHONE -> {
                val arc = Path().apply {
                    moveTo(size * 0.34f, size * 0.33f)
                    quadTo(size * 0.30f, size * 0.64f, size * 0.66f, size * 0.68f)
                }
                canvas.drawPath(arc, Paint(glow).apply { strokeWidth = size * 0.09f })
                canvas.drawPath(arc, Paint(core).apply { strokeWidth = size * 0.055f })
                canvas.drawCircle(size * 0.35f, size * 0.33f, size * 0.045f, fillAccent)
                canvas.drawCircle(size * 0.66f, size * 0.67f, size * 0.045f, fillAccent)
            }
            SpecialAppSkin.MESSAGES -> {
                val rect = RectF(size * 0.25f, size * 0.30f, size * 0.75f, size * 0.62f)
                canvas.drawRoundRect(rect, size * 0.07f, size * 0.07f, glow)
                canvas.drawRoundRect(rect, size * 0.07f, size * 0.07f, core)
                val tail = Path().apply {
                    moveTo(size * 0.38f, size * 0.62f)
                    lineTo(size * 0.34f, size * 0.74f)
                    lineTo(size * 0.48f, size * 0.62f)
                }
                canvas.drawPath(tail, core)
                canvas.drawCircle(size * 0.40f, size * 0.46f, size * 0.028f, fillAccent)
                canvas.drawCircle(cx, size * 0.46f, size * 0.028f, fillAccent)
                canvas.drawCircle(size * 0.60f, size * 0.46f, size * 0.028f, fillAccent)
            }
            SpecialAppSkin.BROWSER -> {
                canvas.drawCircle(cx, cy, size * 0.23f, glow)
                canvas.drawCircle(cx, cy, size * 0.23f, core)
                canvas.drawOval(RectF(size * 0.39f, size * 0.27f, size * 0.61f, size * 0.73f), core)
                canvas.drawLine(size * 0.27f, cy, size * 0.73f, cy, core)
            }
            SpecialAppSkin.SETTINGS -> {
                canvas.drawCircle(cx, cy, size * 0.12f, glow)
                canvas.drawCircle(cx, cy, size * 0.12f, core)
                for (i in 0 until 8) {
                    val a = Math.toRadians((i * 45).toDouble())
                    val x1 = cx + size * 0.15f * cos(a).toFloat()
                    val y1 = cy + size * 0.15f * sin(a).toFloat()
                    val x2 = cx + size * 0.25f * cos(a).toFloat()
                    val y2 = cy + size * 0.25f * sin(a).toFloat()
                    canvas.drawLine(x1, y1, x2, y2, glow)
                    canvas.drawLine(x1, y1, x2, y2, core)
                }
            }
            SpecialAppSkin.CLOCK -> {
                canvas.drawCircle(cx, cy, size * 0.23f, glow)
                canvas.drawCircle(cx, cy, size * 0.23f, core)
                canvas.drawLine(cx, cy, cx, size * 0.36f, core)
                canvas.drawLine(cx, cy, size * 0.60f, size * 0.54f, core)
            }
            SpecialAppSkin.MUSIC -> {
                canvas.drawLine(size * 0.42f, size * 0.61f, size * 0.42f, size * 0.33f, glow)
                canvas.drawLine(size * 0.64f, size * 0.56f, size * 0.64f, size * 0.29f, glow)
                canvas.drawLine(size * 0.42f, size * 0.33f, size * 0.64f, size * 0.29f, glow)
                canvas.drawLine(size * 0.42f, size * 0.61f, size * 0.42f, size * 0.33f, core)
                canvas.drawLine(size * 0.64f, size * 0.56f, size * 0.64f, size * 0.29f, core)
                canvas.drawLine(size * 0.42f, size * 0.33f, size * 0.64f, size * 0.29f, core)
                canvas.drawCircle(size * 0.37f, size * 0.63f, size * 0.06f, fillAccent)
                canvas.drawCircle(size * 0.59f, size * 0.58f, size * 0.06f, fillAccent)
            }
            SpecialAppSkin.CALCULATOR -> {
                val frame = RectF(size * 0.28f, size * 0.24f, size * 0.72f, size * 0.76f)
                canvas.drawRoundRect(frame, size * 0.06f, size * 0.06f, glow)
                canvas.drawRoundRect(frame, size * 0.06f, size * 0.06f, core)
                canvas.drawRect(size * 0.35f, size * 0.32f, size * 0.65f, size * 0.41f, fillAccent)
                for (r in 0..1) {
                    for (c in 0..1) {
                        canvas.drawCircle(
                            size * (0.41f + c * 0.18f),
                            size * (0.51f + r * 0.13f),
                            size * 0.036f,
                            fillAccent
                        )
                    }
                }
            }
        }
    }

    private fun blendColor(c1: Int, c2: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val r = (Color.red(c1) * inv + Color.red(c2) * ratio).toInt().coerceIn(0, 255)
        val g = (Color.green(c1) * inv + Color.green(c2) * ratio).toInt().coerceIn(0, 255)
        val b = (Color.blue(c1) * inv + Color.blue(c2) * ratio).toInt().coerceIn(0, 255)
        return Color.argb(255, r, g, b)
    }

    /**
     * Generates a real Nova Launcher / Lawnchair compatible Icon Pack ZIP archive.
     * Contains appfilter.xml, drawable.xml, theme_resources.xml, README.txt, and PNG assets.
     */
    suspend fun exportIconPackZip(
        outputStream: OutputStream,
        apps: List<InstalledAppInfo>,
        frameStyle: IconFrameStyle,
        hueMode: LightningHueMode,
        skinOverrides: Map<String, IconSkinMode>,
        onProgress: (current: Int, total: Int, label: String) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val appFilterBuilder = StringBuilder().append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n")
        val drawableBuilder = StringBuilder().append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n")
        val themeResBuilder = StringBuilder().append(
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<Theme version=\"1\">\n" +
                "    <Label value=\"Shadow System Icon Pack\" />\n"
        )

        val exportList = apps.take(150) // Keep ZIP export snappy on mobile
        val total = exportList.size.coerceAtLeast(1)
        var count = 0

        ZipOutputStream(outputStream).use { zip ->
            exportList.forEachIndexed { index, app ->
                val safeName = sanitizeDrawableName(app.label, index)
                val overrideMode = skinOverrides[app.packageName] ?: IconSkinMode.AUTO
                onProgress(index + 1, total, app.label)

                val bmp = renderIconBitmap(
                    app = app,
                    frameStyle = frameStyle,
                    hueMode = hueMode,
                    skinMode = overrideMode,
                    sizePx = 192
                )
                val pngBytes = ByteArrayOutputStream().use { bos ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, bos)
                    bos.toByteArray()
                }
                bmp.recycle()

                zip.putNextEntry(ZipEntry("res/drawable-nodpi/$safeName.png"))
                zip.write(pngBytes)
                zip.closeEntry()

                appFilterBuilder.append(
                    "    <item component=\"ComponentInfo{${app.packageName}/${app.activityName}}\" drawable=\"$safeName\" />\n"
                )
                drawableBuilder.append("    <item drawable=\"$safeName\" />\n")
                themeResBuilder.append(
                    "    <AppIcon name=\"${app.packageName}/${app.activityName}\" image=\"$safeName\" />\n"
                )
                count++
            }

            appFilterBuilder.append("</resources>\n")
            drawableBuilder.append("</resources>\n")
            themeResBuilder.append("</Theme>\n")

            zip.putNextEntry(ZipEntry("res/xml/appfilter.xml"))
            zip.write(appFilterBuilder.toString().toByteArray())
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("res/xml/drawable.xml"))
            zip.write(drawableBuilder.toString().toByteArray())
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("res/xml/theme_resources.xml"))
            zip.write(themeResBuilder.toString().toByteArray())
            zip.closeEntry()

            val readme = buildString {
                appendLine("Shadow System Icon Pack Export")
                appendLine("===============================")
                appendLine("Frame Style: ${frameStyle.label}")
                appendLine("Lightning Hue: ${hueMode.label}")
                appendLine("Icons Exported: $count")
                appendLine()
                appendLine("How to use with Nova Launcher / Lawnchair:")
                appendLine("1. Unzip res/drawable-nodpi/*.png to apply individual icons directly in Nova/Lawnchair.")
                appendLine("2. Or drop res/xml/appfilter.xml, drawable.xml, theme_resources.xml, and res/drawable-nodpi/")
                appendLine("   into an Android icon pack project template to install as a standalone APK icon pack.")
                appendLine()
                appendLine("Note: Inside-app UI (e.g. inside WhatsApp or YouTube) cannot be modified on non-rooted Android.")
            }
            zip.putNextEntry(ZipEntry("README.txt"))
            zip.write(readme.toByteArray())
            zip.closeEntry()
        }
        count
    }

    private fun sanitizeDrawableName(label: String, index: Int): String {
        val cleaned = label.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(28)
        return if (cleaned.isEmpty()) "shadow_app_$index" else "shadow_${cleaned}_$index"
    }
}
