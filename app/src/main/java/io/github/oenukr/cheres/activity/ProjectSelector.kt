// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.activity

import android.app.Activity
import android.widget.ArrayAdapter
import android.widget.ListAdapter
import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.db.DatabaseAdapter
import io.github.oenukr.cheres.db.MyEntityManager
import io.github.oenukr.cheres.model.Project
import io.github.oenukr.cheres.utils.MyPreferences
import io.github.oenukr.cheres.utils.TransactionUtils

class ProjectSelector<A : AbstractActivity> @JvmOverloads constructor(
    activity: A,
    db: DatabaseAdapter,
    layout: ActivityLayout,
    emptyId: Int = R.string.no_project,
) : MyEntitySelector<Project, A>(
    Project::class.java,
    activity,
    db,
    layout,
    MyPreferences.isShowProject(activity),
    R.id.project,
    R.id.project_add,
    R.id.project_clear,
    R.string.project,
    emptyId,
    R.id.project_show_list,
    R.id.project_close_filter,
    R.id.project_show_filter,
) {

    override fun getEditActivityClass(): Class<*> = ProjectActivity::class.java

    override fun fetchEntities(entityManager: MyEntityManager): List<Project> =
        em.getActiveProjectsList(true)

    override fun createAdapter(activity: Activity?, entities: MutableList<Project>?): ListAdapter =
        TransactionUtils.createProjectAdapter(activity, entities)

    override fun createFilterAdapter(): ArrayAdapter<Project> =
        TransactionUtils.projectFilterAdapter(activity, em)

    override fun isListPickConfigured(): Boolean = MyPreferences.isProjectSelectorList(activity)
}
