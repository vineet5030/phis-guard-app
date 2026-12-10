package com.phishguard

import android.Manifest
import android.graphics.Color
import android.app.role.RoleManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import com.phishguard.features.calls.ContactsCache
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import com.phishguard.core.Alerts
import com.phishguard.core.AndroidClock
import com.phishguard.core.PermissionStatus
import com.phishguard.core.PlatformActions
import com.phishguard.core.QrResult
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.phishguard.features.links.QrImageReader
import com.phishguard.core.hasPermission
import com.phishguard.ui.PhishGuardApp

/** Opens the shared UI and handles the phone permission prompts. */
class MainActivity : ComponentActivity(), PlatformActions {

    override val name = "Android"
    override val isPreview = false

    private var permissions by mutableStateOf(PermissionStatus(callScreening = false, sms = false, notifications = false))

    private val roleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { refresh() }
    private val permissionRequest = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh() }

    // QR from a picture: Android's photo picker needs no storage or camera permission.
    private var qrCallback: ((QrResult) -> Unit)? = null
    private val qrPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val callback = qrCallback ?: return@registerForActivityResult
        qrCallback = null
        callback(if (uri == null) QrResult.Cancelled else QrImageReader.read(this, uri))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw behind the status bar and gesture bar, with light icons on our dark UI.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        Alerts.ensureChannel(this)
        refresh()
        setContent { PhishGuardApp(this, permissions, intro = savedInstanceState == null) }
    }

    override fun onResume() {
        super.onResume()
        refresh()   // the user may have changed permissions in system settings
    }

    private fun refresh() {
        permissions = permissionStatus()
        ContactsCache.start(this)   // no-op without the contacts permission; picks it up once granted
    }

    override fun permissionStatus(): PermissionStatus {
        val roles = getSystemService(RoleManager::class.java)
        return PermissionStatus(
            callScreening = roles?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true,
            sms = hasPermission(Manifest.permission.RECEIVE_SMS),
            notifications = NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName),
        )
    }

    override fun requestCallScreening() {
        val roles = getSystemService(RoleManager::class.java)
        when {
            roles == null || !roles.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) ->
                Toast.makeText(this, "This phone doesn't offer the Caller ID & spam app setting.", Toast.LENGTH_LONG).show()
            roles.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) ->
                Toast.makeText(this, "PhishGuard is already your Caller ID & spam app.", Toast.LENGTH_SHORT).show()
            // Android shows its own dialog: "Set PhishGuard as your default caller ID & spam app?"
            else -> roleRequest.launch(roles.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
        }
    }

    override fun requestSmsAccess() {
        val wanted = buildList {
            add(Manifest.permission.RECEIVE_SMS)
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.READ_PHONE_STATE)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionRequest.launch(wanted.toTypedArray())
    }

    override fun openNotificationAccess() {
        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    override fun timeLabel(): String = AndroidClock.label()

    override val supportsQr = true

    // Camera QR: Google's code scanner opens its own camera screen, so the app needs no camera permission.
    override val supportsQrCamera = true

    override fun scanQrWithCamera(onResult: (QrResult) -> Unit) {
        try {
            val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
            GmsBarcodeScanning.getClient(this, options).startScan()
                .addOnSuccessListener { code ->
                    val text = code.rawValue
                    onResult(if (text.isNullOrBlank()) QrResult.NoCode else QrResult.Found(text))
                }
                .addOnCanceledListener { onResult(QrResult.Cancelled) }
                .addOnFailureListener {
                    onResult(QrResult.Failed("Camera scanning isn't available on this phone (needs Google Play services). Use QR from photo instead."))
                }
        } catch (e: Exception) {
            onResult(QrResult.Failed("Camera scanning isn't available on this phone. Use QR from photo instead."))
        }
    }

    override fun pickQrImage(onResult: (QrResult) -> Unit) {
        qrCallback = onResult
        qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
}
