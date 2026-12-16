/*
 * This file is part of Breezy Weather.
 *
 * Breezy Weather is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by the
 * Free Software Foundation, version 3 of the License.
 *
 * Breezy Weather is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public
 * License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Breezy Weather. If not, see <https://www.gnu.org/licenses/>.
 */

package org.breezyweather.common.snackbar

import android.animation.Animator
import android.animation.ObjectAnimator
import android.animation.AnimatorSet
import android.view.View
import android.view.animation.AnimationUtils
import android.view.animation.Interpolator
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import org.breezyweather.common.extensions.FLOATING_DECELERATE_INTERPOLATOR
import org.breezyweather.common.extensions.getFloatingOvershotEnterAnimators

object SnackbarAnimationUtils : AnimationUtils() {
    val FAST_OUT_SLOW_IN_INTERPOLATOR: Interpolator = FastOutSlowInInterpolator()

    fun getEnterAnimator(view: View, cardStyle: Boolean): Animator {
        if (cardStyle) {
            view.translationY = view.height.toFloat()
            view.scaleX = 0.96f
            view.scaleY = 0.96f
            val translation = ObjectAnimator.ofFloat(view, "translationY", view.height.toFloat(), 0f).apply {
                interpolator = FLOATING_DECELERATE_INTERPOLATOR
            }
            val scaleX = ObjectAnimator.ofFloat(view, "scaleX", 0.96f, 0.90f)
            val scaleY = ObjectAnimator.ofFloat(view, "scaleY", 0.96f, 0.90f)
            return AnimatorSet().apply {
                playTogether(translation, scaleX, scaleY)
            }
        }
        val animators = view.getFloatingOvershotEnterAnimators()
        animators[0].interpolator = FLOATING_DECELERATE_INTERPOLATOR
        return AnimatorSet().apply {
            playTogether(animators[0], animators[1], animators[2])
        }
    }

}
