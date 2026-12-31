package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.RtlContentBlock
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

enum class EasterEggEvent {
    REAL_MADRID,
    BARCELONA,
    CHA_CHING,
    NEON_ARCADE,
    ERROR_404
}

data class EasterEggTrigger(
    val event: EasterEggEvent,
    val unlockedTheme: AppThemePreset? = null
)

enum class MilestonePixelArt {
    SPARK,
    COFFEE,
    LIGHTNING,
    MEDAL,
    TROPHY,
    CROWN,
    DIAMOND,
    ROCKET
}

data class ScanMilestoneInfo(
    val threshold: Int,
    val art: MilestonePixelArt,
    val titleEn: String,
    val titleAr: String,
    val subtitleEn: String,
    val subtitleAr: String
)

val PERSONAL_SCAN_MILESTONES: List<ScanMilestoneInfo> = listOf(
    ScanMilestoneInfo(
        threshold = 50,
        art = MilestonePixelArt.SPARK,
        titleEn = "50 Scans — Warmed Up!",
        titleAr = "50 عملية مسح — بداية قوية!",
        subtitleEn = "The barcode scanner approves of your style.",
        subtitleAr = "الماسح معجب بسرعتك!"
    ),
    ScanMilestoneInfo(
        threshold = 100,
        art = MilestonePixelArt.COFFEE,
        titleEn = "100 Scans — Rookie Pro",
        titleAr = "100 عملية مسح — محترف صاعد",
        subtitleEn = "You earned a coffee break. Maybe two.",
        subtitleAr = "تستاهل فنجان قهوة… أو اثنين!"
    ),
    ScanMilestoneInfo(
        threshold = 250,
        art = MilestonePixelArt.LIGHTNING,
        titleEn = "250 Scans — Beep Machine",
        titleAr = "250 عملية مسح — ماكينة سريعة",
        subtitleEn = "Queue? What queue? They didn't even blink.",
        subtitleAr = "طابور؟ ما في طابور لما تكون موجود!"
    ),
    ScanMilestoneInfo(
        threshold = 500,
        art = MilestonePixelArt.MEDAL,
        titleEn = "500 Scans — Barcode Ninja",
        titleAr = "500 عملية مسح — نينجا الباركود",
        subtitleEn = "Faster than the price tag can hide from you.",
        subtitleAr = "أسرع من الباركود وهو يحاول يختبئ!"
    ),
    ScanMilestoneInfo(
        threshold = 1000,
        art = MilestonePixelArt.TROPHY,
        titleEn = "1,000 Scans — Counter Legend",
        titleAr = "1,000 عملية مسح — أسطورة الكاشير",
        subtitleEn = "The register bows respectfully in your presence.",
        subtitleAr = "الكاشير يرفع لك القبعة احتراماً!"
    ),
    ScanMilestoneInfo(
        threshold = 2500,
        art = MilestonePixelArt.CROWN,
        titleEn = "2,500 Scans — Checkout Royalty",
        titleAr = "2,500 عملية مسح — ملك الكاونتر",
        subtitleEn = "Barcodes literally line up to be scanned by you.",
        subtitleAr = "الباركودات تصطف بالدور حتى تمسحها!"
    ),
    ScanMilestoneInfo(
        threshold = 5000,
        art = MilestonePixelArt.DIAMOND,
        titleEn = "5,000 Scans — Pure Diamond Hands",
        titleAr = "5,000 عملية مسح — إتقان ألماسي",
        subtitleEn = "Laser vision unlocked. You hear beeps in your dreams.",
        subtitleAr = "رؤية ليزر مفعّلة… أكيد تسمع صوت البيب بأحلامك!"
    ),
    ScanMilestoneInfo(
        threshold = 10000,
        art = MilestonePixelArt.ROCKET,
        titleEn = "10,000 Scans — Galactic Cashier!",
        titleAr = "10,000 عملية مسح — كاشير من كوكب ثاني!",
        subtitleEn = "Absolute hall-of-fame legend. We ran out of trophies.",
        subtitleAr = "أسطورة بلا منازع… خلّصنا كل الكؤوس بسببك!"
    )
)

