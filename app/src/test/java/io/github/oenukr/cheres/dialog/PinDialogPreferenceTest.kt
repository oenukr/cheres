// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.dialog

import android.app.Activity
import android.os.Bundle
import io.github.oenukr.cheres.R
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowAlertDialog

@RunWith(RobolectricTestRunner::class)
class PinDialogPreferenceTest {

    @Test
    fun showDialogWithNullStateDisplaysPinDialogWithoutCrashing() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val preference = PinDialogPreference(activity)
        val showDialogMethod = PinDialogPreference::class.java.getDeclaredMethod(
            "showDialog",
            Bundle::class.java,
        ).apply {
            isAccessible = true
        }

        showDialogMethod.invoke(preference, null)

        val dialog = ShadowAlertDialog.getLatestAlertDialog()
        assertNotNull(dialog)
        assertTrue(dialog.isShowing)
        dialog.dismiss()
    }
}
