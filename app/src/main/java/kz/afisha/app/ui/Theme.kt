package kz.afisha.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kz.afisha.app.R
import kz.afisha.app.data.Category

/** Плакат қарпі: ірі күн, уақыт және тақырыптар үшін. */
val Poster = FontFamily(Font(R.font.oswald_bold, FontWeight.Bold))

fun posterStyle(size: Int) = TextStyle(
    fontFamily = Poster, fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = (size * 1.3f).sp,
)

/** Күндізгі: көк аспан мен күн түсі. */
private val Light = lightColorScheme(
    primary = Color(0xFF00677D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC9EEF7),
    onPrimaryContainer = Color(0xFF003541),
    secondary = Color(0xFF41616B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC9EEF7),
    onSecondaryContainer = Color(0xFF003541),
    tertiary = Color(0xFFFFC629),
    onTertiary = Color(0xFF221A00),
    background = Color(0xFFF2F6F7),
    onBackground = Color(0xFF0B1A20),
    surface = Color(0xFFF2F6F7),
    onSurface = Color(0xFF0B1A20),
    surfaceVariant = Color(0xFFDFE8EB),
    onSurfaceVariant = Color(0xFF4A5E66),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFDFE8EB),
    outline = Color(0xFF71858D),
    outlineVariant = Color(0xFFC6D3D8),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE3D6),
    onErrorContainer = Color(0xFF5C1A00),
)

/** Түнгі: сол түстер, қараңғы фонда. */
private val Dark = darkColorScheme(
    primary = Color(0xFF5AD4EA),
    onPrimary = Color(0xFF00363F),
    primaryContainer = Color(0xFF0A4B5A),
    onPrimaryContainer = Color(0xFFCBF2FB),
    secondary = Color(0xFFA9C8D1),
    onSecondary = Color(0xFF0F333C),
    secondaryContainer = Color(0xFF0A4B5A),
    onSecondaryContainer = Color(0xFFCBF2FB),
    tertiary = Color(0xFFFFC629),
    onTertiary = Color(0xFF221A00),
    background = Color(0xFF081216),
    onBackground = Color(0xFFE4EFF2),
    surface = Color(0xFF081216),
    onSurface = Color(0xFFE4EFF2),
    surfaceVariant = Color(0xFF20333A),
    onSurfaceVariant = Color(0xFFA3B7BF),
    surfaceContainerLowest = Color(0xFF111E23),
    surfaceContainerLow = Color(0xFF111E23),
    surfaceContainer = Color(0xFF111E23),
    surfaceContainerHigh = Color(0xFF182830),
    surfaceContainerHighest = Color(0xFF20333A),
    outline = Color(0xFF7B9099),
    outlineVariant = Color(0xFF2F434B),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF5C2A12),
    onErrorContainer = Color(0xFFFFDCCB),
)

@Composable
fun AfishaTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) Dark else Light,
        typography = Typography(),
        content = content,
    )
}

/** Санат түсі. Үстіндегі ақ мәтін екі темада да анық оқылады. */
val Category.color: Color
    get() = when (this) {
        Category.CONCERT -> Color(0xFFC2255C)
        Category.THEATRE -> Color(0xFF7A3FC4)
        Category.EXHIBITION -> Color(0xFF0B7681)
        Category.FESTIVAL -> Color(0xFFC2410C)
        Category.FOOTBALL -> Color(0xFF1A7F37)
        Category.HOCKEY -> Color(0xFF1C64C4)
        Category.BASKETBALL -> Color(0xFF9A5B00)
        Category.FIGHT -> Color(0xFFA61B1B)
        Category.RUN -> Color(0xFF55690A)
        Category.OTHER -> Color(0xFF4C5570)
    }

/** Билет пішіні: түбіртек пен негізгі бөліктің шекарасында жартылай дөңгелек ойықтар. */
class TicketShape(private val stub: Dp, private val notch: Dp = 7.dp, private val corner: Dp = 14.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { corner.toPx() }
        val n = with(density) { notch.toPx() }
        val s = with(density) { stub.toPx() }
        val x = if (layoutDirection == LayoutDirection.Ltr) s else size.width - s
        val body = Path().apply {
            addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r, r)))
        }
        val cuts = Path().apply {
            addOval(Rect(Offset(x, 0f), n))
            addOval(Rect(Offset(x, size.height), n))
        }
        return Outline.Generic(Path.combine(PathOperation.Difference, body, cuts))
    }
}
