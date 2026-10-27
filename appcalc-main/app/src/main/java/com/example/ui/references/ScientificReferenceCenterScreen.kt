package com.example.ui.references

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import com.example.data.references.PaperEntity

/**
 * Compatibility wrapper delegating to the rewritten [ScientificReferenceScreen].
 */
@Composable
fun ScientificReferenceCenterScreen(
    selectionMode: Boolean = false,
    navController: NavController? = null,
    onBack: () -> Unit = {},
    viewModel: ScientificReferenceViewModel? = null,
    onPaperSelected: ((PaperEntity) -> Unit)? = null
) {
    ScientificReferenceScreen(
        selectionMode = selectionMode,
        navController = navController,
        onBack = onBack,
        onPaperSelected = onPaperSelected
    )
}

/**
 * Direct [ReferenceCenterScreen] entry point supporting both standard reference browsing
 * and atomic selection mode ("Navigate for Result") via savedStateHandle.
 */
@Composable
fun ReferenceCenterScreen(
    selectionMode: Boolean = false,
    navController: NavController? = null,
    onBack: () -> Unit = {},
    viewModel: ScientificReferenceViewModel? = null,
    onPaperSelected: ((PaperEntity) -> Unit)? = null
) {
    ScientificReferenceScreen(
        selectionMode = selectionMode,
        navController = navController,
        onBack = onBack,
        onPaperSelected = onPaperSelected
    )
}
