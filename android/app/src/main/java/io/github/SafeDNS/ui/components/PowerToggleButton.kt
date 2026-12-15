package io.github.SafeDNS.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Round on/off button for the header of the Network Activity and Traffic
 * Statistics screens. Same size/shape as the other header buttons.
 * Highlighted when [isOn], muted when off. It only switches capturing/updating
 * of that screen; it does not touch the VPN service.
 */
@Composable
fun PowerToggleButton(isOn: Boolean, contentDescription: String, onToggle: () -> Unit) {
    Surface(
        onClick = onToggle,
        color = if (isOn) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
        shape = CircleShape,
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.PowerSettingsNew,
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp),
                tint = if (isOn) MaterialTheme.colorScheme.onPrimaryContainer
                       else MaterialTheme.colorScheme.outline
            )
        }
    }
}
