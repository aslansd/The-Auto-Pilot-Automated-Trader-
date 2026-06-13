package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.ExchangeKeyDao
import com.example.data.dao.TradingStrategyDao
import com.example.data.dao.TradeLogDao
import com.example.data.dao.BacktestResultDao
import com.example.data.model.ExchangeKey
import com.example.data.model.TradingStrategy
import com.example.data.model.TradeLog
import com.example.data.model.BacktestResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ExchangeKey::class,
        TradingStrategy::class,
        TradeLog::class,
        BacktestResult::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun exchangeKeyDao(): ExchangeKeyDao
    abstract fun tradingStrategyDao(): TradingStrategyDao
    abstract fun tradeLogDao(): TradeLogDao
    abstract fun backtestResultDao(): BacktestResultDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "autopilot_trading_database"
                )
                .addCallback(AppDatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class AppDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDatabase(database.tradingStrategyDao())
                }
            }
        }

        private suspend fun populateDatabase(dao: TradingStrategyDao) {
            val defaultStrategies = listOf(
                TradingStrategy(
                    id = "PPO",
                    name = "FinRL PPO (Proximal Policy Optimization)",
                    description = "A deep reinforcement learning agent utilizing clipping to optimize stable actor-critic policy updates. Excels in robust asset scaling with high security bounds under sudden volatility shifts.",
                    riskLevel = "Medium",
                    maxDrawdown = 12.5f,
                    initialBalance = 10000.0,
                    currentBalance = 10000.0,
                    isActive = true,
                    isRlAgent = true,
                    stopLossPercent = 4.0f,
                    takeProfitPercent = 18.0f
                ),
                TradingStrategy(
                    id = "DDPG",
                    name = "FinRL DDPG (Deep Deterministic Policy Gradient)",
                    description = "An actor-critic model optimized for continuous action spaces. Perfect for fine-grained capital distribution and leveraged holding. Can trigger aggressive, high-return moves in bullish markets.",
                    riskLevel = "High",
                    maxDrawdown = 22.0f,
                    initialBalance = 10000.0,
                    currentBalance = 10000.0,
                    isActive = false,
                    isRlAgent = true,
                    stopLossPercent = 6.0f,
                    takeProfitPercent = 30.0f
                ),
                TradingStrategy(
                    id = "A2C",
                    name = "FinRL A2C (Advantage Actor-Critic)",
                    description = "A synchronized parallelized Reinforcement Learning strategy. Implements low-variance gradient updates by evaluating action-advances against base expectations. Best for conservative stock-index baskets.",
                    riskLevel = "Low",
                    maxDrawdown = 8.0f,
                    initialBalance = 10000.0,
                    currentBalance = 10000.0,
                    isActive = false,
                    isRlAgent = true,
                    stopLossPercent = 3.0f,
                    takeProfitPercent = 10.0f
                ),
                TradingStrategy(
                    id = "SMA_CROSS",
                    name = "M3 SMA Crossover (Classical Rule)",
                    description = "A classical technical moving average intersection model. Employs Golden and Death Cross parameters from 50-day and 200-day Simple Moving Averages. Stable, predictable, and requires no neural weight training.",
                    riskLevel = "Low",
                    maxDrawdown = 15.0f,
                    initialBalance = 10000.0,
                    currentBalance = 10000.0,
                    isActive = false,
                    isRlAgent = false,
                    stopLossPercent = 5.0f,
                    takeProfitPercent = 15.0f
                )
            )
            for (strategy in defaultStrategies) {
                dao.insertStrategy(strategy)
            }
        }
    }
}
