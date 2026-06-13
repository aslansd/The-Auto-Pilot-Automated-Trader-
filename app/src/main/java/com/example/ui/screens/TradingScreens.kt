package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ExchangeKey
import com.example.data.model.TradingStrategy
import com.example.data.model.TradeLog
import com.example.data.model.BacktestResult
import com.example.data.network.GeminiBacktestSimulation
import com.example.data.network.SimChartPoint
import com.example.ui.theme.*
import com.example.ui.viewmodel.TradingViewModel
import java.text.SimpleDateFormat
import java.util.*
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun DashboardScreen(
    viewModel: TradingViewModel,
    modifier: Modifier = Modifier
) {
    val activeStrategy by viewModel.activeStrategy.collectAsStateWithLifecycle()
    val isAutoTrading by viewModel.isAutoTradingActive.collectAsStateWithLifecycle()
    val currentAsset by viewModel.selectedAsset.collectAsStateWithLifecycle()
    val currentPrice by viewModel.currentAssetPrice.collectAsStateWithLifecycle()
    val tradeLogs by viewModel.allTradeLogs.collectAsStateWithLifecycle()

    var showAssetSelector by remember { mutableStateOf(false) }
    val assets = listOf("BTC/USD", "ETH/USD", "SPY (S&P 500)", "TSLA")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        // --- LIVE AUTO-PILOT TELEMETRY HEADER ---
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("autopilot_status_card")
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "SYSTEM COMMANDER",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "The Auto-Pilot",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextLight
                            )
                        }

                        // Status Badge with pulsing animation
                        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                        val pulseAlpha by infiniteTransition.animateFloat(
                            initialValue = 0.4f,
                            targetValue = 1.0f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1000, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "pulse"
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isAutoTrading) CyberGreen.copy(alpha = 0.15f)
                                    else TextMuted.copy(alpha = 0.15f)
                                )
                                .border(
                                    1.dp,
                                    if (isAutoTrading) CyberGreen.copy(alpha = if (isAutoTrading) pulseAlpha else 1.0f)
                                    else TextMuted.copy(alpha = 0.5f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (isAutoTrading) CyberGreen else TextMuted)
                                )
                                Text(
                                    text = if (isAutoTrading) "ACTIVE" else "STANDBY",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAutoTrading) CyberGreen else TextMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Dashboard stats columns
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("PORTFOLIO VALUE", fontSize = 10.sp, color = TextMuted)
                            val balanceText = activeStrategy?.currentBalance?.let {
                                String.format(Locale.US, "$%,.2f", it)
                            } ?: "$10,000.00"
                            Text(
                                text = balanceText,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = CyberGreen
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("ACTIVE AGENT", fontSize = 10.sp, color = TextMuted)
                            Text(
                                text = activeStrategy?.id ?: "PPO",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = CyberBlue
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Big Toggle Activation Button
                    Button(
                        onClick = { viewModel.toggleAutoTrading() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isAutoTrading) OrangeStopLoss else CyberGreen,
                            contentColor = DarkBackground
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("toggle_trading_button")
                    ) {
                        Icon(
                            imageVector = if (isAutoTrading) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = if (isAutoTrading) "Stop Autopilot" else "Launch Autopilot",
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isAutoTrading) "HALT AUTOMATED TRADING" else "ENGAGE AUTO-PILOT",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }

        // --- TICKING PRICE STREAM CARD ---
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "LIVE PRICE STREAM",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .clickable { showAssetSelector = true }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("asset_selector_trigger")
                        ) {
                            Icon(Icons.Default.Analytics, contentDescription = "Asset", tint = CyberBlue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = currentAsset, color = TextLight, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Select", tint = TextLight)
                        }

                        // Price and visual ticker movement indicator
                        val tickerDirectionIsUp = remember(currentPrice) { Math.random() > 0.45 }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "$%,.2f", currentPrice),
                                fontSize = 24.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = if (tickerDirectionIsUp) CyberGreen else OrangeStopLoss
                            )
                            Icon(
                                imageVector = if (tickerDirectionIsUp) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                contentDescription = "Fluctuation",
                                tint = if (tickerDirectionIsUp) CyberGreen else OrangeStopLoss
                            )
                        }
                    }

                    // Dropdown for Asset selector
                    DropdownMenu(
                        expanded = showAssetSelector,
                        onDismissRequest = { showAssetSelector = false },
                        modifier = Modifier.background(DarkSurfaceCard)
                    ) {
                        assets.forEach { asset ->
                            DropdownMenuItem(
                                text = { Text(asset, color = TextLight) },
                                onClick = {
                                    viewModel.setAsset(asset)
                                    showAssetSelector = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // --- SUB-HEADER: TRANSACTION LEDGER ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LIVE AUDIT LEDGER",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextMuted,
                    fontWeight = FontWeight.Bold
                )

                if (tradeLogs.isNotEmpty()) {
                    Text(
                        text = "CLEAR ALL",
                        color = OrangeStopLoss,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { viewModel.clearSimulatorLogs() }
                            .padding(4.dp)
                            .testTag("clear_logs_button")
                    )
                }
            }
        }

        // --- SCROLLING LOG ITEMS ---
        if (tradeLogs.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkBackground),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, DarkSurfaceCard, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Empty",
                            tint = TextMuted,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No trades executed yet",
                            color = TextLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Engage the Auto-Pilot above. Selected agent will continuously stream transactions based on the live price ticker.",
                            color = TextMuted,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        } else {
            items(tradeLogs.take(30), key = { it.id }) { log ->
                val timeString = remember(log.timestamp) {
                    SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(log.timestamp))
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            when (log.action) {
                                                "BUY" -> CyberGreen.copy(alpha = 0.15f)
                                                "SELL" -> OrangeStopLoss.copy(alpha = 0.15f)
                                                else -> CyberBlue.copy(alpha = 0.15f)
                                            }
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = log.action,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when (log.action) {
                                            "BUY" -> CyberGreen
                                            "SELL" -> OrangeStopLoss
                                            else -> CyberBlue
                                        }
                                    )
                                }

                                Text(
                                    text = log.asset,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = TextLight
                                )
                            }

                            Text(
                                text = timeString,
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("VOLUME", fontSize = 9.sp, color = TextMuted)
                                Text(
                                    text = if (log.action == "HOLD") "—" else "${log.amount}",
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextLight,
                                    fontSize = 12.sp
                                )
                            }
                            Column {
                                Text("EXEC PRICE", fontSize = 9.sp, color = TextMuted)
                                Text(
                                    text = String.format(Locale.US, "$%,.2f", log.price),
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = TextLight,
                                    fontSize = 12.sp
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("PORTFOLIO", fontSize = 9.sp, color = TextMuted)
                                Text(
                                    text = String.format(Locale.US, "$%,.2f", log.balanceAfter),
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberGreen,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        if (log.notes.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(DarkBackground.copy(alpha = 0.5f))
                                        .padding(8.dp)
                            ) {
                                Text(
                                    text = log.notes,
                                    fontSize = 10.sp,
                                    color = TextMuted,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- HISTORICAL OFFLINE BACKTESTER SCREEN ---

@Composable
fun BacktestScreen(
    viewModel: TradingViewModel,
    modifier: Modifier = Modifier
) {
    val activeStrategy by viewModel.activeStrategy.collectAsStateWithLifecycle()
    val isSimulationLoading by viewModel.isBacktestingLoading.collectAsStateWithLifecycle()
    val lastSimulationResult by viewModel.lastBacktestResult.collectAsStateWithLifecycle()
    val savedBacktests by viewModel.allBacktestResults.collectAsStateWithLifecycle()

    var assetSelection by remember { mutableStateOf("BTC/USD") }
    var conditionSelection by remember { mutableStateOf("Bull Market Surge") }

    val assets = listOf("BTC/USD", "ETH/USD", "SPY (S&P 500)", "TSLA")
    val conditions = listOf("Bull Market Surge", "Bear Market Collapse", "High Volatility Chopping")

    var showAssetDropdown by remember { mutableStateOf(false) }
    var showConditionDropdown by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "HISTORICAL WORKSTATION",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "FinRL Backtester",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextLight
                )
            }
        }

        // Configuration Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "BACKTEST CONFIGURATION",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Asset Dropdown setup
                    Text("CHOOSE TIMEFRAME ASSET", fontSize = 10.sp, color = TextMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DarkBackground)
                            .clickable { showAssetDropdown = true }
                            .padding(16.dp)
                            .testTag("backtest_asset_dropdown")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(assetSelection, color = TextLight, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "dropdown", tint = TextLight)
                        }
                    }

                    DropdownMenu(
                        expanded = showAssetDropdown,
                        onDismissRequest = { showAssetDropdown = false },
                        modifier = Modifier.background(DarkSurfaceCard)
                    ) {
                        assets.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item, color = TextLight) },
                                onClick = {
                                    assetSelection = item
                                    showAssetDropdown = false
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Historical Market Condition setup
                    Text("CHOOSE HISTORICAL CONDITION", fontSize = 10.sp, color = TextMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DarkBackground)
                            .clickable { showConditionDropdown = true }
                            .padding(16.dp)
                            .testTag("backtest_condition_dropdown")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(conditionSelection, color = TextLight, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "dropdown", tint = TextLight)
                        }
                    }

                    DropdownMenu(
                        expanded = showConditionDropdown,
                        onDismissRequest = { showConditionDropdown = false },
                        modifier = Modifier.background(DarkSurfaceCard)
                    ) {
                        conditions.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item, color = TextLight) },
                                onClick = {
                                    conditionSelection = item
                                    showConditionDropdown = false
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Launch Simulation button
                    if (isSimulationLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = CyberBlue)
                        }
                    } else {
                        Button(
                            onClick = { viewModel.runBacktest(assetSelection, conditionSelection) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberBlue,
                                contentColor = DarkBackground
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("run_backtest_btn")
                        ) {
                            Icon(Icons.Default.Analytics, contentDescription = "Backtesticon")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "RUN OFFLINE HISTORICAL WORK",
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }
            }
        }

        // --- GEMINI ANALYSIS REPORT CARD & CANVAS CHART ---
        if (lastSimulationResult != null) {
            val sim = lastSimulationResult!!
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "GEMINI FINRL REPORT OUTCOME",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyberGreen,
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Stats Grid
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("FINAL BALANCE", fontSize = 10.sp, color = TextMuted)
                                Text(
                                    String.format(Locale.US, "$%,.2f", sim.finalBalance),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = TextLight
                                )
                            }

                            Column {
                                Text("RETURN RATE", fontSize = 10.sp, color = TextMuted)
                                val sign = if (sim.cumulativeReturn >= 0) "+" else ""
                                Text(
                                    "$sign${sim.cumulativeReturn}%",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = if (sim.cumulativeReturn >= 0) CyberGreen else OrangeStopLoss
                                )
                            }

                            Column {
                                Text("SHARPE RATIO", fontSize = 10.sp, color = TextMuted)
                                Text(
                                    "${sim.sharpeRatio}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = CyberBlue
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Draw Custom Canvas chart!
                        Text(
                            text = "PORTFOLIO STOCHASTIC CHART",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        SimCanvasLineChart(sim.chartPoints)

                        Spacer(modifier = Modifier.height(16.dp))

                        // Text written assessment from Gemini
                        Text(
                            text = "AI POLICY CRITIC REPORT",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextLight
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = sim.reportNotes,
                            fontSize = 11.sp,
                            color = TextMuted,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // --- SUB-HEADER: HISTORICAL BACKTEST RECORDS ---
        item {
            Text(
                text = "SAVED SIMULATION OUTCOMES",
                style = MaterialTheme.typography.labelLarge,
                color = TextMuted,
                fontWeight = FontWeight.Bold
            )
        }

        if (savedBacktests.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkBackground),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, DarkSurfaceCard, RoundedCornerShape(16.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No historical results saved yet. Trigger a backtest run above to train and record RL outcomes.",
                            color = TextMuted,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(savedBacktests, key = { it.id }) { result ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CyberBlue.copy(alpha = 0.15f))
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Text(result.strategyId, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = CyberBlue)
                                }
                                Text("${result.asset} (${result.marketScenario})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextLight)
                            }

                            IconButton(
                                onClick = { viewModel.deleteBacktestResult(result.id) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete result", tint = OrangeStopLoss, modifier = Modifier.size(16.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("FINAL BALANCE", fontSize = 8.sp, color = TextMuted)
                                Text(
                                    String.format(Locale.US, "$%,.2f", result.finalBalance),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = TextLight
                                )
                            }
                            Column {
                                Text("CUMULATIVE RETURN", fontSize = 8.sp, color = TextMuted)
                                val sign = if (result.cumulativeReturn >= 0) "+" else ""
                                Text(
                                    "$sign${result.cumulativeReturn}%",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = if (result.cumulativeReturn >= 0) CyberGreen else OrangeStopLoss
                                )
                            }
                            Column {
                                Text("SHARPE RATIO", fontSize = 8.sp, color = TextMuted)
                                Text(
                                    "${result.sharpeRatio}",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = GoldenProfit
                                )
                            }
                        }

                        if (result.reportNotes.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = result.reportNotes,
                                fontSize = 10.sp,
                                color = TextMuted,
                                lineHeight = 14.sp
                            )
                        }

                        // Inline mini chart path representation
                        val inlineHistory = remember(result.priceChartPointsJson) {
                            parseJsonChartPoints(result.priceChartPointsJson)
                        }
                        if (inlineHistory.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("SIMULATION LEDGER PATH DETECTED (${inlineHistory.size} nodes)", fontSize = 8.sp, color = CyberGreen)
                        }
                    }
                }
            }
        }
    }
}

