package com.delivery.bill.cue.domain
import com.delivery.bill.cue.sync.*
import org.junit.Assert.*
import org.junit.Test
class SyncDecisionTest {
    @Test fun firstUploadAndEqualCopies(){assertEquals(SyncDecision.UPLOAD,syncDecision("a",null,null));assertEquals(SyncDecision.UNCHANGED,syncDecision("a","a",null))}
    @Test fun neverOverwritesIndependentChanges(){assertEquals(SyncDecision.CONFLICT,syncDecision("local","remote",null));assertEquals(SyncDecision.CONFLICT,syncDecision("a","b","old"))}
    @Test fun oneSidedChangesChooseCorrectDirection(){assertEquals(SyncDecision.UPLOAD,syncDecision("new","old","old"));assertEquals(SyncDecision.DOWNLOAD,syncDecision("old","new","old"))}
    @Test fun sixMonthsAndInactiveFilters(){val end=java.time.LocalDate.of(2026,12,1);assertEquals(java.time.LocalDate.of(2026,6,2),statisticsRange(StatisticsPeriod.SIX_MONTHS,end).first);assertTrue(StatisticsFilter(category=StatisticsCategory.INACTIVE).matches("a","A",BillKind.BILL,false));assertFalse(StatisticsFilter(category=StatisticsCategory.INACTIVE).matches("a","A",BillKind.BILL,true))}
}
