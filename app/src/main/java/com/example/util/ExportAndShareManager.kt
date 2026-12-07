package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.FormatUtils
import com.example.data.model.GirviCalculator
import com.example.data.model.GirviLoan
import com.example.data.model.Invoice
import com.example.data.model.PosterTheme
import com.example.data.model.ShopSettings
import java.io.File
import java.io.FileOutputStream

object ExportAndShareManager {

    private data class PosterPalette(
        val bgTop: Int,
        val bgBottom: Int,
        val cardBg: Int,
        val borderGold: Int,
        val titleColor: Int,
        val textColor: Int,
        val mutedColor: Int,
        val badgeBg: Int,
        val badgeText: Int
    )

    private fun paletteFor(theme: PosterTheme): PosterPalette = when (theme) {
        PosterTheme.ROYAL_MAROON -> PosterPalette(
            bgTop = Color.parseColor("#4D0F1E"),
            bgBottom = Color.parseColor("#1D070C"),
            cardBg = Color.parseColor("#2E0A13"),
            borderGold = Color.parseColor("#E5BE67"),
            titleColor = Color.parseColor("#F5D98E"),
            textColor = Color.parseColor("#FFF9EF"),
            mutedColor = Color.parseColor("#DFC7B8"),
            badgeBg = Color.parseColor("#C9962D"),
            badgeText = Color.parseColor("#240A0F")
        )
        PosterTheme.EMERALD_GOLD -> PosterPalette(
            bgTop = Color.parseColor("#0D473A"),
            bgBottom = Color.parseColor("#06221C"),
            cardBg = Color.parseColor("#0B352B"),
            borderGold = Color.parseColor("#E4C16F"),
            titleColor = Color.parseColor("#F4DA92"),
            textColor = Color.parseColor("#F6FBF9"),
            mutedColor = Color.parseColor("#B9D9CF"),
            badgeBg = Color.parseColor("#D5A946"),
            badgeText = Color.parseColor("#07221B")
        )
        PosterTheme.IVORY_HERITAGE -> PosterPalette(
            bgTop = Color.parseColor("#FCF8F0"),
            bgBottom = Color.parseColor("#EFE4D1"),
            cardBg = Color.parseColor("#FFFFFF"),
            borderGold = Color.parseColor("#A87314"),
            titleColor = Color.parseColor("#5B1424"),
            textColor = Color.parseColor("#1F1714"),
            mutedColor = Color.parseColor("#6B5B51"),
            badgeBg = Color.parseColor("#5B1424"),
            badgeText = Color.parseColor("#FBE8B8")
        )
        PosterTheme.OBSIDIAN_LUXE -> PosterPalette(
            bgTop = Color.parseColor("#1C191F"),
            bgBottom = Color.parseColor("#0B0A0D"),
            cardBg = Color.parseColor("#262229"),
            borderGold = Color.parseColor("#E6C068"),
            titleColor = Color.parseColor("#F6DC93"),
            textColor = Color.parseColor("#FAF6F0"),
            mutedColor = Color.parseColor("#BEB3A9"),
            badgeBg = Color.parseColor("#E6C068"),
            badgeText = Color.parseColor("#18141A")
        )
    }

