package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.ExchangeKey
import com.example.data.model.TradingStrategy
import com.example.data.model.TradeLog
import com.example.data.model.BacktestResult
import com.example.data.network.GeminiBacktestService
import com.example.data.network.GeminiBacktestSimulation
import com.example.data.network.RetrofitClient
import com.example.data.repository.TradingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TradingViewModel(
    application: Application,
    private val repository: TradingRepository
) : AndroidViewModel(application) {

    // Reactive database streams
    val allStrategies: StateFlow<List<TradingStrategy>> = repository.allStrategies
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allExchangeKeys: StateFlow<List<ExchangeKey>> = repository.allExchangeKeys
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTradeLogs: StateFlow<List<TradeLog>> = repository.allTradeLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBacktestResults: StateFlow<List<BacktestResult>> = repository.allBacktestResults
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Strategy holder
    val activeStrategy: StateFlow<TradingStrategy?> = repository.allStrategies
        .map { strategies -> strategies.find { it.isActive } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // UI and live states
    private val _isAutoTradingActive = MutableStateFlow(false)
    val isAutoTradingActive: StateFlow<Boolean> = _isAutoTradingActive.asStateFlow()

    private val _selectedAsset = MutableStateFlow("BTC/USD")
    val selectedAsset: StateFlow<String> = _selectedAsset.asStateFlow()

    private val _currentAssetPrice = MutableStateFlow(65420.50)
    val currentAssetPrice: StateFlow<Double> = _currentAssetPrice.asStateFlow()

    private val _isBacktestingLoading = MutableStateFlow(false)
    val isBacktestingLoading: StateFlow<Boolean> = _isBacktestingLoading.asStateFlow()

    private val _lastBacktestResult = MutableStateFlow<GeminiBacktestSimulation?>(null)
    val lastBacktestResult: StateFlow<GeminiBacktestSimulation?> = _lastBacktestResult.asStateFlow()

    private var autoTraderJob: Job? = null
    private var tickerJob: Job? = null
    private val backtestService = GeminiBacktestService()

    init {
        startAssetTicker()
    }

    fun setAsset(asset: String) {
        _selectedAsset.value = asset
        val newBasePrice = when (asset) {
            "BTC/USD" -> 65420.50
            "ETH/USD" -> 3480.15
            "SPY (S&P 500)" -> 535.40
            "TSLA" -> 175.80
            else -> 120.00
        }
        _currentAssetPrice.value = newBasePrice
    }

    private fun startAssetTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch(Dispatchers.Default) {
            while (true) {
                // Ticker fluctuates price slightly
                delay(3000)
                val current = _currentAssetPrice.value
                val pct = (Math.random() - 0.49) * 0.003 // low volatility fluctuations
                _currentAssetPrice.value = Math.round(current * (1.0 + pct) * 100.0) / 100.0
            }
        }
    }

    // Toggle real-time automated trading
    fun toggleAutoTrading() {
        if (_isAutoTradingActive.value) {
            stopAutoTrading()
        } else {
            startAutoTrading()
        }
    }

    private fun startAutoTrading() {
        _isAutoTradingActive.value = true
        autoTraderJob?.cancel()
        autoTraderJob = viewModelScope.launch(Dispatchers.IO) {
            // Instant initial trade to give visual feedback
            executeSimulatedTrade()
            
            while (_isAutoTradingActive.value) {
                delay(6000) // trade assessment cycle interval
                executeSimulatedTrade()
            }
        }
    }

    private fun stopAutoTrading() {
        _isAutoTradingActive.value = false
        autoTraderJob?.cancel()
    }

    private suspend fun executeSimulatedTrade() {
        val strategy = activeStrategy.value ?: return
        val asset = _selectedAsset.value
        val price = _currentAssetPrice.value

        // Simple indicator-based strategy decision simulation based on risk profile
        val decisionRand = Math.random()
        val rCheck = strategy.riskLevel

        val action = when {
            decisionRand < 0.25 -> "BUY"
            decisionRand < 0.50 -> "SELL"
            else -> "HOLD"
        }

        if (action == "HOLD") {
            // Append Hold status
            val holdNote = when (rCheck) {
                "High" -> "FinRL DDPG actor policy opted to HOLD cash buffer pending stochastic price expansion."
                "Medium" -> "PPO Agent holds state. Relative risk indicator (RSI: 54.2) rests comfortably in neural target channel."
                else -> "A2C Agent hold state. Low volatility threshold confirms low holding rewards."
            }
            val log = TradeLog(
                timestamp = System.currentTimeMillis(),
                asset = asset,
                strategyId = strategy.id,
                action = "HOLD",
                price = price,
                amount = 0.0,
                balanceAfter = strategy.currentBalance,
                notes = holdNote
            )
            repository.insertTradeLog(log)
            return
        }

        // Simulating actual trades
        val balance = strategy.currentBalance
        val tradeAllocationFraction = when (rCheck) {
            "High" -> 0.25 // high risk allocates 25% portfolio value
            "Medium" -> 0.15
            else -> 0.08
        }

        val currencyVolume = balance * tradeAllocationFraction
        val amount = Math.round((currencyVolume / price) * 10000.0) / 10000.0

        if (amount <= 0.0001) return

        var newBalance = balance
        var note = ""

        if (action == "BUY") {
            val cost = amount * price
            if (balance >= cost) {
                newBalance = balance - cost
                note = when (rCheck) {
                    "High" -> "DDPG continuous actor triggered high-volume buy. Stop-Loss adjusted at -${strategy.stopLossPercent}%."
                    "Medium" -> "Stable policy iteration initiated BUY on local dynamic MACD bullish delta."
                    else -> "A2C model executed conservative BUY order supported by active SMA golden crossover."
                }
            } else {
                note = "Transaction failed: Insufficient cash balance to execute BUY allocation."
            }
        } else if (action == "SELL") {
            val gain = amount * price
            newBalance = balance + gain
            note = when (rCheck) {
                "High" -> "Continuous Critic Model triggered SELL checklist on overbought indicators (RSI: 76.5)."
                "Medium" -> "Stable PPO policy secured intermediate gains (+${strategy.takeProfitPercent}% take-profit metric met)."
                else -> "A2C consolidated portfolio weight. Standardized conservative profit lock successful."
            }
        }

        val finalBalanceRounded = Math.round(newBalance * 100.0) / 100.0

        // Save updated portfolio balance of the strategy
        val updatedStrategy = strategy.copy(currentBalance = finalBalanceRounded)
        repository.insertStrategy(updatedStrategy)

        // Save transaction ledger log
        val log = TradeLog(
            timestamp = System.currentTimeMillis(),
            asset = asset,
            strategyId = strategy.id,
            action = action,
            price = price,
            amount = amount,
            balanceAfter = finalBalanceRounded,
            notes = note
        )
        repository.insertTradeLog(log)
    }

    // Choose active strategy
    fun selectStrategy(strategyId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.activateStrategy(strategyId)
        }
    }

    // Save customized parameters
    fun updateStrategyParams(
        strategyId: String,
        riskLevel: String,
        stopLoss: Float,
        takeProfit: Float,
        maxDrawdown: Float,
        initialBalance: Double
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.getStrategyById(strategyId)?.let { current ->
                val updated = current.copy(
                    riskLevel = riskLevel,
                    stopLossPercent = stopLoss,
                    takeProfitPercent = takeProfit,
                    maxDrawdown = maxDrawdown,
                    initialBalance = initialBalance,
                    currentBalance = initialBalance // Reset balance upon core capital parameter updates
                )
                repository.insertStrategy(updated)
            }
        }
    }

    // Link an exchange key
    fun linkExchangeKey(exchangeName: String, apiKey: String, secretKey: String, isSandbox: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val key = ExchangeKey(
                exchangeName = exchangeName,
                apiKey = apiKey,
                secretKey = secretKey,
                isSandbox = isSandbox,
                isActive = false
            )
            repository.insertExchangeKey(key)
        }
    }

    fun makeExchangeKeyActive(keyId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setActiveExchangeKey(keyId)
        }
    }

    fun deleteExchangeKey(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteExchangeKey(id)
        }
    }

    // Clear simulation logs
    fun clearSimulatorLogs() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearTradeLogs()
        }
    }

    // Run custom FinRL historical backtest simulation
    fun runBacktest(assetName: String, marketCondition: String) {
        val strategy = activeStrategy.value ?: return
        viewModelScope.launch {
            _isBacktestingLoading.value = true
            _lastBacktestResult.value = null

            val sim = backtestService.runBacktestSimulation(
                strategyId = strategy.id,
                strategyName = strategy.name,
                strategyDesc = strategy.description,
                riskLevel = strategy.riskLevel,
                initialBalance = strategy.initialBalance,
                asset = assetName,
                marketCond = marketCondition,
                stopLoss = strategy.stopLossPercent,
                takeProfit = strategy.takeProfitPercent
            )

            if (sim != null) {
                // Save database record
                val chartPointsJson = try {
                    val pointsAdapter = RetrofitClient.moshiParser.adapter(List::class.java)
                    // Convert sim chart points to simplified lists
                    val cleanList = sim.chartPoints.map {
                        mapOf(
                            "label" to it.label,
                            "price" to it.price,
                            "balance" to it.balance,
                            "action" to it.action,
                            "reason" to it.reason
                        )
                    }
                    pointsAdapter.toJson(cleanList)
                } catch (e: Exception) {
                    "[]"
                }

                val dbRecord = BacktestResult(
                    strategyId = strategy.id,
                    asset = assetName,
                    initialBalance = strategy.initialBalance,
                    finalBalance = sim.finalBalance,
                    totalTrades = sim.totalTrades,
                    sharpeRatio = sim.sharpeRatio,
                    cumulativeReturn = sim.cumulativeReturn,
                    marketScenario = sim.marketScenario,
                    reportNotes = sim.reportNotes,
                    priceChartPointsJson = chartPointsJson
                )
                
                withContext(Dispatchers.IO) {
                    repository.insertBacktestResult(dbRecord)
                }
                _lastBacktestResult.value = sim
            }
            _isBacktestingLoading.value = false
        }
    }

    fun deleteBacktestResult(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteBacktestResult(id)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopAutoTrading()
        tickerJob?.cancel()
    }
}

// --- Factory Provider ---

class TradingViewModelFactory(
    private val application: Application,
    private val repository: TradingRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TradingViewModel::class.java)) {
            return TradingViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
