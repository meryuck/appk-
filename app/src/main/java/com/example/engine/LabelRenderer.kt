package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import com.example.R
import com.example.domain.CompanyContactInfo
import com.example.domain.LabelData
import com.example.domain.LabelFieldKey
import com.example.domain.LabelFontFamily
import com.example.domain.LabelLayoutConfig
import com.example.domain.LabelStylePreset
import com.example.domain.LabelTextAlign
import com.example.domain.LabelType

/**
 * Unified single-source-of-truth rendering engine for AMEX labels.
 * Used identically by Compose Live Preview, Visual Designer, PdfDocument export, and Android Print Framework.
 */
object LabelRenderer {

    const val PT_PER_MM = 72f / 25.4f

    private val colorNavy = Color.rgb(11, 37, 69)        // #0B2545
    private val colorSteel = Color.rgb(2, 132, 199)      // #0284C7
    private val colorIndigo = Color.rgb(67, 56, 202)     // #4338CA
    private val colorInk = Color.rgb(15, 23, 42)         // #0F172A
    private val colorMuted = Color.rgb(71, 85, 105)      // #475569
    private val colorPass = Color.rgb(5, 150, 105)       // #059669
    private val colorPassBg = Color.rgb(236, 253, 245)   // #ECFDF5
    private val colorFail = Color.rgb(220, 38, 38)       // #DC2626
    private val colorFailBg = Color.rgb(254, 242, 242)   // #FEF2F2
    private val colorBorder = Color.rgb(148, 163, 184)   // #94A3B8

