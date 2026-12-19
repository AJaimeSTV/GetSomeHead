package com.ajaimestv.getsomehead.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajaimestv.getsomehead.cloud.CloudUser
import com.ajaimestv.getsomehead.data.AppState
import com.ajaimestv.getsomehead.data.Library
import com.ajaimestv.getsomehead.data.SpecialLibraries
import com.ajaimestv.getsomehead.ui.components.AccentButton
import com.ajaimestv.getsomehead.ui.components.Icons
import com.ajaimestv.getsomehead.ui.components.RoundIconButton
import com.ajaimestv.getsomehead.ui.components.ScreenHeader
import com.ajaimestv.getsomehead.ui.theme.Anton
import com.ajaimestv.getsomehead.ui.theme.Inter
import com.ajaimestv.getsomehead.ui.theme.Palette
import java.text.NumberFormat
import java.util.Locale

/** Lista de librerías: se elige una (solo una activa), se editan las propias y se crean nuevas. */
@Composable
fun LibrariesScreen(
    state: AppState,
    general: Library,
    generalCount: Int,
    specialCounts: Map<String, Int> = emptyMap(),
    onBack: () -> Unit,
    onSelect: (String) -> Unit,
    onEdit: (String) -> Unit,
    onCreate: () -> Unit,
    user: CloudUser? = null,
    cloudAvailable: Boolean = false,
    onSignIn: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onShare: (String) -> Unit = {},
) {
    val numbers = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-ES"))
    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Fondo)
            .safeDrawingPadding()
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
    ) {
        ScreenHeader(onBack)
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Spacer(Modifier.height(8.dp))
                    Text("CABEZARIOS", color = Palette.Papel, fontFamily = Anton, fontSize = 64.sp, lineHeight = 64.sp)
                    Text(
                        "La palabra de cada día sale al azar del cabezario que elijas. Solo puede haber uno activo.",
                        color = Palette.TextoSuave,
                        fontFamily = Inter,
                        fontSize = 17.sp,
                        lineHeight = 23.sp,
                    )
                    Spacer(Modifier.height(0.dp))
                }
            }
            item {
                LibraryRow(
                    name = general.name,
                    detail = "${numbers.format(generalCount)} sustantivos",
                    selected = state.selectedLibraryId == general.id,
                    onSelect = { onSelect(general.id) },
                )
            }
            // Cabezarios temáticos (en el futuro algunos serán de pago)
            items(SpecialLibraries.all.filter(SpecialLibraries::isUnlocked), key = { it.id }) { special ->
                val count = specialCounts[special.id] ?: 0
                LibraryRow(
                    name = special.name,
                    detail = "Temático · ${numbers.format(count)} " + if (count == 1) "palabra" else "palabras",
                    selected = state.selectedLibraryId == special.id,
                    onSelect = { onSelect(special.id) },
                )
            }
            items(state.personalLibraries, key = { it.id }) { library ->
                LibraryRow(
                    name = library.name,
                    detail = "Tuyo · ${numbers.format(library.words.size)} " +
                        if (library.words.size == 1) "palabra" else "palabras",
                    selected = state.selectedLibraryId == library.id,
                    onSelect = { onSelect(library.id) },
                    onEdit = { onEdit(library.id) },
                    onShare = { onShare(library.id) },
                )
            }
            item { AccountCard(user, cloudAvailable, onSignIn, onSignOut) }
            item {
                Text(
                    "El cabezario General usa el diccionario de FreeLing (IULA, Universitat Pompeu Fabra), " +
                        "con licencia LGPLLR.",
                    color = Palette.TextoSuave,
                    fontFamily = Inter,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        AccentButton("+ Crear cabezario", onCreate)
    }
}

@Composable
private fun LibraryRow(
    name: String,
    detail: String,
    selected: Boolean,
    onSelect: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(20.dp)
    val textColor = if (selected) Palette.Tinta else Palette.Papel
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) Palette.Papel else Palette.Superficie)
            .then(if (selected) Modifier else Modifier.border(BorderStroke(1.dp, Palette.Borde), shape))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = Palette.Acento, unselectedColor = Palette.TextoSuave),
            modifier = Modifier.padding(8.dp),
        )
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(name, color = textColor, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Text(
                detail,
                color = if (selected) Palette.TextoSuaveSobrePapel else Palette.TextoSuave,
                fontFamily = Inter,
                fontSize = 15.sp,
            )
        }
        if (onShare != null) {
            RoundIconButton(
                "Compartir $name",
                onShare,
                size = 44.dp,
                background = if (selected) Palette.Tinta else Palette.Superficie,
            ) { Icons.Share() }
        }
        if (onEdit != null) {
            RoundIconButton(
                "Editar $name",
                onEdit,
                size = 44.dp,
                background = if (selected) Palette.Tinta else Palette.Superficie,
            ) { Icons.Pencil() }
        }
    }
}

/** Iniciar o cerrar sesión con Google (opcional). */
@Composable
private fun AccountCard(user: CloudUser?, available: Boolean, onSignIn: () -> Unit, onSignOut: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(BorderStroke(1.dp, Palette.Borde), RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (user == null) {
            Text("Tu cuenta", color = Palette.Papel, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(
                "Opcional. Guarda tus cabezarios en tu cuenta de Google para no perderlos al cambiar de móvil.",
                color = Palette.TextoSuave, fontFamily = Inter, fontSize = 15.sp, lineHeight = 20.sp,
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (available) Palette.Papel else Palette.Superficie)
                    .clickable(enabled = available, role = Role.Button, onClick = onSignIn),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (available) "Entrar con Google" else "Entrar con Google · muy pronto",
                    color = if (available) Palette.Tinta else Palette.TextoSuave,
                    fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                )
            }
        } else {
            Text("Sesión iniciada", color = Palette.TextoSuave, fontFamily = Inter, fontSize = 14.sp)
            Text(
                user.name ?: user.email ?: "Tu cuenta",
                color = Palette.Papel, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 18.sp,
            )
            if (user.name != null && user.email != null) {
                Text(user.email, color = Palette.TextoSuave, fontFamily = Inter, fontSize = 14.sp)
            }
            Text(
                "Cerrar sesión",
                color = Palette.Papel, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onSignOut)
                    .padding(vertical = 10.dp),
            )
        }
    }
}
