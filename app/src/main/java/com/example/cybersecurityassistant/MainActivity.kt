package com.example.cybersecurityassistant

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.example.cybersecurityassistant.ui.CyberSecurityApp
import com.example.cybersecurityassistant.ui.theme.CyberSecurityTheme

class MainActivity : ComponentActivity() {

    private val viewModel by viewModels<SecurityViewModel>()

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshAll()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var requestedPermissions by mutableStateOf(false)

            CyberSecurityTheme {
                LaunchedEffect(Unit) {
                    if (!requestedPermissions) {
                        requestedPermissions = true
                        requestRuntimePermissionsIfNeeded()
                    }
                    viewModel.refreshAll()
                }

                CyberSecurityApp(
                    viewModel = viewModel,
                    onRefresh = { viewModel.refreshAll() },
                    onRequestPermissions = { requestRuntimePermissionsIfNeeded() }
                )
            }
        }
    }

    private fun requestRuntimePermissionsIfNeeded() {
        val permissions = buildList {
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.NEARBY_WIFI_DEVICES)
            }
        }

        val missingPermissions = permissions.filter { permission ->
            ContextCompat.checkSelfPermission(
                this,
                permission
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {
            locationPermissionLauncher.launch(missingPermissions.toTypedArray())
        }
    }
}
