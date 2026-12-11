package de.hbch.traewelling.ui.tag

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.models.status.Tag
import de.hbch.traewelling.api.safeDataApiCall
import de.hbch.traewelling.api.safeUnitApiCall

class TagViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    suspend fun getTagsForStatus(statusId: Int): List<Tag>? {
        return safeDataApiCall {
            traewellingApi.checkInService.getTagsForStatusById(statusId)
        }.getOrNull()
    }

    suspend fun createTag(statusId: Int, tag: Tag): Tag? {
        return safeDataApiCall {
            traewellingApi.checkInService.createTagForStatus(statusId, tag)
        }.getOrNull()
    }

    suspend fun updateTag(statusId: Int, tag: Tag): Tag? {
        return safeDataApiCall {
            traewellingApi.checkInService.updateTagForStatus(statusId, tag.key, tag)
        }.getOrNull()
    }

    suspend fun deleteTag(statusId: Int, tag: Tag): Boolean {
        return safeUnitApiCall {
            traewellingApi.checkInService.deleteTagForStatus(statusId, tag.key)
        }.isSuccess
    }
}