    fun loadLogoBitmap(context: Context, customLogoUri: String?): Bitmap? {
        if (!customLogoUri.isNullOrBlank()) {
            try {
                val uri = Uri.parse(customLogoUri)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val decoded = BitmapFactory.decodeStream(stream)
                    if (decoded != null) return decoded
                }
            } catch (_: Exception) {
                // Fall back to original AMEX logo extracted from user's label
            }
        }
        return try {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_amex_logo_clean)
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveTypeface(family: LabelFontFamily, bold: Boolean): Typeface {
        val base = when (family) {
            LabelFontFamily.SANS -> Typeface.SANS_SERIF
            LabelFontFamily.MONO -> Typeface.MONOSPACE
            LabelFontFamily.SERIF -> Typeface.SERIF
        }
        return Typeface.create(base, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    /**
     * Draws a single label into [bounds] on [canvas] using the selected [LabelStylePreset].
     */
    fun drawLabel(
        canvas: Canvas,
        bounds: RectF,
        label: LabelData,
        logoBitmap: Bitmap?,
        contact: CompanyContactInfo = CompanyContactInfo(),
        showGuideOutline: Boolean = false
    ) {
        when (label.layout.stylePreset) {
            LabelStylePreset.AMEX_CLASSIC ->
                drawAmexClassicLabel(canvas, bounds, label, logoBitmap, contact, showGuideOutline)
            LabelStylePreset.MODERN_METROLOGY ->
                drawModernMetrologyLabel(canvas, bounds, label, logoBitmap, showGuideOutline)
        }
    }

    /**
     * Faithfully reproduces the user's real AMEX Engineering label:
     * - Pure white rounded-corner card with thick crisp black border
     * - Top row: original AMEX Engineering logo | vertical black divider | bold SITE WEB, TEL, EMAIL
     * - Bottom section: full-width crisp rows with dotted baseline leaders and printed values (or blank dots)
     */
    private fun drawAmexClassicLabel(
        canvas: Canvas,
        bounds: RectF,
        label: LabelData,
        logoBitmap: Bitmap?,
        contact: CompanyContactInfo,
        showGuideOutline: Boolean
    ) {
        val layout = label.layout
        val pxPerMm = bounds.width() / layout.widthMm.coerceAtLeast(10f)
        val pxPerPt = pxPerMm / PT_PER_MM

        val cornerPx = (layout.cornerRadiusMm * pxPerMm).coerceAtMost(bounds.height() * 0.42f)
        val strokePx = (layout.borderWidthMm * pxPerMm).coerceAtLeast(1.0f)

        canvas.save()
        // Clip cleanly to the outer rounded rectangle
        val bgPath = android.graphics.Path().apply {
            addRoundRect(bounds, cornerPx, cornerPx, android.graphics.Path.Direction.CW)
        }
        canvas.clipPath(bgPath)

        // Pure crisp white background
        canvas.drawColor(Color.WHITE)

        // Optional user accent stripe if explicitly toggled on
        if (layout.showAccentBar) {
            val accentColor = if (!label.isPass) colorFail else if (label.type == LabelType.CALIBRATION) colorSteel else colorIndigo
            val stripeW = 1.4f * pxPerMm
            val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
            canvas.drawRect(bounds.left, bounds.top, bounds.left + stripeW, bounds.bottom, stripePaint)
        }

        val leftPad = layout.marginLeftMm * pxPerMm + if (layout.showAccentBar) 1.2f * pxPerMm else 0f
        val rightPad = layout.marginRightMm * pxPerMm
        val topPad = layout.marginTopMm * pxPerMm
        val bottomPad = layout.marginBottomMm * pxPerMm

        val innerLeft = bounds.left + leftPad
        val innerRight = bounds.right - rightPad
        val innerTop = bounds.top + topPad
        val innerBottom = bounds.bottom - bottomPad
        val innerW = (innerRight - innerLeft).coerceAtLeast(1f)
        val innerH = (innerBottom - innerTop).coerceAtLeast(1f)

        // Split proportionally matching the uploaded 990x450 AMEX label:
        // Top header ~46% height, bottom dotted lines ~54% height
        val headerBottom = innerTop + innerH * 0.455f
        val headerH = (headerBottom - innerTop).coerceAtLeast(1f)
        val dividerX = innerLeft + innerW * 0.315f

        // 1. Top-Left: Original AMEX Engineering Logo
        if (layout.showLogo && logoBitmap != null) {
            val boxRight = if (layout.showContactBlock) dividerX - 1.4f * pxPerMm else innerRight
            val maxLogoW = (boxRight - innerLeft).coerceAtLeast(4f)
            val maxLogoH = (headerH * 0.94f).coerceAtLeast(4f)
            val userScale = (layout.logoSizeMm / 14.0f).coerceIn(0.45f, 1.45f)
            val targetH = (maxLogoH * userScale).coerceAtMost(maxLogoH)

            val ratio = logoBitmap.width.toFloat() / logoBitmap.height.coerceAtLeast(1).toFloat()
            var drawW = targetH * ratio
            var drawH = targetH
            if (drawW > maxLogoW) {
                drawW = maxLogoW
                drawH = maxLogoW / ratio
            }

            val baseLeft = innerLeft + (maxLogoW - drawW) * (0.35f + layout.logoPosXFraction).coerceIn(0f, 1f)
            val baseTop = innerTop + (headerH - drawH) * (0.45f + layout.logoPosYFraction).coerceIn(0f, 1f)
            val dst = RectF(baseLeft, baseTop, baseLeft + drawW, baseTop + drawH)
            val src = Rect(0, 0, logoBitmap.width, logoBitmap.height)
            val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            canvas.drawBitmap(logoBitmap, src, dst, bmpPaint)
        }

        // 2. Vertical black divider + bold Contact Block (SITE WEB / TEL / EMAIL)
        if (layout.showContactBlock) {
            val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = (0.28f * pxPerMm).coerceAtLeast(0.8f)
            }
            val divTop = innerTop + headerH * 0.04f
            val divBot = innerTop + headerH * 0.96f
            canvas.drawLine(dividerX, divTop, dividerX, divBot, divPaint)

            val contactLeft = dividerX + 1.8f * pxPerMm
            val contactRight = innerRight
            val contactAvailW = (contactRight - contactLeft).coerceAtLeast(4f)

            val contactLines = buildList {
                if (contact.website.isNotBlank()) add("SITE WEB : ${contact.website.trim()}")
                if (contact.phone.isNotBlank()) add("TEL : ${contact.phone.trim()}")
                if (contact.email.isNotBlank()) add("EMAIL : ${contact.email.trim()}")
            }

            if (contactLines.isNotEmpty()) {
                // Fit font size dynamically so longest contact line never clips on any label width
                var contactSizePx = (headerH * 0.255f).coerceAtLeast(2.5f)
                val contactPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    typeface = resolveTypeface(layout.fontFamily, true)
                    textSize = contactSizePx
                }
                val maxLineW = contactLines.maxOf { contactPaint.measureText(it) }
                if (maxLineW > contactAvailW && maxLineW > 0f) {
                    contactSizePx = (contactSizePx * (contactAvailW / maxLineW)).coerceAtLeast(2.2f)
                    contactPaint.textSize = contactSizePx
                }

                val stepY = headerH / contactLines.size.toFloat()
                contactLines.forEachIndexed { idx, line ->
                    val centerY = innerTop + stepY * (idx + 0.52f)
                    val baseline = centerY - (contactPaint.descent() + contactPaint.ascent()) / 2f
                    canvas.drawText(line, contactLeft, baseline, contactPaint)
                }
            }
        }

        // 3. Bottom section: full-width rows with dotted baseline leaders
        val fieldsTop = (if (layout.showLogo || layout.showContactBlock) headerBottom + 0.8f * pxPerMm else innerTop) +
            layout.textBlockOffsetYFraction * innerH
        val fieldsLeft = innerLeft + 0.8f * pxPerMm + layout.textBlockOffsetXFraction * innerW
        val fieldsRight = innerRight - 0.6f * pxPerMm + layout.textBlockOffsetXFraction * innerW
        val fieldsH = (innerBottom - fieldsTop).coerceAtLeast(4f)
        val fieldsW = (fieldsRight - fieldsLeft).coerceAtLeast(10f)

        val visibleFields = layout.fields.filter { it.visible }.sortedBy { it.order }
        if (visibleFields.isNotEmpty()) {
            val rowCount = visibleFields.size
            val rowH = fieldsH / rowCount.toFloat()
            val desiredPx = (layout.baseFontSizePt * pxPerPt).coerceAtLeast(2.4f)
            val maxFitPx = (rowH * 0.72f).coerceAtLeast(2.2f)
            val effectiveBasePx = desiredPx.coerceAtMost(maxFitPx)

            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = (0.18f * pxPerMm).coerceAtLeast(0.55f)
                strokeCap = Paint.Cap.ROUND
                val dash = (0.08f * pxPerMm).coerceAtLeast(0.4f)
                val gap = (0.68f * pxPerMm).coerceAtLeast(1.6f)
                pathEffect = DashPathEffect(floatArrayOf(dash, gap), 0f)
            }

            visibleFields.forEachIndexed { idx, field ->
                val fTop = fieldsTop + idx * rowH + field.offsetYFraction * innerH
                val rowLeft = fieldsLeft + field.offsetXFraction * innerW
                val rowRight = fieldsRight + field.offsetXFraction * innerW

                val fPx = (effectiveBasePx * field.fontSizeScale).coerceAtMost(maxFitPx * 1.15f).coerceAtLeast(2.0f)
                val captionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    textSize = fPx
                    typeface = resolveTypeface(layout.fontFamily, field.bold)
                }
                val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (field.key == LabelFieldKey.STATUS && !label.isPass) colorFail
                    else if (field.key == LabelFieldKey.STATUS && label.isPass) colorPass
                    else colorNavy
                    textSize = fPx
                    typeface = resolveTypeface(layout.fontFamily, true)
                }

