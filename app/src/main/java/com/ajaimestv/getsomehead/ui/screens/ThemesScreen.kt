package com.ajaimestv.getsomehead.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajaimestv.getsomehead.data.AppTheme
import com.ajaimestv.getsomehead.data.ThemeGroup
import com.ajaimestv.getsomehead.data.Themes
import com.ajaimestv.getsomehead.ui.components.ScreenHeader
import com.ajaimestv.getsomehead.ui.theme.Anton
import com.ajaimestv.getsomehead.ui.theme.Inter
import com.ajaimestv.getsomehead.ui.theme.Palette

/** Lista de temas (el aspecto de la app), agrupados por el cabezario con el que van. */
@Composable
fun ThemesScreen(
    selectedThemeId: String,
    onBack: () -> Unit,
    onSelect: (String) -> Unit,
    onPreview: (String) -> Unit = onSelect,
    groups: List<ThemeGroup> = Themes.groups,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Fondo)
            .safeDrawingPadding()
            .padding(top = 24.dp, bottom = 20.dp),
    ) {
        Box(Modifier.padding(horizontal = 20.dp)) { ScreenHeader(onBack) }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Spacer(Modifier.height(8.dp))
                    Text("TEMAS", color = Palette.Papel, fontFamily = Anton, fontSize = 64.sp, lineHeight = 64.sp)
                    Text(
                        "Pulsa en un tema para ver una muestra",
                        color = Palette.TextoSuave,
                        fontFamily = Inter,
                        fontSize = 17.sp,
                        lineHeight = 23.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
            items(groups, key = { it.id }) { group ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        Text(group.name.uppercase(), color = Palette.Papel, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 2.sp)
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(group.themes, key = { it.id }) { theme ->
                            ThemeCard(theme, selected = theme.id == selectedThemeId, onOpen = { onPreview(theme.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(theme: AppTheme, selected: Boolean, onOpen: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .width(124.dp)
            .clickable(role = Role.Button, onClickLabel = "Ver una muestra", onClick = onOpen),
    ) {
        Text(theme.name, color = Palette.Papel, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp, maxLines = 2)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(360f / 779f)
                .clip(shape)
                .border(if (selected) 3.dp else 1.dp, if (selected) Palette.Acento else Palette.Borde, shape),
        ) {
            if (theme.preview != null) {
                Image(
                    painterResource(theme.preview),
                    contentDescription = "Muestra del tema ${theme.name}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                HiddenThemeCard(Modifier.fillMaxSize())
            }
            val badge = when {
                selected -> "EN USO"
                !theme.ready -> "EN DISEÑO"
                else -> null
            }
            if (badge != null) {
                Text(
                    badge,
                    color = if (selected) Palette.Blanco else Palette.Tinta,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) Palette.Acento else Color(0xF2F4F1EA))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(theme.description, color = Palette.TextoSuave, fontFamily = Inter, fontSize = 13.sp, lineHeight = 17.sp)
    }
}

/** Tarjeta tapada para los temas que aún se están diseñando: no se enseña el diseño. */
@Composable
fun HiddenThemeCard(modifier: Modifier = Modifier) {
    Box(modifier.background(Palette.Superficie), contentAlignment = Alignment.Center) {
        Text("?", color = Palette.Borde, fontFamily = Anton, fontSize = 72.sp)
    }
}
