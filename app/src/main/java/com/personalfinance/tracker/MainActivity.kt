package com.personalfinance.tracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalfinance.tracker.ui.navigation.FinanceNavGraph
import com.personalfinance.tracker.ui.theme.PersonalFinanceTheme
import com.personalfinance.tracker.ui.viewmodel.FinanceViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = (application as FinanceApp).repository

        setContent {
            PersonalFinanceTheme {
                val viewModel: FinanceViewModel = viewModel(
                    factory = FinanceViewModel.factory(repository)
                )
                FinanceNavGraph(viewModel = viewModel)
            }
        }
    }
}
