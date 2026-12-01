package com.pulsotronic.attendance

import android.os.Bundle
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import com.example.todayspassword.BiometricHelper
import com.pulsotronic.attendance.ui.PulsotronicAttendanceApp

class PulsotronicAttendanceActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PulsotronicAttendanceApp(
                onFinishActivity = { finish() },
                onAuthenticateForPunch = { onSuccess ->
                    BiometricHelper.authenticate(
                        this,
                        title = "Secure Attendance Punch",
                        subtitle = "Authenticate with Fingerprint or Face ID",
                        onSuccess = onSuccess,
                        onError = { err ->
                            Toast.makeText(this, "Biometric authentication required: $err", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            )
        }
    }
}
