// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.widget

import android.app.Activity
import io.github.oenukr.cheres.model.Currency

interface RateNodeOwner {
    fun onBeforeRateDownload()
    fun onAfterRateDownload()
    fun onSuccessfulRateDownload()
    fun onRateChanged()

    fun getActivity(): Activity

    fun getCurrencyFrom(): Currency
    fun getCurrencyTo(): Currency
}
