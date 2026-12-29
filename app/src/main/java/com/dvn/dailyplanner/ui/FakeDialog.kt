package com.dvn.dailyplanner.ui
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
@Composable
internal fun AlertDialog(onDismissRequest: () -> Unit, confirmButton: @Composable () -> Unit, dismissButton: @Composable () -> Unit, title: @Composable () -> Unit, text: @Composable () -> Unit) {
    Surface(Modifier.width(342.dp).heightIn(max = 760.dp), tonalElevation = 6.dp) {
        Column(Modifier.padding(24.dp)) { title(); text(); Row { dismissButton(); confirmButton() } }
    }
}
