// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.activity

import android.view.View
import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.blotter.BlotterFilter
import io.github.oenukr.cheres.filter.Criteria
import io.github.oenukr.cheres.model.Project

class ProjectListActivity : MyEntityListActivity<Project>(
    Project::class.java,
    R.string.no_projects,
) {

    override fun getEditActivityClass(): Class<out ProjectActivity> =
        ProjectActivity::class.java

    override fun createBlotterCriteria(project: Project): Criteria =
        Criteria.eq(BlotterFilter.PROJECT_ID, project.id.toString())

    override fun deleteItem(v: View?, position: Int, id: Long) {
        db.deleteProject(id)
        recreateCursor()
    }
}
