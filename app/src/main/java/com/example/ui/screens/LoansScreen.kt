package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.LoanWithDetails
import com.example.data.model.CurrencyUtils
import com.example.data.model.DateUtils
import com.example.data.model.LoanStatus
import com.example.ui.LoansTabUiState
import com.example.ui.components.StatusBadge
import com.example.ui.components.SummaryMetricCard
import com.example.ui.theme.ActiveGreenText
import com.example.ui.theme.ApprovedBlueText
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OverdueRedSolid
import com.example.ui.theme.PendingAmberText

@Composable
fun LoansScreen(
  uiState: LoansTabUiState,
  onSearchQueryChange: (String) -> Unit,
  onStatusFilterChange: (String) -> Unit,
  onNewLoanClick: () -> Unit,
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
      // Top RCVB Banking Header
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.linearGradient(listOf(NavyPrimary, NavyDark))
          )
          .statusBarsPadding()
          .padding(horizontal = 16.dp, vertical = 16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.AccountBalance,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "RCVB Loans",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
              )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "Reformed Classic Village Bank · Field Ledger",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.78f),
            )
          }

          Button(
            onClick = onNewLoanClick,
            colors = ButtonDefaults.buttonColors(
              containerColor = GoldAccent,
              contentColor = NavyDark,
            ),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("new_loan_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "+ New Loan",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
          }
        }
      }
    }

    item {
      // 4 Summary Cards (2x2 Grid)
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SummaryMetricCard(
            label = "Total Disbursed",
            value = CurrencyUtils.formatMwk(uiState.summary.totalDisbursedMwk),
            accentColor = NavyPrimary,
            modifier = Modifier.weight(1f),
          )
          SummaryMetricCard(
            label = "Total Collected",
            value = CurrencyUtils.formatMwk(uiState.summary.totalCollectedMwk),
            accentColor = ActiveGreenText,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SummaryMetricCard(
            label = "Outstanding Balance",
            value = CurrencyUtils.formatMwk(uiState.summary.outstandingBalanceMwk),
            accentColor = ApprovedBlueText,
            modifier = Modifier.weight(1f),
          )
          SummaryMetricCard(
            label = "Overdue Accounts",
            value = "${uiState.summary.overdueCount}",
            accentColor = if (uiState.summary.overdueCount > 0) OverdueRedSolid else ActiveGreenText,
            subtitle = if (uiState.summary.overdueCount > 0) "Action needed" else "All current",
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    item {
      // Search Bar
      OutlinedTextField(
        value = uiState.searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text("Search borrower name, phone, or ID...") },
        leadingIcon = {
          Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = "Search loans",
          )
        },
        trailingIcon = {
          if (uiState.searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(
                imageVector = Icons.Filled.Clear,
                contentDescription = "Clear search",
              )
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surface,
          unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .testTag("loans_search_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      // Status Filter Chips
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        LoanStatus.allFilterTabs.forEach { status ->
          val selected = uiState.selectedStatusFilter == status
          FilterChip(
            selected = selected,
            onClick = { onStatusFilterChange(status) },
            label = { Text(status) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = NavyPrimary,
              selectedLabelColor = Color.White,
            ),
            modifier = Modifier.testTag("filter_chip_${status.lowercase().replace(" ", "_")}"),
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
    }

    if (uiState.filteredLoans.isEmpty() && !uiState.isLoading) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Filled.PendingActions,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(40.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "No matching loan records",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "Try adjusting your search or filter, or tap + New Loan to capture an application.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(uiState.filteredLoans, key = { it.loan.id }) { details ->
        LoanListCard(
          details = details,
          todayEpochDay = today,
          onClick = { onLoanClick(details.loan.id) },
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )
      }
    }
  }
}

@Composable
private fun LoanListCard(
  details: LoanWithDetails,
  todayEpochDay: Long,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val loan = details.loan
  val borrower = details.borrower
  val effectiveStatus = loan.effectiveStatus(todayEpochDay)
  val daysOverdue = loan.daysOverdue(todayEpochDay)
  val docsCount = loan.verifiedDocCount

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      width = if (effectiveStatus == LoanStatus.OVERDUE) 1.5.dp else 1.dp,
      color = if (effectiveStatus == LoanStatus.OVERDUE) {
        OverdueRedSolid.copy(alpha = 0.55f)
      } else {
        MaterialTheme.colorScheme.outline
      },
    ),
    shape = MaterialTheme.shapes.medium,
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("loan_card_${loan.id}"),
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
            text = "${loan.loanProduct} · ${loan.loanCode}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        StatusBadge(status = effectiveStatus, daysOverdue = daysOverdue)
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
            text = "Total Repayable",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = CurrencyUtils.formatMwk(loan.totalRepayableMwk),
            style = MaterialTheme.typography.bodyMedium.copy(
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.SemiBold,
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
            color = when (effectiveStatus) {
              LoanStatus.OVERDUE -> OverdueRedSolid
              LoanStatus.PAID_OFF -> ActiveGreenText
              else -> NavyPrimary
            },
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val dueText = when (effectiveStatus) {
          LoanStatus.PAID_OFF -> "Paid in Full"
          LoanStatus.PENDING, LoanStatus.APPROVED -> "Not yet disbursed"
          else -> "Next Due: ${DateUtils.formatEpochDay(loan.nextDueDateEpochDay)}"
        }
        Text(
          text = dueText,
          style = MaterialTheme.typography.bodySmall,
          color = if (effectiveStatus == LoanStatus.OVERDUE) OverdueRedSolid else MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = if (effectiveStatus == LoanStatus.OVERDUE) FontWeight.SemiBold else FontWeight.Normal,
        )

        Surface(
          color = if (docsCount == 5) ActiveGreenText.copy(alpha = 0.1f) else PendingAmberText.copy(alpha = 0.12f),
          shape = RoundedCornerShape(8.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = if (docsCount == 5) ActiveGreenText else PendingAmberText,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "$docsCount/5 Docs",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = if (docsCount == 5) ActiveGreenText else PendingAmberText,
            )
          }
        }
      }
    }
  }
}
