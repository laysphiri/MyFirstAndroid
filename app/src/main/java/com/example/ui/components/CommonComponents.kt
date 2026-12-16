package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.LoanWithDetails
import com.example.data.local.PaymentEntity
import com.example.data.model.CurrencyUtils
import com.example.data.model.DateUtils
import com.example.data.model.LoanStatus
import com.example.data.model.PaymentMethod
import com.example.ui.theme.ActiveGreenBg
import com.example.ui.theme.ActiveGreenText
import com.example.ui.theme.ApprovedBlueBg
import com.example.ui.theme.ApprovedBlueText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OverdueRedBg
import com.example.ui.theme.OverdueRedSolid
import com.example.ui.theme.OverdueRedText
import com.example.ui.theme.PendingAmberBg
import com.example.ui.theme.PendingAmberText
import com.example.ui.theme.SoftBorder

@Composable
fun StatusBadge(
  status: String,
  daysOverdue: Long = 0L,
  modifier: Modifier = Modifier,
) {
  val (bg, fg, label) = when (status) {
    LoanStatus.PENDING -> Triple(PendingAmberBg, PendingAmberText, "Pending")
    LoanStatus.APPROVED -> Triple(ApprovedBlueBg, ApprovedBlueText, "Approved")
    LoanStatus.DISBURSED -> Triple(ActiveGreenBg, ActiveGreenText, "Active")
    LoanStatus.OVERDUE -> Triple(
      OverdueRedBg,
      OverdueRedText,
      if (daysOverdue > 0L) "Overdue · ${daysOverdue}d" else "Overdue",
    )
    LoanStatus.PAID_OFF -> Triple(ActiveGreenBg, ActiveGreenText, "Paid Off")
    else -> Triple(SoftBorder, NavyPrimary, status)
  }

  Surface(
    color = bg,
    shape = RoundedCornerShape(999.dp),
    border = if (status == LoanStatus.OVERDUE) BorderStroke(1.dp, OverdueRedSolid.copy(alpha = 0.4f)) else null,
    modifier = modifier,
  ) {
    Text(
      text = label,
      color = fg,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun SummaryMetricCard(
  label: String,
  value: String,
  accentColor: Color,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    shape = MaterialTheme.shapes.medium,
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .width(4.dp)
          .height(38.dp)
          .background(accentColor, RoundedCornerShape(4.dp)),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = value,
          style = MaterialTheme.typography.titleMedium.copy(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
          ),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentDialog(
  loanWithDetails: LoanWithDetails,
  suggestedReceiptNumber: suspend () -> String,
  onDismiss: () -> Unit,
  onSavePayment: (
    amountMwk: Double,
    paymentDateEpochDay: Long,
    paymentMethod: PaymentMethod,
    receiptNumber: String,
    officerNote: String,
  ) -> Unit,
) {
  val loan = loanWithDetails.loan
  val borrower = loanWithDetails.borrower
  val defaultAmount = loan.installmentAmountMwk.coerceAtMost(loan.remainingBalanceMwk).toLong().toString()

  var amountText by remember(loan.id) { mutableStateOf(defaultAmount) }
  var paymentDateEpochDay by remember { mutableLongStateOf(DateUtils.todayEpochDay()) }
  var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
  var receiptNumber by remember { mutableStateOf("") }
  var officerNote by remember { mutableStateOf("") }
  var amountError by remember { mutableStateOf<String?>(null) }
  var showDatePicker by remember { mutableStateOf(false) }

  LaunchedEffect(loan.id) {
    receiptNumber = suggestedReceiptNumber()
  }

  if (showDatePicker) {
    val pickerState = rememberDatePickerState(
      initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(paymentDateEpochDay)
    )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let {
              paymentDateEpochDay = DateUtils.utcMillisToEpochDay(it)
            }
            showDatePicker = false
          }
        ) {
          Text("OK")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column {
        Text(
          text = "Record Installment Payment",
          style = MaterialTheme.typography.titleLarge,
        )
        Text(
          text = "${borrower.fullName} · ${loan.loanCode}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Remaining Balance:",
              style = MaterialTheme.typography.bodySmall,
            )
            Text(
              text = CurrencyUtils.formatMwk(loan.remainingBalanceMwk),
              style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }

        OutlinedTextField(
          value = amountText,
          onValueChange = {
            amountText = it.filter { ch -> ch.isDigit() || ch == '.' }
            amountError = null
          },
          label = { Text("Payment Amount (MWK)") },
          isError = amountError != null,
          supportingText = amountError?.let { msg -> { Text(msg) } },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_amount_input"),
        )

        OutlinedButton(
          onClick = { showDatePicker = true },
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.CalendarMonth,
            contentDescription = "Select payment date",
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Date: ${DateUtils.formatEpochDay(paymentDateEpochDay)}")
        }

        Text(
          text = "Payment Method",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PaymentMethod.entries.forEach { method ->
            FilterChip(
              selected = selectedMethod == method,
              onClick = { selectedMethod = method },
              label = { Text(method.displayName) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
              ),
            )
          }
        }

        OutlinedTextField(
          value = receiptNumber,
          onValueChange = { receiptNumber = it },
          label = { Text("Receipt / Reference No.") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = officerNote,
          onValueChange = { officerNote = it },
          label = { Text("Officer Notes (Optional)") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsed = amountText.toDoubleOrNull()
          if (parsed == null || parsed <= 0.0) {
            amountError = "Enter a valid amount above 0 MWK"
          } else {
            onSavePayment(
              parsed,
              paymentDateEpochDay,
              selectedMethod,
              receiptNumber,
              officerNote,
            )
          }
        },
        modifier = Modifier.testTag("save_payment_button"),
      ) {
        Text("Save Payment")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}

@Composable
fun PaymentReceiptDialog(
  payment: PaymentEntity,
  loanWithDetails: LoanWithDetails,
  onShareReceipt: () -> Unit,
  onDismiss: () -> Unit,
) {
  val borrower = loanWithDetails.borrower
  val loan = loanWithDetails.loan
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Filled.CheckCircle,
        contentDescription = "Payment recorded",
        tint = ActiveGreenText,
        modifier = Modifier.size(36.dp),
      )
    },
    title = {
      Text(
        text = "Payment Recorded",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "${borrower.fullName} · ${payment.receiptNumber}",
          style = MaterialTheme.typography.titleSmall,
        )
        HorizontalDivider()
        ReceiptRow("Amount Paid", CurrencyUtils.formatMwk(payment.amountMwk))
        ReceiptRow("Method", payment.paymentMethod)
        ReceiptRow("Previous Balance", CurrencyUtils.formatMwk(payment.previousBalanceMwk))
        ReceiptRow("Remaining Balance", CurrencyUtils.formatMwk(payment.remainingBalanceAfterMwk))
        ReceiptRow(
          "Next Due Date",
          if (payment.remainingBalanceAfterMwk <= 0.0) {
            "PAID IN FULL"
          } else {
            DateUtils.formatEpochDay(loan.nextDueDateEpochDay)
          },
        )
      }
    },
    confirmButton = {
      Button(
        onClick = onShareReceipt,
        colors = ButtonDefaults.buttonColors(containerColor = ActiveGreenText),
        modifier = Modifier.testTag("share_whatsapp_receipt_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Share,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Share WhatsApp Receipt")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Done")
      }
    },
  )
}

@Composable
private fun ReceiptRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall.copy(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.SemiBold,
      ),
    )
  }
}

@Composable
fun ConfirmDeleteDialog(
  title: String,
  message: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Filled.Warning,
        contentDescription = "Delete confirmation",
        tint = OverdueRedSolid,
      )
    },
    title = { Text(title) },
    text = { Text(message) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = OverdueRedSolid),
      ) {
        Text("Delete")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}
