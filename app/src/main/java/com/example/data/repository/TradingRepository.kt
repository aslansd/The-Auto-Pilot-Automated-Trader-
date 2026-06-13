package com.example.data.repository

import com.example.data.dao.ExchangeKeyDao
import com.example.data.dao.TradingStrategyDao
import com.example.data.dao.TradeLogDao
import com.example.data.dao.BacktestResultDao
import com.example.data.model.ExchangeKey
import com.example.data.model.TradingStrategy
import com.example.data.model.TradeLog
import com.example.data.model.BacktestResult
import kotlinx.coroutines.flow.Flow

class TradingRepository(
    private val exchangeKeyDao: ExchangeKeyDao,
    private val tradingStrategyDao: TradingStrategyDao,
    private val tradeLogDao: TradeLogDao,
    private val backtestResultDao: BacktestResultDao
) {
    val allExchangeKeys: Flow<List<ExchangeKey>> = exchangeKeyDao.getAllExchangeKeys()
    val allStrategies: Flow<List<TradingStrategy>> = tradingStrategyDao.getAllStrategies()
    val allTradeLogs: Flow<List<TradeLog>> = tradeLogDao.getAllTradeLogs()
    val allBacktestResults: Flow<List<BacktestResult>> = backtestResultDao.getAllBacktestResults()

    suspend fun insertExchangeKey(key: ExchangeKey) {
        exchangeKeyDao.insertExchangeKey(key)
    }

    suspend fun deleteExchangeKey(id: Int) {
        exchangeKeyDao.deleteExchangeKeyById(id)
    }

    suspend fun setActiveExchangeKey(id: Int) {
        exchangeKeyDao.setActiveExchangeKeyOnly(id)
    }

    suspend fun getStrategyById(id: String): TradingStrategy? {
        return tradingStrategyDao.getStrategyById(id)
    }

    suspend fun insertStrategy(strategy: TradingStrategy) {
        tradingStrategyDao.insertStrategy(strategy)
    }

    suspend fun updateStrategy(strategy: TradingStrategy) {
        tradingStrategyDao.updateStrategy(strategy)
    }

    suspend fun activateStrategy(strategyId: String) {
        tradingStrategyDao.activateStrategyOnly(strategyId)
    }

    suspend fun getTradeLogsByStrategy(strategyId: String): Flow<List<TradeLog>> {
        return tradeLogDao.getTradeLogsByStrategy(strategyId)
    }

    suspend fun insertTradeLog(log: TradeLog) {
        tradeLogDao.insertTradeLog(log)
    }

    suspend fun clearTradeLogs() {
        tradeLogDao.clearAllLogs()
    }

    suspend fun insertBacktestResult(result: BacktestResult) {
        backtestResultDao.insertBacktestResult(result)
    }

    suspend fun deleteBacktestResult(id: Int) {
        backtestResultDao.deleteBacktestResultById(id)
    }
}
