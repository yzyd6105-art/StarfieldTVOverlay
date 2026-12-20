package com.starfield.tvoverlay

import android.content.Intent
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.format.Formatter
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            setBackgroundColor(0xFF121212.toInt())
        }

        val titleText = TextView(this).apply {
            text = "Starfield TV Overlay\nطبقة ترجمة القوائم المباشرة"
            textSize = 26f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }

        val ipAddress = getLocalIpAddress()
        val ipText = TextView(this).apply {
            text = "\nعنوان الشاشة للربط (IP):\n$ipAddress\n"
            textSize = 22f
            setTextColor(0xFF4CAF50.toInt())
            gravity = Gravity.CENTER
        }

        statusText = TextView(this).apply {
            text = "اضغط على الزر بالأسفل لتفعيل الطبقة الشفافة"
            textSize = 18f
            setTextColor(0xFFCCCCCC.toInt())
            gravity = Gravity.CENTER
        }

        val startButton = Button(this).apply {
            text = "تفعيل الترجمة فوق الشاشة"
            textSize = 20f
            setOnClickListener {
                checkOverlayPermissionAndStart()
            }
        }

        layout.addView(titleText)
        layout.addView(ipText)
        layout.addView(statusText)
        layout.addView(startButton)
        setContentView(layout)
    }

    private fun checkOverlayPermissionAndStart() {
        if (!Settings.canDrawOverlays(this)) {
            statusText.text = "يرجى تفعيل إذن الظهور فوق التطبيقات ثم العودة"
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        } else {
            val serviceIntent = Intent(this, OverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
            statusText.text = "✓ الخدمة تعمل الآن! حوّل مدخل الشاشة إلى السوني (PS5)"
        }
    }

    @Suppress("DEPRECATION")
    private fun getLocalIpAddress(): String {
        return try {
            val wifiManager = applicationContext.getSystemService(WIFI_SERVICE) as WifiManager
            val ip = Formatter.formatIpAddress(wifiManager.connectionInfo.ipAddress)
            if (ip == "0.0.0.0") "غير متصل بالواي فاي" else ip
        } catch (e: Exception) {
            "غير معروف"
        }
    }
}
