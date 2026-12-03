package com.regina.quizisland.audio

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

/** Success / error / light tap, as on iOS (port guide §10). */
object Haptics {
    fun success(view: View) = view.performHapticFeedback(
        if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
    )

    fun error(view: View) = view.performHapticFeedback(
        if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
    )

    fun tap(view: View) = view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
}