    fun shareRatePoster(context: Context, settings: ShopSettings): Result<Unit> = runCatching {
        val width = 1080
        val height = 1480
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val p = paletteFor(settings.resolvedPosterTheme())

        val serifTypeface = ResourcesCompat.getFont(context, R.font.cormorant_garamond) ?: Typeface.SERIF
        val sansTypeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val monoTypeface = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE

        // Background Gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                p.bgTop, p.bgBottom, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Ornate Double Gold Frame
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = p.borderGold
        }
        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = p.borderGold
            alpha = 180
        }
        canvas.drawRoundRect(RectF(36f, 36f, width - 36f, height - 36f), 28f, 28f, outerBorder)
        canvas.drawRoundRect(RectF(52f, 52f, width - 52f, height - 52f), 20f, 20f, innerBorder)

        // Shop Header
        val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
        }

        centerPaint.typeface = Typeface.create(sansTypeface, Typeface.BOLD)
        centerPaint.textSize = 26f
        centerPaint.color = p.borderGold
        centerPaint.letterSpacing = 0.22f
        val headline = settings.posterHeadline.ifBlank { "TODAY'S LIVE GOLD & SILVER RATES" }.uppercase()
        canvas.drawText(headline, width / 2f, 128f, centerPaint)

        centerPaint.typeface = Typeface.create(serifTypeface, Typeface.BOLD)
        centerPaint.textSize = 72f
        centerPaint.color = p.titleColor
        centerPaint.letterSpacing = 0.02f
        canvas.drawText(settings.shopName, width / 2f, 214f, centerPaint)

        if (settings.tagline.isNotBlank()) {
            centerPaint.typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
            centerPaint.textSize = 27f
            centerPaint.color = p.mutedColor
            canvas.drawText(settings.tagline.take(64), width / 2f, 260f, centerPaint)
        }

        // Date & BIS Hallmark Pill
        val dateText = "Date: ${FormatUtils.dateShort(System.currentTimeMillis())}" +
            if (settings.showHallmarkBadge) "   •   BIS 916 HALLMARKED" else ""
        val pillRect = RectF(160f, 290f, width - 160f, 348f)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.badgeBg }
        canvas.drawRoundRect(pillRect, 29f, 29f, pillPaint)
        centerPaint.typeface = Typeface.create(sansTypeface, Typeface.BOLD)
        centerPaint.textSize = 24f
        centerPaint.color = p.badgeText
        canvas.drawText(dateText, width / 2f, 327f, centerPaint)

        // Rates List Card
        val rows = mutableListOf<Triple<String, String, String>>()
        if (settings.show24k) {
            rows += Triple(
                "24K GOLD (99.9%)",
                "${FormatUtils.inr(settings.gold24kPer10g)} / 10g",
                "${FormatUtils.inr(settings.gold24kPer10g / 10.0)} / 1g"
            )
        }
        if (settings.show22k) {
            rows += Triple(
                "22K GOLD (916)",
                "${FormatUtils.inr(settings.gold22kPer10g())} / 10g",
                "${FormatUtils.inr(settings.gold22kPer10g() / 10.0)} / 1g"
            )
        }
        if (settings.show20k) {
            rows += Triple(
                "20K GOLD (833)",
                "${FormatUtils.inr(settings.gold20kPer10g())} / 10g",
                "${FormatUtils.inr(settings.gold20kPer10g() / 10.0)} / 1g"
            )
        }
        if (settings.show18k) {
            rows += Triple(
                "18K GOLD (750)",
                "${FormatUtils.inr(settings.gold18kPer10g())} / 10g",
                "${FormatUtils.inr(settings.gold18kPer10g() / 10.0)} / 1g"
            )
        }
        if (settings.show14k) {
            rows += Triple(
                "14K GOLD (585)",
                "${FormatUtils.inr(settings.gold14kPer10g())} / 10g",
                "${FormatUtils.inr(settings.gold14kPer10g() / 10.0)} / 1g"
            )
        }
        if (settings.showSilver) {
            rows += Triple(
                "SILVER 999 FINE",
                "${FormatUtils.inr(settings.silver999PerKg)} / kg",
                "${FormatUtils.inr(settings.silver999Per10g())} / 10g"
            )
            rows += Triple(
                "SILVER 925 STERLING",
                "${FormatUtils.inr(settings.silver925PerKg())} / kg",
                "${FormatUtils.inr(settings.silver925Per10g())} / 10g"
            )
        }

        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.cardBg }
        val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.LEFT }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.RIGHT }

        var curY = 392f
        val rowHeight = if (rows.size > 6) 114f else 128f
        rows.forEach { (label, mainRate, subRate) ->
            val rect = RectF(92f, curY, width - 92f, curY + rowHeight - 16f)
            canvas.drawRoundRect(rect, 20f, 20f, cardBgPaint)
            canvas.drawRoundRect(rect, 20f, 20f, innerBorder)

            leftPaint.typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            leftPaint.textSize = 31f
            leftPaint.color = p.titleColor
            canvas.drawText(label, 128f, curY + 54f, leftPaint)

            leftPaint.typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
            leftPaint.textSize = 23f
            leftPaint.color = p.mutedColor
            canvas.drawText("Per Unit: $subRate", 128f, curY + 88f, leftPaint)

            rightPaint.typeface = Typeface.create(monoTypeface, Typeface.BOLD)
            rightPaint.textSize = 40f
            rightPaint.color = p.textColor
            canvas.drawText(mainRate, width - 128f, curY + 68f, rightPaint)

            curY += rowHeight
        }

        // Footer Note & Shop Contact
        val footerY = height - 210f
        val divider = Paint().apply {
            color = p.borderGold
            strokeWidth = 2f
            alpha = 140
        }
        canvas.drawLine(100f, footerY - 30f, width - 100f, footerY - 30f, divider)

        if (settings.showGstNote || settings.showMakingNote) {
            centerPaint.typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
            centerPaint.textSize = 23f
            centerPaint.color = p.mutedColor
            val note = settings.posterFooterNote.ifBlank {
                "GST ${settings.defaultGstPercent}% & making charges extra as applicable."
            }
            canvas.drawText(note.take(78), width / 2f, footerY + 10f, centerPaint)
        }

        centerPaint.typeface = Typeface.create(sansTypeface, Typeface.BOLD)
        centerPaint.textSize = 29f
        centerPaint.color = p.titleColor
        val contactLine = listOf(settings.phone, settings.gstin.takeIf { it.isNotBlank() }?.let { "GSTIN: $it" })
            .filterNotNull()
            .filter { it.isNotBlank() }
            .joinToString("   |   ")
        if (contactLine.isNotBlank()) {
            canvas.drawText(contactLine, width / 2f, footerY + 68f, centerPaint)
        }

        if (settings.address.isNotBlank()) {
            centerPaint.typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
            centerPaint.textSize = 25f
            centerPaint.color = p.textColor
            canvas.drawText(settings.address.take(76), width / 2f, footerY + 114f, centerPaint)
        }

        shareBitmap(
            context = context,
            bitmap = bitmap,
            fileName = "SwarnaDesk_RatePoster_${FormatUtils.todayKey()}.png",
            chooserTitle = "Share Today's Gold & Silver Rate Poster",
            caption = "${settings.shopName} — Today's Gold 24K: ${FormatUtils.inr(settings.gold24kPer10g)}/10g, 22K: ${FormatUtils.inr(settings.gold22kPer10g())}/10g, Silver: ${FormatUtils.inr(settings.silver999PerKg)}/kg"
        )
    }

    fun shareInvoiceImage(
        context: Context,
        settings: ShopSettings,
        invoice: Invoice
    ): Result<Unit> = runCatching {
        val width = 1080
        val height = 1460 + (invoice.lineItems.size * 76)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val serif = ResourcesCompat.getFont(context, R.font.cormorant_garamond) ?: Typeface.SERIF
        val sans = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val mono = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE

        canvas.drawColor(Color.parseColor("#FFFDF9"))

        // Header Banner
        val headerPaint = Paint().apply { color = Color.parseColor("#5B1424") }
        canvas.drawRect(0f, 0f, width.toFloat(), 260f, headerPaint)

        val goldStroke = Paint().apply {
            color = Color.parseColor("#D9A741")
            strokeWidth = 6f
        }
        canvas.drawLine(0f, 260f, width.toFloat(), 260f, goldStroke)

        val center = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        center.typeface = Typeface.create(sans, Typeface.BOLD)
        center.textSize = 24f
        center.color = Color.parseColor("#EBC97B")
        canvas.drawText("TAX INVOICE • JEWELLERY BILL", width / 2f, 68f, center)

        center.typeface = Typeface.create(serif, Typeface.BOLD)
        center.textSize = 62f
        center.color = Color.WHITE
        canvas.drawText(settings.shopName, width / 2f, 146f, center)

        center.typeface = Typeface.create(sans, Typeface.NORMAL)
        center.textSize = 24f
        center.color = Color.parseColor("#F2DCE0")
        val sub = listOf(settings.address, settings.phone, settings.gstin.takeIf { it.isNotBlank() }?.let { "GSTIN: $it" })
            .filterNotNull().filter { it.isNotBlank() }.joinToString(" • ")
        canvas.drawText(sub.take(86), width / 2f, 206f, center)

        val left = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.LEFT
            color = Color.parseColor("#1E1715")
        }
        val right = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.RIGHT
            color = Color.parseColor("#1E1715")
        }

        // Meta Info
        var y = 326f
        left.typeface = Typeface.create(sans, Typeface.BOLD)
        left.textSize = 28f
        canvas.drawText("Customer: ${invoice.customerName}", 60f, y, left)
        right.typeface = Typeface.create(mono, Typeface.BOLD)
        right.textSize = 28f
        canvas.drawText("Bill #${invoice.invoiceNumber}", width - 60f, y, right)

        y += 40f
        left.typeface = Typeface.create(sans, Typeface.NORMAL)
        left.textSize = 24f
        canvas.drawText("Phone: ${invoice.customerPhone.ifBlank { "Walk-in" }}", 60f, y, left)
        right.typeface = Typeface.create(sans, Typeface.NORMAL)
        right.textSize = 24f
        canvas.drawText("Date: ${FormatUtils.dateShort(invoice.invoiceDateEpochMs)}", width - 60f, y, right)

        y += 56f
        val tableHeaderBg = Paint().apply { color = Color.parseColor("#F2EAE0") }
        canvas.drawRect(50f, y - 34f, width - 50f, y + 18f, tableHeaderBg)
        left.typeface = Typeface.create(sans, Typeface.BOLD)
        left.textSize = 22f
        canvas.drawText("ITEM / HUID", 66f, y, left)
        canvas.drawText("WT / PURITY", 470f, y, left)
        right.typeface = Typeface.create(sans, Typeface.BOLD)
        right.textSize = 22f
        canvas.drawText("AMOUNT", width - 66f, y, right)

        y += 54f
        val linePaint = Paint().apply {
            color = Color.parseColor("#E3D7C8")
            strokeWidth = 2f
        }
        invoice.lineItems.forEach { item ->
            left.typeface = Typeface.create(sans, Typeface.BOLD)
            left.textSize = 25f
            canvas.drawText(item.itemName.take(28), 66f, y, left)

            left.typeface = Typeface.create(mono, Typeface.NORMAL)
            left.textSize = 22f
            canvas.drawText("${FormatUtils.weight(item.netWeightGrams)} • ${item.purityLabel}", 470f, y, left)

            right.typeface = Typeface.create(mono, Typeface.BOLD)
            right.textSize = 25f
            canvas.drawText(FormatUtils.inrExact(item.lineTotal), width - 66f, y, right)

            y += 30f
            left.typeface = Typeface.create(sans, Typeface.NORMAL)
            left.textSize = 20f
            left.color = Color.parseColor("#675A53")
            val detail = buildString {
                if (item.huid.isNotBlank()) append("HUID: ${item.huid} • ")
                append("Rate ${FormatUtils.inr(item.ratePerGram)}/g • Making ${FormatUtils.inr(item.makingChargeAmount)}")
                if (item.stoneCharge > 0) append(" • Stone ${FormatUtils.inr(item.stoneCharge)}")
            }
            canvas.drawText(detail.take(78), 66f, y, left)
            left.color = Color.parseColor("#1E1715")

            y += 22f
            canvas.drawLine(50f, y, width - 50f, y, linePaint)
            y += 36f
        }

        // Totals Block
        y += 20f
        fun drawSummaryRow(label: String, value: String, bold: Boolean = false) {
            left.typeface = Typeface.create(sans, if (bold) Typeface.BOLD else Typeface.NORMAL)
            left.textSize = if (bold) 30f else 25f
            canvas.drawText(label, 480f, y, left)

            right.typeface = Typeface.create(mono, if (bold) Typeface.BOLD else Typeface.NORMAL)
            right.textSize = if (bold) 32f else 25f
            canvas.drawText(value, width - 66f, y, right)
            y += if (bold) 50f else 40f
        }

        drawSummaryRow("Taxable Subtotal", FormatUtils.inrExact(invoice.subtotal))
        val halfGst = invoice.gstPercent / 2.0
        drawSummaryRow("CGST (${String.format("%.2f", halfGst)}%)", FormatUtils.inrExact(invoice.gstAmount / 2.0))
        drawSummaryRow("SGST (${String.format("%.2f", halfGst)}%)", FormatUtils.inrExact(invoice.gstAmount / 2.0))
        if (invoice.discountAmount > 0.0) {
            drawSummaryRow("Discount", "- ${FormatUtils.inrExact(invoice.discountAmount)}")
        }
        if (invoice.oldGoldDeduction > 0.0) {
            drawSummaryRow("Old Gold Exchange", "- ${FormatUtils.inrExact(invoice.oldGoldDeduction)}")
        }
        canvas.drawLine(470f, y - 16f, width - 50f, y - 16f, goldStroke)
        y += 14f
        drawSummaryRow("GRAND TOTAL", FormatUtils.inrExact(invoice.grandTotal), bold = true)
        drawSummaryRow("Paid (${invoice.paymentMode})", FormatUtils.inrExact(invoice.amountPaid))
        drawSummaryRow("Balance Due", FormatUtils.inrExact(invoice.balanceDue), bold = invoice.balanceDue > 0)

        y += 60f
        center.typeface = Typeface.create(sans, Typeface.NORMAL)
        center.textSize = 22f
        center.color = Color.parseColor("#675A53")
        canvas.drawText("Thank you for shopping at ${settings.shopName}. Subject to local jurisdiction.", width / 2f, y, center)

        shareBitmap(
            context = context,
            bitmap = bitmap,
            fileName = "Invoice_${invoice.invoiceNumber}.png",
            chooserTitle = "Share Jewellery GST Invoice",
            caption = "Invoice #${invoice.invoiceNumber} from ${settings.shopName} — Total: ${FormatUtils.inr(invoice.grandTotal)}"
        )
    }

    fun shareGirviReceipt(
        context: Context,
        settings: ShopSettings,
        loan: GirviLoan
    ): Result<Unit> = runCatching {
        val calc = GirviCalculator.calculate(loan)
        val width = 1080
        val height = 1280
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val serif = ResourcesCompat.getFont(context, R.font.cormorant_garamond) ?: Typeface.SERIF
        val sans = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val mono = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE

        canvas.drawColor(Color.parseColor("#FAF6F0"))
        val topPaint = Paint().apply { color = Color.parseColor("#241418") }
        canvas.drawRect(0f, 0f, width.toFloat(), 240f, topPaint)

        val center = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        center.typeface = Typeface.create(sans, Typeface.BOLD)
        center.textSize = 24f
        center.color = Color.parseColor("#EBC97B")
        canvas.drawText("GIRVI / PLEDGE LOAN RECEIPT", width / 2f, 68f, center)

        center.typeface = Typeface.create(serif, Typeface.BOLD)
        center.textSize = 60f
        center.color = Color.WHITE
        canvas.drawText(settings.shopName, width / 2f, 144f, center)

        center.typeface = Typeface.create(mono, Typeface.BOLD)
        center.textSize = 26f
        center.color = Color.parseColor("#F5D98E")
        canvas.drawText("Ticket #${loan.ticketNumber}  •  Packet: ${loan.packetNumber.ifBlank { "N/A" }}", width / 2f, 204f, center)

        val left = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.LEFT
            color = Color.parseColor("#1E1715")
        }
        val right = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.RIGHT
            color = Color.parseColor("#1E1715")
        }

        var y = 320f
        val rows = listOf(
            "Customer Name" to loan.customerName,
            "Phone & Address" to listOf(loan.customerPhone, loan.customerAddress).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "--" },
            "Pledged Item" to loan.itemDescription,
            "Metal & Purity" to "${loan.metalType} • ${loan.purityLabel}",
            "Gross / Net Weight" to "${FormatUtils.weight(loan.grossWeightGrams)} / ${FormatUtils.weight(loan.netWeightGrams)}",
            "Start / Due Date" to "${FormatUtils.dateShort(loan.startDateEpochMs)} → ${FormatUtils.dateShort(loan.dueDateEpochMs)}",
            "Principal Loan" to FormatUtils.inr(loan.principalAmount),
            "Principal Repaid" to FormatUtils.inr(loan.principalRepaid),
            "Interest Rate" to "${loan.monthlyInterestRate}% / month (${loan.interestMode})",
            "Days Elapsed" to "${calc.daysElapsed} days",
            "Interest Paid (${loan.repaymentHistory.size} logs)" to FormatUtils.inr(loan.totalInterestPaid),
            "Pending Interest" to FormatUtils.inr(calc.pendingInterest),
            "Net Payable Today" to FormatUtils.inr(calc.totalPayableNow),
            "Loan Status" to loan.status
        )

        val divider = Paint().apply {
            color = Color.parseColor("#E3D7C8")
            strokeWidth = 2f
        }
        rows.forEachIndexed { idx, (k, v) ->
            val highlight = idx >= rows.size - 2
            left.typeface = Typeface.create(sans, if (highlight) Typeface.BOLD else Typeface.NORMAL)
            left.textSize = if (highlight) 28f else 25f
            canvas.drawText(k, 70f, y, left)

            right.typeface = Typeface.create(mono, Typeface.BOLD)
            right.textSize = if (highlight) 30f else 25f
            right.color = if (highlight) Color.parseColor("#5B1424") else Color.parseColor("#1E1715")
            canvas.drawText(v.take(36), width - 70f, y, right)
            right.color = Color.parseColor("#1E1715")

            y += 22f
            canvas.drawLine(70f, y, width - 70f, y, divider)
            y += 40f
        }

        shareBitmap(
            context = context,
            bitmap = bitmap,
            fileName = "Girvi_${loan.ticketNumber}.png",
            chooserTitle = "Share Girvi Pledge Receipt",
            caption = "Girvi Receipt #${loan.ticketNumber} (${loan.customerName}) — Payable: ${FormatUtils.inr(calc.totalPayableNow)}"
        )
    }

    fun shareDailySalesText(context: Context, title: String, reportBody: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, reportBody)
        }
        context.startActivity(Intent.createChooser(intent, "Share Daily Sales Report"))
    }

    private fun shareBitmap(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        chooserTitle: String,
        caption: String
    ) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, fileName)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }
}
