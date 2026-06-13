package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Transaction
import com.example.data.model.ExchangeKey
import com.example.data.model.TradingStrategy
import com.example.data.model.TradeLog
import com.example.data.model.BacktestResult
import kotlinx.coroutines.flow.Flow

@Dao
interface ExchangeKeyDao {
    @Query("SELECT * FROM exchange_keys ORDER BY dateLinked DESC")
    fun getAllExchangeKeys(): Flow<List<ExchangeKey>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExchangeKey(key: ExchangeKey)

    @Query("DELETE FROM exchange_keys WHERE id = :id")
    suspend fun deleteExchangeKeyById(id: Int)

    @Query("UPDATE exchange_keys SET isActive = (id = :activeId)")
    suspend fun setActiveExchangeKeyOnly(activeId: Int)
}

@Dao
interface TradingStrategyDao {
    @Query("SELECT * FROM trading_strategies")
    fun getAllStrategies(): Flow<List<TradingStrategy>>

    @Query("SELECT * FROM trading_strategies WHERE id = :id")
    suspend fun getStrategyById(id: String): TradingStrategy?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStrategy(strategy: TradingStrategy)

    @Update
    suspend fun updateStrategy(strategy: TradingStrategy)

    @Query("UPDATE trading_strategies SET isActive = 0")
    suspend fun deactivateAllStrategies()

    @Transaction
    suspend fun activateStrategyOnly(strategyId: String) {
        deactivateAllStrategies()
        getStrategyById(strategyId)?.let {
            updateStrategy(it.copy(isActive = true))
        }
    }
}

@Dao
interface TradeLogDao {
    @Query("SELECT * FROM trade_logs ORDER BY timestamp DESC")
    fun getAllTradeLogs(): Flow<List<TradeLog>>

    @Query("SELECT * FROM trade_logs WHERE strategyId = :strategyId ORDER BY timestamp DESC")
    fun getTradeLogsByStrategy(strategyId: String): Flow<List<TradeLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTradeLog(log: TradeLog)

    @Query("DELETE FROM trade_logs")
    suspend fun clearAllLogs()
}

@Dao
interface BacktestResultDao {
    @Query("SELECT * FROM backtest_results ORDER BY timestamp DESC")
    fun getAllBacktestResults(): Flow<List<BacktestResult>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBacktestResult(result: BacktestResult)

    @Query("DELETE FROM backtest_results WHERE id = :id")
    suspend fun deleteBacktestResultById(id: Int)
}
