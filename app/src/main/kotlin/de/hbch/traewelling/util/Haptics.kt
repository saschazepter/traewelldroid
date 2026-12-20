package de.hbch.traewelling.util

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

fun View.performToggleHaptic(enabled: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val feedback = if (enabled) {
            HapticFeedbackConstants.TOGGLE_ON
        } else {
            HapticFeedbackConstants.TOGGLE_OFF
        }
        performHapticFeedback(feedback)
    }
}

fun View.performConfirmHaptic() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    }
}

fun View.performRejectHaptic() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        performHapticFeedback(HapticFeedbackConstants.REJECT)
    }
}

fun View.performResultHaptic(success: Boolean) {
    if (success) {
        performConfirmHaptic()
    } else {
        performRejectHaptic()
    }
}

fun View.performSegmentTickHaptic() {
    val feedback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        HapticFeedbackConstants.SEGMENT_TICK
    } else {
        HapticFeedbackConstants.CLOCK_TICK
    }
    performHapticFeedback(feedback)
}

fun View.performSelectionTickHaptic() {
    val feedback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
    } else {
        HapticFeedbackConstants.CLOCK_TICK
    }
    performHapticFeedback(feedback)
}
