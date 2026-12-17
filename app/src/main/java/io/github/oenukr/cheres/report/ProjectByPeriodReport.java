// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.report;

import android.content.Context;

import java.util.ArrayList;
import java.util.Calendar;

import io.github.oenukr.cheres.R;
import io.github.oenukr.cheres.db.DatabaseHelper.TransactionColumns;
import io.github.oenukr.cheres.db.MyEntityManager;
import io.github.oenukr.cheres.graph.Report2DChart;
import io.github.oenukr.cheres.model.Currency;
import io.github.oenukr.cheres.model.Project;
import io.github.oenukr.cheres.utils.MyPreferences;

/**
 * 2D Chart Report to display monthly results by Projects.
 *
 * @author Abdsandryk
 */
public class ProjectByPeriodReport extends Report2DChart {

    public ProjectByPeriodReport(Context context, MyEntityManager em, Calendar startPeriod, int periodLength, Currency currency) {
        super(context, em, startPeriod, periodLength, currency);
    }

    /* (non-Javadoc)
     * @see io.github.oenukr.cheres.graph.ReportGraphic2D#getFilterName()
     */
    @Override
    public String getFilterName() {
        if (!filterIds.isEmpty()) {
            long projectId = filterIds.get(currentFilterOrder);
            Project project = em.getProject(projectId);
            if (project != null) {
                return project.getTitle();
            } else {
                return context.getString(R.string.no_project);
            }
        } else {
            // no project
            return context.getString(R.string.no_project);
        }
    }

    @Override
    public void setFilterIds() {
        boolean includeNoProject = MyPreferences.includeNoFilterInReport(context);
        filterIds = new ArrayList<>();
        currentFilterOrder = 0;
        ArrayList<Project> projects = em.getAllProjectsList(includeNoProject);
        if (!projects.isEmpty()) {
            Project p;
            for (int i = 0; i < projects.size(); i++) {
                p = projects.get(i);
                filterIds.add(p.getId());
            }
        }
    }

    @Override
    protected void setColumnFilter() {
        columnFilter = TransactionColumns.project_id.name();
    }

    @Override
    public String getNoFilterMessage(Context context) {
        return context.getString(R.string.report_no_project);
    }
}
