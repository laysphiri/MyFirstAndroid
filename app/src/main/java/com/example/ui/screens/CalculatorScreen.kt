package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyUtils
import com.example.data.model.LoanMath
import com.example.data.model.RepaymentFrequency
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import kotlin.math.roundToInt

enum class TermUnit(val label: String) {
  MONTHS("Months"),
  WEEKS("Weeks"),
}

@Composable
fun CalculatorScreen(
  modifier: Modifier = Modifier,
) {
  var amountText by remember { mutableStateOf("200000") }
  var rateText by remember { mutableStateOf("15") }
  var termText by remember { mutableStateOf("6") }
  var termUnit by remember { mutableStateOf(TermUnit.MONTHS) }
  var frequency by remember { mutableStateOf(RepaymentFrequency.MONTHLY) }

  val amount = amountText.toDoubleOrNull() ?: 0.0
  val rate = rateText.toDoubleOrNull() ?: 0.0
  val rawTerm = (termText.toIntOrNull() ?: 1).coerceAtLeast(1)

  // Convert term duration in months or weeks into number of installments based on selected frequency
  val totalDays = if (termUnit == TermUnit.MONTHS) rawTerm * 30 else rawTerm * 7
  val installmentCount = when (frequency) {
    RepaymentFrequency.WEEKLY -> (totalDays / 7.0).roundToInt().coerceAtLeast(1)
    RepaymentFrequency.BI_WEEKLY -> (totalDays / 14.0).roundToInt().coerceAtLeast(1)
    RepaymentFrequency.MONTHLY -> (totalDays / 30.0).roundToInt().coerceAtLeast(1)
  }

  val calc = remember(amount, rate, installmentCount) {
    LoanMath.calculate(amount, rate, installmentCount)
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .verticalScroll(rememberScrollState()),
  ) {
    Surface(
      color = NavyPrimary,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .statusBarsPadding()
          .padding(horizontal = 16.dp, vertical = 16.dp),
      ) {
        Text(
          text = "Loan Estimator",
          style = MaterialTheme.typography.titleLarge,
          color = Color.White,
        )
        Text(
          text = "Quick field calculation in Malawian Kwacha (MWK)",
          style = MaterialTheme.typography.bodySmall,
          color = Color.White.copy(alpha = 0.8f),
        )
      }
    }

    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Output Summary Hero Card
      Card(
        colors = CardDefaults.cardColors(containerColor = NavyDark),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Estimated ${frequency.displayName} Installment",
            style = MaterialTheme.typography.labelLarge,
            color = GoldAccent,
          )
          Text(
            text = CurrencyUtils.formatMwk(calc.installmentAmountMwk),
            style = MaterialTheme.typography.headlineMedium.copy(
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
            ),
            color = Color.White,
            modifier = Modifier.testTag("calc_installment_output"),
          )
          Text(
            text = "$installmentCount installment(s) over $rawTerm ${termUnit.label.lowercase()}",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.78f),
          )

          HorizontalDivider(color = Color.White.copy(alpha = 0.16f))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = "Total Interest",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
              )
              Text(
                text = CurrencyUtils.formatMwk(calc.totalInterestMwk),
                style = MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                ),
                color = GoldAccent,
                modifier = Modifier.testTag("calc_interest_output"),
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "Total Repayable",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
              )
              Text(
                text = CurrencyUtils.formatMwk(calc.totalRepayableMwk),
                style = MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
                modifier = Modifier.testTag("calc_repayable_output"),
              )
            }
          }

          // Principal vs Interest visual bar
          val principalWeight = if (calc.totalRepayableMwk > 0) {
            (calc.principalMwk / calc.totalRepayableMwk).toFloat().coerceIn(0.05f, 1f)
          } else {
            1f
          }
          val interestWeight = (1f - principalWeight).coerceAtLeast(0.01f)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(8.dp)
              .clip(RoundedCornerShape(999.dp)),
          ) {
            Box(
              modifier = Modifier
                .weight(principalWeight)
                .fillMaxHeight()
                .background(Color.White.copy(alpha = 0.88f)),
            )
            Box(
              modifier = Modifier
                .weight(interestWeight)
                .fillMaxHeight()
                .background(GoldAccent),
            )
          }
        }
      }

      // Input Card
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
            label = { Text("Loan Amount (MWK)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("calc_amount_input"),
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(50_000, 100_000, 250_000, 500_000).forEach { preset ->
              FilterChip(
                selected = amount.toInt() == preset,
                onClick = { amountText = preset.toString() },
                label = { Text("${preset / 1000}k") },
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedTextField(
              value = rateText,
              onValueChange = { rateText = it.filter { c -> c.isDigit() || c == '.' } },
              label = { Text("Interest Rate (%)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier
                .weight(1f)
                .testTag("calc_rate_input"),
            )
            OutlinedTextField(
              value = termText,
              onValueChange = { termText = it.filter { c -> c.isDigit() } },
              label = { Text("Loan Term") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier
                .weight(1f)
                .testTag("calc_term_input"),
            )
          }

          Text(
            text = "Term Unit",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TermUnit.entries.forEach { unit ->
              FilterChip(
                selected = termUnit == unit,
                onClick = { termUnit = unit },
                label = { Text(unit.label) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = NavyPrimary,
                  selectedLabelColor = Color.White,
                ),
              )
            }
          }

          Text(
            text = "Repayment Frequency",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            RepaymentFrequency.entries.forEach { freq ->
              FilterChip(
                selected = frequency == freq,
                onClick = { frequency = freq },
                label = { Text(freq.displayName) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = NavyPrimary,
                  selectedLabelColor = Color.White,
                ),
              )
            }
          }
        }
      }
    }
  }
}
