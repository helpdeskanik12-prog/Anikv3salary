package com.anik.grade3.feature.payslip

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.anik.grade3.R
import com.anik.grade3.core.date.BengaliDateUtils
import com.anik.grade3.core.money.BengaliMoneyUtils
import com.anik.grade3.core.money.BengaliNumberToWords
import com.anik.grade3.domain.model.MonthlySummary
import java.io.File
import java.io.FileOutputStream

/**
 * Optional employee header info displayed on the A4 pay slip PDF.
 * Populated from Identity profile in Phase 6.
 */
data class PaySlipEmployeeHeader(
    val factoryName: String = "",
    val employeeName: String = "",
    val employeeId: String = "",
    val designation: String = "",
    val department: String = "",
    val section: String = "",
    val line: String = "",
    val bloodGroup: String = "",
    val phone: String = "",
    val grade: String = "গ্রেড ৩",
    val joiningDate: String = "",
    val photoBitmap: Bitmap? = null,
    val logoBitmap: Bitmap? = null
)

object PaySlipPdfGenerator {
    // Standard A4 size in PostScript points (72 dpi)
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 34f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    private const val COLOR_TEAL = 0xFF0F766E.toInt()
    private const val COLOR_TEAL_LIGHT = 0xFFCCFBF1.toInt()
    private const val COLOR_TEXT = 0xFF0F172A.toInt()
    private const val COLOR_MUTED = 0xFF475569.toInt()
    private const val COLOR_BORDER = 0xFFCBD5E1.toInt()
    private const val COLOR_ROW_ALT = 0xFFF8FAFC.toInt()
    private const val COLOR_WARN_BG = 0xFFFEF3C7.toInt()
    private const val COLOR_WARN_TEXT = 0xFF92400E.toInt()

    fun generateToCacheFile(
        context: Context,
        summary: MonthlySummary,
        employee: PaySlipEmployeeHeader = PaySlipEmployeeHeader()
    ): File {
        val dir = File(context.cacheDir, "payslips").apply { mkdirs() }
        val fileName = "payslip_%04d_%02d.pdf".format(summary.year, summary.month)
        val outputFile = File(dir, fileName)

        val baseTypeface = ResourcesCompat.getFont(context, R.font.noto_sans_bengali) ?: Typeface.DEFAULT
        val regular = Typeface.create(baseTypeface, Typeface.NORMAL)
        val bold = Typeface.create(baseTypeface, Typeface.BOLD)

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        drawPage(page.canvas, summary, employee, regular, bold)
        document.finishPage(page)

        FileOutputStream(outputFile).use { out ->
            document.writeTo(out)
        }
        document.close()
        return outputFile
    }

    fun renderPreviewBitmap(pdfFile: File, scale: Float = 2f): Bitmap {
        val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
        pfd.use { descriptor ->
            val renderer = PdfRenderer(descriptor)
            renderer.use { pdf ->
                val page = pdf.openPage(0)
                page.use { p ->
                    val width = (p.width * scale).toInt()
                    val height = (p.height * scale).toInt()
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    p.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    return bitmap
                }
            }
        }
    }

    private fun drawPage(
        canvas: Canvas,
        summary: MonthlySummary,
        employee: PaySlipEmployeeHeader,
        regular: Typeface,
        bold: Typeface
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = COLOR_BORDER
            strokeWidth = 1f
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            typeface = regular
            textSize = 10f
        }

        // White page background
        canvas.drawColor(Color.WHITE)

        // Outer border frame
        canvas.drawRect(MARGIN - 8f, 24f, PAGE_WIDTH - MARGIN + 8f, PAGE_HEIGHT - 24f, stroke)

        var y = 34f