fun milestoneInfoFor(threshold: Int): ScanMilestoneInfo? =
    PERSONAL_SCAN_MILESTONES.firstOrNull { it.threshold == threshold }

@Composable
private fun PixelArtCanvas(
    grid: Array<String>,
    palette: Map<Char, Color>,
    modifier: Modifier = Modifier
) {
    val rows = grid.size
    val cols = grid.firstOrNull()?.length ?: 1
    Canvas(modifier = modifier) {
        val cellW = size.width / cols.toFloat()
        val cellH = size.height / rows.toFloat()
        for (r in 0 until rows) {
            val rowStr = grid[r]
            for (c in 0 until rowStr.length) {
                val color = palette[rowStr[c]] ?: continue
                drawRect(
                    color = color,
                    topLeft = Offset(c * cellW, r * cellH),
                    size = Size(cellW + 0.5f, cellH + 0.5f)
                )
            }
        }
    }
}

private val REAL_MADRID_CREST = arrayOf(
    ".....GGGGGG.....",
    "....G.RGG.RG....",
    "...GGGGGGGGGG...",
    "....GGGGGGGG....",
    "...GWWWWWWWWG...",
    "..GWBBWWWWWWWG..",
    "..GWWBBWWWWWWG..",
    ".GWWWWBBWWWWWWG.",
    ".GWWWWWBBWWWWWG.",
    ".GWWWWWWBBWWWWG.",
    "..GWWWWWWBBWWG..",
    "..GWWWWWWWBBWG..",
    "...GWWWWWWBBG...",
    "....GWWWWWWG....",
    ".....GWWWWG.....",
    "......GGGG......"
)

private val REAL_MADRID_PALETTE = mapOf(
    'G' to Color(0xFFD4AF37),
    'R' to Color(0xFFD93025),
    'W' to Color(0xFFF8F9FA),
    'B' to Color(0xFF1A4B9C)
)

private val BARCELONA_CREST = arrayOf(
    "..GG..GGGG..GG..",
    ".GWWGGYYYYGGYYG.",
    ".GWRRGYYYYGYRYG.",
    ".GRRRRYYYYGYRYG.",
    ".GWRRGYYYYGYRYG.",
    ".GWWGGYYYYGGYYG.",
    ".GGGGGGGGGGGGGG.",
    ".GGRRRRRRRRRRGG.",
    "..GBGRBGRBGRBG..",
    "..GBGRGBGGGRBG..",
    "..GBGRGYYGGRBG..",
    "..GBGRGYYGGRBG..",
    "...GBRGRRGRBG...",
    "....GBRRRRBG....",
    ".....GGRRGG.....",
    "......GGGG......"
)

private val BARCELONA_PALETTE = mapOf(
    'G' to Color(0xFFEDBB00),
    'W' to Color(0xFFF8F9FA),
    'R' to Color(0xFFA50044),
    'B' to Color(0xFF004D98),
    'Y' to Color(0xFFFFED02)
)

private val COIN_PIXEL_GRID = arrayOf(
    "...YYYYYY...",
    "..YGGLLGGY..",
    ".YGGLYYLGGY.",
    "YGGLYYYYLGGY",
    "YGGYYYYYYGGY",
    "YGGLYYYYLGGY",
    "YGGLYYYYLGGY",
    "YGGYYYYYYGGY",
    "YGGLYYYYLGGY",
    ".YGGLYYLGGY.",
    "..YGGLLGGY..",
    "...YYYYYY..."
)

private val COIN_PALETTE = mapOf(
    'Y' to Color(0xFFB47800),
    'G' to Color(0xFFFFC107),
    'L' to Color(0xFFFFF176)
)

