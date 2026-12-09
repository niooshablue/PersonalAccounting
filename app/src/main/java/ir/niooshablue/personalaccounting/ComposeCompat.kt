package ir.niooshablue.personalaccounting

import androidx.compose.material3.NavigationBarItem as MaterialNavigationBarItem
import androidx.compose.runtime.Composable

/**
 * Compatibility wrapper that keeps call sites concise while forwarding arguments
 * by name to Material 3. This avoids the fourth trailing lambda being interpreted
 * as the Modifier parameter by newer Compose versions.
 */
@Composable
fun NavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: @Composable () -> Unit
) {
    MaterialNavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = icon,
        label = label
    )
}
