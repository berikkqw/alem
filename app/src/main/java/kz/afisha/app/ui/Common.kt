package kz.afisha.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kz.afisha.app.R
import kz.afisha.app.data.Category
import kz.afisha.app.data.Event
import kz.afisha.app.logic.toLocal

private val StubWidth = 108.dp

/** Орынның фотосы. Жүктелгенше не фото болмаса, санат түсі көрінеді. */
@Composable
fun VenuePhoto(event: Event, modifier: Modifier = Modifier, description: String? = null) {
    AsyncImage(
        model = event.photo,
        contentDescription = description,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(event.category.color),
    )
}

/** Фото үстіндегі ақ мәтін кез келген суретте оқылуы үшін астыңғы жағын күңгірттейді. */
fun Modifier.photoScrim(top: Float = 0f): Modifier = drawWithContent {
    drawContent()
    drawRect(
        Brush.verticalGradient(
            0f to Color.Black.copy(alpha = top),
            0.35f to Color.Black.copy(alpha = 0.12f),
            1f to Color.Black.copy(alpha = 0.82f),
        )
    )
}

/** Қошқар мүйіз жолағы. */
@Composable
fun Ornament(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.tertiary) {
    Image(
        painterResource(R.drawable.ornament), contentDescription = null,
        contentScale = ContentScale.Crop, colorFilter = ColorFilter.tint(color),
        modifier = modifier.fillMaxWidth().height(14.dp),
    )
}

@Composable
fun CategoryLabel(category: Category, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(category.color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(LocalStrings.current.category(category), style = MaterialTheme.typography.labelLarge, color = color)
    }
}

/** Іс-шара карточкасы билет түрінде: түбіртегінде орынның фотосы мен уақыты, оң жағында мәлімет. */
@Composable
fun EventTicketCard(
    event: Event,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDate: Boolean = false,
    footer: String? = null,
    mark: Int? = null,
) {
    val s = LocalStrings.current
    val start = event.startAt.toLocal()
    Box(
        modifier
            .fillMaxWidth()
            .clip(TicketShape(StubWidth))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
    ) {
        // Биіктікті оң жақтағы мәтін анықтайды, фото соған созылады
        Box(Modifier.matchParentSize()) {
            Box(Modifier.width(StubWidth).fillMaxHeight()) {
                VenuePhoto(event, Modifier.fillMaxSize().photoScrim())
                Column(Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 8.dp, end = 4.dp)) {
                    if (showDate) {
                        Text("${start.dayOfMonth}", style = posterStyle(30), color = Color.White)
                        Text(
                            s.month(start.toLocalDate()), style = MaterialTheme.typography.labelMedium,
                            color = Color.White, maxLines = 1,
                        )
                        Text(s.startTime(event), style = MaterialTheme.typography.labelMedium, color = Color.White)
                    } else {
                        Text(s.startTime(event), style = posterStyle(26), color = Color.White)
                    }
                }
            }
        }
        Column(
            Modifier
                .padding(start = StubWidth)
                .fillMaxWidth()
                .heightIn(min = 124.dp)
                .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryLabel(event.category, Modifier.weight(1f), MaterialTheme.colorScheme.onSurfaceVariant)
                if (mark != null) {
                    Icon(
                        painterResource(mark), contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(
                s.title(event), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${s.venue(event)}, ${s.city(event)}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Text(s.price(event), style = MaterialTheme.typography.labelLarge)
            if (footer != null) {
                Text(footer, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = posterStyle(32), modifier = modifier)
}

/** Бос экран: не болғанын және келесі қадамды айтады. */
@Composable
fun EmptyState(icon: Int, title: String, hint: String? = null, action: (@Composable () -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painterResource(icon), contentDescription = null,
            tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(48.dp),
        )
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (hint != null) {
            Text(
                hint, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        action?.invoke()
    }
}

/** Қақтығыс туралы ескерту және орнына ұсынылатын іс-шаралар. */
@Composable
fun ConflictCard(title: String, lines: List<String>, alternatives: List<Event>, onOpen: (String) -> Unit) {
    val s = LocalStrings.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val ink = MaterialTheme.colorScheme.onErrorContainer
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_warning), contentDescription = null, tint = ink)
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = ink)
        }
        lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = ink) }
        if (alternatives.isNotEmpty()) {
            Text(s.insteadOf, style = MaterialTheme.typography.labelLarge, color = ink)
            alternatives.forEach { event ->
                Text(
                    "${s.title(event)}\n${s.whenText(event)}",
                    style = MaterialTheme.typography.bodyMedium, color = ink,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ink.copy(alpha = 0.08f))
                        .clickable { onOpen(event.id) }
                        .padding(12.dp),
                )
            }
        }
    }
}