private val COFFEE_PIXEL_GRID = arrayOf(
    "....S...S...",
    "...S...S....",
    "....S...S...",
    "..WWWWWWWW..",
    "..WBBBBBBWW.",
    "..WBBBBBBW.W",
    "..WBBBBBBW.W",
    "..WBBBBBBWW.",
    "..WWWWWWWW..",
    "...WWWWWW...",
    ".GGGGGGGGGG.",
    "..GGGGGGGG.."
)

private val COFFEE_PALETTE = mapOf(
    'S' to Color(0xFFD0D7DE),
    'W' to Color(0xFFF5F5F5),
    'B' to Color(0xFF6F4E37),
    'G' to Color(0xFF9E9E9E)
)

private val ERROR_404_PIXEL_GRID = arrayOf(
    "..RRRRRRRR..",
    ".RWWWWWWWWR.",
    "RW..RWW..RWR",
    "RW..RWW..RWR",
    "RWWWWWWWWWR.",
    "RW..RRRR..WR",
    "RWRWWWWWW.WR",
    "RW..WWWW..WR",
    "RWWWWWWWWWR.",
    ".RWWWWWWWWR.",
    "..RRRRRRRR..",
    "....YYYY...."
)

private val ERROR_404_PALETTE = mapOf(
    'R' to Color(0xFFEF5350),
    'W' to Color(0xFF261214),
    'Y' to Color(0xFFFFC107)
)

private val SPARK_GRID = arrayOf(
    ".....YY.....",
    ".....YY.....",
    "....YLLY....",
    "...YLLLLY...",
    ".YYYLLLLYYY.",
    "YLLLLLLLLLLY",
    "YLLLLLLLLLLY",
    ".YYYLLLLYYY.",
    "...YLLLLY...",
    "....YLLY....",
    ".....YY.....",
    ".....YY....."
)

private val LIGHTNING_GRID = arrayOf(
    "......YYYY..",
    ".....YLLYY..",
    "....YLLYY...",
    "...YLLYY....",
    "..YLLYYYYY..",
    ".YLLLLLLLY..",
    "....YYLLYY..",
    "...YLLYY....",
    "..YLLYY.....",
    ".YLLYY......",
    ".YLY........",
    ".Y.........."
)

private val MEDAL_GRID = arrayOf(
    "..BB...RR...",
    "..BB...RR...",
    "...BB.RR....",
    "....BBR.....",
    "...YYYYYY...",
    "..YGGLLGGY..",
    ".YGGLYYLGGY.",
    ".YGGYYYYGGY.",
    ".YGGLYYLGGY.",
    "..YGGLLGGY..",
    "...YYYYYY...",
    "............"
)

private val TROPHY_GRID = arrayOf(
    ".YYYYYYYYYY.",
    "YGGLLLLLLGGY",
    "YGGYYYYYYGGY",
    ".YGGYYYYGGY.",
    "..YGGYYGGY..",
    "...YGGGGY...",
    "....YYYY....",
    "....YYYY....",
    "...YYYYYY...",
    "..YGGGGGGY..",
    ".YYYYYYYYYY.",
    "............"
)

private val CROWN_GRID = arrayOf(
    "............",
    ".Y...YY...Y.",
    "YY..YLLY..YY",
    "YY.YLLLLYYLY",
    "YYYYGGGGYYYY",
    "YGRGYYYYGBGY",
    "YGGGYYYYGGGY",
    "YGGGGGGGGGGY",
    "YLLLLLLLLLLY",
    ".YYYYYYYYYY.",
    "............",
    "............"
)

private val DIAMOND_GRID = arrayOf(
    "............",
    "...CCCCCC...",
    "..CLLWWLLC..",
    ".CLWWWWWWLC.",
    "CLLWWCCWWLLC",
    ".CCCBBBBCCC.",
    "..CCBBBBCC..",
    "...CBBBBC...",
    "....CBBC....",
    ".....CC.....",
    "............",
    "............"
)

private val ROCKET_GRID = arrayOf(
    ".....RR.....",
    "....RLLR....",
    "....RLLR....",
    "...WWCCWW...",
    "...WWCCWW...",
    "...WWWWWW...",
    "..RWWWWWWR..",
    ".RRWWWWWWWR.",
    ".R..YYYY..R.",
    "....OYYO....",
    "....O..O....",
    ".....OO....."
)

