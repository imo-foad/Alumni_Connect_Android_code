package com.example.alumni_connect_ai_redesign.feature.cv.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.CvRepository

/** مصنع ViewModel اقتراحات السيرة — بياخد معرّف الملف من المسار. */
class CvSuggestionsViewModelFactory(
    private val cvRepository: CvRepository,
    private val cvId: String
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CvSuggestionsViewModel::class.java)) {
            return CvSuggestionsViewModel(
                cvRepository = cvRepository,
                cvId = cvId
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
