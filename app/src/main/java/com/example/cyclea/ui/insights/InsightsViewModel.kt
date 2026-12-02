package com.example.cyclea.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cyclea.data.repo.LogRepository
import com.example.cyclea.domain.CycleBuilder
import com.example.cyclea.domain.Insights
import com.example.cyclea.domain.InsightsCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class InsightsViewModel @Inject constructor(repo: LogRepository) : ViewModel() {
    val insights: StateFlow<Insights?> = repo.logs
        .map { logs -> InsightsCalculator.calculate(logs, CycleBuilder.build(logs)) as Insights? }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
