package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType

/**
 * Ultra-sharp, resolution-independent sculptural Staunton chess piece renderer.
 * Renders directly on Compose Canvas with multi-stop 3D lighting gradients, specular rim highlights,
 * micro-carved Staunton architectural details, contact occlusion shadows, and high-contrast
 * crisp outlines that scale infinitely to any display density without pixelation.
 */
fun DrawScope.drawChessPiece(
    piece: Piece,
    topLeft: Offset,
    squareSize: Float
) {
    val palette = if (piece.color == PieceColor.WHITE) WhitePiecePalette else BlackPiecePalette

    val pad = squareSize * 0.055f
    val s = squareSize - pad * 2f

    withTransform({
        translate(left = topLeft.x + pad, top = topLeft.y + pad)
    }) {
        // Multi-layer soft ambient occlusion + crisp contact shadow under pedestal
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x70000000), Color(0x28000000), Color.Transparent),
                center = Offset(s * 0.51f, s * 0.91f),
                radius = s * 0.42f
            ),
            topLeft = Offset(s * 0.10f, s * 0.84f),
            size = Size(s * 0.82f, s * 0.14f)
        )

        val outerStroke = Stroke(
            width = (s * 0.044f).coerceAtLeast(1.5f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val fineStroke = Stroke(
            width = (s * 0.024f).coerceAtLeast(1.0f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val highlightStroke = Stroke(
            width = (s * 0.022f).coerceAtLeast(0.9f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        val bodyBrush = Brush.linearGradient(
            colorStops = palette.bodyStops,
            start = Offset(s * 0.16f, s * 0.12f),
            end = Offset(s * 0.86f, s * 0.90f)
        )
        val baseBrush = Brush.horizontalGradient(
            colorStops = palette.baseStops,
            startX = s * 0.14f,
            endX = s * 0.86f
        )

        when (piece.type) {
            PieceType.PAWN -> drawPawn(s, bodyBrush, baseBrush, palette, outerStroke, fineStroke, highlightStroke)
            PieceType.ROOK -> drawRook(s, bodyBrush, baseBrush, palette, outerStroke, fineStroke, highlightStroke)
            PieceType.KNIGHT -> drawKnight(s, bodyBrush, baseBrush, palette, outerStroke, fineStroke, highlightStroke)
            PieceType.BISHOP -> drawBishop(s, bodyBrush, baseBrush, palette, outerStroke, fineStroke, highlightStroke)
            PieceType.QUEEN -> drawQueen(s, bodyBrush, baseBrush, palette, outerStroke, fineStroke, highlightStroke)
            PieceType.KING -> drawKing(s, bodyBrush, baseBrush, palette, outerStroke, fineStroke, highlightStroke)
        }
    }
}

private data class PiecePalette(
    val bodyStops: Array<Pair<Float, Color>>,
    val baseStops: Array<Pair<Float, Color>>,
    val outerContour: Color,
    val innerRim: Color,
    val detailStroke: Color,
    val specularCore: Color,
    val accentGem: Color,
    val recessShadow: Color
)

private val WhitePiecePalette = PiecePalette(
    bodyStops = arrayOf(
        0.00f to Color(0xFFFFFFFF),
        0.24f to Color(0xFFFFFDF6),
        0.56f to Color(0xFFF3E5C5),
        0.82f to Color(0xFFD9C08F),
        1.00f to Color(0xFFB89A63)
    ),
    baseStops = arrayOf(
        0.00f to Color(0xFFE7D6B1),
        0.28f to Color(0xFFFFFFFF),
        0.65f to Color(0xFFEAD7B0),
        1.00f to Color(0xFFAF9059)
    ),
    outerContour = Color(0xFF14100C),
    innerRim = Color(0xCCFFFFFF),
    detailStroke = Color(0xFF3B2E1E),
    specularCore = Color(0xEEFFFFFF),
    accentGem = Color(0xFFD9A438),
    recessShadow = Color(0x456B522D)
)

private val BlackPiecePalette = PiecePalette(
    bodyStops = arrayOf(
        0.00f to Color(0xFF566373),
        0.20f to Color(0xFF2D3642),
        0.52f to Color(0xFF151B22),
        0.82f to Color(0xFF0A0D12),
        1.00f to Color(0xFF232C38)
    ),
    baseStops = arrayOf(
        0.00f to Color(0xFF242D38),
        0.28f to Color(0xFF515E6F),
        0.62f to Color(0xFF141A21),
        1.00f to Color(0xFF080B0F)
    ),
    outerContour = Color(0xFFF4CC6E),
    innerRim = Color(0x809CC2E8),
    detailStroke = Color(0xFFEBC160),
    specularCore = Color(0xB8C7E2FF),
    accentGem = Color(0xFFFFDF8E),
    recessShadow = Color(0x99000000)
)

private fun DrawScope.drawSculptedPath(
    path: Path,
    brush: Brush,
    palette: PiecePalette,
    outerStroke: Stroke
) {
    // Soft halo contrast border behind the outer stroke for crystal edge separation
    drawPath(
        path = path,
        color = Color(0x55000000),
        style = Stroke(width = outerStroke.width * 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(path = path, brush = brush, style = Fill)
    drawPath(path = path, color = palette.outerContour, style = outerStroke)
}

private fun DrawScope.drawSteppedPedestal(
    s: Float,
    leftFrac: Float,
    rightFrac: Float,
    topYFrac: Float,
    baseBrush: Brush,
    palette: PiecePalette,
    outerStroke: Stroke,
    fineStroke: Stroke
) {
    val pedestal = Path().apply {
        moveTo(s * leftFrac, s * 0.90f)
        lineTo(s * rightFrac, s * 0.90f)
        lineTo(s * (rightFrac - 0.02f), s * 0.83f)
        lineTo(s * (rightFrac - 0.06f), s * topYFrac)
        lineTo(s * (leftFrac + 0.06f), s * topYFrac)
        lineTo(s * (leftFrac + 0.02f), s * 0.83f)
        close()
    }
    drawSculptedPath(pedestal, baseBrush, palette, outerStroke)

    // Crisp horizontal bevel molding across base
    drawLine(
        color = palette.detailStroke,
        start = Offset(s * (leftFrac + 0.03f), s * 0.835f),
        end = Offset(s * (rightFrac - 0.03f), s * 0.835f),
        strokeWidth = fineStroke.width,
        cap = StrokeCap.Round
    )
    // Top rim highlight glint on pedestal
    drawLine(
        color = palette.innerRim,
        start = Offset(s * (leftFrac + 0.07f), s * (topYFrac + 0.022f)),
        end = Offset(s * (leftFrac + (rightFrac - leftFrac) * 0.56f), s * (topYFrac + 0.022f)),
        strokeWidth = fineStroke.width * 0.85f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawPawn(
    s: Float,
    bodyBrush: Brush,
    baseBrush: Brush,
    palette: PiecePalette,
    outerStroke: Stroke,
    fineStroke: Stroke,
    highlightStroke: Stroke
) {
    // Tapered Staunton torso
    val torso = Path().apply {
        moveTo(s * 0.25f, s * 0.79f)
        lineTo(s * 0.75f, s * 0.79f)
        cubicTo(s * 0.70f, s * 0.69f, s * 0.62f, s * 0.63f, s * 0.59f, s * 0.45f)
        lineTo(s * 0.41f, s * 0.45f)
        cubicTo(s * 0.38f, s * 0.63f, s * 0.30f, s * 0.69f, s * 0.25f, s * 0.79f)
        close()
    }
    drawSculptedPath(torso, bodyBrush, palette, outerStroke)

    // Sculpted vertical light crease on torso
    val highlightCurve = Path().apply {
        moveTo(s * 0.44f, s * 0.49f)
        cubicTo(s * 0.42f, s * 0.61f, s * 0.36f, s * 0.68f, s * 0.33f, s * 0.75f)
    }
    drawPath(highlightCurve, palette.innerRim, style = highlightStroke)

    // Stepped pedestal base
    drawSteppedPedestal(s, 0.20f, 0.80f, 0.77f, baseBrush, palette, outerStroke, fineStroke)

    // Turned collar torus
    drawRoundRect(
        brush = baseBrush,
        topLeft = Offset(s * 0.32f, s * 0.395f),
        size = Size(s * 0.36f, s * 0.075f),
        cornerRadius = CornerRadius(s * 0.038f)
    )
    drawRoundRect(
        color = palette.outerContour,
        topLeft = Offset(s * 0.32f, s * 0.395f),
        size = Size(s * 0.36f, s * 0.075f),
        cornerRadius = CornerRadius(s * 0.038f),
        style = outerStroke
    )

    // Spherical Staunton head orb with radial 3D lighting
    val headCenter = Offset(s * 0.50f, s * 0.26f)
    val headRadius = s * 0.148f
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = palette.bodyStops,
            center = Offset(s * 0.43f, s * 0.20f),
            radius = headRadius * 1.55f
        ),
        radius = headRadius,
        center = headCenter
    )
    drawCircle(
        color = palette.outerContour,
        radius = headRadius,
        center = headCenter,
        style = outerStroke
    )
    // Specular pearl glint
    drawCircle(
        color = palette.specularCore,
        radius = s * 0.034f,
        center = Offset(s * 0.44f, s * 0.21f)
    )
}

private fun DrawScope.drawRook(
    s: Float,
    bodyBrush: Brush,
    baseBrush: Brush,
    palette: PiecePalette,
    outerStroke: Stroke,
    fineStroke: Stroke,
    highlightStroke: Stroke
) {
    // Tapered fortress tower shaft
    val tower = Path().apply {
        moveTo(s * 0.25f, s * 0.78f)
        lineTo(s * 0.75f, s * 0.78f)
        lineTo(s * 0.69f, s * 0.71f)
        lineTo(s * 0.66f, s * 0.36f)
        lineTo(s * 0.76f, s * 0.29f)
        lineTo(s * 0.76f, s * 0.13f)
        lineTo(s * 0.62f, s * 0.13f)
        lineTo(s * 0.62f, s * 0.21f)
        lineTo(s * 0.555f, s * 0.21f)
        lineTo(s * 0.555f, s * 0.13f)
        lineTo(s * 0.445f, s * 0.13f)
        lineTo(s * 0.445f, s * 0.21f)
        lineTo(s * 0.38f, s * 0.21f)
        lineTo(s * 0.38f, s * 0.13f)
        lineTo(s * 0.24f, s * 0.13f)
        lineTo(s * 0.24f, s * 0.29f)
        lineTo(s * 0.34f, s * 0.36f)
        lineTo(s * 0.31f, s * 0.71f)
        close()
    }
    drawSculptedPath(tower, bodyBrush, palette, outerStroke)

    // Stepped base
    drawSteppedPedestal(s, 0.18f, 0.82f, 0.76f, baseBrush, palette, outerStroke, fineStroke)

    // Carved turret cornice bands
    drawLine(palette.detailStroke, Offset(s * 0.26f, s * 0.295f), Offset(s * 0.74f, s * 0.295f), strokeWidth = fineStroke.width, cap = StrokeCap.Round)
    drawLine(palette.detailStroke, Offset(s * 0.34f, s * 0.365f), Offset(s * 0.66f, s * 0.365f), strokeWidth = fineStroke.width, cap = StrokeCap.Round)
    drawLine(palette.detailStroke, Offset(s * 0.31f, s * 0.71f), Offset(s * 0.69f, s * 0.71f), strokeWidth = fineStroke.width, cap = StrokeCap.Round)

    // Masonry relief lines + vertical flute highlight
    drawLine(palette.innerRim, Offset(s * 0.39f, s * 0.40f), Offset(s * 0.37f, s * 0.68f), strokeWidth = highlightStroke.width, cap = StrokeCap.Round)
    drawLine(palette.detailStroke.copy(alpha = 0.55f), Offset(s * 0.50f, s * 0.40f), Offset(s * 0.50f, s * 0.68f), strokeWidth = fineStroke.width * 0.7f, cap = StrokeCap.Round)
    drawLine(palette.detailStroke.copy(alpha = 0.55f), Offset(s * 0.60f, s * 0.40f), Offset(s * 0.62f, s * 0.68f), strokeWidth = fineStroke.width * 0.7f, cap = StrokeCap.Round)
}

private fun DrawScope.drawKnight(
    s: Float,
    bodyBrush: Brush,
    baseBrush: Brush,
    palette: PiecePalette,
    outerStroke: Stroke,
    fineStroke: Stroke,
    highlightStroke: Stroke
) {
    // Rear secondary ear silhouette for 3D depth
    val rearEar = Path().apply {
        moveTo(s * 0.47f, s * 0.18f)
        lineTo(s * 0.56f, s * 0.09f)
        lineTo(s * 0.58f, s * 0.20f)
        close()
    }
    drawSculptedPath(rearEar, baseBrush, palette, outerStroke)

    // Master Staunton warhorse head & arched neck
    val horse = Path().apply {
        moveTo(s * 0.24f, s * 0.78f)
        lineTo(s * 0.78f, s * 0.78f)
        // Muscular curved back & flowing mane edge
        cubicTo(s * 0.81f, s * 0.52f, s * 0.76f, s * 0.25f, s * 0.55f, s * 0.16f)
        // Front pointed ear
        lineTo(s * 0.46f, s * 0.085f)
        lineTo(s * 0.42f, s * 0.19f)
        // Forehead & sculpted bridge of nose
        cubicTo(s * 0.31f, s * 0.24f, s * 0.21f, s * 0.35f, s * 0.17f, s * 0.46f)
        // Muzzle & lower lip
        cubicTo(s * 0.15f, s * 0.51f, s * 0.19f, s * 0.56f, s * 0.25f, s * 0.55f)
        lineTo(s * 0.31f, s * 0.51f)
        // Sculpted jawline & throat latch
        cubicTo(s * 0.37f, s * 0.48f, s * 0.44f, s * 0.46f, s * 0.48f, s * 0.49f)
        // Sweeping chest down to pedestal
        cubicTo(s * 0.45f, s * 0.60f, s * 0.31f, s * 0.66f, s * 0.24f, s * 0.78f)
        close()
    }
    drawSculptedPath(horse, bodyBrush, palette, outerStroke)

    // Stepped base pedestal
    drawSteppedPedestal(s, 0.18f, 0.82f, 0.76f, baseBrush, palette, outerStroke, fineStroke)

    // Sculpted mane ridges (layered carved hair curls)
    val maneOuter = Path().apply {
        moveTo(s * 0.56f, s * 0.22f)
        cubicTo(s * 0.69f, s * 0.33f, s * 0.71f, s * 0.55f, s * 0.67f, s * 0.73f)
    }
    drawPath(maneOuter, palette.detailStroke, style = Stroke(width = fineStroke.width * 1.15f, cap = StrokeCap.Round))

    val maneInner = Path().apply {
        moveTo(s * 0.52f, s * 0.27f)
        cubicTo(s * 0.62f, s * 0.39f, s * 0.63f, s * 0.57f, s * 0.58f, s * 0.72f)
    }
    drawPath(maneInner, palette.innerRim, style = highlightStroke)

    // Bridle & cheekbone muscle contour
    val cheek = Path().apply {
        moveTo(s * 0.31f, s * 0.49f)
        cubicTo(s * 0.38f, s * 0.43f, s * 0.44f, s * 0.39f, s * 0.47f, s * 0.34f)
    }
    drawPath(cheek, palette.detailStroke.copy(alpha = 0.75f), style = fineStroke)

    // Brow ridge highlight
    val brow = Path().apply {
        moveTo(s * 0.24f, s * 0.42f)
        cubicTo(s * 0.28f, s * 0.34f, s * 0.34f, s * 0.27f, s * 0.41f, s * 0.23f)
    }
    drawPath(brow, palette.innerRim, style = highlightStroke)

    // Expressive carved eye + bright specular catchlight
    drawCircle(color = palette.detailStroke, radius = s * 0.036f, center = Offset(s * 0.37f, s * 0.31f))
    drawCircle(color = palette.specularCore, radius = s * 0.013f, center = Offset(s * 0.36f, s * 0.30f))

    // Flared nostril detail
    drawCircle(color = palette.detailStroke, radius = s * 0.022f, center = Offset(s * 0.225f, s * 0.475f))
}

private fun DrawScope.drawBishop(
    s: Float,
    bodyBrush: Brush,
    baseBrush: Brush,
    palette: PiecePalette,
    outerStroke: Stroke,
    fineStroke: Stroke,
    highlightStroke: Stroke
) {
    // Tall ecclesiastical mitre silhouette
    val mitre = Path().apply {
        moveTo(s * 0.25f, s * 0.78f)
        lineTo(s * 0.75f, s * 0.78f)
        cubicTo(s * 0.69f, s * 0.71f, s * 0.64f, s * 0.67f, s * 0.62f, s * 0.61f)
        cubicTo(s * 0.73f, s * 0.47f, s * 0.69f, s * 0.28f, s * 0.50f, s * 0.19f)
        cubicTo(s * 0.31f, s * 0.28f, s * 0.27f, s * 0.47f, s * 0.38f, s * 0.61f)
        cubicTo(s * 0.36f, s * 0.67f, s * 0.31f, s * 0.71f, s * 0.25f, s * 0.78f)
        close()
    }
    drawSculptedPath(mitre, bodyBrush, palette, outerStroke)

    // Left-edge specular contour along mitre dome
    val domeRim = Path().apply {
        moveTo(s * 0.46f, s * 0.24f)
        cubicTo(s * 0.34f, s * 0.33f, s * 0.33f, s * 0.48f, s * 0.40f, s * 0.58f)
    }
    drawPath(domeRim, palette.innerRim, style = highlightStroke)

    // Ornate neck collar ring
    drawRoundRect(
        brush = baseBrush,
        topLeft = Offset(s * 0.34f, s * 0.60f),
        size = Size(s * 0.32f, s * 0.06f),
        cornerRadius = CornerRadius(s * 0.03f)
    )
    drawRoundRect(
        color = palette.outerContour,
        topLeft = Offset(s * 0.34f, s * 0.60f),
        size = Size(s * 0.32f, s * 0.06f),
        cornerRadius = CornerRadius(s * 0.03f),
        style = fineStroke
    )

    // Stepped base pedestal
    drawSteppedPedestal(s, 0.19f, 0.81f, 0.76f, baseBrush, palette, outerStroke, fineStroke)

    // Classic diagonal carved mitre cleft + vertical cross accent
    drawLine(
        color = palette.detailStroke,
        start = Offset(s * 0.45f, s * 0.48f),
        end = Offset(s * 0.64f, s * 0.34f),
        strokeWidth = outerStroke.width * 0.95f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = palette.detailStroke,
        start = Offset(s * 0.48f, s * 0.33f),
        end = Offset(s * 0.48f, s * 0.44f),
        strokeWidth = fineStroke.width,
        cap = StrokeCap.Round
    )
    drawLine(
        color = palette.detailStroke,
        start = Offset(s * 0.43f, s * 0.38f),
        end = Offset(s * 0.53f, s * 0.38f),
        strokeWidth = fineStroke.width,
        cap = StrokeCap.Round
    )

    // Crown finial orb with specular highlight
    val orbCenter = Offset(s * 0.50f, s * 0.135f)
    val orbRadius = s * 0.064f
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = palette.bodyStops,
            center = Offset(s * 0.47f, s * 0.115f),
            radius = orbRadius * 1.5f
        ),
        radius = orbRadius,
        center = orbCenter
    )
    drawCircle(color = palette.outerContour, radius = orbRadius, center = orbCenter, style = outerStroke)
    drawCircle(color = palette.specularCore, radius = s * 0.018f, center = Offset(s * 0.48f, s * 0.115f))
}

private fun DrawScope.drawQueen(
    s: Float,
    bodyBrush: Brush,
    baseBrush: Brush,
    palette: PiecePalette,
    outerStroke: Stroke,
    fineStroke: Stroke,
    highlightStroke: Stroke
) {
    // 5-Point Royal Diadem Crown
    val crown = Path().apply {
        moveTo(s * 0.24f, s * 0.78f)
        lineTo(s * 0.76f, s * 0.78f)
        lineTo(s * 0.87f, s * 0.29f)
        lineTo(s * 0.68f, s * 0.52f)
        lineTo(s * 0.67f, s * 0.21f)
        lineTo(s * 0.55f, s * 0.47f)
        lineTo(s * 0.50f, s * 0.18f)
        lineTo(s * 0.45f, s * 0.47f)
        lineTo(s * 0.33f, s * 0.21f)
        lineTo(s * 0.32f, s * 0.52f)
        lineTo(s * 0.13f, s * 0.29f)
        close()
    }
    drawSculptedPath(crown, bodyBrush, palette, outerStroke)

    // Crown flute highlights
    drawLine(palette.innerRim, Offset(s * 0.21f, s * 0.39f), Offset(s * 0.30f, s * 0.68f), strokeWidth = highlightStroke.width, cap = StrokeCap.Round)
    drawLine(palette.innerRim, Offset(s * 0.485f, s * 0.27f), Offset(s * 0.485f, s * 0.66f), strokeWidth = highlightStroke.width, cap = StrokeCap.Round)

    // Carved coronet band with 3 royal jewels
    drawLine(palette.detailStroke, Offset(s * 0.26f, s * 0.69f), Offset(s * 0.74f, s * 0.69f), strokeWidth = fineStroke.width * 1.15f, cap = StrokeCap.Round)
    listOf(0.37f, 0.50f, 0.63f).forEach { xFrac ->
        drawCircle(color = palette.accentGem, radius = s * 0.024f, center = Offset(s * xFrac, s * 0.732f))
        drawCircle(color = palette.detailStroke, radius = s * 0.024f, center = Offset(s * xFrac, s * 0.732f), style = Stroke(width = 0.8f))
    }

    // Stepped royal pedestal
    drawSteppedPedestal(s, 0.18f, 0.82f, 0.76f, baseBrush, palette, outerStroke, fineStroke)

    // 5 Polished Crown Pearl Orbs with individual specular catchlights
    val pearls = listOf(
        Offset(s * 0.125f, s * 0.255f),
        Offset(s * 0.325f, s * 0.18f),
        Offset(s * 0.50f, s * 0.145f),
        Offset(s * 0.675f, s * 0.18f),
        Offset(s * 0.875f, s * 0.255f)
    )
    pearls.forEach { pt ->
        val r = s * 0.048f
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = palette.bodyStops,
                center = Offset(pt.x - r * 0.35f, pt.y - r * 0.35f),
                radius = r * 1.6f
            ),
            radius = r,
            center = pt
        )
        drawCircle(color = palette.outerContour, radius = r, center = pt, style = outerStroke)
        drawCircle(color = palette.specularCore, radius = r * 0.30f, center = Offset(pt.x - r * 0.28f, pt.y - r * 0.28f))
    }
}

private fun DrawScope.drawKing(
    s: Float,
    bodyBrush: Brush,
    baseBrush: Brush,
    palette: PiecePalette,
    outerStroke: Stroke,
    fineStroke: Stroke,
    highlightStroke: Stroke
) {
    // Sculpted Imperial Cross Finial (true closed silhouette, not stick lines)
    val cross = Path().apply {
        moveTo(s * 0.455f, s * 0.065f)
        lineTo(s * 0.545f, s * 0.065f)
        lineTo(s * 0.545f, s * 0.135f)
        lineTo(s * 0.625f, s * 0.135f)
        lineTo(s * 0.625f, s * 0.205f)
        lineTo(s * 0.545f, s * 0.205f)
        lineTo(s * 0.545f, s * 0.295f)
        lineTo(s * 0.455f, s * 0.295f)
        lineTo(s * 0.455f, s * 0.205f)
        lineTo(s * 0.375f, s * 0.205f)
        lineTo(s * 0.375f, s * 0.135f)
        lineTo(s * 0.455f, s * 0.135f)
        close()
    }
    drawSculptedPath(cross, bodyBrush, palette, outerStroke)

    // Imperial Crown Body with sculpted twin arches & central dome
    val crownBody = Path().apply {
        moveTo(s * 0.23f, s * 0.78f)
        lineTo(s * 0.77f, s * 0.78f)
        cubicTo(s * 0.90f, s * 0.53f, s * 0.85f, s * 0.29f, s * 0.64f, s * 0.30f)
        cubicTo(s * 0.57f, s * 0.305f, s * 0.54f, s * 0.34f, s * 0.50f, s * 0.355f)
        cubicTo(s * 0.46f, s * 0.34f, s * 0.43f, s * 0.305f, s * 0.36f, s * 0.30f)
        cubicTo(s * 0.15f, s * 0.29f, s * 0.10f, s * 0.53f, s * 0.23f, s * 0.78f)
        close()
    }
    drawSculptedPath(crownBody, bodyBrush, palette, outerStroke)

    // Central imperial crown crest & sculpted arches
    val leftArch = Path().apply {
        moveTo(s * 0.34f, s * 0.35f)
        cubicTo(s * 0.21f, s * 0.38f, s * 0.21f, s * 0.56f, s * 0.29f, s * 0.69f)
    }
    drawPath(leftArch, palette.innerRim, style = highlightStroke)

    val centerRib = Path().apply {
        moveTo(s * 0.50f, s * 0.355f)
        lineTo(s * 0.50f, s * 0.70f)
    }
    drawPath(centerRib, palette.detailStroke, style = Stroke(width = fineStroke.width * 1.15f, cap = StrokeCap.Round))

    // Crown headband + imperial central jewel
    drawLine(palette.detailStroke, Offset(s * 0.25f, s * 0.70f), Offset(s * 0.75f, s * 0.70f), strokeWidth = fineStroke.width * 1.15f, cap = StrokeCap.Round)
    drawCircle(color = palette.accentGem, radius = s * 0.030f, center = Offset(s * 0.50f, s * 0.735f))
    drawCircle(color = palette.detailStroke, radius = s * 0.030f, center = Offset(s * 0.50f, s * 0.735f), style = Stroke(width = 0.9f))

    // Double-stepped Imperial Pedestal
    drawSteppedPedestal(s, 0.17f, 0.83f, 0.76f, baseBrush, palette, outerStroke, fineStroke)
}
