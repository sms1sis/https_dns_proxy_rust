package io.github.SafeDNS.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.SafeDNS.ProxyService
import io.github.SafeDNS.R
import io.github.SafeDNS.ui.components.PowerToggleButton

@Composable
fun StatsScreen(stats: IntArray, updatesOn: Boolean, onToggleUpdates: () -> Unit) {
    val context = LocalContext.current
    
    // Inbound
    val udp = stats.getOrElse(0) { 0 }
    val tcp = stats.getOrElse(1) { 0 }
    val malformed = stats.getOrElse(2) { 0 }
    val total = stats.getOrElse(3) { 0 }
    
    // Outbound
    val https = stats.getOrElse(4) { 0 }
    val cacheHits = stats.getOrElse(5) { 0 }
    val errors = stats.getOrElse(6) { 0 }
    val avgLat = stats.getOrElse(7) { 0 }
    val cacheSize = stats.getOrElse(8) { 0 }
    val cacheMisses = stats.getOrElse(9) { 0 }

    val successRate = if (total > 0) {
        ((total - errors).toFloat() / total.toFloat() * 100).toInt().coerceIn(0, 100)
    } else null

    // Cache hit rate: hits / (hits + misses) * 100
    val totalCacheLookups = cacheHits + cacheMisses
    val hitRate = if (totalCacheLookups > 0) {
        (cacheHits.toFloat() / totalCacheLookups.toFloat() * 100).toInt().coerceIn(0, 100)
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    stringResource(R.string.traffic_statistics),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(if (updatesOn) R.string.real_time_monitor else R.string.stats_paused),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            // Statistics updating On/Off Button
            PowerToggleButton(
                isOn = updatesOn,
                contentDescription = stringResource(
                    if (updatesOn) R.string.pause_stats else R.string.resume_stats
                ),
                onToggle = onToggleUpdates
            )

            Surface(
                onClick = {
                    ProxyService.clearStats()
                    android.widget.Toast.makeText(context, context.getString(R.string.stats_cleared), android.widget.Toast.LENGTH_SHORT).show()
                },
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        stringResource(R.string.clear_statistics),
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            }
        }

        Spacer(Modifier.height(32.dp))

        // Large Success Rate Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            )
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(R.string.success_rate), style = MaterialTheme.typography.labelLarge)
                Text(
                    if (successRate != null) "$successRate%" else "--%",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Black,
                    color = if (successRate != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
                LinearProgressIndicator(
                    progress = { (successRate ?: 0) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = if (successRate != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Cache Hit Rate Card — same style as success rate but for cache efficiency
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    stringResource(R.string.cache_hit_rate),
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    if (hitRate != null) "$hitRate%" else "--%",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Black,
                    color = if (hitRate != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                )
                LinearProgressIndicator(
                    progress = { (hitRate ?: 0) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = if (hitRate != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f)
                )
                // Hits / Misses / Stored breakdown below the bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CacheStatLabel(label = stringResource(R.string.cache_hits),   value = cacheHits.toString())
                    CacheStatLabel(label = stringResource(R.string.cache_misses), value = cacheMisses.toString())
                    CacheStatLabel(label = stringResource(R.string.cache_stored), value = cacheSize.toString())
                }
            }
        }

        Spacer(Modifier.height(32.dp))

        // --- Local Traffic Section ---
        Text(
            stringResource(R.string.local_traffic),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp)
        )
        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Dataset,
                label = stringResource(R.string.udp_queries),
                value = udp.toString()
            )
            StatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.SwapCalls,
                label = stringResource(R.string.tcp_queries),
                value = tcp.toString()
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Functions,
                label = stringResource(R.string.total_queries),
                value = total.toString()
            )
            StatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Warning,
                label = stringResource(R.string.malformed_queries),
                value = malformed.toString()
            )
        }

        Spacer(Modifier.height(32.dp))

        // --- Remote Traffic Section ---
        Text(
            stringResource(R.string.remote_traffic),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp)
        )
        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Security,
                label = stringResource(R.string.https_queries),
                value = https.toString()
            )
            StatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.OfflineBolt,
                label = stringResource(R.string.cache_hits),
                value = cacheHits.toString()
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.CloudOff,
                label = stringResource(R.string.cache_misses),
                value = cacheMisses.toString()
            )
            StatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Storage,
                label = stringResource(R.string.cache_stored),
                value = cacheSize.toString()
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.History,
                label = stringResource(R.string.avg_latency),
                value = if (avgLat > 0) "${avgLat}ms" else "--"
            )
            StatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.ErrorOutline,
                label = stringResource(R.string.errors_count),
                value = errors.toString(),
                isError = errors > 0
            )
        }
        
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
fun StatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    isError: Boolean = false
) {
    val color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.8f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

/// Small inline label+value used inside the cache hit rate card breakdown row.
@Composable
private fun CacheStatLabel(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
            letterSpacing = 0.5.sp
        )
    }
}
