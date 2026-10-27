package com.example.ui.calculators.labtape

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController

/**
 * SmartLabTapeCalculatorScreen delegates to SmartLabTapeScreen
 * to ensure consistency across routes and avoid black/blank screens.
 */
@Composable
fun SmartLabTapeCalculatorScreen(
    onBack: () -> Unit,
    tapeId: String? = null,
    stepLabel: String? = null,
    formula: String? = null,
    toolName: String? = null,
    paramsJson: String? = null,
    finalResult: String? = null,
    onNavigateToTool: ((String) -> Unit)? = null,
    navController: NavController? = null,
    savedStateHandle: SavedStateHandle? = null,
    viewModel: SmartTapeViewModel = viewModel(
        factory = SmartTapeViewModel.Factory(
            LocalContext.current.applicationContext as Application,
            savedStateHandle ?: navController?.currentBackStackEntry?.savedStateHandle
        )
    )
) {
    SmartLabTapeScreen(
        onBack = onBack,
        tapeId = tapeId,
        stepLabel = stepLabel,
        formula = formula,
        toolName = toolName,
        paramsJson = paramsJson,
        finalResult = finalResult,
        onNavigateToTool = onNavigateToTool,
        navController = navController,
        savedStateHandle = savedStateHandle,
        viewModel = viewModel
    )
}

/**
 * SmartLabTapeScreen provides the exact composable referenced in specifications
 * with atomic single-execution SavedStateHandle consumption.
 */
@Composable
fun SmartLabTapeScreen(
    onBack: () -> Unit,
    tapeId: String? = null,
    stepLabel: String? = null,
    formula: String? = null,
    toolName: String? = null,
    paramsJson: String? = null,
    finalResult: String? = null,
    onNavigateToTool: ((String) -> Unit)? = null,
    navController: NavController? = null,
    savedStateHandle: SavedStateHandle? = null,
    viewModel: SmartTapeViewModel = viewModel(
        factory = SmartTapeViewModel.Factory(
            LocalContext.current.applicationContext as Application,
            savedStateHandle ?: navController?.currentBackStackEntry?.savedStateHandle
        )
    )
) {
    val currentBackStackEntry = navController?.currentBackStackEntry
    val targetHandle = currentBackStackEntry?.savedStateHandle ?: savedStateHandle

    LaunchedEffect(targetHandle) {
        // Collect the flow directly inside the coroutine
        targetHandle?.getStateFlow<String?>("importedFormula", null)?.collect { formulaEmission ->
            if (!formulaEmission.isNullOrBlank()) {
                // ATOMIC CONSUMPTION: remove() returns the value ONLY if it exists in the map at this exact millisecond. 
                // If this block runs twice rapidly due to recomposition, the second remove() returns null, preventing a double-add.
                val consumedFormula = targetHandle.remove<String>("importedFormula")
                val consumedLabel = targetHandle.remove<String>("importedLabel")

                if (consumedFormula != null) {
                    viewModel.addImportedStep(label = consumedLabel ?: "Tool", formula = consumedFormula)
                }
            }
        }
    }

    SmartTapeCalculatorScreen(
        onBack = onBack,
        tapeId = tapeId,
        stepLabel = stepLabel,
        formula = formula,
        toolName = toolName,
        paramsJson = paramsJson,
        finalResult = finalResult,
        onNavigateToTool = onNavigateToTool,
        navController = navController,
        savedStateHandle = targetHandle,
        viewModel = viewModel
    )
}