        // Header banner
        fill.color = COLOR_TEAL
        val headerRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 60f)
        canvas.drawRoundRect(headerRect, 6f, 6f, fill)

        textPaint.typeface = bold
        textPaint.color = Color.WHITE
        textPaint.textSize = 16f
        val titleFactory = employee.factoryName.ifBlank { "বেতন স্লিপ (Pay Slip)" }
        canvas.drawText(titleFactory, MARGIN + 14f, y + 25f, textPaint)

        textPaint.typeface = regular
        textPaint.textSize = 11f
        val monthLabel = BengaliDateUtils.formatMonthYear(summary.year, summary.month)
        canvas.drawText("মাস: $monthLabel", MARGIN + 14f, y + 46f, textPaint)

        // Right-aligned personal estimate badge
        textPaint.typeface = bold
        textPaint.textSize = 10f
        val badgeText = "ব্যক্তিগত হিসাব"
        val badgeWidth = textPaint.measureText(badgeText) + 18f
        val badgeRect = RectF(
            PAGE_WIDTH - MARGIN - badgeWidth - 10f,
            y + 18f,
            PAGE_WIDTH - MARGIN - 10f,
            y + 42f
        )
        fill.color = COLOR_WARN_BG
        canvas.drawRoundRect(badgeRect, 12f, 12f, fill)
        textPaint.color = COLOR_WARN_TEXT
        canvas.drawText(badgeText, badgeRect.left + 9f, badgeRect.top + 15.5f, textPaint)

        y += 72f

        // Disclaimer bar
        fill.color = COLOR_WARN_BG
        val discRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f)
        canvas.drawRect(discRect, fill)
        textPaint.typeface = regular
        textPaint.color = COLOR_WARN_TEXT
        textPaint.textSize = 8.5f
        canvas.drawText(
            "সতর্কতা: এটি ব্যক্তিগত হিসাবের জন্য তৈরি প্রাক্কলিত স্লিপ — কোনো কোম্পানির অফিসিয়াল পে স্লিপ নয়।",
            MARGIN + 8f,
            y + 14.5f,
            textPaint
        )
        y += 32f

        // Employee details block + optional 35:45 passport-ratio photo box
        val photoWidth = 56f
        val photoHeight = 72f
        val infoWidth = CONTENT_WIDTH - photoWidth - 14f
        val infoRect = RectF(MARGIN, y, MARGIN + infoWidth, y + 78f)
        fill.color = COLOR_ROW_ALT
        canvas.drawRect(infoRect, fill)
        canvas.drawRect(infoRect, stroke)

        val col2X = MARGIN + infoWidth / 2f + 4f
        drawInfoField(canvas, "নাম:", employee.employeeName.ifBlank { "—" }, MARGIN + 8f, y + 16f, regular, bold)
        drawInfoField(canvas, "আইডি নং:", employee.employeeId.ifBlank { "—" }, col2X, y + 16f, regular, bold)
        drawInfoField(canvas, "পদবি:", employee.designation.ifBlank { "—" }, MARGIN + 8f, y + 34f, regular, bold)
        drawInfoField(canvas, "বিভাগ:", employee.department.ifBlank { "—" }, col2X, y + 34f, regular, bold)
        drawInfoField(canvas, "সেকশন:", employee.section.ifBlank { "—" }, MARGIN + 8f, y + 52f, regular, bold)
        drawInfoField(canvas, "গ্রেড:", employee.grade.ifBlank { "গ্রেড ৩" }, col2X, y + 52f, regular, bold)
        drawInfoField(canvas, "যোগদানের তারিখ:", employee.joiningDate.ifBlank { "—" }, MARGIN + 8f, y + 69f, regular, bold)

        val photoRect = RectF(PAGE_WIDTH - MARGIN - photoWidth, y + 3f, PAGE_WIDTH - MARGIN, y + 3f + photoHeight)
        canvas.drawRect(photoRect, stroke)
        val bmp = employee.photoBitmap
        val drewPhoto = bmp != null && !bmp.isRecycled && bmp.width > 0 && bmp.height > 0 && runCatching {
            val targetRatio = photoRect.width() / photoRect.height()
            val bmpRatio = bmp.width.toFloat() / bmp.height.toFloat()
            val srcRect = if (bmpRatio > targetRatio) {
                val cropW = (bmp.height * targetRatio).toInt().coerceIn(1, bmp.width)
                val left = (bmp.width - cropW) / 2
                Rect(left, 0, left + cropW, bmp.height)
            } else {
                val cropH = (bmp.width / targetRatio).toInt().coerceIn(1, bmp.height)
                val top = (bmp.height - cropH) / 2
                Rect(0, top, bmp.width, top + cropH)
            }
            val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(bmp, srcRect, photoRect, imgPaint)
        }.isSuccess
        if (!drewPhoto) {
            textPaint.color = COLOR_MUTED
            textPaint.textSize = 8f
            val placeholder = "ছবি"
            val pw = textPaint.measureText(placeholder)
            canvas.drawText(placeholder, photoRect.centerX() - pw / 2f, photoRect.centerY() + 3f, textPaint)
        }

        y += 90f

        // Attendance counts grid
        y = drawSectionHeader(canvas, "হাজিরা ও মজুরি তথ্য", MARGIN, y, CONTENT_WIDTH, bold)
        val attRows = listOf(
            "কাজ করেছেন" to "${bn(summary.workedDays)} দিন",
            "সিক লিভ" to "${bn(summary.sickLeaveDays)} দিন",
            "ক্যাজুয়াল লিভ" to "${bn(summary.casualLeaveDays)} দিন",
            "পেইড হলিডে" to "${bn(summary.paidHolidayDays)} দিন",
            "সাপ্তাহিক ছুটি" to "${bn(summary.weeklyOffDays)} দিন",
            "শিপমেন্ট ডিউটি" to "${bn(summary.shipmentDutyDays)} দিন",
            "বিকল্প ছুটি ডিউটি" to "${bn(summary.compensatoryDutyDays)} দিন",
            "অনুপস্থিত" to "${bn(summary.absentDays)} দিন",
            "নাইট / টিফিন" to "${bn(summary.nightDutyCount)} রাত / ${bn(summary.tiffinCount)} দিন",
            "প্রাপ্য মজুরি দিবস" to "${bn(summary.payableWageDays)} দিন"
        )
        y = drawTwoColumnGrid(canvas, attRows, MARGIN, y, CONTENT_WIDTH, regular, bold, stroke, fill)

        y += 12f

        // Side-by-side Earnings & Deductions tables
        val gap = 12f
        val halfWidth = (CONTENT_WIDTH - gap) / 2f
        val leftX = MARGIN
        val rightX = MARGIN + halfWidth + gap

        var leftY = drawSectionHeader(canvas, "আয় (Earnings)", leftX, y, halfWidth, bold)
        val earningsRows = listOf(
            "দৈনিক হাজিরার বেতন" to BengaliMoneyUtils.formatTaka(summary.totalDailyPay),
            "হাজিরা বোনাস" to BengaliMoneyUtils.formatTaka(summary.attendanceBonus),
            "Arrears / বকেয়া" to BengaliMoneyUtils.formatTaka(summary.arrears),
            "ওভারটাইম (${BengaliMoneyUtils.formatHours(summary.totalOtHours)} ঘণ্টা)" to BengaliMoneyUtils.formatTaka(summary.totalOtPay),
            "নাইট বিল" to BengaliMoneyUtils.formatTaka(summary.totalNightPay),
            "টিফিন বিল" to BengaliMoneyUtils.formatTaka(summary.totalTiffinPay)
        )
        leftY = drawKeyValueTable(
            canvas, earningsRows, "মোট আয়", BengaliMoneyUtils.formatTaka(summary.totalEarnings),
            leftX, leftY, halfWidth, regular, bold, stroke, fill
        )

        var rightY = drawSectionHeader(canvas, "কর্তন (Deductions)", rightX, y, halfWidth, bold)
        val deductionRows = listOf(
            "কম কর্মঘণ্টা জনিত" to BengaliMoneyUtils.formatTaka(summary.shortHoursDeduction),
            "পি.এফ লোন" to BengaliMoneyUtils.formatTaka(summary.pfLoan),
            "পি.এফ (স্বয়ংক্রিয়)" to BengaliMoneyUtils.formatTaka(summary.pf),
            "রাজস্ব / আয়কর" to BengaliMoneyUtils.formatTaka(summary.tax),
            "ওয়েজলি কর্তন (অগ্রিম)" to BengaliMoneyUtils.formatTaka(summary.weeklyAdvance),
            "আপন বাজার" to BengaliMoneyUtils.formatTaka(summary.apanBazar)
        )
        val totalAllDeductions = summary.totalDeductions
            .add(summary.weeklyAdvance)
            .add(summary.apanBazar)
        rightY = drawKeyValueTable(
            canvas, deductionRows, "সর্বমোট কর্তন", BengaliMoneyUtils.formatTaka(totalAllDeductions),
            rightX, rightY, halfWidth, regular, bold, stroke, fill
        )

        y = maxOf(leftY, rightY) + 18f

        // Net Pay summary box
        fill.color = COLOR_TEAL_LIGHT
        val netBox = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f)
        canvas.drawRoundRect(netBox, 6f, 6f, fill)
        stroke.color = COLOR_TEAL
        canvas.drawRoundRect(netBox, 6f, 6f, stroke)
        stroke.color = COLOR_BORDER

        textPaint.typeface = bold
        textPaint.color = COLOR_TEAL
        textPaint.textSize = 11f
        canvas.drawText("সব কর্তনের পর নিট প্রাপ্য টাকা:", MARGIN + 14f, y + 24f, textPaint)

        textPaint.textSize = 18f
        val netStr = BengaliMoneyUtils.formatTaka(summary.netPay)
        val netW = textPaint.measureText(netStr)
        canvas.drawText(netStr, PAGE_WIDTH - MARGIN - 14f - netW, y + 26f, textPaint)

        textPaint.typeface = regular
        textPaint.color = COLOR_TEXT
        textPaint.textSize = 9.5f
        val inWords = "কথায়: ${BengaliNumberToWords.toTakaWords(summary.netPay)}"
        canvas.drawText(inWords, MARGIN + 14f, y + 49f, textPaint)

        y += 88f

        // Informational rates footer
        textPaint.color = COLOR_MUTED
        textPaint.textSize = 8.5f
        val infoLine = "তথ্য: প্রতি কর্মদিবস ${BengaliMoneyUtils.formatTaka(summary.rates.dayRate)}  |  OT হার ${BengaliMoneyUtils.formatTaka(summary.rates.otRate)}/ঘণ্টা  |  প্রতি মজুরি দিবস ${BengaliMoneyUtils.formatTaka(summary.perWageDay)}  |  বিকল্প ছুটি ব্যালেন্স: ${bn(summary.compensatoryLeaveBalance)} দিন"
        canvas.drawText(infoLine, MARGIN, y, textPaint)

        // Signature lines near bottom
        val sigY = PAGE_HEIGHT - 86f
        val sigLineWidth = 150f
        stroke.color = COLOR_TEXT
        canvas.drawLine(MARGIN + 10f, sigY, MARGIN + 10f + sigLineWidth, sigY, stroke)
        canvas.drawLine(PAGE_WIDTH - MARGIN - 10f - sigLineWidth, sigY, PAGE_WIDTH - MARGIN - 10f, sigY, stroke)

        textPaint.typeface = bold
        textPaint.color = COLOR_TEXT
        textPaint.textSize = 9.5f
        canvas.drawText("কর্মচারীর স্বাক্ষর", MARGIN + 48f, sigY + 15f, textPaint)
        canvas.drawText("কর্তৃপক্ষ / হিসাবরক্ষক", PAGE_WIDTH - MARGIN - 135f, sigY + 15f, textPaint)

        textPaint.typeface = regular
        textPaint.color = COLOR_MUTED
        textPaint.textSize = 8f
        val foot = "গ্রেড ৩ বেতন অ্যাপ • সম্পূর্ণ অফলাইন ব্যক্তিগত হিসাব"
        val fw = textPaint.measureText(foot)
        canvas.drawText(foot, PAGE_WIDTH / 2f - fw / 2f, PAGE_HEIGHT - 36f, textPaint)
    }

    private fun drawInfoField(
        canvas: Canvas,
        label: String,
        value: String,
        x: Float,
        y: Float,
        regular: Typeface,
        bold: Typeface
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            typeface = regular
            textSize = 8.5f
        }
        canvas.drawText(label, x, y, p)
        val lw = p.measureText(label) + 4f
        p.color = COLOR_TEXT
        p.typeface = bold
        p.textSize = 9f
        canvas.drawText(value, x + lw, y, p)
    }

    private fun drawSectionHeader(
        canvas: Canvas,
        title: String,
        x: Float,
        y: Float,
        width: Float,
        bold: Typeface
    ): Float {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_TEAL }
        canvas.drawRect(x, y, x + width, y + 20f, fill)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = bold
            textSize = 9.5f
        }
        canvas.drawText(title, x + 8f, y + 13.5f, tp)
        return y + 20f
    }

    private fun drawTwoColumnGrid(
        canvas: Canvas,
        items: List<Pair<String, String>>,
        x: Float,
        startY: Float,
        width: Float,
        regular: Typeface,
        bold: Typeface,
        stroke: Paint,
        fill: Paint
    ): Float {
        var y = startY
        val rowHeight = 19f
        val half = width / 2f
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 8.8f }
        for (i in items.indices step 2) {
            if ((i / 2) % 2 == 1) {
                fill.color = COLOR_ROW_ALT
                canvas.drawRect(x, y, x + width, y + rowHeight, fill)
            }
            canvas.drawRect(x, y, x + half, y + rowHeight, stroke)
            canvas.drawRect(x + half, y, x + width, y + rowHeight, stroke)

            val (l1, v1) = items[i]
            tp.color = COLOR_TEXT
            tp.typeface = regular
            canvas.drawText(l1, x + 6f, y + 13f, tp)
            tp.typeface = bold
            canvas.drawText(v1, x + half - 6f - tp.measureText(v1), y + 13f, tp)

            if (i + 1 < items.size) {
                val (l2, v2) = items[i + 1]
                tp.typeface = regular
                canvas.drawText(l2, x + half + 6f, y + 13f, tp)
                tp.typeface = bold
                canvas.drawText(v2, x + width - 6f - tp.measureText(v2), y + 13f, tp)
            }
            y += rowHeight
        }
        return y
    }

    private fun drawKeyValueTable(
        canvas: Canvas,
        rows: List<Pair<String, String>>,
        totalLabel: String,
        totalValue: String,
        x: Float,
        startY: Float,
        width: Float,
        regular: Typeface,
        bold: Typeface,
        stroke: Paint,
        fill: Paint
    ): Float {
        var y = startY
        val rowHeight = 20f
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 8.6f }

        rows.forEachIndexed { idx, (label, value) ->
            if (idx % 2 == 1) {
                fill.color = COLOR_ROW_ALT
                canvas.drawRect(x, y, x + width, y + rowHeight, fill)
            }
            canvas.drawRect(x, y, x + width, y + rowHeight, stroke)
            tp.color = COLOR_TEXT
            tp.typeface = regular
            canvas.drawText(label, x + 6f, y + 13.5f, tp)
            tp.typeface = bold
            canvas.drawText(value, x + width - 6f - tp.measureText(value), y + 13.5f, tp)
            y += rowHeight
        }

        // Total row
        fill.color = COLOR_TEAL_LIGHT
        canvas.drawRect(x, y, x + width, y + 22f, fill)
        canvas.drawRect(x, y, x + width, y + 22f, stroke)
        tp.color = COLOR_TEAL
        tp.typeface = bold
        tp.textSize = 9.2f
        canvas.drawText(totalLabel, x + 6f, y + 14.5f, tp)
        canvas.drawText(totalValue, x + width - 6f - tp.measureText(totalValue), y + 14.5f, tp)
        return y + 22f
    }

    private fun drawBitmapFitCenter(canvas: Canvas, bitmap: Bitmap, target: RectF) {
        val bw = bitmap.width.toFloat().coerceAtLeast(1f)
        val bh = bitmap.height.toFloat().coerceAtLeast(1f)
        val scale = minOf(target.width() / bw, target.height() / bh)
        val drawW = bw * scale
        val drawH = bh * scale
        val left = target.left + (target.width() - drawW) / 2f
        val top = target.top + (target.height() - drawH) / 2f
        val dst = RectF(left, top, left + drawW, top + drawH)
        val src = Rect(0, 0, bitmap.width, bitmap.height)
        canvas.drawBitmap(bitmap, src, dst, null)
    }

    private fun bn(value: Int): String = BengaliDateUtils.toBengaliDigits(value.toString())
}