private val MILESTONE_PALETTE = mapOf(
    'Y' to Color(0xFFD99A00),
    'G' to Color(0xFFFFC107),
    'L' to Color(0xFFFFF176),
    'B' to Color(0xFF2196F3),
    'R' to Color(0xFFE53935),
    'C' to Color(0xFF26C6DA),
    'W' to Color(0xFFF8FAFC),
    'O' to Color(0xFFFF7043)
)

@Composable
fun MilestonePixelArtIcon(
    art: MilestonePixelArt,
    modifier: Modifier = Modifier
) {
    val grid = when (art) {
        MilestonePixelArt.SPARK -> SPARK_GRID
        MilestonePixelArt.COFFEE -> COFFEE_PIXEL_GRID
        MilestonePixelArt.LIGHTNING -> LIGHTNING_GRID
        MilestonePixelArt.MEDAL -> MEDAL_GRID
        MilestonePixelArt.TROPHY -> TROPHY_GRID
        MilestonePixelArt.CROWN -> CROWN_GRID
        MilestonePixelArt.DIAMOND -> DIAMOND_GRID
        MilestonePixelArt.ROCKET -> ROCKET_GRID
    }
    val palette = if (art == MilestonePixelArt.COFFEE) COFFEE_PALETTE else MILESTONE_PALETTE
    PixelArtCanvas(grid = grid, palette = palette, modifier = modifier)
}

