package com.melendez.caelum.util.share

import android.content.Context
import com.melendez.caelum.R

/**
 * Localised labels used when rendering share cards and plain-text summaries.
 */
data class ShareLabels(
    val appName: String,
    val scoreShare: String,
    val exam: String,
    val date: String,
    val total: String,
    val rank: String,
    val vsHistory: String,
    val subjects: String,
    val sharedFrom: String
) {
    companion object {
        /** Resolves every label from the current configuration of [context]. */
        fun from(context: Context): ShareLabels {
            val appName = context.getString(R.string.app_name)
            return ShareLabels(
                appName = appName,
                scoreShare = context.getString(R.string.share_label_score_share),
                exam = context.getString(R.string.share_label_exam),
                date = context.getString(R.string.share_label_date),
                total = context.getString(R.string.share_label_total),
                rank = context.getString(R.string.share_label_rank),
                vsHistory = context.getString(R.string.share_label_vs_history),
                subjects = context.getString(R.string.share_label_subjects),
                sharedFrom = context.getString(R.string.share_label_shared_from, appName)
            )
        }
    }
}
