package com.example.todayspassword

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.VideoView
import androidx.activity.ComponentActivity

@SuppressLint("CustomSplashScreen")
class SplashActivity : ComponentActivity() {
    private var isNavigated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val videoView = findViewById<VideoView>(R.id.videoView)
        val uri = Uri.parse("android.resource://$packageName/${R.raw.pulsotronic_intro}")
        videoView.setVideoURI(uri)

        videoView.setOnPreparedListener { mp ->
            mp.start()
        }

        videoView.setOnCompletionListener {
            navigateToMain()
        }

        videoView.setOnErrorListener { _, _, _ ->
            navigateToMain()
            true
        }

        // Tap video to skip/enter app immediately
        videoView.setOnClickListener {
            navigateToMain()
        }
    }

    private fun navigateToMain() {
        if (!isNavigated) {
            isNavigated = true
            val videoView = findViewById<VideoView>(R.id.videoView)
            videoView.animate()
                .alpha(0f)
                .setDuration(450)
                .withEndAction {
                    val intent = Intent(this, MainActivity::class.java)
                    startActivity(intent)
                    @Suppress("DEPRECATION")
                    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                    finish()
                }
                .start()
        }
    }
}
