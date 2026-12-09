package ir.niooshablue.personalaccounting

import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.Composable

@Composable
fun AppNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: @Composable () -> Unit
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = icon,
        label = label
    )
}
