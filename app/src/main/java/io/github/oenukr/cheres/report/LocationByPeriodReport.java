// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.report;

import android.content.Context;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import io.github.oenukr.cheres.R;
import io.github.oenukr.cheres.db.DatabaseHelper.TransactionColumns;
import io.github.oenukr.cheres.db.MyEntityManager;
import io.github.oenukr.cheres.graph.Report2DChart;
import io.github.oenukr.cheres.model.Currency;
import io.github.oenukr.cheres.model.MyLocation;
import io.github.oenukr.cheres.utils.MyPreferences;

/**
 * 2D Chart Report to display monthly results by Locations.
 *
 * @author Abdsandryk
 */
public class LocationByPeriodReport extends Report2DChart {

    public LocationByPeriodReport(Context context, MyEntityManager em, Calendar startPeriod, int periodLength, Currency currency) {
        super(context, em, startPeriod, periodLength, currency);
    }

    @Override
    public String getFilterName() {
        if (!filterIds.isEmpty()) {
            long locationId = filterIds.get(currentFilterOrder);
            MyLocation location = em.get(MyLocation.class, locationId);
            if (location != null) {
                return location.title;
            } else {
                return context.getString(R.string.current_location);
            }
        } else {
            // no location
            return context.getString(R.string.current_location);
        }
    }

    /* (non-Javadoc)
     * @see io.github.oenukr.cheres.graph.ReportGraphic2D#setFilterIds()
     */
    @Override
    public void setFilterIds() {
        boolean includeNoLocation = MyPreferences.includeNoFilterInReport(context);
        filterIds = new ArrayList<>();
        currentFilterOrder = 0;
        List<MyLocation> locations = em.getAllLocationsList(includeNoLocation);
        if (!locations.isEmpty()) {
            MyLocation l;
            for (int i = 0; i < locations.size(); i++) {
                l = locations.get(i);
                filterIds.add(l.id);
            }
        }
    }

    @Override
    protected void setColumnFilter() {
        columnFilter = TransactionColumns.location_id.name();
    }

    @Override
    public String getNoFilterMessage(Context context) {
        return context.getString(R.string.report_no_location);
    }

}
