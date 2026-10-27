package com.example.ui.calculators.phstrip

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class PhAnalyzerViewModelFactory(
    private val application: Application,
    private val numRows: Int = 4
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PhAnalyzerViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PhAnalyzerViewModel(application, numRows) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
