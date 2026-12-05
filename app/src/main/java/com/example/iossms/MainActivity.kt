package com.example.iossms

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    private val vm: SmsViewModel by viewModels()
    private var hasPerms by mutableStateOf(false)
    private var isDef by mutableStateOf(false)

    private val core = arrayOf(
        Manifest.permission.READ_SMS, Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS
    )

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            check()
            if (!hasPerms) {
                Toast.makeText(this, "مجوز داده نشد. «تنظیمات برنامه» را بزنید", Toast.LENGTH_LONG).show()
            } else if (!isDef) askRole()
        }
    private val roleLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            check()
            vm.refresh()
            if (!isDef) Toast.makeText(this, "برنامه پیش‌فرض نشد", Toast.LENGTH_LONG).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IosTheme {
                Root(
                    vm, hasPerms, isDef,
                    onPerms = { requestPerms() },
                    onRole = { askRole() },
                    onSettings = { openSettings() }
                )
            }
        }
        handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        check()
        if (hasPerms && isDef) vm.refresh()
    }

    private fun check() {
        hasPerms = core.all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
        isDef = SmsRepository(this).isDefault()
    }

    private fun requestPerms() {
        permLauncher.launch(
            core + arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.POST_NOTIFICATIONS)
        )
    }

    private fun askRole() {
        val rm = getSystemService(RoleManager::class.java)
        if (!rm.isRoleAvailable(RoleManager.ROLE_SMS)) {
            Toast.makeText(this, "این گوشی از برنامه‌ی پیش‌فرض پیامک پشتیبانی نمی‌کند", Toast.LENGTH_LONG).show()
            return
        }
        if (rm.isRoleHeld(RoleManager.ROLE_SMS)) {
            check()
            return
        }
        roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_SMS))
    }

    private fun openSettings() {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        )
    }

    private fun handle(i: Intent?) {
        i ?: return
        i.getStringExtra("address")?.let { vm.open(it) }
        val d = i.data
        if (d != null && d.scheme in listOf("sms", "smsto", "mms", "mmsto")) {
            vm.pendingText = i.getStringExtra("sms_body") ?: ""
            vm.open(d.schemeSpecificPart.substringBefore('?'))
        }
    }
}
