package com.mart.live.util

import com.mart.live.model.StudioSettings
import com.mart.live.model.TimerCycleState
import java.util.Calendar
import java.util.Locale

/**
 * Exact replica of the Rover Bulletin HTML timer/date cycle:
 * - Phase 0 (20s): 12-hour clock `HH:MM:SS AM/PM` (bold 35px @ 1080p)
 * - Phase 1 (10s): Date `DD-MM-YYYY` (default next Thursday, bold 38px @ 1080p)
 * - Transition (0.5s): quadratic ease-in-out slide (+/-200px @ 1080p) + alpha fade
 */
class BulletinClockCycle {

    companion object {
        const val TIMER_DURATION_SEC = 20f
        const val DATE_DURATION_SEC = 10f
        const val TRANSITION_DURATION_SEC = 0.5f

        fun getNextThursdayDateString(): String {
            val cal = Calendar.getInstance()
            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun=1 .. Thu=5 .. Sat=7
            var daysToAdd = Calendar.THURSDAY - dayOfWeek
            if (daysToAdd <= 0) daysToAdd += 7
            cal.add(Calendar.DAY_OF_YEAR, daysToAdd)
            return formatDate(cal)
        }

        fun formatDate(cal: Calendar): String {
            val d = cal.get(Calendar.DAY_OF_MONTH)
            val m = cal.get(Calendar.MONTH) + 1
            val y = cal.get(Calendar.YEAR)
            return String.format(Locale.US, "%02d-%02d-%04d", d, m, y)
        }

        fun parseStartTimeSeconds(timeText: String, isPm: Boolean): Int {
            val parts = timeText.trim().split(":")
            var h = parts.getOrNull(0)?.toIntOrNull() ?: 7
            val m = (parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)
            val s = (parts.getOrNull(2)?.toIntOrNull() ?: 0).coerceIn(0, 59)
            if (isPm && h < 12) h += 12
            if (!isPm && h == 12) h = 0
            h = h.coerceIn(0, 23)
            return (h * 3600) + (m * 60) + s
        }

        fun format12HourClock(totalSeconds: Long): String {
            val wrapped = ((totalSeconds % 86400L) + 86400L) % 86400L
            val totalHours = (wrapped / 3600L).toInt()
            var displayHours = totalHours % 12
            if (displayHours == 0) displayHours = 12
            val displayMinutes = ((wrapped % 3600L) / 60L).toInt()
            val displaySeconds = (wrapped % 60L).toInt()
            val ampm = if (totalHours >= 12) "PM" else "AM"
            return String.format(
                Locale.US,
                "%02d:%02d:%02d %s",
                displayHours,
                displayMinutes,
                displaySeconds,
                ampm
            )
        }
    }

    private var displayPhase = 0 // 0 = timer (20s), 1 = date (10s)
    private var phaseElapsed = 0f
    private var isTransitioning = false
    private var transitionProgress = 0f
    private var totalElapsedSec = 0f

    fun reset() {
        displayPhase = 0
        phaseElapsed = 0f
        isTransitioning = false
        transitionProgress = 0f
        totalElapsedSec = 0f
    }

    fun step(deltaSec: Float, settings: StudioSettings): TimerCycleState {
        val dt = deltaSec.coerceIn(0f, 0.2f)
        totalElapsedSec += dt
        phaseElapsed += dt

        if (displayPhase == 0) {
            if (phaseElapsed >= TIMER_DURATION_SEC) {
                displayPhase = 1
                phaseElapsed = 0f
                isTransitioning = true
                transitionProgress = 0f
            }
        } else {
            if (phaseElapsed >= DATE_DURATION_SEC) {
                displayPhase = 0
                phaseElapsed = 0f
                isTransitioning = true
                transitionProgress = 0f
            }
        }

        if (isTransitioning) {
            transitionProgress += dt / TRANSITION_DURATION_SEC
            if (transitionProgress >= 1f) {
                transitionProgress = 1f
                isTransitioning = false
            }
        }

        val displayText = if (displayPhase == 0) {
            val totalSeconds = if (settings.useLiveClock) {
                val now = Calendar.getInstance()
                (now.get(Calendar.HOUR_OF_DAY) * 3600L) +
                    (now.get(Calendar.MINUTE) * 60L) +
                    now.get(Calendar.SECOND)
            } else {
                parseStartTimeSeconds(settings.startTimeText, settings.startTimeIsPm).toLong() +
                    totalElapsedSec.toLong()
            }
            format12HourClock(totalSeconds)
        } else {
            settings.customDateText.ifBlank { getNextThursdayDateString() }
        }

        var alpha = 1f
        var translateX = 0f
        if (isTransitioning) {
            val p = transitionProgress
            val ease = if (p < 0.5f) 2f * p * p else -1f + (4f - 2f * p) * p
            if (displayPhase == 0) {
                if (p < 0.5f) {
                    alpha = 1f - ease * 2f
                    translateX = -200f * ease * 2f
                } else {
                    alpha = (ease - 0.5f) * 2f
                    translateX = 200f * (1f - (ease - 0.5f) * 2f)
                }
            } else {
                if (p < 0.5f) {
                    alpha = 1f - ease * 2f
                    translateX = 200f * ease * 2f
                } else {
                    alpha = (ease - 0.5f) * 2f
                    translateX = -200f * (1f - (ease - 0.5f) * 2f)
                }
            }
        }

        return TimerCycleState(
            displayText = displayText,
            isTimerPhase = displayPhase == 0,
            alpha = alpha.coerceIn(0f, 1f),
            translateXPx1080 = translateX
        )
    }
}
