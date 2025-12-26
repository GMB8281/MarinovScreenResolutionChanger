package com.marinov.mirrorscreensettings

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    ResolutionApp()
                }
            }
        }
    }
}

@Composable
fun ResolutionApp() {
    val context = LocalContext.current
    var showRootDeniedDialog by remember { mutableStateOf(false) }
    var showResolutionDialog by remember { mutableStateOf(true) }
    var hasRoot by remember { mutableStateOf(false) }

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

@Composable
fun ResolutionSelectionDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val context = LocalContext.current
    val options = listOf(
        stringResource(R.string.res_default) to "wm size reset",
        stringResource(R.string.res_4k) to "2160x3840",
        stringResource(R.string.res_2k) to "1440x2560",
        stringResource(R.string.res_1080p) to "1080x1920",
        stringResource(R.string.res_720p) to "720x1280"
    )

    // Lógica robusta para detectar a resolução ignorando a orientação (rotação)
    val initialOption = remember {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)

        val w = metrics.widthPixels
        val h = metrics.heightPixels

        // Compara os valores independentemente da ordem (largura x altura ou altura x largura)
        // Isso evita erros de detecção quando o dispositivo rotaciona em 4K
        options.find { (_, resValue) ->
            if (resValue == "wm size reset") return@find false

            val dims = resValue.split("x")
            if (dims.size == 2) {
                val optW = dims[0].toInt()
                val optH = dims[1].toInt()

                (w == optW && h == optH) || (w == optH && h == optW)
            } else {
                false
            }
        } ?: options[0] // Fallback para "Padrão"
    }

    val (selectedOption, onOptionSelected) = remember { mutableStateOf(initialOption) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.dialog_title_resolution),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(Modifier.selectableGroup()) {
                options.forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .selectable(
                                selected = (option == selectedOption),
                                onClick = { onOptionSelected(option) },
                                role = Role.RadioButton
                            )
                            .padding(horizontal = 0.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (option == selectedOption),
                            onClick = null
                        )
                        Text(
                            text = option.first,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 16.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    // Se for a opção de reset, envia o comando de reset, senão monta o comando wm size
                    val finalCommand = if (selectedOption.second == "wm size reset") {
                        selectedOption.second
                    } else {
                        "wm size ${selectedOption.second}"
                    }
                    onConfirm(finalCommand)
                },
                shape = CircleShape,
                modifier = Modifier.padding(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    stringResource(R.string.btn_ok),
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    )
}