package com.delivery.bill.cue.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.delivery.bill.cue.domain.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

class StatisticsViewModel(private val savedState: SavedStateHandle) : ViewModel() {
    private fun restore(prefix: String) = StatisticsFilter(
        category = StatisticsCategory.valueOf(savedState["${prefix}Category"] ?: StatisticsCategory.ALL.name),
        period = StatisticsPeriod.valueOf(savedState["${prefix}Period"] ?: StatisticsPeriod.THREE_MONTHS.name),
        start = savedState.get<String>("${prefix}Start")?.let(LocalDate::parse) ?: LocalDate.now().minusMonths(3).plusDays(1),
        end = savedState.get<String>("${prefix}End")?.let(LocalDate::parse) ?: LocalDate.now(),
        projectId = savedState["${prefix}Project"], name = savedState["${prefix}Name"] ?: ""
    )
    private val draftState = MutableStateFlow(restore("statsDraft"))
    private val appliedState = MutableStateFlow(restore("statsApplied"))
    val draft = draftState.asStateFlow()
    val applied = appliedState.asStateFlow()
    private fun persist(prefix: String, value: StatisticsFilter) {
        savedState["${prefix}Category"] = value.category.name
        savedState["${prefix}Period"] = value.period.name
        savedState["${prefix}Start"] = value.start.toString()
        savedState["${prefix}End"] = value.end.toString()
        savedState["${prefix}Project"] = value.projectId
        savedState["${prefix}Name"] = value.name
    }
    fun update(value: StatisticsFilter) { draftState.value = value; persist("statsDraft", value) }
    fun quickRange(period: StatisticsPeriod) {
        val (start, end) = statisticsRange(period, LocalDate.now())
        update(draft.value.copy(period = period, start = start, end = end))
    }
    fun project(id: String?, name: String) = update(draft.value.copy(projectId = id, name = name.trim()))
    fun apply() {
        if (!draft.value.valid) return
        appliedState.value = draft.value
        persist("statsApplied", draft.value)
    }
    fun reset() { update(StatisticsFilter()); apply() }
}