@Composable
fun SpinningFootballCrestOverlay(
    isRealMadrid: Boolean,
    isArabic: Boolean,
    unlockedThemeName: String? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spin = remember(isRealMadrid) { Animatable(0f) }
    val scale = remember(isRealMadrid) { Animatable(0.75f) }

    LaunchedEffect(isRealMadrid) {
        scale.animateTo(1f, tween(durationMillis = 260, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(isRealMadrid) {
        spin.animateTo(
            targetValue = 1080f,
            animationSpec = tween(durationMillis = 3000, easing = FastOutSlowInEasing)
        )
        delay(120L)
        onDismiss()
    }

    val accent = if (isRealMadrid) Color(0xFFD4AF37) else Color(0xFFA50044)
    val title = if (isRealMadrid) {
        if (isArabic) "هلا مدريد!" else "Hala Madrid!"
    } else {
        if (isArabic) "فيسكا بارسا!" else "Visca el Barça!"
    }
    val subtitle = if (isRealMadrid) {
        if (isArabic) "الملكي في الساحة" else "Real Madrid C.F."
    } else {
        if (isArabic) "بلوغرانا للأبد" else "FC Barcelona"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
        tonalElevation = 0.dp,
        shadowElevation = 14.dp,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clickable(onClick = onDismiss)
            .testTag(if (isRealMadrid) "easter_egg_real_madrid" else "easter_egg_barcelona")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PixelArtCanvas(
                grid = if (isRealMadrid) REAL_MADRID_CREST else BARCELONA_CREST,
                palette = if (isRealMadrid) REAL_MADRID_PALETTE else BARCELONA_PALETTE,
                modifier = Modifier
                    .size(92.dp)
                    .graphicsLayer {
                        rotationY = spin.value
                        cameraDistance = 12f * density
                    }
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            if (unlockedThemeName != null) {
                RtlContentBlock(isArabic = isArabic) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = if (isArabic) "✨ تم فتح السمة: $unlockedThemeName" else "✨ Theme Unlocked: $unlockedThemeName",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NeonArcadeOverlay(
    isArabic: Boolean,
    unlockedThemeName: String? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale = remember { Animatable(0.80f) }
    val scanProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, tween(durationMillis = 260, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        scanProgress.animateTo(1f, tween(durationMillis = 3000, easing = LinearEasing))
        onDismiss()
    }

    val pulseTransition = rememberInfiniteTransition(label = "neonPulse")
    val borderPulse by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "borderPulse"
    )
    val glitchShift by pulseTransition.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 160, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glitchShift"
    )

    val cyan = Color(0xFF32F0FF)
    val magenta = Color(0xFFFF4D9D)
    val deepBg = Color(0xFF0E0A1D)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = deepBg,
        border = BorderStroke(
            width = 1.8.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    cyan.copy(alpha = borderPulse),
                    magenta.copy(alpha = borderPulse)
                )
            )
        ),
        tonalElevation = 0.dp,
        shadowElevation = 18.dp,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clickable(onClick = onDismiss)
            .testTag("easter_egg_neon_arcade")
    ) {
        Box(
            modifier = Modifier
                .size(width = 256.dp, height = 224.dp)
                .clip(RoundedCornerShape(24.dp))
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val horizonY = h * 0.56f

                // Subtle synthwave sky gradient
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0B0618), Color(0xFF1E103D), Color(0xFF2D1247)),
                        startY = 0f,
                        endY = horizonY
                    ),
                    size = Size(w, horizonY)
                )

                // Segmented retro sunset sun
                val sunRadius = h * 0.25f
                val sunCenter = Offset(w / 2f, horizonY - sunRadius * 0.18f)
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFFE066), magenta),
                        startY = sunCenter.y - sunRadius,
                        endY = sunCenter.y + sunRadius
                    ),
                    radius = sunRadius,
                    center = sunCenter
                )
                // Horizontal slice lines across lower half of sun
                for (i in 0..4) {
                    val sliceY = sunCenter.y + sunRadius * (0.10f + i * 0.16f)
                    if (sliceY < horizonY) {
                        drawRect(
                            color = Color(0xFF1E103D),
                            topLeft = Offset(sunCenter.x - sunRadius, sliceY),
                            size = Size(sunRadius * 2f, 2.5f + i * 1.2f)
                        )
                    }
                }

                // Ground floor
                drawRect(
                    color = Color(0xFF0E0A1D),
                    topLeft = Offset(0f, horizonY),
                    size = Size(w, h - horizonY)
                )

                // Horizon glow line
                drawLine(
                    color = magenta.copy(alpha = borderPulse),
                    start = Offset(0f, horizonY),
                    end = Offset(w, horizonY),
                    strokeWidth = 2.6f
                )

                // Perspective neon grid lines
                val rays = 8
                for (i in -rays..rays) {
                    val topX = w / 2f + i * (w * 0.045f)
                    val botX = w / 2f + i * (w * 0.24f)
                    drawLine(
                        color = cyan.copy(alpha = 0.42f),
                        start = Offset(topX, horizonY),
                        end = Offset(botX, h),
                        strokeWidth = 1.4f
                    )
                }

                // Moving horizontal perspective lines
                val phase = (scanProgress.value * 4f) % 1f
                for (i in 0..5) {
                    val t = ((i + phase) / 6f)
                    val y = horizonY + (t * t) * (h - horizonY)
                    drawLine(
                        color = cyan.copy(alpha = 0.20f + 0.45f * t),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.2f + t * 1.1f
                    )
                }

                // Sweeping cyan scanline
                val sweepY = ((scanProgress.value * 2.5f) % 1f) * h
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, cyan.copy(alpha = 0.28f), Color.Transparent),
                        startY = sweepY - 12f,
                        endY = sweepY + 12f
                    ),
                    topLeft = Offset(0f, sweepY - 12f),
                    size = Size(w, 24f)
                )
            }

            Column(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "2077",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = magenta.copy(alpha = 0.85f),
                        modifier = Modifier.graphicsLayer { translationX = glitchShift * 2f }
                    )
                    Text(
                        text = "2077",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cyan.copy(alpha = 0.85f),
                        modifier = Modifier.graphicsLayer { translationX = -glitchShift * 2f }
                    )
                    Text(
                        text = "2077",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isArabic) "نيون أركيد" else "NEON ARCADE",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cyan,
                    letterSpacing = if (isArabic) 0.sp else 2.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (isArabic) "المستقبل وصل للكاشير" else "CYBER CHECKOUT ONLINE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFE6E0FF),
                    textAlign = TextAlign.Center
                )
                if (unlockedThemeName != null) {
                    Spacer(Modifier.height(12.dp))
                    RtlContentBlock(isArabic = isArabic) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = cyan.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, cyan.copy(alpha = 0.8f))
                        ) {
                            Text(
                                text = if (isArabic) "✨ تم فتح السمة: $unlockedThemeName" else "✨ Theme Unlocked: $unlockedThemeName",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChaChingOverlayPill(
    isArabic: Boolean,
    unlockedThemeName: String? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        delay(2500L)
        onDismiss()
    }
    val bounceTransition = rememberInfiniteTransition(label = "coinBounce")
    val coinOffsetY by bounceTransition.animateFloat(
        initialValue = 0f,
        targetValue = -6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "coinOffsetY"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, Color(0xFFFFC107).copy(alpha = 0.85f)),
        tonalElevation = 0.dp,
        shadowElevation = 10.dp,
        modifier = modifier
            .clickable(onClick = onDismiss)
            .testTag("easter_egg_cha_ching")
    ) {
        RtlContentBlock(isArabic = isArabic) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PixelArtCanvas(
                    grid = COIN_PIXEL_GRID,
                    palette = COIN_PALETTE,
                    modifier = Modifier
                        .size(28.dp)
                        .graphicsLayer { translationY = coinOffsetY }
                )
                Column {
                    Text(
                        text = if (isArabic) "تشا-تشينغ! طاقة الكاشير +100" else "Cha-Ching! Cashier energy +100",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (unlockedThemeName != null) {
                        Text(
                            text = if (isArabic) "✨ تم فتح السمة: $unlockedThemeName" else "✨ Theme Unlocked: $unlockedThemeName",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFFFC107)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NightShiftGreetingPill(
    isArabic: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        delay(4000L)
        onDismiss()
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        modifier = modifier
            .clickable(onClick = onDismiss)
            .testTag("easter_egg_night_shift")
    ) {
        RtlContentBlock(isArabic = isArabic) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PixelArtCanvas(
                    grid = COFFEE_PIXEL_GRID,
                    palette = COFFEE_PALETTE,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = if (isArabic) "سهران عالكاشير؟ يعطيك العافية" else "Night shift at the counter? Respect.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun Error404OverlayPill(
    isArabic: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        delay(2800L)
        onDismiss()
    }

    val errorAccent = MaterialTheme.colorScheme.error
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.3.dp, errorAccent.copy(alpha = 0.85f)),
        tonalElevation = 0.dp,
        shadowElevation = 10.dp,
        modifier = modifier
            .clickable(onClick = onDismiss)
            .testTag("easter_egg_404")
    ) {
        RtlContentBlock(isArabic = isArabic) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PixelArtCanvas(
                    grid = ERROR_404_PIXEL_GRID,
                    palette = ERROR_404_PALETTE,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(
                        text = if (isArabic) "404 — خطأ: المنتج غير موجود" else "404 — Error: Item Not Found",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = errorAccent
                    )
                    Text(
                        text = if (isArabic) "حتى الماسح ما لقاه!" else "Even the scanner shrugged.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun MilestoneCelebrationCard(
    milestone: ScanMilestoneInfo,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    showDismissButton: Boolean = true
) {
    val gold = Color(0xFFFFC107)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, gold.copy(alpha = 0.85f)),
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("personal_milestone_card_${milestone.threshold}")
    ) {
        RtlContentBlock(isArabic = isArabic) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(gold.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    MilestonePixelArtIcon(
                        art = milestone.art,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) milestone.titleAr else milestone.titleEn,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (isArabic) milestone.subtitleAr else milestone.subtitleEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 15.sp
                    )
                }
                if (showDismissButton) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isArabic) "إغلاق" else "Dismiss",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
