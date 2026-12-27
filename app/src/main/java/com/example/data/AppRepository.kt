package com.example.data

import android.app.ActivityManager
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.example.R
import com.example.service.ShadowLiveWallpaperService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min

class AppRepository(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        val myPkg = context.packageName
        resolveInfos
            .asSequence()
            .filter { it.activityInfo.packageName != myPkg }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
                val drawable = runCatching { info.loadIcon(pm) }.getOrNull()
                InstalledAppInfo(
                    packageName = pkg,
                    activityName = info.activityInfo.name,
                    label = label,
                    specialSkin = detectSpecialSkin(pkg, label),
                    originalIcon = drawable
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun detectSpecialSkin(packageName: String, label: String): SpecialAppSkin? {
        val lowerPkg = packageName.lowercase()
        val lowerLabel = label.lowercase()
        return SpecialAppSkin.entries.firstOrNull { skin ->
            skin.packageHints.any { hint -> lowerPkg == hint || lowerPkg.contains(hint) } ||
                skin.labelHints.any { hint -> lowerLabel == hint }
        }
    }

    fun launchApp(app: InstalledAppInfo): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            val fallback = pm.getLaunchIntentForPackage(app.packageName)
            if (fallback != null) {
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching {
                    context.startActivity(fallback)
                    true
                }.getOrDefault(false)
            } else {
                false
            }
        }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun isDefaultLauncher(): Boolean {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(homeIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun openHomeSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun isNotificationAccessEnabled(): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
    }

    fun openNotificationListenerSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun canWriteSystemSettings(): Boolean = Settings.System.canWrite(context)

    fun openWriteSettingsScreen() {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun applySystemBrightnessIfPermitted(brightness01: Float): Boolean {
        if (!Settings.System.canWrite(context)) return false
        return runCatching {
            val cr = context.contentResolver
            Settings.System.putInt(
                cr,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            val level = (brightness01.coerceIn(0.05f, 1.0f) * 255).toInt().coerceIn(10, 255)
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, level)
            true
        }.getOrDefault(false)
    }

    fun hasBundledCustomAudio(): Boolean {
        return runCatching {
            context.assets.open("audio/system_notify.mp3").use { true }
        }.getOrDefault(false)
    }

    fun readTelemetry(): SystemTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) (level * 100 / scale).coerceIn(0, 100) else 0
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actManager?.getMemoryInfo(memInfo)
        val total = memInfo.totalMem.coerceAtLeast(1L)
        val avail = memInfo.availMem.coerceAtLeast(0L)
        val usedPct = (((total - avail) * 100L) / total).toInt().coerceIn(0, 100)

        return SystemTelemetry(
            batteryPercent = batteryPct,
            isCharging = charging,
            ramUsedPercent = usedPct,
            ramFreeMb = avail / (1024L * 1024L),
            isDefaultLauncher = isDefaultLauncher(),
            notificationAccessEnabled = isNotificationAccessEnabled(),
            writeSettingsEnabled = canWriteSystemSettings(),
            hasBundledCustomAudio = hasBundledCustomAudio()
        )
    }

    /**
     * Opens Android's native Live Wallpaper preview screen pre-selected to ShadowLiveWallpaperService.
     * Falls back to the generic live wallpaper chooser if direct preview isn't supported.
     */
    fun openLiveWallpaperPicker(): Boolean {
        val component = ComponentName(context, ShadowLiveWallpaperService::class.java)
        val directIntent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(directIntent)
            true
        }.getOrElse {
            val chooser = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                context.startActivity(chooser)
                true
            }.getOrDefault(false)
        }
    }

    /**
     * Renders a crisp high-resolution static Shadow System wallpaper (with optional edge-lightning
     * border and pulsing center diamond emblem matching current hue mode) and applies it to
     * Home Screen, Lock Screen, or Both via WallpaperManager.
     */
    suspend fun setStaticShadowWallpaper(
        hueMode: LightningHueMode,
        edgeLightningEnabled: Boolean,
        edgeIntensity: Float,
        target: WallpaperTarget
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            val dm = context.resources.displayMetrics
            val w = dm.widthPixels.coerceAtLeast(1080)
            val h = dm.heightPixels.coerceAtLeast(1920)

            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(0xFF05050A.toInt())

            val src = BitmapFactory.decodeResource(context.resources, R.drawable.img_shadow_void_bg)
            if (src != null) {
                val scale = maxOf(w.toFloat() / src.width, h.toFloat() / src.height)
                val sw = src.width * scale
                val sh = src.height * scale
                val left = (w - sw) / 2f
                val top = (h - sh) / 2f
                canvas.drawBitmap(
                    src,
                    Rect(0, 0, src.width, src.height),
                    RectF(left, top, left + sw, top + sh),
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                )
                src.recycle()
            }

            val primary = hueMode.primaryHex.toInt()
            val secondary = hueMode.secondaryHex.toInt()
            val cx = w / 2f
            val cy = h * 0.46f
            val rad = min(w, h) * 0.24f

            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = 3f
                color = Color.argb(65, Color.red(secondary), Color.green(secondary), Color.blue(secondary))
            }
            val diamond = Path().apply {
                moveTo(cx, cy - rad)
                lineTo(cx + rad * 0.72f, cy)
                lineTo(cx, cy + rad)
                lineTo(cx - rad * 0.72f, cy)
                close()
            }
            canvas.drawPath(diamond, stroke)

            if (edgeLightningEnabled) {
                val alphaBase = edgeIntensity.coerceIn(0.2f, 1f)
                val edgeShader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(
                        Color.argb((alphaBase * 220).toInt(), Color.red(primary), Color.green(primary), Color.blue(primary)),
                        Color.argb((alphaBase * 200).toInt(), Color.red(secondary), Color.green(secondary), Color.blue(secondary)),
                        Color.argb((alphaBase * 220).toInt(), Color.red(primary), Color.green(primary), Color.blue(primary))
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                stroke.shader = edgeShader
                stroke.strokeWidth = 32f * alphaBase
                stroke.alpha = (alphaBase * 85).toInt()
                canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 42f, 42f, stroke)

                stroke.strokeWidth = 5f
                stroke.alpha = (alphaBase * 235).toInt()
                canvas.drawRoundRect(RectF(3f, 3f, w - 3f, h - 3f), 42f, 42f, stroke)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val flag = when (target) {
                    WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                    WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                    WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                }
                wm.setBitmap(bitmap, null, true, flag)
            } else {
                wm.setBitmap(bitmap)
            }
            bitmap.recycle()

            when (target) {
                WallpaperTarget.HOME -> "Applied to Home Screen!"
                WallpaperTarget.LOCK -> "Applied to Lock Screen!"
                WallpaperTarget.BOTH -> "Applied to Home & Lock Screen!"
            }
        }
    }
}

