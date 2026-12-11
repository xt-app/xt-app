package com.xt.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (24 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        root.addView(TextView(this).apply {
            textSize = 16f
            text = "XT Assistant\n\n" +
                "Start அழுத்துங்க. அப்புறம் இப்படி சொல்லுங்க:\n" +
                "• XT going to call Ranjith\n" +
                "• XT going to YouTube search V2 channel play video\n" +
                "• XT going to Google weather today\n" +
                "• XT going to open WhatsApp\n\n" +
                "தமிழ் / English ரெண்டும் வேலை செய்யும்."
        })
        root.addView(Button(this).apply {
            text = "Start"
            setOnClickListener { requestPermissions(PERMS, 1) }
        })
        root.addView(Button(this).apply {
            text = "Stop"
            setOnClickListener {
                stopService(Intent(this@MainActivity, VoiceService::class.java))
            }
        })
        setContentView(root)
    }

    override fun onRequestPermissionsResult(code: Int, p: Array<out String>, r: IntArray) {
        super.onRequestPermissionsResult(code, p, r)
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "'Display over other apps' ON பண்ணிட்டு திரும்ப Start அழுத்துங்க", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        startForegroundService(Intent(this, VoiceService::class.java))
        Toast.makeText(this, "Listening ஆரம்பிச்சிடுச்சு", Toast.LENGTH_SHORT).show()
    }

    companion object {
        val PERMS = arrayOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.POST_NOTIFICATIONS
        )
    }
}
