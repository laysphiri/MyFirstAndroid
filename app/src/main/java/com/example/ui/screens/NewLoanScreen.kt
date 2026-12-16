package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyUtils
import com.example.data.model.DateUtils
import com.example.data.model.GuarantorRelationship
import com.example.data.model.LoanMath
import com.example.data.model.LoanProduct
import com.example.data.model.RepaymentFrequency
import com.example.data.repository.NewLoanInput
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OverdueRedBg
import com.example.ui.theme.OverdueRedSolid
import com.example.ui.theme.OverdueRedText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewLoanScreen(
  onBack: () -> Unit,
  onSubmitLoan: (NewLoanInput) -> Unit,
) {
  BackHandler(onBack = onBack)

  // Section 1: Borrower Details
  var borrowerName by remember { mutableStateOf("") }
  var borrowerMemberId by remember { mutableStateOf("") }
  var borrowerPhone by remember { mutableStateOf("") }
  var borrowerVillage by remember { mutableStateOf("") }

  // Section 2: Loan Request Details
  var selectedProduct by remember { mutableStateOf(LoanProduct.MULIMI_AGRI) }
  var principalText by remember { mutableStateOf("150000") }
  var interestRateText by remember { mutableStateOf("15") }
  var periodCountText by remember { mutableStateOf("6") }
  var selectedFrequency by remember { mutableStateOf(RepaymentFrequency.MONTHLY) }
  var startDateEpochDay by remember { mutableLongStateOf(DateUtils.todayEpochDay()) }
  var collateralDescription by remember { mutableStateOf("") }
  var showStartDatePicker by remember { mutableStateOf(false) }

  // Section 3: Mandatory Guarantor Details
  var guarantorName by remember { mutableStateOf("") }
  var guarantorId by remember { mutableStateOf("") }
  var guarantorPhone by remember { mutableStateOf("") }
  var guarantorRelationship by remember { mutableStateOf(GuarantorRelationship.GROUP_MEMBER) }
  var guarantorVillage by remember { mutableStateOf("") }
  var guarantorConsentConfirmed by remember { mutableStateOf(false) }

  // Section 4: Document Verification Checklist
  var docNationalId by remember { mutableStateOf(false) }
  var docPassbook by remember { mutableStateOf(false) }
  var docGuarantor by remember { mutableStateOf(false) }
  var docCollateral by remember { mutableStateOf(false) }
  var docPhotoSignature by remember { mutableStateOf(false) }
  var verificationNotes by remember { mutableStateOf("") }

  var validationSubmitted by remember { mutableStateOf(false) }
  var validationBanner by remember { mutableStateOf<String?>(null) }

  val principalVal = principalText.toDoubleOrNull() ?: 0.0
  val rateVal = interestRateText.toDoubleOrNull() ?: 0.0
  val periodVal = periodCountText.toIntOrNull() ?: 1
  val liveCalc = remember(principalVal, rateVal, periodVal) {
    LoanMath.calculate(principalVal, rateVal, periodVal)
  }

  if (showStartDatePicker) {
    val pickerState = rememberDatePickerState(
      initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(startDateEpochDay)
    )
    DatePickerDialog(
      onDismissRequest = { showStartDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let {
              startDateEpochDay = DateUtils.utcMillisToEpochDay(it)
            }
            showStartDatePicker = false
          }
        ) { Text("OK") }
      },
      dismissButton = {
        TextButton(onClick = { showStartDatePicker = false }) { Text("Cancel") }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("New Loan Application") },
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
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .background(MaterialTheme.colorScheme.background)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      if (validationBanner != null) {
        Surface(
          color = OverdueRedBg,
          border = BorderStroke(1.dp, OverdueRedSolid),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("new_loan_validation_banner"),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.ErrorOutline,
              contentDescription = "Validation error",
              tint = OverdueRedSolid,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = validationBanner!!,
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
              color = OverdueRedText,
            )
          }
        }
      }

      // 1. Borrower Details
      FormSectionCard(title = "1. Borrower Details") {
        OutlinedTextField(
          value = borrowerName,
          onValueChange = { borrowerName = it },
          label = { Text("Full Name *") },
          isError = validationSubmitted && borrowerName.isBlank(),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("borrower_name_input"),
        )
        OutlinedTextField(
          value = borrowerMemberId,
          onValueChange = { borrowerMemberId = it },
          label = { Text("National ID / RCVB Member ID *") },
          isError = validationSubmitted && borrowerMemberId.isBlank(),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("borrower_id_input"),
        )
        OutlinedTextField(
          value = borrowerPhone,
          onValueChange = { borrowerPhone = it },
          label = { Text("Phone Number *") },
          placeholder = { Text("+265 999 ...") },
          isError = validationSubmitted && borrowerPhone.isBlank(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("borrower_phone_input"),
        )
        OutlinedTextField(
          value = borrowerVillage,
          onValueChange = { borrowerVillage = it },
          label = { Text("Village / Trading Centre / Group Name *") },
          isError = validationSubmitted && borrowerVillage.isBlank(),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("borrower_village_input"),
        )
      }

      // 2. Loan Request Details
      FormSectionCard(title = "2. Loan Request Details") {
        Text(
          text = "Loan Product / Purpose",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LoanProduct.entries.forEach { product ->
            FilterChip(
              selected = selectedProduct == product,
              onClick = {
                selectedProduct = product
                interestRateText = product.defaultRate.toInt().toString()
              },
              label = { Text(product.displayName) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = NavyPrimary,
                selectedLabelColor = Color.White,
              ),
            )
          }
        }

        OutlinedTextField(
          value = principalText,
          onValueChange = { principalText = it.filter { c -> c.isDigit() || c == '.' } },
          label = { Text("Requested Amount (MWK) *") },
          isError = validationSubmitted && principalVal <= 0.0,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("loan_amount_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = interestRateText,
            onValueChange = { interestRateText = it.filter { c -> c.isDigit() || c == '.' } },
            label = { Text("Interest (%) *") },
            isError = validationSubmitted && interestRateText.toDoubleOrNull() == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = periodCountText,
            onValueChange = { periodCountText = it.filter { c -> c.isDigit() } },
            label = { Text("Installments *") },
            isError = validationSubmitted && (periodCountText.toIntOrNull() ?: 0) <= 0,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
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
              selected = selectedFrequency == freq,
              onClick = { selectedFrequency = freq },
              label = { Text(freq.displayName) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = NavyPrimary,
                selectedLabelColor = Color.White,
              ),
            )
          }
        }

        OutlinedButton(
          onClick = { showStartDatePicker = true },
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.CalendarMonth,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Disbursement / Start Date: ${DateUtils.formatEpochDay(startDateEpochDay)}")
        }

        OutlinedTextField(
          value = collateralDescription,
          onValueChange = { collateralDescription = it },
          label = { Text("Collateral / Security Description *") },
          isError = validationSubmitted && collateralDescription.isBlank(),
          maxLines = 3,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("collateral_input"),
        )

        // Live Estimated Repayment Preview
        Surface(
          color = NavyPrimary.copy(alpha = 0.06f),
          border = BorderStroke(1.dp, NavyPrimary.copy(alpha = 0.25f)),
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "Live Repayment Estimate",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = NavyPrimary,
            )
            PreviewRow("Estimated Installment (${selectedFrequency.displayName})", CurrencyUtils.formatMwk(liveCalc.installmentAmountMwk))
            PreviewRow("Total Interest", CurrencyUtils.formatMwk(liveCalc.totalInterestMwk))
            PreviewRow("Total Repayable", CurrencyUtils.formatMwk(liveCalc.totalRepayableMwk))
          }
        }
      }

      // 3. Mandatory Guarantor Details
      FormSectionCard(title = "3. Mandatory Guarantor Details") {
        Text(
          text = "All guarantor fields and liability consent are required before saving.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
          value = guarantorName,
          onValueChange = { guarantorName = it },
          label = { Text("Guarantor Full Name *") },
          isError = validationSubmitted && guarantorName.isBlank(),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("guarantor_name_input"),
        )
        OutlinedTextField(
          value = guarantorId,
          onValueChange = { guarantorId = it },
          label = { Text("Guarantor National ID / Member ID *") },
          isError = validationSubmitted && guarantorId.isBlank(),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("guarantor_id_input"),
        )
        OutlinedTextField(
          value = guarantorPhone,
          onValueChange = { guarantorPhone = it },
          label = { Text("Guarantor Phone Number *") },
          isError = validationSubmitted && guarantorPhone.isBlank(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("guarantor_phone_input"),
        )

        Text(
          text = "Relationship to Borrower",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          GuarantorRelationship.entries.forEach { rel ->
            FilterChip(
              selected = guarantorRelationship == rel,
              onClick = { guarantorRelationship = rel },
              label = { Text(rel.displayName) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = NavyPrimary,
                selectedLabelColor = Color.White,
              ),
            )
          }
        }

        OutlinedTextField(
          value = guarantorVillage,
          onValueChange = { guarantorVillage = it },
          label = { Text("Guarantor Village / Trading Centre *") },
          isError = validationSubmitted && guarantorVillage.isBlank(),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("guarantor_village_input"),
        )

        val consentMissing = validationSubmitted && !guarantorConsentConfirmed
        Surface(
          color = if (consentMissing) OverdueRedBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          border = BorderStroke(
            1.dp,
            if (consentMissing) OverdueRedSolid else MaterialTheme.colorScheme.outline,
          ),
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { guarantorConsentConfirmed = !guarantorConsentConfirmed }
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Guarantor Consent & Liability Explained *",
                style = MaterialTheme.typography.titleSmall,
                color = if (consentMissing) OverdueRedText else MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Confirm guarantor understands repayment responsibility if borrower defaults.",
                style = MaterialTheme.typography.bodySmall,
                color = if (consentMissing) OverdueRedText else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
              checked = guarantorConsentConfirmed,
              onCheckedChange = { guarantorConsentConfirmed = it },
              modifier = Modifier.testTag("guarantor_consent_switch"),
            )
          }
        }
      }

      // 4. Document Verification Checklist
      FormSectionCard(title = "4. Document Verification Checklist") {
        ChecklistCheckboxRow("National ID / Voter ID Checked", docNationalId) { docNationalId = it }
        ChecklistCheckboxRow("RCVB Membership / Group Passbook Verified", docPassbook) { docPassbook = it }
        ChecklistCheckboxRow("Guarantor ID & Consent Confirmed", docGuarantor) { docGuarantor = it }
        ChecklistCheckboxRow("Collateral / Business / Farm Inspection Completed", docCollateral) { docCollateral = it }
        ChecklistCheckboxRow("Passport Photo / Applicant Signature Captured", docPhotoSignature) { docPhotoSignature = it }

        OutlinedTextField(
          value = verificationNotes,
          onValueChange = { verificationNotes = it },
          label = { Text("Verification Notes (Optional)") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      Button(
        onClick = {
          validationSubmitted = true
          val missingFields = mutableListOf<String>()
          if (borrowerName.isBlank()) missingFields.add("Borrower Name")
          if (borrowerMemberId.isBlank()) missingFields.add("Borrower ID")
          if (borrowerPhone.isBlank()) missingFields.add("Borrower Phone")
          if (borrowerVillage.isBlank()) missingFields.add("Borrower Village/Group")
          if (principalVal <= 0.0) missingFields.add("Requested Amount")
          if (collateralDescription.isBlank()) missingFields.add("Collateral Description")
          if (guarantorName.isBlank()) missingFields.add("Guarantor Name")
          if (guarantorId.isBlank()) missingFields.add("Guarantor ID")
          if (guarantorPhone.isBlank()) missingFields.add("Guarantor Phone")
          if (guarantorVillage.isBlank()) missingFields.add("Guarantor Village")
          if (!guarantorConsentConfirmed) missingFields.add("Guarantor Consent Toggle")

          if (missingFields.isNotEmpty()) {
            validationBanner = "Complete required fields before saving: ${missingFields.joinToString(", ")}"
          } else {
            validationBanner = null
            onSubmitLoan(
              NewLoanInput(
                borrowerFullName = borrowerName,
                borrowerMemberId = borrowerMemberId,
                borrowerPhone = borrowerPhone,
                borrowerVillageOrGroup = borrowerVillage,
                loanProduct = selectedProduct,
                principalAmountMwk = principalVal,
                interestRatePercent = rateVal,
                repaymentPeriodCount = periodVal.coerceAtLeast(1),
                repaymentFrequency = selectedFrequency,
                applicationDateEpochDay = startDateEpochDay,
                collateralDescription = collateralDescription,
                guarantorFullName = guarantorName,
                guarantorIdNumber = guarantorId,
                guarantorPhone = guarantorPhone,
                guarantorRelationship = guarantorRelationship,
                guarantorVillage = guarantorVillage,
                guarantorConsentConfirmed = guarantorConsentConfirmed,
                docNationalIdChecked = docNationalId,
                docPassbookVerified = docPassbook,
                docGuarantorConfirmed = docGuarantor,
                docCollateralInspected = docCollateral,
                docPhotoSignatureCaptured = docPhotoSignature,
                verificationNotes = verificationNotes,
              )
            )
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = NavyDark),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("submit_loan_button"),
      ) {
        Icon(imageVector = Icons.Filled.CheckCircle, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Save Loan Application",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        )
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun FormSectionCard(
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
      verticalArrangement = Arrangement.spacedBy(10.dp),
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
private fun PreviewRow(label: String, value: String) {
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
        fontWeight = FontWeight.Bold,
      ),
      color = NavyPrimary,
    )
  }
}

@Composable
fun ChecklistCheckboxRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Checkbox(
      checked = checked,
      onCheckedChange = onCheckedChange,
    )
    Spacer(modifier = Modifier.width(4.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      modifier = Modifier.weight(1f),
    )
  }
}
