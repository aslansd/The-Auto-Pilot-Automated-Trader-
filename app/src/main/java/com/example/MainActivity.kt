package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.data.database.AppDatabase
import com.example.data.repository.TradingRepository
import com.example.ui.screens.BacktestScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LinkExchangeScreen
import com.example.ui.screens.StrategyScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TradingViewModel
import com.example.ui.viewmodel.TradingViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Core Room database setup in main activity lifecycle scope
        val database = AppDatabase.getDatabase(applicationContext, lifecycleScope)
        val repository = TradingRepository(
            database.exchangeKeyDao(),
            database.tradingStrategyDao(),
            database.tradeLogDao(),
            database.backtestResultDao()
        )
        val factory = TradingViewModelFactory(application, repository)
        val viewModel = ViewModelProvider(this, factory)[TradingViewModel::class.java]

        setContent {
            MyApplicationTheme {
                var currentTab by rememberSaveable { mutableStateOf("dashboard") }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NavigationBarItem(
                                selected = currentTab == "dashboard",
                                onClick = { currentTab = "dashboard" },
                                icon = { Icon(Icons.Default.Analytics, contentDescription = "Dashboard") },
                                label = { Text("Control Panel") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_dashboard")
                            )

                            NavigationBarItem(
                                selected = currentTab == "backtest",
                                onClick = { currentTab = "backtest" },
                                icon = { Icon(Icons.Default.History, contentDescription = "Backtester") },
                                label = { Text("Backtest") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_backtest")
                            )

                            NavigationBarItem(
                                selected = currentTab == "strategy",
                                onClick = { currentTab = "strategy" },
                                icon = { Icon(Icons.Default.Settings, contentDescription = "Strategies") },
                                label = { Text("RL Agents") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_strategy")
                            )

                            NavigationBarItem(
                                selected = currentTab == "link_keys",
                                onClick = { currentTab = "link_keys" },
                                icon = { Icon(Icons.Default.Key, contentDescription = "Exchanges") },
                                label = { Text("API Keys") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_link_keys")
                            )
                        }
                    }
                ) { innerPadding ->
                    when (currentTab) {
                        "dashboard" -> DashboardScreen(
                            viewModel = viewModel,
                            modifier = Modifier.padding(innerPadding)
                        )
                        "backtest" -> BacktestScreen(
                            viewModel = viewModel,
                            modifier = Modifier.padding(innerPadding)
                        )
                        "strategy" -> StrategyScreen(
                            viewModel = viewModel,
                            modifier = Modifier.padding(innerPadding)
                        )
                        "link_keys" -> LinkExchangeScreen(
                            viewModel = viewModel,
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
    }
}
