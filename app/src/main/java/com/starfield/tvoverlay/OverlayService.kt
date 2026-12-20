package com.starfield.tvoverlay

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import kotlin.concurrent.thread

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var rootContainer: FrameLayout
    private var serverSocket: ServerSocket? = null
    private var isRunning = false
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val notification = NotificationCompat.Builder(this, "overlay_channel")
            .setContentTitle("Starfield TV Overlay")
            .setContentText("طبقة الترجمة نشطة فوق الشاشة")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
        startForeground(1, notification)

        setupTransparentOverlay()
        startLocalServer()
    }

    private fun setupTransparentOverlay() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        rootContainer = FrameLayout(this)

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        windowManager.addView(rootContainer, params)
    }

    private fun startLocalServer() {
        isRunning = true
        thread {
            try {
                serverSocket = ServerSocket(8899)
                while (isRunning) {
                    val client = serverSocket?.accept() ?: break
                    thread {
                        try {
                            val reader = BufferedReader(InputStreamReader(client.getInputStream(), "UTF-8"))
                            val jsonLine = reader.readLine()
                            if (!jsonLine.isNullOrEmpty()) {
                                updateOverlayTexts(jsonLine)
                            }
                            client.close()
                        } catch (_: Exception) {
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun updateOverlayTexts(jsonString: String) {
        mainHandler.post {
            try {
                rootContainer.removeAllViews()
                val screenWidth = rootContainer.width.takeIf { it > 0 } ?: 1920
                val screenHeight = rootContainer.height.takeIf { it > 0 } ?: 1080
                val items = JSONArray(jsonString)

                for (i in 0 until items.length()) {
                    val item = items.getJSONObject(i)
                    val text = item.getString("text")
                    val xRatio = item.getDouble("x").toFloat()
                    val yRatio = item.getDouble("y").toFloat()

                    val label = TextView(this).apply {
                        this.text = text
                        textSize = 18f
                        setTextColor(0xFFFFFFFF.toInt())
                        setBackgroundColor(0xCC000000.toInt())
                        setPadding(14, 6, 14, 6)
                    }

                    val lp = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT
                    )
                    lp.leftMargin = (xRatio * screenWidth).toInt().coerceIn(0, screenWidth - 100)
                    lp.topMargin = (yRatio * screenHeight).toInt().coerceIn(0, screenHeight - 50)
                    rootContainer.addView(label, lp)
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "overlay_channel",
                "Starfield Overlay Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        isRunning = false
        try {
            serverSocket?.close()
            windowManager.removeView(rootContainer)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
