package app.ruhepol.ui.screens

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.ruhepol.R
import app.ruhepol.ui.theme.LocalReduceMotion
import kotlinx.coroutines.launch

private data class Step(@StringRes val text: Int, val icon: ImageVector? = null, @DrawableRes val photo: Int? = null)

/** Kurze Einführung: pro Karte ein Bild und ein Satz. Gut für ADHS und Tage mit wenig Kraft. */
@Composable
fun TutorialScreen(catOn: Boolean = true, onDone: () -> Unit) {
    val steps = listOf(
        Step(R.string.tut_1, Icons.Rounded.Spa, R.drawable.cat_card_bed),
        Step(R.string.tut_2, Icons.Rounded.EditNote, R.drawable.cat_card_door),
        Step(R.string.tut_3, Icons.Rounded.TouchApp, R.drawable.cat_card_lookup),
        Step(R.string.tut_4, Icons.Rounded.Medication, R.drawable.cat_card_feather),
        Step(R.string.tut_5, Icons.Rounded.CalendarMonth, R.drawable.cat_card_tunnel),
        Step(R.string.tut_6, Icons.Rounded.NotificationsActive, R.drawable.cat_card_sleep),
        Step(R.string.tut_7, Icons.Rounded.Description, R.drawable.cat_card_play),
    )
    val pager = rememberPagerState { steps.size }
    val scope = rememberCoroutineScope()
    val reduce = LocalReduceMotion.current
    val last = pager.currentPage == steps.lastIndex

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (!last) TextButton(onClick = onDone) { Text(stringResource(R.string.tut_skip)) }
            else Spacer(Modifier.height(48.dp))
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { i ->
            val st = steps[i]
            val text = if (!catOn && i == 5) R.string.tut_6_plain else st.text
            // Passt sich jeder Grösse an: Bild wird kleiner statt dass man scrollen muss.
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val wide = maxWidth > maxHeight && maxWidth >= 560.dp
                val picH = if (wide) minOf(maxHeight * 0.8f, 360.dp, (maxWidth * 0.5f) * 0.75f)
                    else minOf(maxHeight * 0.45f, 320.dp, (maxWidth - 16.dp) * 0.75f) // nie breiter als der Bildschirm
                val pic: @Composable () -> Unit = {
                    if (catOn && st.photo != null) Box(Modifier.height(picH).aspectRatio(4f / 3f)) {
                        Image(
                            painterResource(st.photo), null,
                            Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        if (i > 0 && st.icon != null) Box(
                            Modifier.align(Alignment.BottomEnd).padding(12.dp).size(56.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) { Icon(st.icon, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer) }
                    } else if (st.icon != null) Box(
                        Modifier.size(minOf(picH, 140.dp)).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) { Icon(st.icon, null, Modifier.size(minOf(picH, 140.dp) / 2), tint = MaterialTheme.colorScheme.onPrimaryContainer) }
                }
                val label: @Composable (Modifier) -> Unit = { m ->
                    Text(stringResource(text), style = MaterialTheme.typography.headlineSmall, textAlign = if (wide) TextAlign.Start else TextAlign.Center, modifier = m)
                }
                if (wide) Row(
                    Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    pic(); Spacer(Modifier.width(32.dp)); label(Modifier.widthIn(max = 420.dp))
                } else Column(
                    Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    pic(); Spacer(Modifier.height(28.dp)); label(Modifier.widthIn(max = 420.dp))
                }
            }
        }
        // Punkte: wo bin ich?
        val pos = stringResource(R.string.tut_pos, pager.currentPage + 1, steps.size)
        Row(Modifier.padding(vertical = 20.dp).semantics { contentDescription = pos }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            steps.indices.forEach { i ->
                Box(Modifier.size(if (i == pager.currentPage) 12.dp else 8.dp).clip(CircleShape)
                    .background(if (i == pager.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant))
            }
        }
        Button(
            onClick = {
                if (last) onDone() else scope.launch {
                    if (reduce) pager.scrollToPage(pager.currentPage + 1) else pager.animateScrollToPage(pager.currentPage + 1)
                }
            },
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).heightIn(min = 56.dp),
        ) { Text(stringResource(if (last) R.string.tut_done else R.string.next), style = MaterialTheme.typography.titleMedium) }
    }
}
