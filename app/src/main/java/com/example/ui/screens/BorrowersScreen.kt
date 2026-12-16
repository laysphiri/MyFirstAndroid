package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BorrowerWithLoans
import com.example.data.local.LoanWithDetails
import com.example.data.model.CurrencyUtils
import com.example.data.model.DateUtils
import com.example.data.model.LoanStatus
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ActiveGreenText
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyPrimary

@Composable
fun BorrowersScreen(
  borrowers: List<BorrowerWithLoans>,
  allLoans: List<LoanWithDetails>,
  onBorrowerClick: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  val today = DateUtils.todayEpochDay()

  val filtered = remember(borrowers, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) {
      borrowers
    } else {
      borrowers.filter { b ->
        b.borrower.fullName.lowercase().contains(q) ||
          b.borrower.phoneNumber.lowercase().contains(q) ||
          b.borrower.villageOrGroup.lowercase().contains(q) ||
          b.borrower.nationalOrMemberId.lowercase().contains(q)
      }
    }
  }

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
            text = "Borrowers Directory",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
          Text(
            text = "${borrowers.size} registered RCVB members",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.8f),
          )
        }
      }
    }

    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Search member, village, or phone...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search borrowers") },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Filled.Clear, contentDescription = "Clear search")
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
          .padding(16.dp),
      )
    }

    items(filtered, key = { it.borrower.id }) { item ->
      val borrower = item.borrower
      val activeLoansCount = item.loans.count {
        val eff = it.effectiveStatus(today)
        eff == LoanStatus.DISBURSED || eff == LoanStatus.OVERDUE
      }
      val totalOwed = item.loans
        .filter { it.status == LoanStatus.DISBURSED }
        .sumOf { it.remainingBalanceMwk }

      val guaranteedCount = allLoans.count { details ->
        details.loan.guarantorFullName.equals(borrower.fullName, ignoreCase = true) ||
          details.loan.guarantorIdNumber.equals(borrower.nationalOrMemberId, ignoreCase = true)
      }

      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 6.dp)
          .clickable { onBorrowerClick(borrower.id) }
          .testTag("borrower_card_${borrower.id}"),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              color = NavyPrimary.copy(alpha = 0.1f),
              shape = CircleShape,
              modifier = Modifier.size(44.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = NavyPrimary,
                modifier = Modifier.padding(10.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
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
              Text(
                text = "${borrower.phoneNumber} · ${borrower.nationalOrMemberId}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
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
                text = "Active Loans",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "$activeLoansCount active (${item.loans.size} total)",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
              )
            }
            Column {
              Text(
                text = "Guaranteed",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "$guaranteedCount loan(s)",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "Balance Owed",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = CurrencyUtils.formatMwk(totalOwed),
                style = MaterialTheme.typography.titleSmall.copy(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                ),
                color = if (totalOwed > 0) NavyPrimary else ActiveGreenText,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BorrowerDetailScreen(
  borrowerWithLoans: BorrowerWithLoans?,
  allLoans: List<LoanWithDetails>,
  onBack: () -> Unit,
  onLoanClick: (Long) -> Unit,
) {
  BackHandler(onBack = onBack)

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(borrowerWithLoans?.borrower?.fullName ?: "Borrower Profile") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = Color.White,
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = NavyPrimary,
          titleContentColor = Color.White,
        ),
      )
    },
  ) { innerPadding ->
    if (borrowerWithLoans == null) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text("Loading borrower profile...")
      }
      return@Scaffold
    }

    val borrower = borrowerWithLoans.borrower
    val today = DateUtils.todayEpochDay()
    val borrowerLoansWithDetails = remember(allLoans, borrower.id) {
      allLoans.filter { it.borrower.id == borrower.id }
    }
    val allRepayments = remember(borrowerLoansWithDetails) {
      borrowerLoansWithDetails.flatMap { d ->
        d.payments.map { p -> d.loan.loanCode to p }
      }.sortedByDescending { it.second.paymentDateEpochDay }
    }
    val guaranteedLoans = remember(allLoans, borrower) {
      allLoans.filter { details ->
        details.loan.guarantorFullName.equals(borrower.fullName, ignoreCase = true) ||
          details.loan.guarantorIdNumber.equals(borrower.nationalOrMemberId, ignoreCase = true)
      }
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .background(MaterialTheme.colorScheme.background)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Contact Profile Card
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = borrower.fullName,
            style = MaterialTheme.typography.titleLarge,
          )
          Text(
            text = "Member / National ID: ${borrower.nationalOrMemberId}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Phone, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(borrower.phoneNumber, style = MaterialTheme.typography.bodyMedium)
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(borrower.villageOrGroup, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }

      // Loan History
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Loan History (${borrowerLoansWithDetails.size})",
            style = MaterialTheme.typography.titleMedium,
            color = NavyPrimary,
          )
          borrowerLoansWithDetails.forEachIndexed { idx, details ->
            if (idx > 0) HorizontalDivider()
            val eff = details.loan.effectiveStatus(today)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onLoanClick(details.loan.id) }
                .padding(vertical = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${details.loan.loanCode} · ${details.loan.loanProduct}",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = "Repayable: ${CurrencyUtils.formatMwk(details.loan.totalRepayableMwk)} · Balance: ${CurrencyUtils.formatMwk(details.loan.remainingBalanceMwk)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              StatusBadge(status = eff, daysOverdue = details.loan.daysOverdue(today))
            }
          }
        }
      }

      // Guarantor History
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Guarantor History (${guaranteedLoans.size})",
              style = MaterialTheme.typography.titleMedium,
              color = NavyPrimary,
            )
          }
          if (guaranteedLoans.isEmpty()) {
            Text(
              text = "This member has not guaranteed other active loans.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            guaranteedLoans.forEach { details ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onLoanClick(details.loan.id) }
                  .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Guaranteed ${details.borrower.fullName} (${details.loan.loanCode})",
                    style = MaterialTheme.typography.titleSmall,
                  )
                  Text(
                    text = "Balance: ${CurrencyUtils.formatMwk(details.loan.remainingBalanceMwk)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                StatusBadge(
                  status = details.loan.effectiveStatus(today),
                  daysOverdue = details.loan.daysOverdue(today),
                )
              }
            }
          }
        }
      }

      // Repayment History
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Repayment History (${allRepayments.size})",
            style = MaterialTheme.typography.titleMedium,
            color = NavyPrimary,
          )
          if (allRepayments.isEmpty()) {
            Text(
              text = "No payments recorded yet.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            allRepayments.forEachIndexed { idx, (loanCode, p) ->
              if (idx > 0) HorizontalDivider()
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column {
                  Text(
                    text = "${p.receiptNumber} ($loanCode)",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                  )
                  Text(
                    text = "${DateUtils.formatEpochDay(p.paymentDateEpochDay)} · ${p.paymentMethod}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = CurrencyUtils.formatMwk(p.amountMwk),
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = ActiveGreenText,
                )
              }
            }
          }
        }
      }
    }
  }
}
