package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PrinterProfileEntity
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.SlateCard

@Composable
fun PrinterProfileDialog(
    initialProfile: PrinterProfileEntity?,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Int?,
        name: String,
        modelVariant: String,
        ipAddress: String,
        rawPort: Int,
        connectionType: String,
        cartridgeModel: String
    ) -> Unit
) {
    var name by remember { mutableStateOf(initialProfile?.name ?: "Мой Samsung Xpress M2070 (USB)") }
    var endpoint by remember { mutableStateOf(initialProfile?.ipAddress ?: "USB://04E8:3469/EP01") }
    var rawPortText by remember { mutableStateOf((initialProfile?.rawPort ?: 9100).toString()) }
    var connectionType by remember {
        mutableStateOf(initialProfile?.connectionType ?: "USB OTG (Прямой кабель USB 2.0)")
    }
    var cartridgeModel by remember {
        mutableStateOf(initialProfile?.cartridgeModel ?: "MLT-D111S (Ч/Б • 1000 стр.)")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateCard,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Настройка Samsung Xpress M2070 (USB Ч/Б)",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название профиля M2070") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_printer_name_input")
                )

                Text(
                    text = "Способ подключения USB-принтера M2070:",
                    style = MaterialTheme.typography.labelMedium,
                    color = LaserCyan
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = endpoint.startsWith("USB", ignoreCase = true),
                        onClick = {
                            endpoint = "USB://04E8:3469/EP01"
                            connectionType = "USB OTG (Прямой кабель USB 2.0)"
                        },
                        label = { Text("USB OTG напрямую", style = MaterialTheme.typography.labelSmall) }
                    )
                    FilterChip(
                        selected = !endpoint.startsWith("USB", ignoreCase = true),
                        onClick = {
                            if (endpoint.startsWith("USB", ignoreCase = true)) {
                                endpoint = "192.168.1.207"
                            }
                            connectionType = "USB Принт-сервер (Linux CUPS / RPi)"
                        },
                        label = { Text("USB Принт-сервер", style = MaterialTheme.typography.labelSmall) }
                    )
                }

                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = {
                        Text(
                            if (endpoint.startsWith("USB", ignoreCase = true))
                                "USB Endpoint (VID:04E8 PID:3469)"
                            else
                                "IP адрес USB-принт-сервера (CUPS / RPi)"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_printer_ip_input")
                )

                Text(
                    text = "Чёрно-белый картридж M2070:",
                    style = MaterialTheme.typography.labelMedium,
                    color = LaserCyan
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "MLT-D111S (Ч/Б • 1000 стр.)",
                        "MLT-D111L (Ч/Б • 1800 стр.)"
                    ).forEach { cart ->
                        FilterChip(
                            selected = cartridgeModel == cart,
                            onClick = { cartridgeModel = cart },
                            label = { Text(cart, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val port = rawPortText.toIntOrNull() ?: 9100
                    onSave(
                        initialProfile?.id,
                        name,
                        "Samsung Xpress M2070",
                        endpoint,
                        port,
                        connectionType,
                        cartridgeModel
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LaserCyan,
                    contentColor = DeepNavy
                ),
                modifier = Modifier.testTag("save_printer_profile_button")
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}
