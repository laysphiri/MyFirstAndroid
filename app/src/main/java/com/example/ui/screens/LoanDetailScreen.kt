package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import com.example.data.local.LoanWithDetails
import com.example.data.local.PaymentEntity
import com.example.data.model.CurrencyUtils
import com.example.data.model.DateUtils
import com.example.data.model.LoanStatus
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ActiveGreenBg
import com.example.ui.theme.ActiveGreenText
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OverdueRedBg
import com.example.ui.theme.OverdueRedSolid
import com.example.ui.theme.OverdueRedText
import com.example.ui.theme.PendingAmberBg
import com.example.ui.theme.PendingAmberText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanDetailScreen(
  details: LoanWithDetails?,
  onBack: () -> Unit,
  onSaveChecklist: (
    nationalId: Boolean,
    passbook: Boolean,
    guarantorConfirmed: Boolean,
    collateralInspected: Boolean,
    photoSignature: Boolean,
    notes: String,
  ) -> Unit,
  onApproveLoan: () -> Unit,
  onDisburseLoan: () -> Unit,
  onRecordPaymentClick: (LoanWithDetails) -> Unit,
  onShareReceiptClick: (PaymentEntity, LoanWithDetails) -> Unit,
  onShareApplicationSummary: (LoanWithDetails) -> Unit,
  onSendOverdueReminder: (LoanWithDetails) -> Unit,
  onDeletePayment: (PaymentEntity) -> Unit,
  onDeleteLoan: () -> Unit,
) {
  BackHandler(onBack = onBack)

  var showDeleteLoanDialog by remember { mutableStateOf(false) }
  var paymentToDelete by remember { mutableStateOf<PaymentEntity?>(null) }
  var approvalWarning by remember { mutableStateOf<String?>(null) }

  if (showDeleteLoanDialog) {
    ConfirmDeleteDialog(
      title = "Delete Loan Record?",
      message = "This will permanently delete this loan and all associated payment entries.",
      onConfirm = {
        showDeleteLoanDialog = false
        onDeleteLoan()
      },
      onDismiss = { showDeleteLoanDialog = false },
    )
  }

  paymentToDelete?.let { p ->
    ConfirmDeleteDialog(
      title = "Delete Payment ${p.receiptNumber}?",
      message = "Deleting ${CurrencyUtils.formatMwk(p.amountMwk)} will restore the remaining balance on this loan.",
      onConfirm = {
        paymentToDelete = null
        onDeletePayment(p)
      },
      onDismiss = { paymentToDelete = null },
    )
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(details?.loan?.loanCode ?: "Loan Detail") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = Color.White,
            )
          }
        },
        actions = {
          if (details != null) {
            IconButton(onClick = { showDeleteLoanDialog = true }) {
              Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = "Delete loan",
                tint = Color.White,
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = NavyPrimary,
          titleContentColor = Color.White,
        ),
      )
    },
  ) { innerPadding ->
    if (details == null) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text("Loading loan details...", style = MaterialTheme.typography.bodyLarge)
      }
      return@Scaffold
    }

    val loan = details.loan
    val borrower = details.borrower
    val today = DateUtils.todayEpochDay()
    val effectiveStatus = loan.effectiveStatus(today)
    val daysOverdue = loan.daysOverdue(today)

    var docId by remember(loan.id) { mutableStateOf(loan.docNationalIdChecked) }
    var docPassbook by remember(loan.id) { mutableStateOf(loan.docPassbookVerified) }
    var docGuarantor by remember(loan.id) { mutableStateOf(loan.docGuarantorConfirmed) }
    var docCollateral by remember(loan.id) { mutableStateOf(loan.docCollateralInspected) }
    var docPhoto by remember(loan.id) { mutableStateOf(loan.docPhotoSignatureCaptured) }
    var notes by remember(loan.id) { mutableStateOf(loan.verificationNotes) }

    LaunchedEffect(loan) {
      docId = loan.docNationalIdChecked
      docPassbook = loan.docPassbookVerified
      docGuarantor = loan.docGuarantorConfirmed
      docCollateral = loan.docCollateralInspected
      docPhoto = loan.docPhotoSignatureCaptured
      notes = loan.verificationNotes
    }

    val checkedCount = listOf(docId, docPassbook, docGuarantor, docCollateral, docPhoto).count { it }
    val allDocsChecked = checkedCount == 5

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .background(MaterialTheme.colorScheme.background)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Status & Quick Actions Banner
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(borrower.fullName, style = MaterialTheme.typography.titleLarge)
              Text(
                text = "${borrower.nationalOrMemberId} · ${loan.loanProduct}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            StatusBadge(status = effectiveStatus, daysOverdue = daysOverdue)
          }

          if (effectiveStatus == LoanStatus.OVERDUE) {
            Surface(
              color = OverdueRedBg,
              border = BorderStroke(1.dp, OverdueRedSolid.copy(alpha = 0.4f)),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.Warning,
                  contentDescription = null,
                  tint = OverdueRedSolid,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Loan is $daysOverdue day(s) overdue! Due on ${DateUtils.formatEpochDay(loan.nextDueDateEpochDay)}.",
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                  color = OverdueRedText,
                )
              }
            }
          }

          if (approvalWarning != null) {
            Surface(
              color = PendingAmberBg,
              border = BorderStroke(1.dp, PendingAmberText.copy(alpha = 0.4f)),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = approvalWarning!!,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = PendingAmberText,
                modifier = Modifier.padding(10.dp),
              )
            }
          }

          // Workflow Buttons based on status
          when (effectiveStatus) {
            LoanStatus.PENDING -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = {
                    if (!loan.isReadyForApproval) {
                      approvalWarning = "Complete and save all 5 verification checklist items before approving."
                    } else {
                      approvalWarning = null
                      onApproveLoan()
                    }
                  },
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("approve_loan_button"),
                ) {
                  Text("Approve Loan")
                }
                OutlinedButton(
                  onClick = { onShareApplicationSummary(details) },
                  modifier = Modifier.height(48.dp),
                ) {
                  Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Summary")
                }
              }
            }

            LoanStatus.APPROVED -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = onDisburseLoan,
                  colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = NavyDark),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("disburse_loan_button"),
                ) {
                  Text("Disburse Loan", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                  onClick = { onShareApplicationSummary(details) },
                  modifier = Modifier.height(48.dp),
                ) {
                  Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Summary")
                }
              }
            }

            LoanStatus.DISBURSED, LoanStatus.OVERDUE -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = { onRecordPaymentClick(details) },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (effectiveStatus == LoanStatus.OVERDUE) OverdueRedSolid else NavyPrimary,
                  ),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("detail_record_payment_button"),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Record Payment")
                }

                if (effectiveStatus == LoanStatus.OVERDUE) {
                  OutlinedButton(
                    onClick = { onSendOverdueReminder(details) },
                    border = BorderStroke(1.dp, OverdueRedSolid),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OverdueRedSolid),
                    modifier = Modifier.height(48.dp),
                  ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reminder")
                  }
                }
              }
            }
          }
        }
      }

      // Loan & Repayment Summary
      DetailSectionCard(title = "Loan & Repayment Summary") {
        DetailRow("Principal Amount", CurrencyUtils.formatMwk(loan.principalAmountMwk))
        DetailRow("Interest Rate", "${loan.interestRatePercent}%")
        DetailRow("Total Repayable", CurrencyUtils.formatMwk(loan.totalRepayableMwk))
        DetailRow("Total Paid", CurrencyUtils.formatMwk(loan.totalPaidMwk), valueColor = ActiveGreenText)
        DetailRow(
          "Remaining Balance",
          CurrencyUtils.formatMwk(loan.remainingBalanceMwk),
          valueColor = if (effectiveStatus == LoanStatus.OVERDUE) OverdueRedSolid else NavyPrimary,
        )
        DetailRow(
          "Installment Schedule",
          "${CurrencyUtils.formatMwk(loan.installmentAmountMwk)} (${loan.repaymentFrequency} x ${loan.repaymentPeriodCount})",
        )
        DetailRow(
          "Next Due Date",
          if (effectiveStatus == LoanStatus.PAID_OFF) "PAID IN FULL" else DateUtils.formatEpochDay(loan.nextDueDateEpochDay),
        )
        DetailRow("Disbursement Date", DateUtils.formatEpochDay(loan.disbursementDateEpochDay))
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text(
          text = "Collateral: ${loan.collateralDescription}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // Borrower & Guarantor Details
      DetailSectionCard(title = "Borrower & Guarantor Details") {
        DetailRow("Borrower Phone", borrower.phoneNumber)
        DetailRow("Village / Group", borrower.villageOrGroup)
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        DetailRow("Guarantor", loan.guarantorFullName)
        DetailRow("Guarantor ID", loan.guarantorIdNumber)
        DetailRow("Guarantor Phone", loan.guarantorPhone)
        DetailRow("Relationship", loan.guarantorRelationship)
        DetailRow("Guarantor Village", loan.guarantorVillage)
        DetailRow(
          "Consent & Liability",
          if (loan.guarantorConsentConfirmed) "Confirmed" else "Pending",
          valueColor = if (loan.guarantorConsentConfirmed) ActiveGreenText else OverdueRedSolid,
        )
      }

      // Document Verification Checklist
      DetailSectionCard(title = "Document Verification Checklist ($checkedCount/5)") {
        Surface(
          color = if (allDocsChecked) ActiveGreenBg else PendingAmberBg,
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = if (allDocsChecked) Icons.Filled.VerifiedUser else Icons.Filled.Warning,
              contentDescription = null,
              tint = if (allDocsChecked) ActiveGreenText else PendingAmberText,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (allDocsChecked) "Ready for Approval (5/5 Verified)" else "Incomplete Verification ($checkedCount/5 Checked)",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = if (allDocsChecked) ActiveGreenText else PendingAmberText,
            )
          }
        }

        ChecklistCheckboxRow("National ID / Voter ID Checked", docId) { docId = it }
        ChecklistCheckboxRow("RCVB Membership / Group Passbook Verified", docPassbook) { docPassbook = it }
        ChecklistCheckboxRow("Guarantor ID & Consent Confirmed", docGuarantor) { docGuarantor = it }
        ChecklistCheckboxRow("Collateral / Business / Farm Inspection Completed", docCollateral) { docCollateral = it }
        ChecklistCheckboxRow("Passport Photo / Applicant Signature Captured", docPhoto) { docPhoto = it }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Verification Notes") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedButton(
          onClick = {
            approvalWarning = null
            onSaveChecklist(docId, docPassbook, docGuarantor, docCollateral, docPhoto, notes)
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("save_checklist_button"),
        ) {
          Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Save Checklist Updates")
        }
      }

      // Payment History Ledger
      DetailSectionCard(title = "Payment History Ledger (${details.payments.size})") {
        if (details.payments.isEmpty()) {
          Text(
            text = "No installment repayments recorded yet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          details.payments.sortedByDescending { it.paymentDateEpochDay }.forEachIndexed { idx, payment ->
            if (idx > 0) {
              HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            }
            PaymentHistoryRow(
              payment = payment,
              onShareReceipt = { onShareReceiptClick(payment, details) },
              onDelete = { paymentToDelete = payment },
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun PaymentHistoryRow(
  payment: PaymentEntity,
  onShareReceipt: () -> Unit,
  onDelete: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "${payment.receiptNumber} · ${CurrencyUtils.formatMwk(payment.amountMwk)}",
        style = MaterialTheme.typography.titleSmall.copy(
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.Bold,
        ),
      )
      Text(
        text = "${DateUtils.formatEpochDay(payment.paymentDateEpochDay)} · ${payment.paymentMethod}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "Balance after: ${CurrencyUtils.formatMwk(payment.remainingBalanceAfterMwk)}",
        style = MaterialTheme.typography.labelSmall,
        color = ActiveGreenText,
      )
      if (payment.officerNote.isNotBlank()) {
        Text(
          text = payment.officerNote,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Row {
      IconButton(onClick = onShareReceipt) {
        Icon(
          imageVector = Icons.Filled.Share,
          contentDescription = "Share WhatsApp receipt",
          tint = ActiveGreenText,
          modifier = Modifier.size(20.dp),
        )
      }
      IconButton(onClick = onDelete) {
        Icon(
          imageVector = Icons.Filled.Delete,
          contentDescription = "Delete payment entry",
          tint = OverdueRedSolid,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun DetailSectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = NavyPrimary,
      )
      content()
    }
  }
}

@Composable
private fun DetailRow(
  label: String,
  value: String,
  valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.weight(1f),
    )
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
      color = valueColor,
    )
  }
}
