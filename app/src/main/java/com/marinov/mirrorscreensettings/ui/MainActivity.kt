package com.marinov.mirrorscreensettings.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.marinov.mirrorscreensettings.R
import com.marinov.mirrorscreensettings.receiver.ResolutionActionReceiver
import com.marinov.mirrorscreensettings.utils.RootUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    @SuppressLint("BatteryLife")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF6200EE),
                    onPrimary = Color.White,
                    surface = Color.White,
                    onSurface = Color.Black,
                    surfaceVariant = Color(0xFFF5F5F5),
                    onSurfaceVariant = Color.Black
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    ResolutionApp(
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                requestNotificationPermissionLauncher.launch(
                                    Manifest.permission.POST_NOTIFICATIONS
                                )
                            }
                        },
                        onRequestBatteryOptimizations = {
                            val intent = Intent(
                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                            ).apply {
                                data = "package:$packageName".toUri()
                            }
                            startActivity(intent)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ResolutionApp(
    onRequestNotificationPermission: () -> Unit,
    onRequestBatteryOptimizations: () -> Unit
) {
    val context = LocalContext.current
    var showRootDeniedDialog by remember { mutableStateOf(false) }
    var showResolutionDialog by remember { mutableStateOf(true) }
    var hasRoot by remember { mutableStateOf(false) }
    var permissionsRequested by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val rootResult = withContext(Dispatchers.IO) {
            RootUtils.isRootAvailable()
        }
        hasRoot = rootResult
        if (!rootResult) {
            showRootDeniedDialog = true
            showResolutionDialog = false
        }
    }

    LaunchedEffect(hasRoot) {
        if (hasRoot && !permissionsRequested) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(
                        context, Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    onRequestNotificationPermission()
                }
            }
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            if (!pm.isIgnoringBatteryOptimizations(context.packageName)) {
                onRequestBatteryOptimizations()
            }
            permissionsRequested = true
        }
    }

    if (showRootDeniedDialog) {
        AlertDialog(
            onDismissRequest = { (context as? ComponentActivity)?.finish() },
            title = { Text(stringResource(R.string.dialog_title_error)) },
            text = { Text(stringResource(R.string.root_denied_message)) },
            confirmButton = {
                Button(onClick = { (context as? ComponentActivity)?.finish() }) {
                    Text(stringResource(R.string.btn_ok))
                }
            }
        )
    }

    if (showResolutionDialog && hasRoot) {
        ResolutionSelectionDialog(
            onDismiss = { (context as? ComponentActivity)?.finish() },
            onConfirm = { command ->
                val intent = Intent(context, ResolutionActionReceiver::class.java).apply {
                    putExtra("EXTRA_COMMAND", command)
                }
                context.sendBroadcast(intent)
                (context as? ComponentActivity)?.finishAndRemoveTask()
            }
        )
    }
}