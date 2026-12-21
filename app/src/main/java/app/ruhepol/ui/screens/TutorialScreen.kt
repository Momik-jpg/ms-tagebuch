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
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.TouchApp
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
fun TutorialScreen(onDone: () -> Unit) {
    val steps = listOf(
        Step(R.string.tut_1, photo = R.drawable.cat_face_1),
        Step(R.string.tut_2, Icons.Rounded.EditNote),
        Step(R.string.tut_3, Icons.Rounded.TouchApp),
        Step(R.string.tut_4, Icons.Rounded.Medication),
        Step(R.string.tut_5, Icons.Rounded.CalendarMonth),
        Step(R.string.tut_6, Icons.Rounded.NotificationsActive),
        Step(R.string.tut_7, Icons.Rounded.Description),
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
            Column(
                Modifier.fillMaxSize().padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier.size(160.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    if (st.photo != null) Image(painterResource(st.photo), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Icon(st.icon!!, null, Modifier.size(84.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Spacer(Modifier.height(32.dp))
                Text(
                    stringResource(st.text), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 420.dp),
                )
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
