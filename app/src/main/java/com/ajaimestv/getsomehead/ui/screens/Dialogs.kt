package com.ajaimestv.getsomehead.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajaimestv.getsomehead.MergeRequest
import com.ajaimestv.getsomehead.ShareInfo
import com.ajaimestv.getsomehead.cloud.SharedLibrary
import com.ajaimestv.getsomehead.ui.components.AccentButton
import com.ajaimestv.getsomehead.ui.components.QrCode
import com.ajaimestv.getsomehead.ui.theme.Anton
import com.ajaimestv.getsomehead.ui.theme.Inter
import com.ajaimestv.getsomehead.ui.theme.Palette

/** Tras iniciar sesión: elegir qué librerías del móvil se añaden a la cuenta y cuáles se desechan. */
@Composable
fun MergeDialog(request: MergeRequest, onConfirm: (Set<String>) -> Unit, onCancel: () -> Unit) {
    var keep by rememberSaveable { mutableStateOf(request.local.map { it.id }.toSet()) }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("¿Qué hacemos con tus librerías?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Tienes librerías creadas en este móvil. Marca las que quieres añadir a tu cuenta. " +
                        "Las que no marques se borrarán del móvil.",
                    lineHeight = 20.sp,
                )
                request.local.forEach { library ->
                    val checked = library.id in keep
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Checkbox) {
                                keep = if (checked) keep - library.id else keep + library.id
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(checkedColor = Palette.Acento),
                            modifier = Modifier.padding(12.dp),
                        )
                        Text("${library.name} (${library.words.size})", color = Palette.Papel)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(keep) }) { Text("Continuar", color = Palette.Acento) } },
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancelar", color = Palette.Papel) } },
        containerColor = Palette.Superficie,
        titleContentColor = Palette.Papel,
        textContentColor = Palette.TextoSuave,
    )
}

/** Compartir: código QR para quien está al lado y botón para enviar el enlace por WhatsApp, email… */
@Composable
fun ShareDialog(info: ShareInfo, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compartir \"${info.libraryName}\"") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Que tu amigo escanee el QR con la cámara, escriba el código en la app o le envías el enlace.", lineHeight = 20.sp)
                QrCode(info.link, Modifier.size(200.dp))
                Text("Código", color = Palette.TextoSuave, fontSize = 14.sp)
                Text(info.code, color = Palette.Papel, fontFamily = Anton, fontSize = 40.sp, letterSpacing = 4.sp)
                AccentButton("Enviar enlace", onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Te comparto mi librería \"${info.libraryName}\" de Get Some Head: ${info.link}",
                        )
                    }
                    context.startActivity(Intent.createChooser(send, "Compartir librería"))
                })
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar", color = Palette.Papel) } },
        containerColor = Palette.Superficie,
        titleContentColor = Palette.Papel,
        textContentColor = Palette.TextoSuave,
    )
}

/** Al abrir un enlace compartido: confirmar que se quiere añadir la librería. */
@Composable
fun IncomingDialog(shared: SharedLibrary, signedIn: Boolean, onAccept: () -> Unit, onReject: () -> Unit) {
    val preview = remember(shared) { shared.words.take(8).joinToString(", ") + if (shared.words.size > 8) "…" else "" }
    AlertDialog(
        onDismissRequest = onReject,
        title = { Text("Te han compartido \"${shared.name}\"") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${shared.words.size} palabras: $preview", lineHeight = 20.sp)
                Text(
                    if (signedIn) "Se añadirá a tu cuenta." else "Se añadirá a tus librerías de este móvil.",
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        confirmButton = { TextButton(onClick = onAccept) { Text("Añadir", color = Palette.Acento) } },
        dismissButton = { TextButton(onClick = onReject) { Text("No, gracias", color = Palette.Papel) } },
        containerColor = Palette.Superficie,
        titleContentColor = Palette.Papel,
        textContentColor = Palette.TextoSuave,
    )
}

/** Mensaje corto en una ventanita (errores, confirmaciones). */
@Composable
fun MessageDialog(text: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(text, fontFamily = Inter, fontSize = 16.sp) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Vale", color = Palette.Acento) } },
        containerColor = Palette.Superficie,
        textContentColor = Palette.Papel,
    )
}

/** Escribir a mano el código de una librería que te han compartido. */
@Composable
fun EnterCodeDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir con un código") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Escribe el código que te ha pasado tu amigo.", lineHeight = 20.sp)
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.take(12) },
                    placeholder = { Text("ABC-123") },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Anton, fontSize = 28.sp, letterSpacing = 3.sp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onConfirm(code) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Palette.Acento,
                        cursorColor = Palette.Acento,
                        focusedTextColor = Palette.Papel,
                        unfocusedTextColor = Palette.Papel,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(code) }, enabled = code.isNotBlank()) { Text("Buscar", color = Palette.Acento) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = Palette.Papel) } },
        containerColor = Palette.Superficie,
        titleContentColor = Palette.Papel,
        textContentColor = Palette.TextoSuave,
    )
}
