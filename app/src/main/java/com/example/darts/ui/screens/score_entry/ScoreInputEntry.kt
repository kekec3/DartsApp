package com.example.darts.ui.screens.score_entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.darts.ui.theme.BlackPrimary
import com.example.darts.ui.theme.LimePrimary

private const val MAX_VISIT_SCORE = 180

@Composable
fun ScoreInputEntry(onScoreEntered: (Int) -> Unit) {
    var input by remember { mutableStateOf("") }
    val score = input.toIntOrNull()
    val isValid = score != null && score in 0..MAX_VISIT_SCORE

    Column(
        modifier            = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedTextField(
            value           = input,
            onValueChange   = { input = it.filter(Char::isDigit).take(3) },
            label           = { Text("Enter score") },
            isError         = input.isNotEmpty() && !isValid,
            supportingText  = if (input.isNotEmpty() && !isValid) {
                { Text("A visit scores 0 – $MAX_VISIT_SCORE") }
            } else null,
            singleLine      = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier        = Modifier.fillMaxWidth()
        )
        Button(
            onClick  = {
                if (score != null && isValid) {
                    onScoreEntered(score)
                    input = ""
                }
            },
            enabled  = isValid,
            shape    = RoundedCornerShape(12.dp),
            colors   = ButtonDefaults.buttonColors(containerColor = LimePrimary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add Score", fontWeight = FontWeight.Bold, color = BlackPrimary)
        }
    }
}
