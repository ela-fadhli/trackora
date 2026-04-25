package tn.enicarthage.trackora.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import tn.enicarthage.trackora.util.Constants

@Composable
fun DatePickerField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val parser = SimpleDateFormat(Constants.DATE_PATTERN, Locale.FRANCE)

    OutlinedButton(
        onClick = {
            val cal = Calendar.getInstance()
            try { parser.parse(value)?.let { cal.time = it } } catch (_: Exception) {}
            DatePickerDialog(
                context,
                { _, y, m, d ->
                    cal.set(y, m, d)
                    onValueChange(parser.format(cal.time))
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        },
        modifier = modifier
    ) {
        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
        Text(text = "  $value", modifier = Modifier.padding(start = 4.dp))
    }
}
