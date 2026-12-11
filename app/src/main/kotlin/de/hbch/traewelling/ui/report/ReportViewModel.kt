package de.hbch.traewelling.ui.report

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.models.report.Report
import de.hbch.traewelling.api.safeUnitApiCall

class ReportViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    suspend fun createReport(report: Report): Boolean {
        return safeUnitApiCall {
            traewellingApi.reportService.createReport(report)
        }.isSuccess
    }
}
