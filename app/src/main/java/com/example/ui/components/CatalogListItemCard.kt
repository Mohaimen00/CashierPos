package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalIsArabic
import com.example.ui.i18n.formatVisualMatchPercent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.CatalogSearchResult
import com.example.util.FuzzySearchEngine
import com.example.util.VisualFeatureExtractor
import com.example.util.VisualMatchKind

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CatalogListItemCard(
    result: CatalogSearchResult,
    index: Int = 0,
    searchQuery: String = "",
    typoMaxChars: Int = 2,
    shouldShowPhoto: Boolean = true,
    categoryIcon: ImageVector = Icons.Default.ShoppingBasket,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onBarcodeLongClick: () -> Unit = onLongClick,
    onBeamClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val item = result.item
    val imagePath = item.imagePath

    // Instant O(1) LruCache lookup when photo rendering is enabled; otherwise skip decoding completely
    var thumbnailBitmap by remember(item.id, imagePath, shouldShowPhoto) {
        mutableStateOf<ImageBitmap?>(
            if (shouldShowPhoto && imagePath.isNotBlank()) {
                VisualFeatureExtractor.peekCachedImageBitmap(imagePath)
            } else {
                null
            }
        )
    }

    if (shouldShowPhoto && imagePath.isNotBlank() && thumbnailBitmap == null) {
        LaunchedEffect(item.id, imagePath, shouldShowPhoto) {
            thumbnailBitmap = VisualFeatureExtractor.loadImageBitmapAsync(imagePath)
        }
    }

    val colorScheme = MaterialTheme.colorScheme
    val cardBorderColor = if (isSelected) colorScheme.primary else colorScheme.outlineVariant
    val cardBgColor = if (isSelected) {
        lerp(colorScheme.surface, colorScheme.primaryContainer, 0.55f)
    } else {
        colorScheme.surface
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("catalog_item_${item.barcode}"),
        shape = RoundedCornerShape(16.dp),
        color = cardBgColor,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = cardBorderColor
        ),
        tonalElevation = 0.dp,
        shadowElevation = if (isSelected) 4.dp else 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (isSelectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onClick() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = colorScheme.primary,
                        checkmarkColor = colorScheme.onPrimary
                    ),
                    modifier = Modifier.padding(end = 8.dp)
                )
            }

            val barcodeHighlightBg = colorScheme.primary
            val barcodeHighlightFg = colorScheme.onPrimary
            val nameHighlightBg = colorScheme.surfaceContainerHigh
            val nameHighlightFg = colorScheme.primary

            val highlightedBarcode = remember(item.barcode, searchQuery, typoMaxChars, barcodeHighlightBg, barcodeHighlightFg) {
                buildHighlightedText(
                    text = item.barcode,
                    query = searchQuery,
                    maxTypoChars = typoMaxChars,
                    highlightBackground = barcodeHighlightBg,
                    highlightColor = barcodeHighlightFg
                )
            }

            val highlightedName = remember(item.name, searchQuery, typoMaxChars, nameHighlightBg, nameHighlightFg) {
                buildHighlightedText(
                    text = item.name,
                    query = searchQuery,
                    maxTypoChars = typoMaxChars,
                    highlightBackground = nameHighlightBg,
                    highlightColor = nameHighlightFg
                )
            }

            // Numerical barcode string on the top left, with category label underneath if assigned
            Column(
                modifier = Modifier.align(if (item.category.isNotBlank()) Alignment.Top else Alignment.CenterVertically),
                horizontalAlignment = Alignment.Start
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .combinedClickable(
                            onClick = onClick,
                            onLongClick = onBarcodeLongClick
                        )
                        .testTag("catalog_item_barcode_${item.barcode}")
                ) {
                    Text(
                        text = highlightedBarcode,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        style = LocalTextStyle.current.copy(
                            textDirection = TextDirection.Ltr
                        ),
                        color = colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }

                if (item.category.isNotBlank()) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("item_category_label_${item.barcode}")
                    ) {
                        Text(
                            text = item.category,
                            style = MaterialTheme.typography.labelSmall.copy(
                                textDirection = TextDirection.ContentOrRtl
                            ),
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                if (result.visualMatchKind != VisualMatchKind.NONE) {
                    val strings = LocalAppStrings.current
                    val isArabic = LocalIsArabic.current
                    val badgeLabel = when (result.visualMatchKind) {
                        VisualMatchKind.VISUAL_EXACT -> formatVisualMatchPercent(
                            isArabic,
                            ((result.visualSimilarity ?: 0f) * 100f).toInt()
                        )
                        VisualMatchKind.VISUAL_COLOR_VARIANT -> strings.visualMatchColorVariant
                        VisualMatchKind.NONE -> ""
                    }
                    val badgeBg = when (result.visualMatchKind) {
                        VisualMatchKind.VISUAL_COLOR_VARIANT -> colorScheme.secondaryContainer
                        VisualMatchKind.VISUAL_EXACT -> colorScheme.surfaceContainerHighest
                        VisualMatchKind.NONE -> colorScheme.surfaceContainerHigh
                    }
                    val badgeFg = when (result.visualMatchKind) {
                        VisualMatchKind.VISUAL_COLOR_VARIANT -> colorScheme.onSecondaryContainer
                        VisualMatchKind.VISUAL_EXACT -> colorScheme.primary
                        VisualMatchKind.NONE -> colorScheme.onSurfaceVariant
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeBg,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("visual_match_badge_${item.barcode}")
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                textDirection = if (isArabic) TextDirection.Rtl else TextDirection.Ltr
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = badgeFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Product name (supporting Arabic and English) aligned to the right with match highlighting
            Text(
                text = highlightedName,
                style = MaterialTheme.typography.titleMedium.copy(
                    textDirection = TextDirection.ContentOrRtl
                ),
                color = colorScheme.onSurface,
                textAlign = TextAlign.Right,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Fixed 56.dp thumbnail box on the far right (zero layout shift whether showing photo or category icon)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .size(56.dp)
                    .testTag("catalog_item_thumbnail_${item.barcode}")
            ) {
                val bmp = if (shouldShowPhoto) thumbnailBitmap else null
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIcon,
                            contentDescription = item.category.ifBlank { "Category" },
                            tint = colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Builds an [AnnotatedString] that highlights matched character ranges with an accent background
 * and bold weight while preserving Arabic cursive shaping.
 */
private fun buildHighlightedText(
    text: String,
    query: String,
    maxTypoChars: Int,
    highlightBackground: androidx.compose.ui.graphics.Color,
    highlightColor: androidx.compose.ui.graphics.Color
): AnnotatedString {
    if (query.isBlank() || text.isBlank()) {
        return AnnotatedString(text)
    }
    val ranges = FuzzySearchEngine.findHighlightRanges(text, query, maxTypoChars)
    if (ranges.isEmpty()) {
        return AnnotatedString(text)
    }
    return buildAnnotatedString {
        append(text)
        val spanStyle = SpanStyle(
            background = highlightBackground,
            color = highlightColor,
            fontWeight = FontWeight.ExtraBold
        )
        for (range in ranges) {
            val start = range.first.coerceIn(0, text.length)
            val endExclusive = (range.last + 1).coerceIn(start, text.length)
            if (endExclusive > start) {
                addStyle(spanStyle, start, endExclusive)
            }
        }
    }
}

/**
 * Unified abstract generic groceries illustration without any text or barcode,
 * using drawWithCache so Brushes, Paths, and geometry are pre-allocated once and
 * rendered with zero per-frame allocations during fast scrolling.
 */
@Composable
fun AbstractGroceriesThumbnail(
    variantIndex: Int = 0,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val primary = colorScheme.primary
    val secondary = colorScheme.secondary
    val primaryContainer = colorScheme.primaryContainer
    val surfaceVariant = colorScheme.surfaceVariant
    val onPrimaryContainer = colorScheme.onPrimaryContainer

    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height

            val bgTop = lerp(surfaceVariant, primaryContainer, 0.75f)
            val bgBottom = lerp(primaryContainer, surfaceVariant, 0.35f)
            val bgBrush = Brush.linearGradient(
                colors = listOf(bgTop, bgBottom),
                start = Offset.Zero,
                end = Offset(w, h)
            )

            val bagColor = primary.copy(alpha = 0.86f)
            val accentItemColor = secondary.copy(alpha = 0.90f)
            val softShapeColor = onPrimaryContainer.copy(alpha = 0.38f)
            val circleGlowColor = primary.copy(alpha = 0.14f)
            val handleColor = onPrimaryContainer.copy(alpha = 0.65f)
            val highlightFoldColor = onPrimaryContainer.copy(alpha = 0.18f)
            val badgeDotColor = onPrimaryContainer.copy(alpha = 0.22f)

            val leafPath = Path().apply {
                moveTo(w * 0.62f, h * 0.20f)
                quadraticTo(w * 0.72f, h * 0.15f, w * 0.70f, h * 0.25f)
                quadraticTo(w * 0.64f, h * 0.25f, w * 0.62f, h * 0.20f)
                close()
            }

            val bagLeft = w * 0.20f
            val bagTop = h * 0.37f
            val bagWidth = w * 0.60f
            val bagHeight = h * 0.46f
            val handleStroke = Stroke(width = (w * 0.045f).coerceAtLeast(2f))

            onDrawBehind {
                drawRect(brush = bgBrush)

                drawCircle(
                    color = circleGlowColor,
                    radius = w * 0.42f,
                    center = Offset(w * 0.52f, h * 0.48f)
                )

                drawRoundRect(
                    color = accentItemColor,
                    topLeft = Offset(w * 0.28f, h * 0.20f),
                    size = Size(w * 0.18f, h * 0.32f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                )

                drawRoundRect(
                    color = softShapeColor,
                    topLeft = Offset(w * 0.32f, h * 0.13f),
                    size = Size(w * 0.10f, h * 0.08f),
                    cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
                )

                drawCircle(
                    color = softShapeColor,
                    radius = w * 0.13f,
                    center = Offset(w * 0.62f, h * 0.33f)
                )

                drawPath(path = leafPath, color = accentItemColor)

                drawRoundRect(
                    color = bagColor,
                    topLeft = Offset(bagLeft, bagTop),
                    size = Size(bagWidth, bagHeight),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                )

                drawArc(
                    color = handleColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.37f, h * 0.27f),
                    size = Size(w * 0.26f, h * 0.20f),
                    style = handleStroke
                )

                drawRoundRect(
                    color = highlightFoldColor,
                    topLeft = Offset(bagLeft + bagWidth * 0.16f, bagTop + bagHeight * 0.26f),
                    size = Size(bagWidth * 0.68f, bagHeight * 0.16f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )

                drawCircle(
                    color = badgeDotColor,
                    radius = w * 0.055f,
                    center = Offset(w * 0.50f, bagTop + bagHeight * 0.66f)
                )
            }
        }
    )
}
