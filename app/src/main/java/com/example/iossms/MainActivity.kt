package com.example.iossms

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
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
    private var ready by mutableStateOf(false)

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            checkReady()
            if (!ready) askRole()
        }
    private val roleLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            checkReady()
            vm.refresh()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { IosTheme { Root(vm, ready) { setup() } } }
        handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        checkReady()
        if (ready) vm.refresh()
    }

    private val core = arrayOf(
        Manifest.permission.READ_SMS, Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS
    )

    private fun checkReady() {
        val perms = core.all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
        ready = perms && SmsRepository(this).isDefault()
    }

    private fun setup() {
        val coreOk = core.all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
        if (!coreOk) {
            permLauncher.launch(
                core + arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.POST_NOTIFICATIONS)
            )
        } else askRole()
    }

    private fun askRole() {
        val rm = getSystemService(RoleManager::class.java)
        if (rm.isRoleAvailable(RoleManager.ROLE_SMS) && !rm.isRoleHeld(RoleManager.ROLE_SMS)) {
            roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_SMS))
        }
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
