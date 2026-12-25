package com.melendez.caelum.util.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.melendez.caelum.R
import com.melendez.caelum.data.entity.ExamWithScores
import com.melendez.caelum.data.entity.ExamWithTotal
import com.melendez.caelum.util.formatDateRange
import com.melendez.caelum.util.percentage
import com.melendez.caelum.util.rankOf
import com.melendez.caelum.util.totalFullMark
import com.melendez.caelum.util.totalMark
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a well-formatted share card as a bitmap, rather than a plain screenshot.
 *
 * The card is drawn on a fixed 1080x1350 canvas (4:5 aspect ratio) with:
 * - A gradient header with the app branding
 * - Exam name and date
 * - Large total score display
 * - Rank and historical comparison
 * - Per-subject breakdown with progress bars
 * - Footer with app attribution
 *
 * Every colour comes from [ShareCardColors], which is resolved from the appearance the app is
 * currently showing, so the card matches the user's seed colour, contrast level and dark theme.
 */
object ShareCardGenerator {

    private const val WIDTH = 1080
    private const val HEIGHT = 1600
    private const val PADDING = 64f
    private const val CARD_RADIUS = 32f

    /** How far the header gradient travels from the primary colour towards the text on it */
    private const val HEADER_GRADIENT = 0.22f

    /** A soft black shadow, readable on both a light and a dark card */
    private const val SHADOW = 0x1A000000

    /** A QR code needs a light plate to stay scannable, whatever the theme */
    private const val QR_PLATE = 0xFFFFFFFF.toInt()

    /**
     * Generates a share card bitmap for [examWithScores] and saves it to the app's cache directory.
     * Returns a content URI that can be shared via an Intent.
     */
    fun generateShareCard(
        context: Context,
        examWithScores: ExamWithScores,
        allExams: List<ExamWithTotal>,
        subjectNameResolver: (String) -> String,
        labels: ShareLabels,
        colors: ShareCardColors
    ): Uri? {
        val bitmap = createBitmap(WIDTH, HEIGHT)
        val canvas = Canvas(bitmap)

        drawCard(
            context,
            canvas,
            examWithScores,
            allExams,
            subjectNameResolver,
            labels,
            colors
        )

        // Save to cache
        val cacheDir = File(context.cacheDir, "share_images")
        if (!cacheDir.exists()) cacheDir.mkdirs()
        val file =
            File(cacheDir, "share_${examWithScores.exam.id}_${System.currentTimeMillis()}.png")

        return try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (_: Exception) {
            bitmap.recycle()
            null
        }
    }

