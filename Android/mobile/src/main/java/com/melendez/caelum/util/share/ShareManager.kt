package com.melendez.caelum.util.share

import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.melendez.caelum.R
import com.melendez.caelum.data.entity.ExamWithScores
import com.melendez.caelum.data.entity.ExamWithTotal
import com.melendez.caelum.data.entity.SubjectStat

/**
 * Centralised entry point for sharing exam results as image or text.
 */
object ShareManager {

    /**
     * Shares [examWithScores] as a formatted image card via the system share sheet.
     *
     * @param colors the palette of the appearance currently on screen
     */
    fun shareAsImage(
        context: Context,
        examWithScores: ExamWithScores,
        allExams: List<ExamWithTotal>,
        subjectNameResolver: (String) -> String,
        colors: ShareCardColors
    ) {
        shareAsImages(context, listOf(examWithScores), allExams, subjectNameResolver, colors)
    }

    /**
     * Shares multiple exam results as formatted image cards via the system share sheet.
     *
     * @param colors the palette of the appearance currently on screen
     */
    fun shareAsImages(
        context: Context,
        examWithScoresList: List<ExamWithScores>,
        allExams: List<ExamWithTotal>,
        subjectNameResolver: (String) -> String,
        colors: ShareCardColors
    ) {
        if (examWithScoresList.isEmpty()) return

        Toast.makeText(context, context.getString(R.string.share_image_saving), Toast.LENGTH_SHORT)
            .show()

        val labels = ShareLabels.from(context)
        val uris = examWithScoresList.mapNotNull { examWithScores ->
            ShareCardGenerator.generateShareCard(
                context,
                examWithScores,
                allExams,
                subjectNameResolver,
                labels,
                colors
            )
        }

        if (uris.isEmpty()) {
            Toast.makeText(
                context,
                context.getString(R.string.share_image_failed),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val shareIntent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/png"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        val chooser = Intent.createChooser(shareIntent, context.getString(R.string.share_via))
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    /**
     * Shares [examWithScores] as formatted plain text via the system share sheet.
     */
    fun shareAsText(
        context: Context,
        examWithScores: ExamWithScores,
        allExams: List<ExamWithTotal>,
        subjectStats: List<SubjectStat>,
        subjectNameResolver: (String) -> String
    ) {
        val text = ShareTextGenerator.buildText(
            examWithScores,
            allExams,
            subjectStats,
            subjectNameResolver,
            ShareLabels.from(context)
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }

        val chooser = Intent.createChooser(shareIntent, context.getString(R.string.share_via))
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
