package com.tamim.sspro

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.net.URL

class MainActivity : AppCompatActivity() {

    companion object {
        private const val REQUEST_OVERLAY = 2001
        private const val REQUEST_CAPTURE = 2002
        private const val LOGO_URL = "https://i.ibb.co/V07f69tw/15737.jpg"
    }

    private lateinit var toggleButton: Button
    private lateinit var statusText: TextView
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0B0D14"))
            setPadding(48, 48, 48, 48)
        }

        val logoView = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(280, 280)
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(android.R.drawable.ic_menu_camera)
        }

        Thread {
            try {
                val bmp = android.graphics.BitmapFactory.decodeStream(URL(LOGO_URL).openStream())
                handler.post { if (bmp != null) logoView.setImageBitmap(bmp) }
            } catch (_: Exception) { }
        }.start()

        val titleText = TextView(this).apply {
            text = "TAMIM SS PRO"
            textSize = 24f
            setTextColor(Color.WHITE)
            setPadding(0, 28, 0, 12)
        }

        statusText = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.parseColor("#9CA3AF"))
            setPadding(0, 0, 0, 32)
        }

        toggleButton = Button(this).apply {
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(64, 28, 64, 28)
            setOnClickListener {
                if (CaptureOverlayService.isRunning) {
                    val stopIntent = Intent(this@MainActivity, CaptureOverlayService::class.java).apply {
                        action = CaptureOverlayService.ACTION_STOP
                    }
                    startService(stopIntent)
                    refreshUi()
                } else {
                    startFlow()
                }
            }
        }

        val creditText = TextView(this).apply {
            text = "DEVOLEPOR SHEIKH TAMIM"
            textSize = 12f
            setTextColor(Color.parseColor("#6B7280"))
            setPadding(0, 48, 0, 0)
        }

        root.addView(logoView)
        root.addView(titleText)
        root.addView(statusText)
        root.addView(toggleButton)
        root.addView(creditText)
        setContentView(root)

        refreshUi()
    }

    override fun onResume() {
        super.onResume()
        refreshUi()
    }

    private fun refreshUi() {
        if (CaptureOverlayService.isRunning) {
            toggleButton.text = "STOP"
            toggleButton.setBackgroundColor(Color.parseColor("#DC2626"))
            statusText.text = "ভাসমান লোগো চালু আছে — চাপলে SS হবে"
        } else {
            toggleButton.text = "START"
            toggleButton.setBackgroundColor(Color.parseColor("#16A34A"))
            statusText.text = "START চাপলে স্ক্রিনের ওপর লোগো ভাসবে"
        }
    }

    private fun startFlow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivityForResult(intent, REQUEST_OVERLAY)
            return
        }
        requestScreenCapture()
    }

    private fun requestScreenCapture() {
        val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(mpm.createScreenCaptureIntent(), REQUEST_CAPTURE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_OVERLAY) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Settings.canDrawOverlays(this)) {
                requestScreenCapture()
            }
        } else if (requestCode == REQUEST_CAPTURE && resultCode == Activity.RESULT_OK && data != null) {
            val intent = Intent(this, CaptureOverlayService::class.java).apply {
                action = CaptureOverlayService.ACTION_START
                putExtra(CaptureOverlayService.EXTRA_RESULT_CODE, resultCode)
                putExtra(CaptureOverlayService.EXTRA_DATA, data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
            handler.postDelayed({ refreshUi() }, 400)
        }
    }
}
