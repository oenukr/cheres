// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.activity

import android.view.View
import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.blotter.BlotterFilter
import io.github.oenukr.cheres.filter.Criteria
import io.github.oenukr.cheres.model.MyLocation

class LocationsListActivity : MyEntityListActivity<MyLocation>(
    MyLocation::class.java,
    R.string.no_locations,
) {

    override fun getEditActivityClass(): Class<out MyEntityActivity<MyLocation>> =
        LocationActivity::class.java

    override fun createBlotterCriteria(location: MyLocation?): Criteria =
        Criteria.eq(BlotterFilter.LOCATION_ID, location?.id.toString())

    override fun deleteItem(v: View?, position: Int, id: Long) {
        db.deleteLocation(id)
        recreateCursor()
    }
}