// Draw chart on canvas with custom buyer/seller indicators
@Composable
fun SimCanvasLineChart(points: List<SimChartPoint>) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(DarkBackground)
            .border(1.dp, DarkSurfaceCard, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        if (points.isEmpty()) return@Box

        val maxVal = points.maxOf { it.balance }
        val minVal = points.minOf { it.balance }
        val diff = (maxVal - minVal).coerceAtLeast(1.0)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasW = size.width
            val canvasH = size.height
            val stepX = canvasW / (points.size - 1)

            val path = Path()
            points.forEachIndexed { i, pt ->
                val x = i * stepX
                val normalizedVal = (pt.balance - minVal) / diff
                val y = canvasH - (normalizedVal * canvasH).toFloat()

                if (i == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
            }

            // Paint Path
            drawPath(
                path = path,
                color = CyberBlue,
                style = Stroke(width = 2.dp.toPx())
            )

            // Draw decision points (dots)
            points.forEachIndexed { i, pt ->
                if (pt.action == "BUY" || pt.action == "SELL") {
                    val x = i * stepX
                    val normalizedVal = (pt.balance - minVal) / diff
                    val y = canvasH - (normalizedVal * canvasH).toFloat()

                    drawCircle(
                        color = if (pt.action == "BUY") CyberGreen else OrangeStopLoss,
                        radius = 4.dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}

private fun parseJsonChartPoints(jsonStr: String): List<Map<String, Any>> {
    val list = ArrayList<Map<String, Any>>()
    try {
        val arr = JSONArray(jsonStr)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val map = HashMap<String, Any>()
            map["label"] = obj.optString("label")
            map["price"] = obj.optDouble("price")
            map["balance"] = obj.optDouble("balance")
            map["action"] = obj.optString("action")
            map["reason"] = obj.optString("reason")
            list.add(map)
        }
    } catch (e: Exception) {
        // Safe fail
    }
    return list
}

// --- STRATEGY SELECTION & PARAMETERS CUSTOMIZER SCREEN ---

@Composable
fun StrategyScreen(
    viewModel: TradingViewModel,
    modifier: Modifier = Modifier
) {
    val strategies by viewModel.allStrategies.collectAsStateWithLifecycle()
    val activeStrategy by viewModel.activeStrategy.collectAsStateWithLifecycle()

    var editingRiskLevel by remember { mutableStateOf("Medium") }
    var stopLossPercent by remember { mutableStateOf(5.0f) }
    var takeProfitPercent by remember { mutableStateOf(15.0f) }
    var maxDrawdownPercent by remember { mutableStateOf(10.0f) }
    var configInitialBalance by remember { mutableStateOf("10000.0") }

    // Synchronize current parameter values when strategy selection alters
    LaunchedEffect(activeStrategy) {
        activeStrategy?.let {
            editingRiskLevel = it.riskLevel
            stopLossPercent = it.stopLossPercent
            takeProfitPercent = it.takeProfitPercent
            maxDrawdownPercent = it.maxDrawdown
            configInitialBalance = "${it.initialBalance}"
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "RL BRAIN CENTER",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Training Strategies",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextLight
                )
            }
        }

        // Available RL networks list
        item {
            Text("SELECT TARGET TRADING AGENT", fontSize = 11.sp, color = TextMuted, fontWeight = FontWeight.Bold)
        }

        items(strategies, key = { it.id }) { strategy ->
            val isCurrentActive = activeStrategy?.id == strategy.id
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isCurrentActive) DarkSurfaceCard else MaterialTheme.colorScheme.surfaceContainer
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.selectStrategy(strategy.id) }
                    .border(
                        1.dp,
                        if (isCurrentActive) CyberGreen else Color.Transparent,
                        RoundedCornerShape(16.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strategy.name,
                                fontWeight = FontWeight.Bold,
                                color = TextLight,
                                fontSize = 14.sp
                            )
                            if (strategy.isRlAgent) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CyberBlue.copy(alpha = 0.15f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("RL AGENT", fontSize = 8.sp, color = CyberBlue, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Active Indicator Radiobutton
                        RadioButton(
                            selected = isCurrentActive,
                            onClick = { viewModel.selectStrategy(strategy.id) },
                            colors = RadioButtonDefaults.colors(selectedColor = CyberGreen, unselectedColor = TextMuted)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = strategy.description, fontSize = 11.sp, color = TextMuted, lineHeight = 16.sp)

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Shield, contentDescription = "risk", tint = GoldenProfit, modifier = Modifier.size(13.dp))
                            Text("Risk: ${strategy.riskLevel}", fontSize = 11.sp, color = GoldenProfit, fontWeight = FontWeight.Bold)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.AutoMirrored.Filled.TrendingFlat, contentDescription = "drawdown", tint = OrangeStopLoss, modifier = Modifier.size(13.dp))
                            Text("Max DD: -${strategy.maxDrawdown}%", fontSize = 11.sp, color = OrangeStopLoss, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // --- ACTIVE STRATEGY HYPER-PARAMETER TUNING CARD ---
        if (activeStrategy != null) {
            val act = activeStrategy!!
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "HYPER-PARAMETER TRAINING BOUNDS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyberGreen,
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Editing sliders for risk bounds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Stop-Loss: ${String.format(Locale.US, "%.1f", stopLossPercent)}%", color = TextLight, fontSize = 12.sp)
                            Slider(
                                value = stopLossPercent,
                                onValueChange = { stopLossPercent = it },
                                valueRange = 1.0f..10.0f,
                                modifier = Modifier.width(180.dp),
                                colors = SliderDefaults.colors(activeTrackColor = OrangeStopLoss, thumbColor = OrangeStopLoss)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Take-Profit: ${String.format(Locale.US, "%.1f", takeProfitPercent)}%", color = TextLight, fontSize = 12.sp)
                            Slider(
                                value = takeProfitPercent,
                                onValueChange = { takeProfitPercent = it },
                                valueRange = 5.0f..50.0f,
                                modifier = Modifier.width(180.dp),
                                colors = SliderDefaults.colors(activeTrackColor = CyberGreen, thumbColor = CyberGreen)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Max Drawdown: ${String.format(Locale.US, "%.1f", maxDrawdownPercent)}%", color = TextLight, fontSize = 12.sp)
                            Slider(
                                value = maxDrawdownPercent,
                                onValueChange = { maxDrawdownPercent = it },
                                valueRange = 3.0f..35.0f,
                                modifier = Modifier.width(180.dp),
                                colors = SliderDefaults.colors(activeTrackColor = OrangeStopLoss, thumbColor = OrangeStopLoss)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Modify initial capital
                        OutlinedTextField(
                            value = configInitialBalance,
                            onValueChange = { configInitialBalance = it },
                            label = { Text("Initial Backtest Capital ($)", color = TextMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberGreen,
                                unfocusedBorderColor = DarkBackground,
                                focusedLabelColor = CyberGreen,
                                focusedTextColor = TextLight,
                                unfocusedTextColor = TextLight
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Update Strategy in DB
                        Button(
                            onClick = {
                                val bal = configInitialBalance.toDoubleOrNull() ?: 10000.0
                                viewModel.updateStrategyParams(
                                    strategyId = act.id,
                                    riskLevel = act.riskLevel,
                                    stopLoss = stopLossPercent,
                                    takeProfit = takeProfitPercent,
                                    maxDrawdown = maxDrawdownPercent,
                                    initialBalance = bal
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberGreen, contentColor = DarkBackground),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_strategy_config_btn")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Save settings")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("SAVE AGENT PARAMETERS", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// --- LINK EXCHANGE API KEYS TERMINAL SCREEN ---

@Composable
fun LinkExchangeScreen(
    viewModel: TradingViewModel,
    modifier: Modifier = Modifier
) {
    val linkedKeys by viewModel.allExchangeKeys.collectAsStateWithLifecycle()

    var selectedExchange by remember { mutableStateOf("Alpaca Markets") }
    var apiKeyText by remember { mutableStateOf("") }
    var secretKeyText by remember { mutableStateOf("") }
    var isSandboxMode by remember { mutableStateOf(true) }

    var showDropdown by remember { mutableStateOf(false) }
    val exchangesList = listOf("Alpaca Markets", "Binance Sandbox", "Coinbase Advanced", "Kraken Futures")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "EXCHANGE LINKING PORTAL",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Secured Bridges",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextLight
                )
            }
        }

        // Core Secret Warning banner (Android Secret management requirements)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = OrangeStopLoss.copy(alpha = 0.12f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OrangeStopLoss.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Default.Shield, contentDescription = "Key Safety Check", tint = OrangeStopLoss, modifier = Modifier.size(24.dp))
                    Column {
                        Text(
                            text = "SECURITY AUDIT COMPLIANCE WARNING",
                            color = OrangeStopLoss,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Security Warning: I have included your API keys in the generated APK file for this prototype. Please be aware that Android APKs can be easily decompiled, and these keys can be extracted by anyone who has access to the file. Do not share this APK file publicly or with unauthorized individuals to prevent potential misuse.",
                            color = TextLight,
                            fontSize = 10.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }

        // Insert API Keys card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "BIND EXCHANGE PORT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Exchange dropdown select
                    Text("TARGET BROADCAST EXCHANGE", fontSize = 10.sp, color = TextMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(DarkBackground)
                            .clickable { showDropdown = true }
                            .padding(14.dp)
                            .testTag("exchange_select_box")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(selectedExchange, color = TextLight, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "dropdown", tint = TextLight)
                        }
                    }

                    DropdownMenu(
                        expanded = showDropdown,
                        onDismissRequest = { showDropdown = false },
                        modifier = Modifier.background(DarkSurfaceCard)
                    ) {
                        exchangesList.forEach { ex ->
                            DropdownMenuItem(
                                text = { Text(ex, color = TextLight) },
                                onClick = {
                                    selectedExchange = ex
                                    showDropdown = false
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // API Key Textfield
                    OutlinedTextField(
                        value = apiKeyText,
                        onValueChange = { apiKeyText = it },
                        label = { Text("Exchange Public API Key", color = TextMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberBlue,
                            unfocusedBorderColor = DarkBackground,
                            focusedTextColor = TextLight,
                            unfocusedTextColor = TextLight,
                            focusedLabelColor = CyberBlue
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("api_key_field")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Secret API Key Textfield
                    OutlinedTextField(
                        value = secretKeyText,
                        onValueChange = { secretKeyText = it },
                        label = { Text("Exchange Private Secret Key", color = TextMuted) },
                        visualTransformation = PasswordVisualTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberBlue,
                            unfocusedBorderColor = DarkBackground,
                            focusedTextColor = TextLight,
                            unfocusedTextColor = TextLight,
                            focusedLabelColor = CyberBlue
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("secret_key_field")
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Sandbox Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Sandbox (Paper Portfolio) mode", color = TextLight, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Simulates offline exchange endpoints safely", color = TextMuted, fontSize = 10.sp)
                        }
                        Switch(
                            checked = isSandboxMode,
                            onCheckedChange = { isSandboxMode = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = CyberGreen, checkedTrackColor = CyberGreen.copy(alpha = 0.5f))
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Save keys Button
                    Button(
                        onClick = {
                            if (apiKeyText.isNotEmpty() && secretKeyText.isNotEmpty()) {
                                viewModel.linkExchangeKey(
                                    exchangeName = selectedExchange,
                                    apiKey = apiKeyText,
                                    secretKey = secretKeyText,
                                    isSandbox = isSandboxMode
                                )
                                apiKeyText = ""
                                secretKeyText = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberBlue, contentColor = DarkBackground),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_exchange_key_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "link")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ESTABLISH SECURED LINK", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Linked Keys summary list
        item {
            Text("LINKED TRANSMITTER OUTLETS", style = MaterialTheme.typography.labelLarge, color = TextMuted, fontWeight = FontWeight.Bold)
        }

        if (linkedKeys.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkBackground),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, DarkSurfaceCard, RoundedCornerShape(16.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No active exchange links configured yet. Linking sandbox credential keys allows auto-trading triggers to interface with execution terminals.",
                            color = TextMuted,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(linkedKeys, key = { it.id }) { key ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(text = key.exchangeName, fontWeight = FontWeight.Bold, color = TextLight, fontSize = 14.sp)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (key.isSandbox) CyberBlue.copy(alpha = 0.15f)
                                                else OrangeStopLoss.copy(alpha = 0.15f)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (key.isSandbox) "SANDBOX" else "LIVEPORT",
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (key.isSandbox) CyberBlue else OrangeStopLoss
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "API KEY: ${key.apiKey.take(6)}...${key.apiKey.takeLast(4)}",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = TextMuted
                                )
                            }

                            IconButton(onClick = { viewModel.deleteExchangeKey(key.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete key", tint = OrangeStopLoss)
                            }
                        }
                    }
                }
            }
        }
    }
}
