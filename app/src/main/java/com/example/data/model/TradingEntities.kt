package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@Entity(tableName = "exchange_keys")
@JsonClass(generateAdapter = true)
data class ExchangeKey(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val exchangeName: String,
    val apiKey: String,
    val secretKey: String,
    val isSandbox: Boolean = true,
    val isActive: Boolean = false,
    val dateLinked: Long = System.currentTimeMillis()
)

@Entity(tableName = "trading_strategies")
@JsonClass(generateAdapter = true)
data class TradingStrategy(
    @PrimaryKey val id: String, // e.g. "PPO", "DDPG", "A2C", "SMA_CROSS"
    val name: String,
    val description: String,
    val riskLevel: String, // "Low", "Medium", "High"
    val maxDrawdown: Float, // e.g. 15.0f for 15%
    val initialBalance: Double, // e.g. 10000.0
    val currentBalance: Double, // starts at initialBalance
    val isActive: Boolean = false,
    val isRlAgent: Boolean = true,
    val stopLossPercent: Float = 5.0f,
    val takeProfitPercent: Float = 15.0f
)

@Entity(tableName = "trade_logs")
@JsonClass(generateAdapter = true)
data class TradeLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long,
    val asset: String,
    val strategyId: String,
    val action: String, // "BUY", "SELL", "HOLD"
    val price: Double,
    val amount: Double,
    val balanceAfter: Double,
    val notes: String = ""
)

@Entity(tableName = "backtest_results")
@JsonClass(generateAdapter = true)
data class BacktestResult(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val strategyId: String,
    val asset: String,
    val initialBalance: Double,
    val finalBalance: Double,
    val totalTrades: Int,
    val sharpeRatio: Double,
    val cumulativeReturn: Double, // e.g. 12.4 for +12.4%
    val marketScenario: String, // e.g. "Bull Market Run", "Flash Crash", "High Volatility"
    val reportNotes: String = "",
    val priceChartPointsJson: String // Serialized array of floats or price/date points
)
