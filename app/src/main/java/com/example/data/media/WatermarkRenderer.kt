package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.GeoInfoMetadata
import com.example.data.model.LocationSnapshot
import com.example.data.model.PhotoRecord
import com.example.data.model.WatermarkConfig
import com.example.data.model.WatermarkPosition
import com.example.data.model.buildGeoInfoMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Renders PINORA's signature GeoInfoOverlay onto exported JPEG photographs
 * using exact final-image dimensions so proportions, frosted translucency,
 * Solar Yellow border, and 100% opaque typography match live preview across
 * portrait, landscape, square, and small images.
 */
object WatermarkRenderer {

    suspend fun renderToFile(
        context: Context,
        sourceFile: File,
        outputFile: File,
        config: WatermarkConfig,
        location: LocationSnapshot?,
        capturedAtMillis: Long,
        timeZoneId: String,
        qualityPercent: Int = 92
    ): Boolean = withContext(Dispatchers.IO) {
        val base = ExifHelper.decodeOrientedBitmap(sourceFile, maxDimensionPx = 2560) ?: return@withContext false
        val mutable = base.copy(Bitmap.Config.ARGB_8888, true)
        if (mutable != base) base.recycle()

        val metadata = buildGeoInfoMetadata(
            config = config,
            locationName = location?.locationName,
            city = location?.city,
            state = location?.state,
            country = location?.country,
            latitude = location?.latitude,
            longitude = location?.longitude,
            altitudeMeters = location?.altitudeMeters,
            accuracyMeters = location?.accuracyMeters,
            capturedAtMillis = capturedAtMillis,
            timeZoneId = timeZoneId
        )

        if (!metadata.isEmpty) {
            drawGeoInfoOverlayOnBitmap(
                context = context,
                bitmap = mutable,
                metadata = metadata,
                config = config
            )
        }

        outputFile.parentFile?.mkdirs()
        val saved = runCatching {
            FileOutputStream(outputFile).use { out ->
                mutable.compress(Bitmap.CompressFormat.JPEG, qualityPercent.coerceIn(60, 100), out)
            }
        }.getOrDefault(false)
        mutable.recycle()

        if (saved) {
            ExifHelper.writeMetadata(outputFile, location, capturedAtMillis, timeZoneId)
        }
        saved
    }

    suspend fun renderForRecord(
        context: Context,
        record: PhotoRecord,
        outputFile: File,
        config: WatermarkConfig,
        qualityPercent: Int = 92
    ): Boolean {
        val snapshot = if (record.latitude != null && record.longitude != null) {
            LocationSnapshot(
                latitude = record.latitude,
                longitude = record.longitude,
                altitudeMeters = record.altitudeMeters,
                accuracyMeters = record.accuracyMeters,
                timestampMillis = record.capturedAtMillis,
                timeZoneId = record.timeZoneId,
                locationName = record.locationName,
                city = record.city,
                state = record.state,
                country = record.country
            )
        } else null
        return renderToFile(
            context = context,
            sourceFile = File(record.originalPath),
            outputFile = outputFile,
            config = config,
            location = snapshot,
            capturedAtMillis = record.capturedAtMillis,
            timeZoneId = record.timeZoneId,
            qualityPercent = qualityPercent
        )
    }

