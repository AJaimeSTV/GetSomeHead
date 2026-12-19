package com.ajaimestv.getsomehead.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajaimestv.getsomehead.data.Library
import com.ajaimestv.getsomehead.data.parseWords
import com.ajaimestv.getsomehead.ui.components.AccentButton
import com.ajaimestv.getsomehead.ui.components.Icons
import com.ajaimestv.getsomehead.ui.components.ScreenHeader
import com.ajaimestv.getsomehead.ui.theme.Anton
import com.ajaimestv.getsomehead.ui.theme.Inter
import com.ajaimestv.getsomehead.ui.theme.Palette

/** Crear una librería nueva ([library] = null) o editar una propia. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryEditorScreen(
    library: Library?,
    onBack: () -> Unit,
    onSave: (name: String, words: List<String>) -> Unit,
    onDelete: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(library?.name.orEmpty()) }
    var input by rememberSaveable { mutableStateOf("") }
    var search by rememberSaveable { mutableStateOf("") }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val words = rememberSaveable(
        saver = androidx.compose.runtime.saveable.listSaver(
            save = { it.toList() },
            restore = { it.toMutableStateList() },
        ),
    ) { library?.words.orEmpty().toMutableStateList() }

    fun addInput() {
        parseWords(input).filterNot { it in words }.forEach { words.add(0, it) }
        input = ""
    }

    val canSave = name.isNotBlank() && words.isNotEmpty()
    val shown = if (search.isBlank()) words.toList() else words.filter { it.contains(search.trim().lowercase()) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Fondo)
            .safeDrawingPadding()
            .imePadding()
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
    ) {
        ScreenHeader(onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Text(
                if (library == null) "NUEVO PALABRARIO" else "EDITAR PALABRARIO",
                color = Palette.Papel, fontFamily = Anton, fontSize = 48.sp, lineHeight = 48.sp,
            )
            Field("Nombre") {
                PaperTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    placeholder = "Por ejemplo: Clásicos del grupo",
                    bold = true,
                    capitalization = KeyboardCapitalization.Sentences,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Field("Añadir palabras") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PaperTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = "Escribe una palabra",
                        imeAction = ImeAction.Done,
                        onDone = ::addInput,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Palette.Acento)
                            .clickable(role = Role.Button, onClick = ::addInput)
                            .semantics { contentDescription = "Añadir palabra" },
                        contentAlignment = Alignment.Center,
                    ) { Icons.Plus() }
                }
                Text(
                    "Puedes pegar varias a la vez, separadas por comas.",
                    color = Palette.TextoSuave, fontFamily = Inter, fontSize = 14.sp,
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "PALABRAS (${words.size})",
                    color = Palette.Papel, fontFamily = Anton, fontSize = 26.sp, maxLines = 1,
                )
                Spacer(Modifier.width(10.dp))
                DarkSearchField(search, { search = it }, Modifier.width(150.dp))
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                shown.forEach { word ->
                    WordChip(word) { words.remove(word) }
                }
            }
            if (words.isEmpty()) {
                Text(
                    "Aún no hay palabras. Añade al menos una para poder guardar.",
                    color = Palette.TextoSuave, fontFamily = Inter, fontSize = 15.sp,
                )
            }
            if (library != null) {
                TextButton(onClick = { confirmDelete = true }) {
                    Text("Borrar palabrario", color = Palette.TextoSuave, fontFamily = Inter, fontSize = 15.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        AccentButton(
            "Guardar palabrario",
            onClick = {
                if (input.isNotBlank()) addInput()
                onSave(name.trim(), words.toList())
            },
            enabled = canSave,
        )
    }

    if (confirmDelete && library != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("¿Borrar \"${library.name}\"?") },
            text = { Text("Se borrará del móvil y no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Borrar", color = Palette.Acento) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancelar", color = Palette.Papel) }
            },
            containerColor = Palette.Superficie,
            titleContentColor = Palette.Papel,
            textContentColor = Palette.TextoSuave,
        )
    }
}

@Composable
private fun Field(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = Palette.TextoSuave, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        content()
    }
}

@Composable
private fun PaperTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    bold: Boolean = false,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {},
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(
            color = Palette.Tinta,
            fontFamily = Inter,
            fontSize = 18.sp,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        ),
        cursorBrush = SolidColor(Palette.Acento),
        keyboardOptions = KeyboardOptions(capitalization = capitalization, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = modifier,
        decorationBox = { inner ->
            Box(
                Modifier
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Palette.Papel)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, color = Color(0xFF7A776F), fontFamily = Inter, fontSize = 18.sp, maxLines = 1)
                }
                inner()
            }
        },
    )
}

@Composable
private fun DarkSearchField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = Palette.Papel, fontFamily = Inter, fontSize = 16.sp),
        cursorBrush = SolidColor(Palette.Papel),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = modifier.semantics { contentDescription = "Buscar en el palabrario" },
        decorationBox = { inner ->
            Box(
                Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Palette.Superficie)
                    .border(BorderStroke(1.dp, Palette.Borde), RoundedCornerShape(22.dp))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text("Buscar", color = Palette.TextoSuave, fontFamily = Inter, fontSize = 16.sp)
                inner()
            }
        },
    )
}

@Composable
private fun WordChip(word: String, onRemove: () -> Unit) {
    Row(
        Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Palette.Superficie)
            .border(BorderStroke(1.dp, Palette.Borde), RoundedCornerShape(22.dp))
            .clickable(role = Role.Button, onClick = onRemove)
            .semantics { contentDescription = "Quitar $word" }
            .padding(start = 16.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(word, color = Palette.Papel, fontFamily = Inter, fontSize = 16.sp)
        Icons.Close()
    }
}
