package com.edgevolume.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var edgeButton: Button

    private var pendingStart = false

    companion object {
        private const val REQUEST_OVERLAY = 210
        private const val REQUEST_NOTIFICATIONS = 211
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        buildScreen()
        updateStatus()
    }

    private fun buildScreen() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(247, 248, 250))
            setPadding(dp(22), dp(28), dp(22), dp(22))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val scroll = ScrollView(this)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val title = TextView(this).apply {
            text = "Edge Volume"
            textSize = 29f
            setTextColor(Color.rgb(25, 38, 62))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        val subtitle = TextView(this).apply {
            text = "تحكم في مستوى الصوت بالسحب من جانب الشاشة"
            textSize = 15f
            setTextColor(Color.rgb(100, 108, 122))
        }

        statusText = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.rgb(35, 45, 60))
            setPadding(dp(16), dp(18), dp(16), dp(18))
            setBackgroundColor(Color.WHITE)
        }

        val startButton = Button(this).apply {
            text = "تشغيل المقبض الجانبي"
            textSize = 15f
            isAllCaps = false
            setOnClickListener {
                requestStart()
            }
        }

        val stopButton = Button(this).apply {
            text = "إيقاف المقبض"
            textSize = 15f
            isAllCaps = false
            setOnClickListener {
                stopHandle()
            }
        }

        edgeButton = Button(this).apply {
            textSize = 15f
            isAllCaps = false
            setOnClickListener {
                toggleEdge()
            }
        }

        val info = TextView(this).apply {
            text = """
                طريقة الاستخدام

                • اسحب المقبض لأعلى لرفع صوت الوسائط.
                • اسحب المقبض لأسفل لخفض الصوت.
                • يمكنك اختيار ظهور المقبض على الجانب الأيمن أو الأيسر.

                ملاحظة:
                يجب السماح للتطبيق بالظهور فوق التطبيقات الأخرى حتى يعمل المقبض أثناء استخدام تطبيقات مختلفة.
            """.trimIndent()

            textSize = 14f
            setTextColor(Color.rgb(91, 100, 115))
            setPadding(dp(16), dp(18), dp(16), dp(18))
            setBackgroundColor(Color.WHITE)
        }

        content.addView(title)
        content.addView(space(6))
        content.addView(subtitle)
        content.addView(space(26))
        content.addView(statusText)
        content.addView(space(16))
        content.addView(startButton)
        content.addView(stopButton)
        content.addView(space(8))
        content.addView(edgeButton)
        content.addView(space(22))
        content.addView(info)

        scroll.addView(content)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
        updateEdgeButton()
    }

    private fun requestStart() {

        if (!Settings.canDrawOverlays(this)) {
            pendingStart = true

            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )

            @Suppress("DEPRECATION")
            startActivityForResult(intent, REQUEST_OVERLAY)

            return
        }

        continueStart()
    }

    private fun continueStart() {

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            pendingStart = true

            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                REQUEST_NOTIFICATIONS
            )

            return
        }

        startHandleService()
    }

    private fun startHandleService() {

        if (!Settings.canDrawOverlays(this)) {
            statusText.text = "لم يتم منح صلاحية الظهور فوق التطبيقات."
            return
        }

        val intent = Intent(this, EdgeVolumeService::class.java).apply {
            action = EdgeVolumeService.ACTION_START
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }

            statusText.text =
                "جارٍ تشغيل المقبض الجانبي..."

        } catch (exception: Exception) {
            statusText.text =
                "تعذر تشغيل الخدمة: ${exception.localizedMessage}"
        }
    }

    private fun stopHandle() {

        val intent = Intent(this, EdgeVolumeService::class.java).apply {
            action = EdgeVolumeService.ACTION_STOP
        }

        startService(intent)

        statusText.text = "تم طلب إيقاف المقبض الجانبي."
    }

    private fun toggleEdge() {

        val current = EdgeVolumePrefs.getEdge(this)

        val newEdge = if (current == EdgeVolumePrefs.EDGE_RIGHT) {
            EdgeVolumePrefs.EDGE_LEFT
        } else {
            EdgeVolumePrefs.EDGE_RIGHT
        }

        EdgeVolumePrefs.setEdge(this, newEdge)
        updateEdgeButton()

        if (Settings.canDrawOverlays(this)) {
            startHandleService()
        }
    }

    private fun updateEdgeButton() {

        val edge = EdgeVolumePrefs.getEdge(this)

        edgeButton.text = if (edge == EdgeVolumePrefs.EDGE_RIGHT) {
            "مكان المقبض: الجانب الأيمن"
        } else {
            "مكان المقبض: الجانب الأيسر"
        }
    }

    private fun updateStatus() {

        statusText.text = if (Settings.canDrawOverlays(this)) {
            "صلاحية الظهور فوق التطبيقات: مفعّلة"
        } else {
            "صلاحية الظهور فوق التطبيقات: غير مفعّلة"
        }
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_OVERLAY) {

            if (Settings.canDrawOverlays(this) && pendingStart) {
                pendingStart = false
                continueStart()
            } else {
                pendingStart = false
                updateStatus()
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == REQUEST_NOTIFICATIONS && pendingStart) {
            pendingStart = false
            startHandleService()
        }
    }

    private fun space(height: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                1,
                dp(height)
            )
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onResume() {
        super.onResume()

        if (::statusText.isInitialized) {
            updateStatus()
            updateEdgeButton()
        }
    }
}