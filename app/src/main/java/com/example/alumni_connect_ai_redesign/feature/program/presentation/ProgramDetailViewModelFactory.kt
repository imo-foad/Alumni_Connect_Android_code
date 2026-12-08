package com.example.alumni_connect_ai_redesign.feature.program.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.ProgramRepository

/** مصنع ViewModel تفاصيل البرنامج — بياخد معرّف البرنامج من المسار. */
class ProgramDetailViewModelFactory(
    private val programRepository: ProgramRepository,
    private val programId: String
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProgramDetailViewModel::class.java)) {
            return ProgramDetailViewModel(
                programRepository = programRepository,
                programId = programId
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
