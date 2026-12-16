package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.LoanWithDetails
import com.example.data.model.CurrencyUtils
import com.example.data.model.DateUtils
import com.example.ui.CollectionsTabUiState
import com.example.ui.theme.ActiveGreenText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OverdueRedBg
import com.example.ui.theme.OverdueRedSolid
import com.example.ui.theme.OverdueRedText

@Composable
fun CollectionsScreen(
  uiState: CollectionsTabUiState,
  onRecordPaymentClick: (LoanWithDetails) -> Unit,
  onSendOverdueReminderClick: (LoanWithDetails) -> Unit,
  onLoanClick: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val today = DateUtils.todayEpochDay()

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(bottom = 24.dp),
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
            text = "Daily Field Collections",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
          Text(
            text = "${uiState.overdueLoans.size} Overdue · ${uiState.activeLoans.size} Active Installments",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.8f),
          )
        }
      }
    }

    if (uiState.overdueLoans.isNotEmpty()) {
      item {
        Surface(
          color = OverdueRedBg,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, OverdueRedSolid.copy(alpha = 0.4f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.Warning,
              contentDescription = "Overdue priority",
              tint = OverdueRedSolid,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = "Overdue Follow-Up (${uiState.overdueLoans.size})",
                style = MaterialTheme.typography.titleSmall,
                color = OverdueRedText,
              )
              Text(
                text = "Past-due installments requiring immediate field collection",
                style = MaterialTheme.typography.bodySmall,
                color = OverdueRedText.copy(alpha = 0.85f),
              )
            }
          }
        }
      }

      items(uiState.overdueLoans, key = { "overdue_${it.loan.id}" }) { details ->
        CollectionItemCard(
          details = details,
          isOverdue = true,
          daysOverdue = details.loan.daysOverdue(today),
          onRecordPayment = { onRecordPaymentClick(details) },
          onSendReminder = { onSendOverdueReminderClick(details) },
          onCardClick = { onLoanClick(details.loan.id) },
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )
      }
    }

    item {
      Text(
        text = "Due Soon / Active (${uiState.activeLoans.size})",
        style = MaterialTheme.typography.titleMedium,
        color = NavyPrimary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
      )
    }

    if (uiState.activeLoans.isEmpty()) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Filled.Payments,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(36.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "No upcoming active installments",
              style = MaterialTheme.typography.titleSmall,
            )
            Text(
              text = "Disburse an approved loan to begin tracking repayments.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(uiState.activeLoans, key = { "active_${it.loan.id}" }) { details ->
        CollectionItemCard(
          details = details,
          isOverdue = false,
          daysOverdue = 0L,
          onRecordPayment = { onRecordPaymentClick(details) },
          onSendReminder = null,
          onCardClick = { onLoanClick(details.loan.id) },
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )
      }
    }
  }
}

@Composable
private fun CollectionItemCard(
  details: LoanWithDetails,
  isOverdue: Boolean,
  daysOverdue: Long,
  onRecordPayment: () -> Unit,
  onSendReminder: (() -> Unit)?,
  onCardClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val loan = details.loan
  val borrower = details.borrower

  Card(
    colors = CardDefaults.cardColors(
      containerColor = if (isOverdue) Color(0xFFFFF8F8) else MaterialTheme.colorScheme.surface,
    ),
    border = BorderStroke(
      width = if (isOverdue) 1.5.dp else 1.dp,
      color = if (isOverdue) OverdueRedSolid.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline,
    ),
    shape = MaterialTheme.shapes.medium,
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onCardClick),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = borrower.fullName,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = borrower.villageOrGroup,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Phone,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = borrower.phoneNumber,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (isOverdue) {
          Surface(
            color = OverdueRedSolid,
            shape = RoundedCornerShape(999.dp),
          ) {
            Text(
              text = "$daysOverdue days overdue",
              color = Color.White,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        } else {
          Surface(
            color = ActiveGreenText.copy(alpha = 0.12f),
            shape = RoundedCornerShape(999.dp),
          ) {
            Text(
              text = "Due ${DateUtils.formatEpochDay(loan.nextDueDateEpochDay)}",
              color = ActiveGreenText,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "Scheduled Installment",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = CurrencyUtils.formatMwk(loan.installmentAmountMwk),
            style = MaterialTheme.typography.titleSmall.copy(
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
            ),
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "Remaining Balance",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = CurrencyUtils.formatMwk(loan.remainingBalanceMwk),
            style = MaterialTheme.typography.titleSmall.copy(
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
            ),
            color = if (isOverdue) OverdueRedSolid else NavyPrimary,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onRecordPayment,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isOverdue) OverdueRedSolid else NavyPrimary,
          ),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("record_payment_btn_${loan.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("+ Record Payment")
        }

        if (isOverdue && onSendReminder != null) {
          OutlinedButton(
            onClick = onSendReminder,
            border = BorderStroke(1.dp, OverdueRedSolid),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = OverdueRedSolid),
            modifier = Modifier.height(48.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.NotificationsActive,
              contentDescription = "Send overdue reminder",
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Remind")
          }
        }
      }
    }
  }
}