    private fun drawCard(
        context: Context,
        canvas: Canvas,
        examWithScores: ExamWithScores,
        allExams: List<ExamWithTotal>,
        subjectNameResolver: (String) -> String,
        labels: ShareLabels,
        colors: ShareCardColors
    ) {
        (val id, val name, val startDate, val endDate) = examWithScores.exam
        val scores = examWithScores.scores
        val totalMark = totalMark(scores)
        val totalFullMark = totalFullMark(scores)
        val pct = percentage(totalMark, totalFullMark)
        val rank = rankOf(id, allExams)
        val examCount = allExams.size
        val dateRange = formatDateRange(startDate, endDate)

        // Background
        canvas.drawColor(colors.background)

        // Header gradient, running from the primary colour into a deeper shade of it
        val headerHeight = 280f
        val headerPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), headerHeight,
                colors.primary,
                lerp(Color(colors.primary), Color(colors.onPrimary), HEADER_GRADIENT).toArgb(),
                Shader.TileMode.CLAMP
            )
        }
        val headerRect = RectF(0f, 0f, WIDTH.toFloat(), headerHeight)
        canvas.drawRoundRect(headerRect, CARD_RADIUS, CARD_RADIUS, headerPaint)
        // Square off the bottom of the header
        canvas.drawRect(0f, headerHeight - CARD_RADIUS, WIDTH.toFloat(), headerHeight, headerPaint)

        // Header content
        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.onPrimary
            typeface = Typeface.DEFAULT_BOLD
        }

        // App name
        headerTextPaint.textSize = 42f
        canvas.drawText(labels.appName, PADDING, 90f, headerTextPaint)

        // Exam name
        headerTextPaint.textSize = 52f
        canvas.drawText(name, PADDING, 160f, headerTextPaint)

        // Date
        headerTextPaint.textSize = 36f
        headerTextPaint.typeface = Typeface.DEFAULT
        canvas.drawText(dateRange, PADDING, 220f, headerTextPaint)

        // Main content area
        var y = headerHeight + 60f

        // Total score card
        val scoreCardHeight = 200f
        val scoreCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.card
            setShadowLayer(12f, 0f, 4f, SHADOW)
        }
        val scoreRect = RectF(PADDING, y, WIDTH - PADDING, y + scoreCardHeight)
        canvas.drawRoundRect(scoreRect, 24f, 24f, scoreCardPaint)

        // Total score text
        val scoreLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.onSurfaceVariant
            textSize = 32f
        }
        canvas.drawText(labels.total, PADDING + 40f, y + 60f, scoreLabelPaint)

        val scoreValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.onSurface
            textSize = 72f
            typeface = Typeface.DEFAULT_BOLD
        }
        val scoreText = "${formatScoreNum(totalMark)} / ${formatScoreNum(totalFullMark)}"
        canvas.drawText(scoreText, PADDING + 40f, y + 140f, scoreValuePaint)

        // Percentage badge
        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.primary
            textSize = 48f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("${"%.1f".format(pct)}%", WIDTH - PADDING - 40f, y + 140f, pctPaint)

        y += scoreCardHeight + 40f

        // Rank and history row
        val infoCardHeight = 120f
        val infoRect = RectF(PADDING, y, WIDTH - PADDING, y + infoCardHeight)
        canvas.drawRoundRect(infoRect, 24f, 24f, scoreCardPaint)

        val infoLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.onSurfaceVariant
            textSize = 28f
        }
        val infoValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.onSurface
            textSize = 40f
            typeface = Typeface.DEFAULT_BOLD
        }

        // Rank
        canvas.drawText(labels.rank, PADDING + 40f, y + 50f, infoLabelPaint)
        canvas.drawText("$rank / $examCount", PADDING + 40f, y + 100f, infoValuePaint)

        // Historical comparison
        val historicalAvg = allExams
            .filter { it.exam.id != id }
            .map { (val totalMark1 = totalMark, val totalFullMark1 = totalFullMark) ->
                percentage(
                    mark = totalMark1,
                    fullMark = totalFullMark1
                )
            }
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.toFloat()

        val centerX = WIDTH / 2f
        canvas.drawText(labels.vsHistory, centerX + 40f, y + 50f, infoLabelPaint)
        if (historicalAvg != null) {
            val delta = pct - historicalAvg
            val sign = if (delta >= 0) "+" else ""
            infoValuePaint.color = if (delta >= 0) colors.positive else colors.negative
            canvas.drawText(
                "${"%.1f".format(historicalAvg)}% ($sign${"%.1f".format(delta)})",
                centerX + 40f,
                y + 100f,
                infoValuePaint
            )
        } else {
            infoValuePaint.color = colors.onSurfaceVariant
            canvas.drawText("—", centerX + 40f, y + 100f, infoValuePaint)
        }

        y += infoCardHeight + 48f

        // Section title
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.onSurface
            textSize = 36f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(labels.subjects, PADDING, y + 10f, sectionTitlePaint)
        y += 50f

        // Subject rows
        val rowHeight = 80f
        val subjectNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.onSurface
            textSize = 32f
        }
        val subjectScorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.onSurfaceVariant
            textSize = 30f
        }
        val progressBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.progressTrack
            style = Paint.Style.FILL
        }
        val progressFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.primary
            style = Paint.Style.FILL
        }

        for ((id, examId, subjectKey, mark, fullMark) in scores) {
            val subjectName = subjectNameResolver(subjectKey)
            val subjectPct = percentage(mark, fullMark)

            // Subject name
            canvas.drawText(subjectName, PADDING + 16f, y + 36f, subjectNamePaint)

            // Score text
            val scoreStr = "${formatScoreNum(mark)} / ${formatScoreNum(fullMark)}"
            val scoreWidth = subjectScorePaint.measureText(scoreStr)
            canvas.drawText(
                scoreStr,
                WIDTH - PADDING - 16f - scoreWidth,
                y + 36f,
                subjectScorePaint
            )

            // Progress bar
            val barY = y + 52f
            val barWidth = WIDTH - 2 * PADDING - 32f
            val barRect = RectF(PADDING + 16f, barY, PADDING + 16f + barWidth, barY + 12f)
            canvas.drawRoundRect(barRect, 6f, 6f, progressBgPaint)

            val fillWidth = barWidth * (subjectPct / 100f).coerceIn(0f, 1f)
            val fillRect = RectF(PADDING + 16f, barY, PADDING + 16f + fillWidth, barY + 12f)
            canvas.drawRoundRect(fillRect, 6f, 6f, progressFillPaint)

            y += rowHeight
        }

        // QR Code section
        val qrCodeSize = 160f
        val qrCodeMargin = 40f
        val qrCodeY = y + 20f

        // Load QR code from drawable
        val qrCodeBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.qrcode)
        if (qrCodeBitmap != null) {
            // Draw a light background for the QR code, so it stays scannable on a dark card too
            val qrBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = QR_PLATE
                setShadowLayer(8f, 0f, 2f, SHADOW)
            }
            val qrBgRect = RectF(
                qrCodeMargin - 8f, qrCodeY - 8f,
                qrCodeMargin + qrCodeSize + 8f, qrCodeY + qrCodeSize + 8f
            )
            canvas.drawRoundRect(qrBgRect, 16f, 16f, qrBgPaint)

            // Draw QR code scaled to fit
            val scaledQr = qrCodeBitmap.scale(qrCodeSize.toInt(), qrCodeSize.toInt(), false)
            canvas.drawBitmap(scaledQr, qrCodeMargin, qrCodeY, null)

            // QR code label
            val qrLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colors.onSurfaceVariant
                textSize = 24f
            }
            canvas.drawText(
                "Scan to open source",
                qrCodeMargin + qrCodeSize + 24f,
                qrCodeY + 60f,
                qrLabelPaint
            )
            canvas.drawText(
                "github.com/Melendez1209/Caelum",
                qrCodeMargin + qrCodeSize + 24f,
                qrCodeY + 100f,
                qrLabelPaint
            )
        }

        // Footer
        val footerY = HEIGHT - 80f
        val dividerPaint = Paint().apply {
            color = colors.outlineVariant
            strokeWidth = 2f
        }
        canvas.drawLine(PADDING, footerY - 20f, WIDTH - PADDING, footerY - 20f, dividerPaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.onSurfaceVariant
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(labels.sharedFrom, WIDTH / 2f, footerY + 30f, footerPaint)
    }

    private fun formatScoreNum(value: Float): String =
        if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()
}
