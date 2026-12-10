package ua.kpi.lingualearn.ui.components

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import ua.kpi.lingualearn.reminder.Notifications

/**
 * Налаштування щоденного нагадування: перемикач і вибір часу.
 * На Android 13+ при увімкненні запитується дозвіл POST_NOTIFICATIONS.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderSettings(
    enabled: Boolean,
    hour: Int,
    minute: Int,
    onChange: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showPicker by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onChange(true, hour, minute)
        else Toast.makeText(context, "Без дозволу на сповіщення нагадування не з'являтимуться", Toast.LENGTH_LONG).show()
    }

    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text("Щоденне нагадування", style = MaterialTheme.typography.bodyLarge)
            // Текст вирівняно із заголовком: без внутрішнього відступу кнопки.
            Text(
                if (enabled) "о %02d:%02d · змінити час".format(hour, minute) else "вимкнено",
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable(enabled = enabled) { showPicker = true }.padding(vertical = 4.dp),
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = { on ->
                if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notifications.canPost(context)) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    onChange(on, hour, minute)
                }
            },
        )
    }

    if (showPicker) {
        val state = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("Час нагадування") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    onChange(enabled, state.hour, state.minute)
                    showPicker = false
                }) { Text("Готово") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Скасувати") } },
        )
    }
}
