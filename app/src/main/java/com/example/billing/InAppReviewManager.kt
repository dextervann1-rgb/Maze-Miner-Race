package com.example.billing

import android.app.Activity
import android.content.Context
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * Peak-Emotion Native Google Play In-App Review trigger.
 * Fires ONLY after high-satisfaction wins (Triple Crown, Overclock T2/T3 win, or Act Boss defeat)
 * with a strict 14-day cooldown, never after losses or on menu screens.
 */
object InAppReviewManager {

    private const val PREFS_NAME = "maze_miner_review_prefs"
    private const val KEY_LAST_PROMPT_MS = "last_review_prompt_ms"
    private const val COOLDOWN_MS = 14L * 24L * 60L * 60L * 1000L

    fun shouldTriggerAtPeakEmotion(
        isWin: Boolean,
        isTripleCrown: Boolean,
        overclockTier: Int,
        defeatedBossStage: Boolean
    ): Boolean {
        if (!isWin) return false
        return isTripleCrown || overclockTier >= 2 || defeatedBossStage
    }

    fun maybeRequestPeakEmotionReview(
        activity: Activity,
        isWin: Boolean,
        isTripleCrown: Boolean,
        overclockTier: Int,
        defeatedBossStage: Boolean
    ) {
        if (!shouldTriggerAtPeakEmotion(isWin, isTripleCrown, overclockTier, defeatedBossStage)) {
            return
        }
        val prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lastPrompt = prefs.getLong(KEY_LAST_PROMPT_MS, 0L)
        if (now - lastPrompt < COOLDOWN_MS) return

        prefs.edit().putLong(KEY_LAST_PROMPT_MS, now).apply()
        runCatching {
            val manager = ReviewManagerFactory.create(activity)
            val request = manager.requestReviewFlow()
            request.addOnCompleteListener { task ->
                if (task.isSuccessful && !activity.isFinishing && !activity.isDestroyed) {
                    runCatching {
                        manager.launchReviewFlow(activity, task.result)
                    }
                }
            }
        }
    }
}
