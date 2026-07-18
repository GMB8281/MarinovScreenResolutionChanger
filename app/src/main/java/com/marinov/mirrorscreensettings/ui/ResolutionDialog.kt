package com.marinov.mirrorscreensettings.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marinov.mirrorscreensettings.R
import com.marinov.mirrorscreensettings.utils.ResolutionCalculator

@Composable
fun ResolutionSelectionDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val native = ResolutionCalculator.getNativeResolution()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.dialog_title_aspect),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            if (native == null) {
                Text(
                    text = stringResource(R.string.error_resolution),
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AspectButton(
                            iconRes = R.drawable.ic_internal_display,
                            label = stringResource(R.string.btn_internal_display),
                            modifier = Modifier.weight(1f),
                            onClick = { onConfirm("wm size reset") }
                        )
                        AspectButton(
                            iconRes = R.drawable.ic_standard_monitor,
                            label = stringResource(R.string.btn_monitor_16_9),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val cmd = ResolutionCalculator.buildCommand(native, 16, 9)
                                onConfirm(cmd)
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AspectButton(
                            iconRes = R.drawable.ic_standard_monitor_10,
                            label = stringResource(R.string.btn_monitor_16_10),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val cmd = ResolutionCalculator.buildCommand(native, 16, 10)
                                onConfirm(cmd)
                            }
                        )
                        AspectButton(
                            iconRes = R.drawable.ic_monitor_ultrawide,
                            label = stringResource(R.string.btn_monitor_21_9),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val cmd = ResolutionCalculator.buildCommand(native, 21, 9)
                                onConfirm(cmd)
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}

@Composable
private fun AspectButton(
    iconRes: Int,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(130.dp),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = null,
        elevation = null
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                modifier = Modifier.size(48.dp),
                colorFilter = ColorFilter.tint(Color.Black)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = label,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}