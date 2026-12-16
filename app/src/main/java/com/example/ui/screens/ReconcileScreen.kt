package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyUtils
import com.example.data.model.DateUtils
import com.example.ui.ReconcileTabUiState
import com.example.ui.components.SummaryMetricCard
import com.example.ui.theme.ActiveGreenText
import com.example.ui.theme.ApprovedBlueText
import com.example.ui.theme.BalancedGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OverdueRedBg
import com.example.ui.theme.PendingAmberText
import com.example.ui.theme.ShortageRed
import com.example.ui.theme.SurplusBlue
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReconcileScreen(
  uiState: ReconcileTabUiState,
  onDateSelected: (Long) -> Unit,
  onSaveReconciliation: (
    dateEpochDay: Long,
    actualPhysicalCashMwk: Double,
    systemCashCollectedMwk: Double,
    officerSignOffName: String,
    handoverNotes: String,
  ) -> Unit,
  onShareEodSummary: (
    actualPhysicalCash: Double?,
    officerName: String,
    handoverNotes: String,
  ) -> Unit,
  onExportDailyCollectionsCsv: () -> Unit,
  onExportAllLoansCsv: () -> Unit,
  onExportOverdueAccountsCsv: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showDatePicker by remember { mutableStateOf(false) }

  var actualCashText by remember(uiState.selectedDateEpochDay) {
    mutableStateOf(
      uiState.savedLog?.actualPhysicalCashMwk?.roundToLong()?.toString() ?: ""
    )
  }
  var officerSignOffName by remember(uiState.selectedDateEpochDay) {
    mutableStateOf(uiState.savedLog?.officerSignOffName ?: "Lester Phiri")
  }
  var handoverNotes by remember(uiState.selectedDateEpochDay) {
    mutableStateOf(uiState.savedLog?.handoverNotes ?: "")
  }

  LaunchedEffect(uiState.savedLog) {
    uiState.savedLog?.let { log ->
      actualCashText = log.actualPhysicalCashMwk.roundToLong().toString()
      officerSignOffName = log.officerSignOffName
      handoverNotes = log.handoverNotes
    }
  }

  val parsedActualCash = actualCashText.toDoubleOrNull()
  val varianceMwk = parsedActualCash?.minus(uiState.cashCollectedMwk)

  if (showDatePicker) {
    val pickerState = rememberDatePickerState(
      initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(uiState.selectedDateEpochDay)
    )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let {
              onDateSelected(DateUtils.utcMillisToEpochDay(it))
            }
            showDatePicker = false
          }
        ) { Text("OK") }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(bottom = 28.dp),
  ) {
    item {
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
            text = "Reconcile & Export",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
          Text(
            text = "End-of-day field settlement & CSV reports",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.8f),
          )
          Spacer(modifier = Modifier.height(10.dp))

          OutlinedButton(
            onClick = { showDatePicker = true },
            border = BorderStroke(1.dp, GoldAccent),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("reconcile_date_picker_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.CalendarMonth,
              contentDescription = "Select reconciliation date",
              tint = GoldAccent,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            val isToday = uiState.selectedDateEpochDay == DateUtils.todayEpochDay()
            val dateLabel = DateUtils.formatEpochDay(uiState.selectedDateEpochDay)
            Text(
              text = if (isToday) "Settlement Date: Today ($dateLabel)" else "Settlement Date: $dateLabel",
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }

    item {
      // Collection Breakdown Cards
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Collections & Disbursements Breakdown",
          style = MaterialTheme.typography.titleMedium,
          color = NavyPrimary,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SummaryMetricCard(
            label = "Cash Collected",
            value = CurrencyUtils.formatMwk(uiState.cashCollectedMwk),
            accentColor = ActiveGreenText,
            modifier = Modifier.weight(1f),
          )
          SummaryMetricCard(
            label = "Airtel Money",
            value = CurrencyUtils.formatMwk(uiState.airtelCollectedMwk),
            accentColor = OverdueRedBg.let { Color(0xFFD92D20) },
            modifier = Modifier.weight(1f),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SummaryMetricCard(
            label = "TNM Mpamba",
            value = CurrencyUtils.formatMwk(uiState.tnmCollectedMwk),
            accentColor = ApprovedBlueText,
            modifier = Modifier.weight(1f),
          )
          SummaryMetricCard(
            label = "Bank Deposit",
            value = CurrencyUtils.formatMwk(uiState.bankCollectedMwk),
            accentColor = PendingAmberText,
            modifier = Modifier.weight(1f),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SummaryMetricCard(
            label = "Total Collections",
            value = CurrencyUtils.formatMwk(uiState.totalCollectionsMwk),
            accentColor = NavyPrimary,
            subtitle = "${uiState.paymentsOnDate.size} receipt(s)",
            modifier = Modifier.weight(1f),
          )
          SummaryMetricCard(
            label = "Disbursements Issued",
            value = CurrencyUtils.formatMwk(uiState.totalDisbursementsMwk),
            accentColor = GoldAccent,
            subtitle = "${uiState.disbursementCount} loan(s)",
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    item {
      // Cash Drawer / Field Bag Reconciliation Box
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Cash Drawer / Field Bag Reconciliation",
            style = MaterialTheme.typography.titleMedium,
            color = NavyPrimary,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "System Cash Collected",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = CurrencyUtils.formatMwk(uiState.cashCollectedMwk),
              style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
              ),
            )
          }

          OutlinedTextField(
            value = actualCashText,
            onValueChange = { actualCashText = it.filter { c -> c.isDigit() || c == '.' } },
            label = { Text("Actual Physical Cash Counted (MWK)") },
            placeholder = { Text("Enter counted cash...") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("actual_cash_counted_input"),
          )

          // Variance Badge
          val (varianceLabel, varianceColor, varianceBg) = when {
            varianceMwk == null -> Triple(
              "Enter physical cash counted to compute variance",
              MaterialTheme.colorScheme.onSurfaceVariant,
              MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            )
            varianceMwk.roundToLong() == 0L -> Triple(
              "Balanced (0 MWK)",
              BalancedGreen,
              BalancedGreen.copy(alpha = 0.12f),
            )
            varianceMwk > 0.0 -> Triple(
              "Cash Surplus (${CurrencyUtils.formatSignedMwk(varianceMwk)})",
              SurplusBlue,
              SurplusBlue.copy(alpha = 0.12f),
            )
            else -> Triple(
              "Cash Shortage (${CurrencyUtils.formatSignedMwk(varianceMwk)})",
              ShortageRed,
              ShortageRed.copy(alpha = 0.12f),
            )
          }

          Surface(
            color = varianceBg,
            border = BorderStroke(1.dp, varianceColor.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("cash_variance_banner"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Cash Variance",
                style = MaterialTheme.typography.labelMedium,
                color = varianceColor,
              )
              Text(
                text = varianceLabel,
                style = MaterialTheme.typography.titleSmall.copy(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                ),
                color = varianceColor,
              )
            }
          }

          OutlinedTextField(
            value = officerSignOffName,
            onValueChange = { officerSignOffName = it },
            label = { Text("Officer Sign-Off Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )

          OutlinedTextField(
            value = handoverNotes,
            onValueChange = { handoverNotes = it },
            label = { Text("Handover Notes") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                onSaveReconciliation(
                  uiState.selectedDateEpochDay,
                  parsedActualCash ?: 0.0,
                  uiState.cashCollectedMwk,
                  officerSignOffName,
                  handoverNotes,
                )
              },
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("save_reconciliation_button"),
            ) {
              Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Save Log")
            }

            Button(
              onClick = {
                onShareEodSummary(parsedActualCash, officerSignOffName, handoverNotes)
              },
              colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
              modifier = Modifier
                .weight(1.2f)
                .height(48.dp)
                .testTag("share_eod_summary_button"),
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Share EOD Summary")
            }
          }
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(16.dp))

      // Export Reports Section
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Export CSV Reports",
            style = MaterialTheme.typography.titleMedium,
            color = NavyPrimary,
          )
          Text(
            text = "Generate valid CSV files and share via WhatsApp, Email, Bluetooth, or Save to Device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          HorizontalDivider()

          CsvExportButton(
            title = "Export Daily Collections CSV",
            subtitle = "All receipts recorded on ${DateUtils.formatEpochDay(uiState.selectedDateEpochDay)} (${uiState.paymentsOnDate.size} rows)",
            onClick = onExportDailyCollectionsCsv,
            testTag = "export_daily_collections_csv",
          )

          CsvExportButton(
            title = "Export All Loans & Balances CSV",
            subtitle = "Complete RCVB loan book (${uiState.loansById.size} loans)",
            onClick = onExportAllLoansCsv,
            testTag = "export_all_loans_csv",
          )

          CsvExportButton(
            title = "Export Overdue Accounts CSV",
            subtitle = "Past-due loans with days overdue & guarantor contacts",
            onClick = onExportOverdueAccountsCsv,
            testTag = "export_overdue_csv",
          )
        }
      }
    }
  }
}

@Composable
private fun CsvExportButton(
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Button(
    onClick = onClick,
    colors = ButtonDefaults.buttonColors(
      containerColor = GoldAccent.copy(alpha = 0.16f),
      contentColor = NavyDark,
    ),
    border = BorderStroke(1.dp, GoldAccent),
    shape = RoundedCornerShape(12.dp),
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag),
  ) {
    Icon(
      imageVector = Icons.Filled.FileDownload,
      contentDescription = null,
      tint = NavyPrimary,
      modifier = Modifier.size(22.dp),
    )
    Spacer(modifier = Modifier.width(10.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = NavyPrimary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