                val caption = if (field.key == LabelFieldKey.TITLE) {
                    field.caption.ifBlank { field.key.defaultCaption(label.type) }
                } else {
                    field.caption.ifBlank { field.key.defaultCaption(label.type) }
                }
                val prefix = if (field.key == LabelFieldKey.TITLE) caption else "$caption : "
                val valueText = if (field.key == LabelFieldKey.TITLE) "" else label.valueFor(field.key).trim()

                val baselineY = fTop + rowH * 0.66f
                val prefixW = captionPaint.measureText(prefix)

                when (layout.textAlign) {
                    LabelTextAlign.LEFT -> {
                        canvas.drawText(prefix, rowLeft, baselineY, captionPaint)
                        val lineStart = (rowLeft + prefixW + 0.4f * pxPerMm).coerceAtMost(rowRight)
                        val availForVal = (rowRight - lineStart).coerceAtLeast(2f)

                        if (layout.showDottedLeaders && field.key != LabelFieldKey.TITLE) {
                            val dotY = baselineY + fPx * 0.08f
                            canvas.drawLine(lineStart, dotY, rowRight, dotY, dotPaint)
                        }
                        if (valueText.isNotEmpty()) {
                            val clipped = TextUtils.ellipsize(valueText, valuePaint, availForVal, TextUtils.TruncateAt.END).toString()
                            canvas.drawText(clipped, lineStart + 0.5f * pxPerMm, baselineY - (if (layout.showDottedLeaders) fPx * 0.06f else 0f), valuePaint)
                        }
                    }

                    LabelTextAlign.CENTER -> {
                        val full = if (valueText.isNotEmpty()) "$prefix$valueText" else prefix
                        val clipped = TextUtils.ellipsize(full, captionPaint, fieldsW, TextUtils.TruncateAt.END).toString()
                        val w = captionPaint.measureText(clipped)
                        canvas.drawText(clipped, rowLeft + (fieldsW - w) / 2f, baselineY, captionPaint)
                    }

                    LabelTextAlign.RIGHT -> {
                        val full = if (valueText.isNotEmpty()) "$prefix$valueText" else prefix
                        val clipped = TextUtils.ellipsize(full, captionPaint, fieldsW, TextUtils.TruncateAt.END).toString()
                        val w = captionPaint.measureText(clipped)
                        canvas.drawText(clipped, rowRight - w, baselineY, captionPaint)
                    }
                }
            }
        }

        canvas.restore()

        // Crisp rounded outer black frame drawn ON TOP so clip never thins the stroke!
        if (layout.showBorder || showGuideOutline) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (layout.showBorder) Color.BLACK else colorBorder
                style = Paint.Style.STROKE
                strokeWidth = if (layout.showBorder) strokePx else 0.7f
            }
            val inset = borderPaint.strokeWidth / 2f
            val borderRect = RectF(
                bounds.left + inset,
                bounds.top + inset,
                bounds.right - inset,
                bounds.bottom - inset
            )
            canvas.drawRoundRect(borderRect, (cornerPx - inset).coerceAtLeast(0f), (cornerPx - inset).coerceAtLeast(0f), borderPaint)
        }
    }

    /**
     * Optional modern metrology card layout (selectable via Éditeur visuel -> Style -> Moderne).
     */
    private fun drawModernMetrologyLabel(
        canvas: Canvas,
        bounds: RectF,
        label: LabelData,
        logoBitmap: Bitmap?,
        showGuideOutline: Boolean
    ) {
        val layout = label.layout
        val pxPerMm = bounds.width() / layout.widthMm.coerceAtLeast(10f)
        val pxPerPt = pxPerMm / PT_PER_MM

        canvas.save()
        canvas.clipRect(bounds)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawRect(bounds, bgPaint)

        val accentColor = when {
            !label.isPass -> colorFail
            label.type == LabelType.CALIBRATION -> colorSteel
            else -> colorIndigo
        }

        if (layout.showAccentBar) {
            val stripeWidth = (1.3f * pxPerMm).coerceAtLeast(1f)
            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                style = Paint.Style.FILL
            }
            canvas.drawRect(bounds.left, bounds.top, bounds.left + stripeWidth, bounds.bottom, accentPaint)
        }

        if (layout.showBorder || showGuideOutline) {
            val strokeW = (layout.borderWidthMm * pxPerMm).coerceAtLeast(0.6f)
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (layout.showBorder) colorNavy else colorBorder
                style = Paint.Style.STROKE
                strokeWidth = strokeW
            }
            val inset = strokeW / 2f
            canvas.drawRect(bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset, borderPaint)
        }

        val leftStripeOffset = if (layout.showAccentBar) 1.3f * pxPerMm else 0f
        val contentLeft = bounds.left + leftStripeOffset + layout.marginLeftMm * pxPerMm
        val contentRight = bounds.right - layout.marginRightMm * pxPerMm
        val contentTop = bounds.top + layout.marginTopMm * pxPerMm
        val contentBottom = bounds.bottom - layout.marginBottomMm * pxPerMm
        val contentW = (contentRight - contentLeft).coerceAtLeast(1f)
        val contentH = (contentBottom - contentTop).coerceAtLeast(1f)

        var logoReservedRight = contentLeft
        if (layout.showLogo && logoBitmap != null) {
            val maxLogoPx = (layout.logoSizeMm * pxPerMm).coerceAtMost(contentH * 0.92f).coerceAtMost(contentW * 0.42f)
            val ratio = logoBitmap.width.toFloat() / logoBitmap.height.coerceAtLeast(1).toFloat()
            val drawW: Float
            val drawH: Float
            if (ratio >= 1f) {
                drawW = maxLogoPx
                drawH = maxLogoPx / ratio
            } else {
                drawH = maxLogoPx
                drawW = maxLogoPx * ratio
            }
            val baseLogoLeft = contentLeft + (contentW - drawW) * layout.logoPosXFraction.coerceIn(0f, 1f)
            val baseLogoTop = contentTop + (contentH - drawH) * (0.18f + layout.logoPosYFraction).coerceIn(0f, 1f)
            val logoRect = RectF(baseLogoLeft, baseLogoTop, baseLogoLeft + drawW, baseLogoTop + drawH)
            val srcRect = Rect(0, 0, logoBitmap.width, logoBitmap.height)
            canvas.drawBitmap(logoBitmap, srcRect, logoRect, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            if (layout.logoPosXFraction < 0.35f) {
                logoReservedRight = logoRect.right + 1.2f * pxPerMm
            }
        }

        val textLeft = logoReservedRight.coerceAtMost(contentRight - 4f * pxPerMm) + layout.textBlockOffsetXFraction * contentW
        val textRight = (contentRight + layout.textBlockOffsetXFraction * contentW).coerceAtLeast(textLeft + 10f)

        val visibleFields = layout.fields.filter { it.visible }.sortedBy { it.order }
        if (visibleFields.isNotEmpty()) {
            val baseTextPx = (layout.baseFontSizePt * pxPerPt).coerceAtLeast(2.8f)
            val lineHeights = visibleFields.map { f ->
                baseTextPx * f.fontSizeScale * layout.lineSpacingFactor *
                    if (f.key == LabelFieldKey.TITLE || f.key == LabelFieldKey.STATUS) 1.18f else 1.04f
            }
            val totalHeightNeeded = lineHeights.sum()
            val heightFitScale = if (totalHeightNeeded > contentH && totalHeightNeeded > 0f) {
                (contentH / totalHeightNeeded).coerceIn(0.45f, 1f)
            } else 1f

            var cursorY = contentTop + layout.textBlockOffsetYFraction * contentH
            if (heightFitScale >= 1f && totalHeightNeeded < contentH) {
                cursorY += (contentH - totalHeightNeeded) * 0.42f
            }

            visibleFields.forEachIndexed { idx, field ->
                val effectivePx = (baseTextPx * field.fontSizeScale * heightFitScale).coerceAtLeast(2.2f)
                val lineH = lineHeights[idx] * heightFitScale
                val rowLeft = textLeft + field.offsetXFraction * contentW
                val rowRight = textRight + field.offsetXFraction * contentW
                val rowTop = cursorY + field.offsetYFraction * contentH

                when (field.key) {
                    LabelFieldKey.TITLE -> {
                        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = colorNavy
                            textSize = effectivePx
                            typeface = resolveTypeface(layout.fontFamily, true)
                        }
                        drawAlignedText(canvas, field.caption.ifBlank { field.key.defaultCaption(label.type) }, rowLeft, rowRight, rowTop + effectivePx * 0.92f, titlePaint, layout.textAlign)
                        canvas.drawLine(rowLeft, rowTop + lineH * 0.92f, rowRight, rowTop + lineH * 0.92f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = accentColor
                            strokeWidth = (0.18f * pxPerMm).coerceAtLeast(0.5f)
                        })
                    }
                    LabelFieldKey.STATUS -> {
                        val badgeBg = if (label.isPass) colorPassBg else colorFailBg
                        val badgeFg = if (label.isPass) colorPass else colorFail
                        val display = "${field.caption.ifBlank { "Statut" }} : ${label.statusText.uppercase()}"
                        val sPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = badgeFg
                            textSize = effectivePx * 0.9f
                            typeface = resolveTypeface(layout.fontFamily, true)
                        }
                        val ellipsized = TextUtils.ellipsize(display, sPaint, (rowRight - rowLeft - 1.2f * pxPerMm).coerceAtLeast(4f), TextUtils.TruncateAt.END).toString()
                        val padX = 0.8f * pxPerMm
                        val pillW = (sPaint.measureText(ellipsized) + padX * 2f).coerceAtMost(rowRight - rowLeft)
                        val pillLeft = when (layout.textAlign) {
                            LabelTextAlign.LEFT -> rowLeft
                            LabelTextAlign.CENTER -> rowLeft + ((rowRight - rowLeft) - pillW) / 2f
                            LabelTextAlign.RIGHT -> rowRight - pillW
                        }
                        val pillRect = RectF(pillLeft, rowTop + lineH * 0.08f, pillLeft + pillW, (rowTop + lineH * 0.94f).coerceAtLeast(rowTop + effectivePx))
                        canvas.drawRoundRect(pillRect, 0.6f * pxPerMm, 0.6f * pxPerMm, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeBg })
                        canvas.drawRoundRect(pillRect, 0.6f * pxPerMm, 0.6f * pxPerMm, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = badgeFg
                            style = Paint.Style.STROKE
                            strokeWidth = (0.15f * pxPerMm).coerceAtLeast(0.4f)
                        })
                        val baseline = pillRect.centerY() - (sPaint.descent() + sPaint.ascent()) / 2f
                        canvas.drawText(ellipsized, pillRect.left + padX, baseline, sPaint)
                    }
                    else -> {
                        val rawVal = label.valueFor(field.key).ifBlank { "—" }
                        val lineText = if (field.caption.isNotBlank() && field.key != LabelFieldKey.DESIGNATION) "${field.caption}: $rawVal" else rawVal
                        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = if (field.key == LabelFieldKey.DESIGNATION || field.key == LabelFieldKey.DUE_DATE) colorInk else colorMuted
                            textSize = effectivePx
                            typeface = resolveTypeface(layout.fontFamily, field.bold)
                        }
                        drawAlignedText(canvas, lineText, rowLeft, rowRight, rowTop + effectivePx * 0.9f, paint, layout.textAlign)
                    }
                }
                cursorY += lineH
            }
        }
        canvas.restore()
    }

    private fun drawAlignedText(
        canvas: Canvas,
        text: String,
        left: Float,
        right: Float,
        baselineY: Float,
        paint: TextPaint,
        align: LabelTextAlign
    ) {
        val avail = (right - left).coerceAtLeast(4f)
        val clipped = TextUtils.ellipsize(text, paint, avail, TextUtils.TruncateAt.END).toString()
        val w = paint.measureText(clipped)
        val x = when (align) {
            LabelTextAlign.LEFT -> left
            LabelTextAlign.CENTER -> left + (avail - w) / 2f
            LabelTextAlign.RIGHT -> right - w
        }
        canvas.drawText(clipped, x, baselineY, paint)
    }

    /**
     * Draws an entire page of a label sheet (A4 or custom) onto [canvas] into [pageBounds].
     */
    fun drawSheetPage(
        canvas: Canvas,
        pageBounds: RectF,
        paper: com.example.domain.PaperConfig,
        labels: List<LabelData>,
        pageIndex: Int,
        logoBitmap: Bitmap?,
        contact: CompanyContactInfo = CompanyContactInfo(),
        showCropGuides: Boolean = true
    ) {
        val pxPerMm = pageBounds.width() / paper.pageWidthMm.coerceAtLeast(20f)
        canvas.drawRect(pageBounds, Paint().apply { color = Color.WHITE; style = Paint.Style.FILL })

        if (labels.isEmpty()) return
        val firstLayout = labels.first().layout
        val labelW = firstLayout.widthMm
        val labelH = firstLayout.heightMm
        val metrics = com.example.domain.SheetLayoutMetrics.calculate(paper, labelW, labelH, labels.size)
        if (metrics.labelsPerPage <= 0) return

        val startIdx = pageIndex * metrics.labelsPerPage
        val endIdx = (startIdx + metrics.labelsPerPage).coerceAtMost(labels.size)
        if (startIdx >= labels.size) return

        val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = (0.12f * pxPerMm).coerceAtLeast(0.4f)
        }

        for (i in startIdx until endIdx) {
            val slot = i - startIdx
            val col = slot % metrics.columns
            val row = slot / metrics.columns
            val item = labels[i]

            val xMm = paper.marginLeftMm + paper.printerOffsetXMm + col * (labelW + paper.spacingHorizontalMm)
            val yMm = paper.marginTopMm + paper.printerOffsetYMm + row * (labelH + paper.spacingVerticalMm)

            val rect = RectF(
                pageBounds.left + xMm * pxPerMm,
                pageBounds.top + yMm * pxPerMm,
                pageBounds.left + (xMm + item.layout.widthMm) * pxPerMm,
                pageBounds.top + (yMm + item.layout.heightMm) * pxPerMm
            )
            if (showCropGuides && item.layout.stylePreset != LabelStylePreset.AMEX_CLASSIC) {
                canvas.drawRect(rect, guidePaint)
            }
            drawLabel(canvas, rect, item, logoBitmap, contact, showGuideOutline = false)
        }
    }

    /**
     * Draws a precision millimeter calibration/test sheet to verify printer 100% Actual Size output.
     */
    fun drawCalibrationTestPage(
        canvas: Canvas,
        pageBounds: RectF,
        paper: com.example.domain.PaperConfig
    ) {
        val pxPerMm = pageBounds.width() / paper.pageWidthMm
        val pxPerPt = pxPerMm / PT_PER_MM

        canvas.drawColor(Color.WHITE)

        val navy = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorNavy; style = Paint.Style.STROKE; strokeWidth = 0.35f * pxPerMm }
        val fine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorMuted; style = Paint.Style.STROKE; strokeWidth = 0.18f * pxPerMm }
        val steel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorSteel; style = Paint.Style.STROKE; strokeWidth = 0.35f * pxPerMm }
        val titleP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = colorNavy; textSize = 14f * pxPerPt; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        val bodyP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = colorInk; textSize = 9f * pxPerPt; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL) }
        val monoP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = colorNavy; textSize = 7.5f * pxPerPt; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }

        canvas.drawRect(
            pageBounds.left + paper.marginLeftMm * pxPerMm,
            pageBounds.top + paper.marginTopMm * pxPerMm,
            pageBounds.left + (paper.pageWidthMm - paper.marginRightMm) * pxPerMm,
            pageBounds.top + (paper.pageHeightMm - paper.marginBottomMm) * pxPerMm,
            fine
        )

        canvas.drawText("AMEX Engineering — Page de calibration d'impression", pageBounds.left + 15f * pxPerMm, pageBounds.top + 22f * pxPerMm, titleP)
        canvas.drawText("Imprimez cette page à 100 % — TAILLE RÉELLE (désactivez « Ajuster à la page »).", pageBounds.left + 15f * pxPerMm, pageBounds.top + 30f * pxPerMm, bodyP)
        canvas.drawText("Vérifiez avec une règle physique que les repères mesurent exactement 100 mm.", pageBounds.left + 15f * pxPerMm, pageBounds.top + 36f * pxPerMm, bodyP)

        val rx = pageBounds.left + 20f * pxPerMm
        val ry = pageBounds.top + 55f * pxPerMm
        canvas.drawLine(rx, ry, rx + 100f * pxPerMm, ry, steel)
        for (mm in 0..100 step 5) {
            val tickH = if (mm % 10 == 0) 5f * pxPerMm else 2.5f * pxPerMm
            val x = rx + mm * pxPerMm
            canvas.drawLine(x, ry, x, ry - tickH, steel)
            if (mm % 20 == 0) canvas.drawText("$mm", x - 2f * pxPerMm, ry - 6.5f * pxPerMm, monoP)
        }
        canvas.drawText("← EXACTEMENT 100 mm (horizontal) →", rx + 18f * pxPerMm, ry + 6f * pxPerMm, monoP)

        val vx = pageBounds.left + 20f * pxPerMm
        val vy = pageBounds.top + 78f * pxPerMm
        canvas.drawLine(vx, vy, vx, vy + 100f * pxPerMm, steel)
        for (mm in 0..100 step 5) {
            val tickW = if (mm % 10 == 0) 5f * pxPerMm else 2.5f * pxPerMm
            val y = vy + mm * pxPerMm
            canvas.drawLine(vx, y, vx + tickW, y, steel)
            if (mm % 20 == 0) canvas.drawText("$mm mm", vx + 7f * pxPerMm, y + 1.5f * pxPerMm, monoP)
        }

        val presets = listOf(
            Triple("55 × 25 mm (AMEX)", 55f, 25f),
            Triple("50 × 20 mm", 50f, 20f),
            Triple("50 × 15 mm", 50f, 15f),
            Triple("40 × 12 mm", 40f, 12f),
            Triple("60 × 30 mm", 60f, 30f)
        )
        var boxY = 78f
        presets.forEach { (name, w, h) ->
            val left = pageBounds.left + 65f * pxPerMm
            val top = pageBounds.top + boxY * pxPerMm
            val rect = RectF(left, top, left + w * pxPerMm, top + h * pxPerMm)
            canvas.drawRect(rect, navy)
            canvas.drawText(name, left + 3f * pxPerMm, rect.centerY() + 1.5f * pxPerMm, monoP)
            boxY += h + 8f
        }

        val cx = pageBounds.centerX()
        val cy = pageBounds.top + 235f * pxPerMm
        canvas.drawLine(cx - 15f * pxPerMm, cy, cx + 15f * pxPerMm, cy, steel)
        canvas.drawLine(cx, cy - 15f * pxPerMm, cx, cy + 15f * pxPerMm, steel)
        canvas.drawCircle(cx, cy, 8f * pxPerMm, fine)
        canvas.drawText(
            "Format : ${paper.name} (${paper.pageWidthMm.toInt()} × ${paper.pageHeightMm.toInt()} mm) • Décalage X/Y : ${paper.printerOffsetXMm} / ${paper.printerOffsetYMm} mm",
            pageBounds.left + 15f * pxPerMm,
            pageBounds.top + (paper.pageHeightMm - 18f) * pxPerMm,
            monoP
        )
    }
}
