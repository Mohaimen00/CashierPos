package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom 1D barcode scanner icon: 4 crisp corner viewfinder brackets framing vertical barcode bars.
 */
val BarcodeScannerIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "BarcodeScanner",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Top-left corner bracket
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f
        ) {
            moveTo(3f, 7f)
            lineTo(3f, 5f)
            arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
            lineTo(7f, 3f)
        }
        // Top-right corner bracket
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f
        ) {
            moveTo(17f, 3f)
            lineTo(19f, 3f)
            arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
            lineTo(21f, 7f)
        }
        // Bottom-left corner bracket
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f
        ) {
            moveTo(3f, 17f)
            lineTo(3f, 19f)
            arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
            lineTo(7f, 21f)
        }
        // Bottom-right corner bracket
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f
        ) {
            moveTo(17f, 21f)
            lineTo(19f, 21f)
            arcToRelative(2f, 2f, 0f, false, false, 2f, -2f)
            lineTo(21f, 17f)
        }
        // 1D vertical barcode bars (varying widths: 2, 1, 2, 1, 2)
        path(fill = SolidColor(Color.Black)) {
            // Bar 1 (2px)
            moveTo(5.5f, 7f); lineTo(7.5f, 7f); lineTo(7.5f, 17f); lineTo(5.5f, 17f); close()
            // Bar 2 (1px)
            moveTo(9f, 7f); lineTo(10f, 7f); lineTo(10f, 17f); lineTo(9f, 17f); close()
            // Bar 3 (2px)
            moveTo(11.5f, 7f); lineTo(13.5f, 7f); lineTo(13.5f, 17f); lineTo(11.5f, 17f); close()
            // Bar 4 (1px)
            moveTo(15f, 7f); lineTo(16f, 7f); lineTo(16f, 17f); lineTo(15f, 17f); close()
            // Bar 5 (2px)
            moveTo(17f, 7f); lineTo(18.5f, 7f); lineTo(18.5f, 17f); lineTo(17f, 17f); close()
        }
    }.build()
}

val WhiteGoodsCategoryVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "WhiteGoodsAppliance",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Washing machine outer cabinet
        path(fill = SolidColor(Color.Black)) {
            moveTo(4f, 3f)
            lineTo(20f, 3f)
            lineTo(20f, 21f)
            lineTo(4f, 21f)
            close()
            // Inner drum cutout
            moveTo(12f, 9f)
            curveTo(9.24f, 9f, 7f, 11.24f, 7f, 14f)
            curveTo(7f, 16.76f, 9.24f, 19f, 12f, 19f)
            curveTo(14.76f, 19f, 17f, 16.76f, 17f, 14f)
            curveTo(17f, 11.24f, 14.76f, 9f, 12f, 9f)
            close()
            // Top panel control line cutout
            moveTo(6f, 6.5f)
            lineTo(18f, 6.5f)
            lineTo(18f, 5f)
            lineTo(6f, 5f)
            close()
        }
    }.build()
}

val GlassesCategoryVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "GlassesEyewear",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Left rim
        path(fill = SolidColor(Color.Black)) {
            moveTo(2f, 11f)
            curveTo(2f, 8.5f, 4.5f, 7.5f, 7.5f, 7.5f)
            curveTo(10.5f, 7.5f, 11.5f, 9f, 11.5f, 12f)
            curveTo(11.5f, 15f, 9.5f, 16.5f, 7f, 16.5f)
            curveTo(4.5f, 16.5f, 2f, 14.5f, 2f, 11f)
            close()
            // Left inner lens cutout
            moveTo(4f, 11f)
            curveTo(4f, 13f, 5.5f, 14.5f, 7f, 14.5f)
            curveTo(8.5f, 14.5f, 9.5f, 13.5f, 9.5f, 11.5f)
            curveTo(9.5f, 9.5f, 8.5f, 9.5f, 7f, 9.5f)
            curveTo(5.5f, 9.5f, 4f, 9.5f, 4f, 11f)
            close()
        }
        // Bridge
        path(fill = SolidColor(Color.Black)) {
            moveTo(11f, 10.5f)
            lineTo(13f, 10.5f)
            lineTo(13f, 12f)
            lineTo(11f, 12f)
            close()
        }
        // Right rim
        path(fill = SolidColor(Color.Black)) {
            moveTo(12.5f, 12f)
            curveTo(12.5f, 9f, 13.5f, 7.5f, 16.5f, 7.5f)
            curveTo(19.5f, 7.5f, 22f, 8.5f, 22f, 11f)
            curveTo(22f, 14.5f, 19.5f, 16.5f, 17f, 16.5f)
            curveTo(14.5f, 16.5f, 12.5f, 15f, 12.5f, 12f)
            close()
            // Right inner lens cutout
            moveTo(14.5f, 11.5f)
            curveTo(14.5f, 13.5f, 15.5f, 14.5f, 17f, 14.5f)
            curveTo(18.5f, 14.5f, 20f, 13f, 20f, 11f)
            curveTo(20f, 9.5f, 18.5f, 9.5f, 17f, 9.5f)
            curveTo(15.5f, 9.5f, 14.5f, 9.5f, 14.5f, 11.5f)
            close()
        }
    }.build()
}

val AccessoriesCategoryVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "AccessoriesHandbag",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Handbag arch handle
        path(fill = SolidColor(Color.Black)) {
            moveTo(8f, 10f)
            lineTo(8f, 6.5f)
            curveTo(8f, 4.5f, 9.8f, 3f, 12f, 3f)
            curveTo(14.2f, 3f, 16f, 4.5f, 16f, 6.5f)
            lineTo(16f, 10f)
            lineTo(14f, 10f)
            lineTo(14f, 6.5f)
            curveTo(14f, 5.5f, 13f, 5f, 12f, 5f)
            curveTo(11f, 5f, 10f, 5.5f, 10f, 6.5f)
            lineTo(10f, 10f)
            close()
        }
        // Handbag body
        path(fill = SolidColor(Color.Black)) {
            moveTo(5f, 10f)
            lineTo(19f, 10f)
            lineTo(20.5f, 21f)
            lineTo(3.5f, 21f)
            close()
            // Center clasp badge
            moveTo(11f, 12f)
            lineTo(13f, 12f)
            lineTo(13f, 14.5f)
            lineTo(11f, 14.5f)
            close()
        }
    }.build()
}

val MakeupCategoryVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "MakeupLipstick",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Lipstick angled tip
        path(fill = SolidColor(Color.Black)) {
            moveTo(9f, 9f)
            lineTo(9f, 5f)
            lineTo(15f, 2f)
            lineTo(15f, 9f)
            close()
        }
        // Metal elevator sleeve
        path(fill = SolidColor(Color.Black)) {
            moveTo(8f, 9f)
            lineTo(16f, 9f)
            lineTo(16f, 13f)
            lineTo(8f, 13f)
            close()
        }
        // Tube casing body
        path(fill = SolidColor(Color.Black)) {
            moveTo(7f, 13f)
            lineTo(17f, 13f)
            lineTo(17f, 22f)
            lineTo(7f, 22f)
            close()
        }
    }.build()
}

val CosmeticsCategoryVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "CosmeticsLotion",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Pump head & nozzle
        path(fill = SolidColor(Color.Black)) {
            moveTo(7f, 3f)
            lineTo(15f, 3f)
            lineTo(15f, 5f)
            lineTo(13f, 5f)
            lineTo(13f, 8f)
            lineTo(11f, 8f)
            lineTo(11f, 5f)
            lineTo(7f, 5f)
            close()
        }
        // Bottle bottle body with curved shoulders
        path(fill = SolidColor(Color.Black)) {
            moveTo(9.5f, 8f)
            lineTo(14.5f, 8f)
            lineTo(14.5f, 10f)
            lineTo(17.5f, 12f)
            lineTo(17.5f, 21.5f)
            lineTo(6.5f, 21.5f)
            lineTo(6.5f, 12f)
            lineTo(9.5f, 10f)
            close()
            // Cosmetic bottle label accent
            moveTo(9f, 14f)
            lineTo(15f, 14f)
            lineTo(15f, 18.5f)
            lineTo(9f, 18.5f)
            close()
        }
    }.build()
}

val ParfumeCategoryVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "ParfumeFragrance",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Atomizer spray cap & pump stem
        path(fill = SolidColor(Color.Black)) {
            moveTo(10f, 2f)
            lineTo(14f, 2f)
            lineTo(14f, 5.5f)
            lineTo(10f, 5.5f)
            close()
            // Collar
            moveTo(9f, 5.5f)
            lineTo(15f, 5.5f)
            lineTo(15f, 7.5f)
            lineTo(9f, 7.5f)
            close()
        }
        // Faceted crystal perfume bottle
        path(fill = SolidColor(Color.Black)) {
            moveTo(6.5f, 7.5f)
            lineTo(17.5f, 7.5f)
            lineTo(19.5f, 13f)
            lineTo(18.5f, 21.5f)
            lineTo(5.5f, 21.5f)
            lineTo(4.5f, 13f)
            close()
            // Center diamond crest cutout
            moveTo(12f, 11f)
            lineTo(15f, 14.5f)
            lineTo(12f, 18f)
            lineTo(9f, 14.5f)
            close()
        }
    }.build()
}

val CandleCategoryVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "CandleFlame",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Teardrop candle flame
        path(fill = SolidColor(Color.Black)) {
            moveTo(12f, 2f)
            curveTo(12f, 2f, 15f, 4.9f, 15f, 6.7f)
            curveTo(15f, 8.3f, 13.7f, 9.3f, 12f, 9.3f)
            curveTo(10.3f, 9.3f, 9f, 8.3f, 9f, 6.7f)
            curveTo(9f, 4.9f, 12f, 2f, 12f, 2f)
            close()
        }
        // Wick
        path(fill = SolidColor(Color.Black)) {
            moveTo(11.3f, 9.8f)
            lineTo(12.7f, 9.8f)
            lineTo(12.7f, 11.4f)
            lineTo(11.3f, 11.4f)
            close()
        }
        // Candle pillar body
        path(fill = SolidColor(Color.Black)) {
            moveTo(9.4f, 11.2f)
            lineTo(14.6f, 11.2f)
            curveTo(15.15f, 11.2f, 15.6f, 11.65f, 15.6f, 12.2f)
            lineTo(15.6f, 19.2f)
            lineTo(8.4f, 19.2f)
            lineTo(8.4f, 12.2f)
            curveTo(8.4f, 11.65f, 8.85f, 11.2f, 9.4f, 11.2f)
            close()
        }
        // Candle holder base plate
        path(fill = SolidColor(Color.Black)) {
            moveTo(6.9f, 20.2f)
            lineTo(17.1f, 20.2f)
            curveTo(17.6f, 20.2f, 18f, 20.6f, 18f, 21.1f)
            curveTo(18f, 21.6f, 17.6f, 22f, 17.1f, 22f)
            lineTo(6.9f, 22f)
            curveTo(6.4f, 22f, 6f, 21.6f, 6f, 21.1f)
            curveTo(6f, 20.6f, 6.4f, 20.2f, 6.9f, 20.2f)
            close()
        }
    }.build()
}

val TissueCategoryVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "TissueBox",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Pulled tissue sheet rising from top slot
        path(fill = SolidColor(Color.Black)) {
            moveTo(9.3f, 12.2f)
            lineTo(7.3f, 6.0f)
            curveTo(7.0f, 5.0f, 7.7f, 4.0f, 8.7f, 4.0f)
            curveTo(9.9f, 4.0f, 10.6f, 5.2f, 11.8f, 5.2f)
            curveTo(13.0f, 5.2f, 13.8f, 3.2f, 15.2f, 3.2f)
            curveTo(16.3f, 3.2f, 17.0f, 4.2f, 16.7f, 5.2f)
            lineTo(14.7f, 12.2f)
            close()
        }
        // Left top lid edge
        path(fill = SolidColor(Color.Black)) {
            moveTo(3.2f, 12.4f)
            lineTo(5.2f, 10.5f)
            lineTo(8.1f, 10.5f)
            lineTo(8.5f, 12.4f)
            close()
        }
        // Right top lid edge
        path(fill = SolidColor(Color.Black)) {
            moveTo(15.9f, 10.5f)
            lineTo(18.8f, 10.5f)
            lineTo(20.8f, 12.4f)
            lineTo(15.5f, 12.4f)
            close()
        }
        // Front tissue box body
        path(fill = SolidColor(Color.Black)) {
            moveTo(3f, 13.4f)
            lineTo(21f, 13.4f)
            lineTo(21f, 19.3f)
            curveTo(21f, 20.0f, 20.4f, 20.5f, 19.7f, 20.5f)
            lineTo(4.3f, 20.5f)
            curveTo(3.6f, 20.5f, 3f, 20.0f, 3f, 19.3f)
            close()
        }
    }.build()
}

val ToolsCategoryVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "ToolsHardware",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Crossed wrench & hammer
        path(fill = SolidColor(Color.Black)) {
            // Wrench head and handle
            moveTo(21.7f, 5.3f)
            curveTo(21.3f, 4.9f, 20.7f, 4.9f, 20.3f, 5.3f)
            lineTo(17.5f, 8.1f)
            lineTo(15.9f, 6.5f)
            lineTo(17.3f, 5.1f)
            curveTo(16.5f, 3.8f, 14.8f, 3.3f, 13.5f, 4f)
            lineTo(15.6f, 6.1f)
            lineTo(14.2f, 7.5f)
            lineTo(12.1f, 5.4f)
            curveTo(11.4f, 6.7f, 11.9f, 8.4f, 13.2f, 9.2f)
            lineTo(14.6f, 7.8f)
            lineTo(16.2f, 9.4f)
            lineTo(5.3f, 20.3f)
            curveTo(4.9f, 20.7f, 4.9f, 21.3f, 5.3f, 21.7f)
            curveTo(5.7f, 22.1f, 6.3f, 22.1f, 6.7f, 21.7f)
            lineTo(17.6f, 10.8f)
            lineTo(19.2f, 12.4f)
            lineTo(20.6f, 11f)
            curveTo(21.9f, 11.8f, 23.6f, 11.3f, 24.3f, 10f)
            lineTo(22.2f, 7.9f)
            lineTo(23.6f, 6.5f)
            lineTo(21.7f, 5.3f)
            close()
        }
    }.build()
}

val DairyCheeseCategoryVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "DairyCheeseWedge",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Wedge of Swiss cheese with holes
        path(fill = SolidColor(Color.Black)) {
            moveTo(3f, 15f)
            lineTo(19.5f, 5f)
            lineTo(21f, 14f)
            lineTo(21f, 18.5f)
            lineTo(3f, 18.5f)
            close()
            // Swiss cheese hole 1
            moveTo(7.5f, 14.5f)
            curveTo(6.7f, 14.5f, 6f, 15.2f, 6f, 16f)
            curveTo(6f, 16.8f, 6.7f, 17.5f, 7.5f, 17.5f)
            curveTo(8.3f, 17.5f, 9f, 16.8f, 9f, 16f)
            curveTo(9f, 15.2f, 8.3f, 14.5f, 7.5f, 14.5f)
            close()
            // Swiss cheese hole 2
            moveTo(13.5f, 12f)
            curveTo(12.7f, 12f, 12f, 12.7f, 12f, 13.5f)
            curveTo(12f, 14.3f, 12.7f, 15f, 13.5f, 15f)
            curveTo(14.3f, 15f, 15f, 14.3f, 15f, 13.5f)
            curveTo(15f, 12.7f, 14.3f, 12f, 13.5f, 12f)
            close()
            // Swiss cheese hole 3
            moveTo(17.5f, 14.5f)
            curveTo(16.7f, 14.5f, 16f, 15.2f, 16f, 16f)
            curveTo(16f, 16.8f, 16.7f, 17.5f, 17.5f, 17.5f)
            curveTo(18.3f, 17.5f, 19f, 16.8f, 19f, 16f)
            curveTo(19f, 15.2f, 18.3f, 14.5f, 17.5f, 14.5f)
            close()
        }
    }.build()
}

val TrashBinCategoryVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "TrashBinWaste",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            // Lid & handle
            moveTo(15f, 4f)
            lineTo(14f, 3f)
            lineTo(10f, 3f)
            lineTo(9f, 4f)
            lineTo(5f, 4f)
            lineTo(5f, 6f)
            lineTo(19f, 6f)
            lineTo(19f, 4f)
            close()
            // Bin body with vertical ribs
            moveTo(6f, 19f)
            curveTo(6f, 20.1f, 6.9f, 21f, 8f, 21f)
            lineTo(16f, 21f)
            curveTo(17.1f, 21f, 18f, 20.1f, 18f, 19f)
            lineTo(18f, 7f)
            lineTo(6f, 7f)
            close()
        }
    }.build()
}