    private fun drawGeoInfoOverlayOnBitmap(
        context: Context,
        bitmap: Bitmap,
        metadata: GeoInfoMetadata,
        config: WatermarkConfig
    ) {
        val canvas = Canvas(bitmap)
        val imgW = bitmap.width.toFloat()
        val imgH = bitmap.height.toFloat()
        val minDim = min(imgW, imgH)
        val isLandscape = imgW > imgH * 1.18f
        val isSmall = minDim < 600f

        // Proportional unit scaled cleanly to final image dimensions
        val unit = (minDim / 390f).coerceIn(0.65f, 6.0f)

        val displayFont = runCatching {
            ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD
        val bodyFont = runCatching {
            ResourcesCompat.getFont(context, R.font.inter)
        }.getOrNull() ?: Typeface.SANS_SERIF
        val monoFont = runCatching {
            ResourcesCompat.getFont(context, R.font.jetbrains_mono)
        }.getOrNull() ?: Typeface.MONOSPACE

        val textScale = if (isSmall) 0.90f else 1.0f
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColorHex.toInt() // 100% opacity
            textSize = config.textSizeSp * 1.24f * unit * textScale
            typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val regionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.secondaryTextColorHex.toInt() // 100% opacity
            textSize = config.textSizeSp * 0.88f * unit * textScale
            typeface = Typeface.create(bodyFont, Typeface.NORMAL)
        }
        val coordPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.textColorHex.toInt() // 100% opacity
            textSize = config.textSizeSp * 0.80f * unit * textScale
            typeface = monoFont
            letterSpacing = 0.04f
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.secondaryTextColorHex.toInt() // 100% opacity
            textSize = config.textSizeSp * 0.76f * unit * textScale
            typeface = monoFont
        }
        val sepTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(config.borderColorHex.toInt(), 0.55f)
            textSize = metaPaint.textSize
            typeface = monoFont
        }

        val accentColor = config.borderColorHex.toInt()
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor // 100% opacity
            style = Paint.Style.FILL
        }
        val accentStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor // 100% opacity
            style = Paint.Style.STROKE
            strokeWidth = (1.5f * unit).coerceAtLeast(1.2f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val widthFraction = config.panelWidthFraction.coerceIn(0.75f, 0.96f)
        val panelW = imgW * widthFraction
        val padH = config.paddingHorizontalDp * unit * (if (isSmall) 0.82f else 1f)
        val padV = config.paddingVerticalDp * unit * (if (isSmall) 0.82f else 1f)
        val rowGap = (if (isLandscape) 6f else 8f) * unit
        val iconSize = 13.5f * unit * textScale
        val pinSize = 15.5f * unit * textScale
        val edgeMargin = 14f * unit

        val innerW = panelW - padH * 2f

        // Measure dynamic panel height accurately so zero text is ever clipped
        val panelH = if (isLandscape) {
            val leftW = if (metadata.hasLocationHeader) innerW * 0.43f else 0f
            val rightW = if (metadata.hasLocationHeader) innerW * 0.52f else innerW
            val leftH = measureLocationBlockHeight(metadata, leftW - pinSize - 7f * unit, titlePaint, regionPaint, unit)
            val rightH = measureDetailsBlockHeight(metadata, rightW, coordPaint, metaPaint, iconSize, rowGap, unit)
            padV * 2f + max(leftH, rightH)
        } else {
            var h = padV * 2f
            if (metadata.hasLocationHeader) {
                h += measureLocationBlockHeight(metadata, innerW - pinSize - 7f * unit, titlePaint, regionPaint, unit)
                if (metadata.hasCoordinates || metadata.hasCaptureInfo || !metadata.accuracyLabel.isNullOrBlank()) {
                    h += rowGap * 1.6f
                }
            }
            h += measureDetailsBlockHeight(metadata, innerW, coordPaint, metaPaint, iconSize, rowGap, unit)
            h
        }

        val left = when (config.position) {
            WatermarkPosition.BOTTOM_LEFT, WatermarkPosition.TOP_LEFT -> ((imgW - panelW) / 2f).coerceAtLeast(edgeMargin)
            WatermarkPosition.BOTTOM_RIGHT, WatermarkPosition.TOP_RIGHT -> (imgW - panelW - ((imgW - panelW) / 2f)).coerceAtLeast(edgeMargin)
            WatermarkPosition.BOTTOM_CENTER -> (imgW - panelW) / 2f
        }
        val top = when (config.position) {
            WatermarkPosition.TOP_LEFT, WatermarkPosition.TOP_RIGHT -> edgeMargin
            else -> (imgH - edgeMargin - panelH).coerceAtLeast(edgeMargin)
        }
        val rect = RectF(left, top, left + panelW, top + panelH)
        val radius = config.cornerRadiusDp * unit

        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }

        // 1. Subtle frosted glass blur of the image pixels directly under the panel
        canvas.save()
        canvas.clipPath(clipPath)
        drawBlurredSlice(bitmap, canvas, rect)

        // 2. Deep Midnight (#0B0F17) background at 60% opacity ONLY (gradient sheen for glass depth)
        val bgAlpha = (config.backgroundOpacity.coerceIn(0.15f, 0.95f) * 255f).roundToInt()
        val topAlpha = (bgAlpha + 18).coerceAtMost(245)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.left, rect.bottom,
                Color.argb(topAlpha, 21, 30, 46),
                Color.argb(bgAlpha, 11, 15, 23),
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        canvas.drawRect(rect, bgPaint)

        // 3. Draw crisp 100%-opaque content
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(accentColor, 0.24f)
            strokeWidth = (0.85f * unit).coerceAtLeast(1f)
        }

        if (isLandscape) {
            val contentTop = top + padV
            val leftColW = if (metadata.hasLocationHeader) innerW * 0.43f else 0f
            val dividerX = left + padH + leftColW + innerW * 0.025f
            val rightX = if (metadata.hasLocationHeader) dividerX + innerW * 0.025f else left + padH
            val rightW = if (metadata.hasLocationHeader) left + panelW - padH - rightX else innerW

            if (metadata.hasLocationHeader) {
                val locH = measureLocationBlockHeight(metadata, leftColW - pinSize - 7f * unit, titlePaint, regionPaint, unit)
                val locY = contentTop + ((panelH - padV * 2f) - locH) / 2f
                drawLocationBlock(
                    canvas = canvas,
                    metadata = metadata,
                    x = left + padH,
                    y = locY,
                    maxTextW = leftColW - pinSize - 7f * unit,
                    pinSize = pinSize,
                    unit = unit,
                    titlePaint = titlePaint,
                    regionPaint = regionPaint,
                    accentPaint = accentPaint
                )
                if (metadata.hasCoordinates || metadata.hasCaptureInfo || !metadata.accuracyLabel.isNullOrBlank()) {
                    canvas.drawLine(dividerX, contentTop + 2f * unit, dividerX, top + panelH - padV - 2f * unit, dividerPaint)
                }
            }

            val detH = measureDetailsBlockHeight(metadata, rightW, coordPaint, metaPaint, iconSize, rowGap, unit)
            val detY = contentTop + ((panelH - padV * 2f) - detH) / 2f
            drawDetailsBlock(
                canvas = canvas,
                metadata = metadata,
                x = rightX,
                y = detY,
                maxW = rightW,
                iconSize = iconSize,
                rowGap = rowGap,
                unit = unit,
                coordPaint = coordPaint,
                metaPaint = metaPaint,
                sepTextPaint = sepTextPaint,
                accentPaint = accentPaint,
                accentStrokePaint = accentStrokePaint
            )
        } else {
            var cursorY = top + padV
            if (metadata.hasLocationHeader) {
                cursorY += drawLocationBlock(
                    canvas = canvas,
                    metadata = metadata,
                    x = left + padH,
                    y = cursorY,
                    maxTextW = innerW - pinSize - 7f * unit,
                    pinSize = pinSize,
                    unit = unit,
                    titlePaint = titlePaint,
                    regionPaint = regionPaint,
                    accentPaint = accentPaint
                )
                if (metadata.hasCoordinates || metadata.hasCaptureInfo || !metadata.accuracyLabel.isNullOrBlank()) {
                    cursorY += rowGap * 0.8f
                    canvas.drawLine(left + padH, cursorY, left + panelW - padH, cursorY, dividerPaint)
                    cursorY += rowGap * 0.8f
                }
            }
            drawDetailsBlock(
                canvas = canvas,
                metadata = metadata,
                x = left + padH,
                y = cursorY,
                maxW = innerW,
                iconSize = iconSize,
                rowGap = rowGap,
                unit = unit,
                coordPaint = coordPaint,
                metaPaint = metaPaint,
                sepTextPaint = sepTextPaint,
                accentPaint = accentPaint,
                accentStrokePaint = accentStrokePaint
            )
        }

        canvas.restore()

        // 4. Crisp 100%-opaque Solar Yellow (#FACC15) rounded border outside the clip
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = (config.borderThicknessDp.coerceIn(0.5f, 3.0f) * unit).coerceAtLeast(1.5f)
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)
    }

    private fun drawBlurredSlice(source: Bitmap, canvas: Canvas, dest: RectF) {
        val srcRect = Rect(
            dest.left.toInt().coerceIn(0, source.width - 1),
            dest.top.toInt().coerceIn(0, source.height - 1),
            dest.right.toInt().coerceIn(1, source.width),
            dest.bottom.toInt().coerceIn(1, source.height)
        )
        if (srcRect.width() < 4 || srcRect.height() < 4) return
        val downscale = 12
        val tinyW = (srcRect.width() / downscale).coerceAtLeast(6)
        val tinyH = (srcRect.height() / downscale).coerceAtLeast(4)
        runCatching {
            val crop = Bitmap.createBitmap(source, srcRect.left, srcRect.top, srcRect.width(), srcRect.height())
            val tiny = Bitmap.createScaledBitmap(crop, tinyW, tinyH, true)
            if (crop != tiny) crop.recycle()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(tiny, null, dest, paint)
            tiny.recycle()
        }
    }

    private fun measureLocationBlockHeight(
        metadata: GeoInfoMetadata,
        maxTextW: Float,
        titlePaint: TextPaint,
        regionPaint: TextPaint,
        unit: Float
    ): Float {
        var h = 0f
        if (!metadata.primaryLocation.isNullOrBlank()) {
            h += titlePaint.textSize * 1.18f
        }
        if (!metadata.secondaryRegion.isNullOrBlank()) {
            h += 2f * unit + regionPaint.textSize * 1.2f
        }
        return h
    }

    private fun drawLocationBlock(
        canvas: Canvas,
        metadata: GeoInfoMetadata,
        x: Float,
        y: Float,
        maxTextW: Float,
        pinSize: Float,
        unit: Float,
        titlePaint: TextPaint,
        regionPaint: TextPaint,
        accentPaint: Paint
    ): Float {
        drawPinIcon(canvas, x, y + 1.5f * unit, pinSize, accentPaint)
        val textX = x + pinSize + 7f * unit
        var cursorY = y
        val safeW = maxTextW.coerceAtLeast(40f)

        metadata.primaryLocation?.let { title ->
            val clipped = TextUtils.ellipsize(title, titlePaint, safeW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(clipped, textX, cursorY + titlePaint.textSize * 0.9f, titlePaint)
            cursorY += titlePaint.textSize * 1.18f
        }
        metadata.secondaryRegion?.let { region ->
            cursorY += 2f * unit
            val clipped = TextUtils.ellipsize(region, regionPaint, safeW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(clipped, textX, cursorY + regionPaint.textSize * 0.9f, regionPaint)
            cursorY += regionPaint.textSize * 1.2f
        }
        return cursorY - y
    }

    private fun measureDetailsBlockHeight(
        metadata: GeoInfoMetadata,
        maxW: Float,
        coordPaint: TextPaint,
        metaPaint: TextPaint,
        iconSize: Float,
        rowGap: Float,
        unit: Float
    ): Float {
        var h = 0f
        if (metadata.hasCoordinates) {
            val latW = coordPaint.measureText(metadata.latitudeLabel!!)
            val lonW = coordPaint.measureText(metadata.longitudeLabel!!)
            val gapW = 16f * unit
            h += if (latW + lonW + gapW <= maxW) {
                coordPaint.textSize * 1.15f
            } else {
                coordPaint.textSize * 2.35f + 2f * unit
            }
        }
        if (metadata.hasCaptureInfo) {
            if (h > 0f) h += rowGap
            val rowW = estimateCaptureRowWidth(metadata, metaPaint, iconSize, unit)
            h += if (rowW <= maxW) metaPaint.textSize * 1.2f else metaPaint.textSize * 2.4f + 3f * unit
        }
        if (!metadata.accuracyLabel.isNullOrBlank()) {
            if (h > 0f) h += rowGap * 0.85f
            h += metaPaint.textSize * 1.2f
        }
        return h
    }

    private fun estimateCaptureRowWidth(
        metadata: GeoInfoMetadata,
        metaPaint: TextPaint,
        iconSize: Float,
        unit: Float
    ): Float {
        var w = 0f
        metadata.dateLabel?.let { w += iconSize + 4f * unit + metaPaint.measureText(it) }
        if (metadata.dateLabel != null && metadata.timeLabel != null) w += 18f * unit
        metadata.timeLabel?.let { w += iconSize + 4f * unit + metaPaint.measureText(it) }
        if (metadata.altitudeLabel != null) {
            w += 14f * unit + iconSize + 4f * unit + metaPaint.measureText(metadata.altitudeLabel)
        }
        return w
    }

    private fun drawDetailsBlock(
        canvas: Canvas,
        metadata: GeoInfoMetadata,
        x: Float,
        y: Float,
        maxW: Float,
        iconSize: Float,
        rowGap: Float,
        unit: Float,
        coordPaint: TextPaint,
        metaPaint: TextPaint,
        sepTextPaint: TextPaint,
        accentPaint: Paint,
        accentStrokePaint: Paint
    ) {
        var cursorY = y

        // Coordinates row (auto-wraps cleanly on narrow portrait or small photos)
        if (metadata.hasCoordinates) {
            val lat = metadata.latitudeLabel!!
            val lon = metadata.longitudeLabel!!
            val latW = coordPaint.measureText(lat)
            val lonW = coordPaint.measureText(lon)
            val gapW = 16f * unit
            if (latW + lonW + gapW <= maxW) {
                canvas.drawText(lat, x, cursorY + coordPaint.textSize * 0.9f, coordPaint)
                canvas.drawText(lon, x + latW + gapW, cursorY + coordPaint.textSize * 0.9f, coordPaint)
                cursorY += coordPaint.textSize * 1.15f
            } else {
                canvas.drawText(TextUtils.ellipsize(lat, coordPaint, maxW, TextUtils.TruncateAt.END).toString(), x, cursorY + coordPaint.textSize * 0.9f, coordPaint)
                cursorY += coordPaint.textSize * 1.18f + 2f * unit
                canvas.drawText(TextUtils.ellipsize(lon, coordPaint, maxW, TextUtils.TruncateAt.END).toString(), x, cursorY + coordPaint.textSize * 0.9f, coordPaint)
                cursorY += coordPaint.textSize * 1.18f
            }
        }

        // Capture info row: Date | Time   Altitude
        if (metadata.hasCaptureInfo) {
            if (cursorY > y) cursorY += rowGap
            var cursorX = x
            val rowH = metaPaint.textSize * 1.2f
            val baseLine = cursorY + metaPaint.textSize * 0.9f
            val iconTop = cursorY + (rowH - iconSize) / 2f

            metadata.dateLabel?.let { d ->
                drawCalendarIcon(canvas, cursorX, iconTop, iconSize, accentStrokePaint)
                cursorX += iconSize + 4.5f * unit
                canvas.drawText(d, cursorX, baseLine, metaPaint)
                cursorX += metaPaint.measureText(d)
            }
            if (metadata.dateLabel != null && metadata.timeLabel != null) {
                cursorX += 8f * unit
                canvas.drawText("|", cursorX, baseLine, sepTextPaint)
                cursorX += sepTextPaint.measureText("|") + 8f * unit
            }
            metadata.timeLabel?.let { t ->
                drawClockIcon(canvas, cursorX, iconTop, iconSize, accentStrokePaint)
                cursorX += iconSize + 4.5f * unit
                canvas.drawText(t, cursorX, baseLine, metaPaint)
                cursorX += metaPaint.measureText(t)
            }
            metadata.altitudeLabel?.let { alt ->
                val altNeeded = iconSize + 4.5f * unit + metaPaint.measureText(alt)
                if (cursorX + 12f * unit + altNeeded <= x + maxW) {
                    cursorX += 12f * unit
                    drawMountainIcon(canvas, cursorX, iconTop, iconSize, accentPaint)
                    cursorX += iconSize + 4.5f * unit
                    canvas.drawText(alt, cursorX, baseLine, metaPaint)
                } else {
                    cursorY += rowH + 3f * unit
                    val wrappedBase = cursorY + metaPaint.textSize * 0.9f
                    val wrappedIconTop = cursorY + (rowH - iconSize) / 2f
                    drawMountainIcon(canvas, x, wrappedIconTop, iconSize, accentPaint)
                    canvas.drawText(alt, x + iconSize + 4.5f * unit, wrappedBase, metaPaint)
                }
            }
            cursorY += rowH
        }

        // Optional GPS accuracy row
        metadata.accuracyLabel?.let { acc ->
            if (cursorY > y) cursorY += rowGap * 0.85f
            val rowH = metaPaint.textSize * 1.2f
            val iconTop = cursorY + (rowH - iconSize) / 2f
            drawGpsIcon(canvas, x, iconTop, iconSize, accentStrokePaint, accentPaint)
            canvas.drawText(
                TextUtils.ellipsize(acc, metaPaint, (maxW - iconSize - 5f * unit).coerceAtLeast(30f), TextUtils.TruncateAt.END).toString(),
                x + iconSize + 5f * unit,
                cursorY + metaPaint.textSize * 0.9f,
                metaPaint
            )
        }
    }

    private fun drawPinIcon(canvas: Canvas, x: Float, y: Float, size: Float, fillPaint: Paint) {
        val cx = x + size * 0.5f
        val r = size * 0.34f
        val path = Path().apply {
            addCircle(cx, y + r + size * 0.04f, r, Path.Direction.CW)
            moveTo(cx - r * 0.85f, y + r * 1.55f)
            lineTo(cx, y + size * 0.98f)
            lineTo(cx + r * 0.85f, y + r * 1.55f)
            close()
        }
        canvas.drawPath(path, fillPaint)
        val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 11, 15, 23)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, y + r + size * 0.04f, r * 0.38f, holePaint)
    }

    private fun drawCalendarIcon(canvas: Canvas, x: Float, y: Float, size: Float, stroke: Paint) {
        val rect = RectF(x + size * 0.1f, y + size * 0.2f, x + size * 0.9f, y + size * 0.9f)
        canvas.drawRoundRect(rect, size * 0.12f, size * 0.12f, stroke)
        canvas.drawLine(x + size * 0.1f, y + size * 0.45f, x + size * 0.9f, y + size * 0.45f, stroke)
        canvas.drawLine(x + size * 0.32f, y + size * 0.08f, x + size * 0.32f, y + size * 0.26f, stroke)
        canvas.drawLine(x + size * 0.68f, y + size * 0.08f, x + size * 0.68f, y + size * 0.26f, stroke)
    }

    private fun drawClockIcon(canvas: Canvas, x: Float, y: Float, size: Float, stroke: Paint) {
        val cx = x + size * 0.5f
        val cy = y + size * 0.5f
        canvas.drawCircle(cx, cy, size * 0.40f, stroke)
        canvas.drawLine(cx, cy, cx, cy - size * 0.22f, stroke)
        canvas.drawLine(cx, cy, cx + size * 0.18f, cy + size * 0.08f, stroke)
    }

    private fun drawMountainIcon(canvas: Canvas, x: Float, y: Float, size: Float, fill: Paint) {
        val path = Path().apply {
            moveTo(x + size * 0.05f, y + size * 0.85f)
            lineTo(x + size * 0.38f, y + size * 0.22f)
            lineTo(x + size * 0.60f, y + size * 0.62f)
            lineTo(x + size * 0.75f, y + size * 0.40f)
            lineTo(x + size * 0.95f, y + size * 0.85f)
            close()
        }
        canvas.drawPath(path, fill)
    }

    private fun drawGpsIcon(canvas: Canvas, x: Float, y: Float, size: Float, stroke: Paint, fill: Paint) {
        val cx = x + size * 0.5f
        val cy = y + size * 0.5f
        canvas.drawCircle(cx, cy, size * 0.28f, stroke)
        canvas.drawCircle(cx, cy, size * 0.10f, fill)
        canvas.drawLine(cx, y + size * 0.04f, cx, y + size * 0.20f, stroke)
        canvas.drawLine(cx, y + size * 0.80f, cx, y + size * 0.96f, stroke)
        canvas.drawLine(x + size * 0.04f, cy, x + size * 0.20f, cy, stroke)
        canvas.drawLine(x + size * 0.80f, cy, x + size * 0.96f, cy, stroke)
    }

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val a = (Color.alpha(color) * factor).roundToInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }
}
