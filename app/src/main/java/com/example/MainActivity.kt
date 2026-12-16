package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.LoanWithDetails
import com.example.data.model.LoanStatus
import com.example.ui.RcvbViewModel
import com.example.ui.components.PaymentReceiptDialog
import com.example.ui.components.RecordPaymentDialog
import com.example.ui.screens.BorrowerDetailScreen
import com.example.ui.screens.BorrowersScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.LoanDetailScreen
import com.example.ui.screens.LoansScreen
import com.example.ui.screens.NewLoanScreen
import com.example.ui.screens.ReconcileScreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RcvbTheme
import com.example.util.ShareAndExportHelper

sealed class RcvbRoute(val route: String) {
  data object Loans : RcvbRoute("loans")
  data object Collections : RcvbRoute("collections")
  data object Reconcile : RcvbRoute("reconcile")
  data object Calculator : RcvbRoute("calculator")
  data object Borrowers : RcvbRoute("borrowers")
  data object NewLoan : RcvbRoute("new_loan")
  data object LoanDetail : RcvbRoute("loan_detail/{loanId}") {
    fun createRoute(loanId: Long) = "loan_detail/$loanId"
  }
  data object BorrowerDetail : RcvbRoute("borrower_detail/{borrowerId}") {
    fun createRoute(borrowerId: Long) = "borrower_detail/$borrowerId"
  }
}

private data class BottomTabItem(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val bottomTabs = listOf(
  BottomTabItem(
    route = RcvbRoute.Loans.route,
    label = "Loans",
    selectedIcon = Icons.Filled.AccountBalance,
    unselectedIcon = Icons.Outlined.AccountBalance,
  ),
  BottomTabItem(
    route = RcvbRoute.Collections.route,
    label = "Collections",
    selectedIcon = Icons.Filled.Payments,
    unselectedIcon = Icons.Outlined.Payments,
  ),
  BottomTabItem(
    route = RcvbRoute.Reconcile.route,
    label = "Reconcile",
    selectedIcon = Icons.Filled.FactCheck,
    unselectedIcon = Icons.Outlined.FactCheck,
  ),
  BottomTabItem(
    route = RcvbRoute.Calculator.route,
    label = "Calculator",
    selectedIcon = Icons.Filled.Calculate,
    unselectedIcon = Icons.Outlined.Calculate,
  ),
  BottomTabItem(
    route = RcvbRoute.Borrowers.route,
    label = "Borrowers",
    selectedIcon = Icons.Filled.Groups,
    unselectedIcon = Icons.Outlined.Groups,
  ),
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )
    setContent {
      RcvbTheme {
        RcvbApp()
      }
    }
  }
}

@Composable
fun RcvbApp(
  viewModel: RcvbViewModel = viewModel(),
) {
  val context = LocalContext.current
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }

  val loansUiState by viewModel.loansTabUiState.collectAsStateWithLifecycle()
  val collectionsUiState by viewModel.collectionsTabUiState.collectAsStateWithLifecycle()
  val reconcileUiState by viewModel.reconcileTabUiState.collectAsStateWithLifecycle()
  val borrowersWithLoans by viewModel.borrowersWithLoansFlow.collectAsStateWithLifecycle()
  val allLoans by viewModel.allLoansFlow.collectAsStateWithLifecycle()
  val savedReceiptEvent by viewModel.savedReceiptDialog.collectAsStateWithLifecycle()

  var paymentDialogLoan by remember { mutableStateOf<LoanWithDetails?>(null) }

  LaunchedEffect(Unit) {
    viewModel.snackbarMessage.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  // Quick Record Payment Modal
  paymentDialogLoan?.let { targetLoan ->
    RecordPaymentDialog(
      loanWithDetails = targetLoan,
      suggestedReceiptNumber = { viewModel.getNextReceiptNumber() },
      onDismiss = { paymentDialogLoan = null },
      onSavePayment = { amount, dateEpochDay, method, receiptNo, note ->
        paymentDialogLoan = null
        viewModel.recordPayment(
          loanId = targetLoan.loan.id,
          amountMwk = amount,
          paymentDateEpochDay = dateEpochDay,
          paymentMethod = method,
          receiptNumber = receiptNo,
          officerNote = note,
        )
      },
    )
  }

  // Immediate WhatsApp Receipt Confirmation Dialog after saving a payment
  savedReceiptEvent?.let { event ->
    PaymentReceiptDialog(
      payment = event.payment,
      loanWithDetails = event.loanWithDetails,
      onShareReceipt = {
        val text = ShareAndExportHelper.buildPaymentReceiptText(event.payment, event.loanWithDetails)
        ShareAndExportHelper.shareText(
          context = context,
          text = text,
          subject = "RCVB Payment Receipt ${event.payment.receiptNumber}",
        )
        viewModel.dismissReceiptDialog()
      },
      onDismiss = { viewModel.dismissReceiptDialog() },
    )
  }

  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route
  val showBottomBar = currentRoute in bottomTabs.map { it.route }

  Scaffold(
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    bottomBar = {
      if (showBottomBar) {
        NavigationBar(
          containerColor = Color.White,
          tonalElevation = 4.dp,
        ) {
          bottomTabs.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationBarItem(
              selected = selected,
              onClick = {
                navController.navigate(tab.route) {
                  popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                  }
                  launchSingleTop = true
                  restoreState = true
                }
              },
              icon = {
                Icon(
                  imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                  contentDescription = tab.label,
                )
              },
              label = {
                Text(
                  text = tab.label,
                  fontSize = 10.sp,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              colors = NavigationBarItemDefaults.colors(
                selectedIconColor = NavyPrimary,
                selectedTextColor = NavyPrimary,
                indicatorColor = NavyContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
              modifier = Modifier.testTag("bottom_tab_${tab.label.lowercase()}"),
            )
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp),
    ) {
      NavHost(
        navController = navController,
        startDestination = RcvbRoute.Loans.route,
      ) {
        composable(RcvbRoute.Loans.route) {
          LoansScreen(
            uiState = loansUiState,
            onSearchQueryChange = viewModel::setSearchQuery,
            onStatusFilterChange = viewModel::setStatusFilter,
            onNewLoanClick = { navController.navigate(RcvbRoute.NewLoan.route) },
            onLoanClick = { loanId ->
              navController.navigate(RcvbRoute.LoanDetail.createRoute(loanId))
            },
          )
        }

        composable(RcvbRoute.Collections.route) {
          CollectionsScreen(
            uiState = collectionsUiState,
            onRecordPaymentClick = { details -> paymentDialogLoan = details },
            onSendOverdueReminderClick = { details ->
              val msg = ShareAndExportHelper.buildOverdueReminderText(details)
              ShareAndExportHelper.shareText(context, msg, "RCVB Overdue Payment Reminder")
            },
            onLoanClick = { loanId ->
              navController.navigate(RcvbRoute.LoanDetail.createRoute(loanId))
            },
          )
        }

        composable(RcvbRoute.Reconcile.route) {
          ReconcileScreen(
            uiState = reconcileUiState,
            onDateSelected = viewModel::setReconcileDate,
            onSaveReconciliation = viewModel::saveReconciliation,
            onShareEodSummary = { actualCash, officerName, notes ->
              val summary = ShareAndExportHelper.buildEodSummaryText(
                dateEpochDay = reconcileUiState.selectedDateEpochDay,
                cashCollected = reconcileUiState.cashCollectedMwk,
                airtelCollected = reconcileUiState.airtelCollectedMwk,
                tnmCollected = reconcileUiState.tnmCollectedMwk,
                bankCollected = reconcileUiState.bankCollectedMwk,
                totalCollected = reconcileUiState.totalCollectionsMwk,
                totalDisbursed = reconcileUiState.totalDisbursementsMwk,
                actualPhysicalCash = actualCash,
                officerName = officerName,
                handoverNotes = notes,
              )
              ShareAndExportHelper.shareText(context, summary, "RCVB End-of-Day Settlement Report")
            },
            onExportDailyCollectionsCsv = {
              val file = ShareAndExportHelper.createDailyCollectionsCsvFile(
                context = context,
                dateEpochDay = reconcileUiState.selectedDateEpochDay,
                payments = reconcileUiState.paymentsOnDate,
                loansById = reconcileUiState.loansById,
              )
              ShareAndExportHelper.shareCsvFile(context, file, "Export Daily Collections CSV")
              viewModel.notifyMessage("Daily Collections CSV ready")
            },
            onExportAllLoansCsv = {
              val file = ShareAndExportHelper.createAllLoansCsvFile(
                context = context,
                loans = allLoans,
              )
              ShareAndExportHelper.shareCsvFile(context, file, "Export All Loans & Balances CSV")
              viewModel.notifyMessage("All Loans CSV ready")
            },
            onExportOverdueAccountsCsv = {
              val file = ShareAndExportHelper.createOverdueAccountsCsvFile(
                context = context,
                loans = allLoans,
              )
              ShareAndExportHelper.shareCsvFile(context, file, "Export Overdue Accounts CSV")
              viewModel.notifyMessage("Overdue Accounts CSV ready")
            },
          )
        }

        composable(RcvbRoute.Calculator.route) {
          CalculatorScreen()
        }

        composable(RcvbRoute.Borrowers.route) {
          BorrowersScreen(
            borrowers = borrowersWithLoans,
            allLoans = allLoans,
            onBorrowerClick = { borrowerId ->
              navController.navigate(RcvbRoute.BorrowerDetail.createRoute(borrowerId))
            },
          )
        }

        composable(RcvbRoute.NewLoan.route) {
          NewLoanScreen(
            onBack = { navController.popBackStack() },
            onSubmitLoan = { input ->
              viewModel.createLoanApplication(input) { newId ->
                navController.popBackStack()
                navController.navigate(RcvbRoute.LoanDetail.createRoute(newId))
              }
            },
          )
        }

        composable(
          route = RcvbRoute.LoanDetail.route,
          arguments = listOf(navArgument("loanId") { type = NavType.LongType }),
        ) { backStackEntry ->
          val loanId = backStackEntry.arguments?.getLong("loanId") ?: 0L
          val details by viewModel.observeLoan(loanId).collectAsStateWithLifecycle(initialValue = null)
          LoanDetailScreen(
            details = details,
            onBack = { navController.popBackStack() },
            onSaveChecklist = { id, passbook, guar, coll, photo, notes ->
              viewModel.updateChecklist(loanId, id, passbook, guar, coll, photo, notes)
            },
            onApproveLoan = { viewModel.updateLoanStatus(loanId, LoanStatus.APPROVED) },
            onDisburseLoan = { viewModel.updateLoanStatus(loanId, LoanStatus.DISBURSED) },
            onRecordPaymentClick = { d -> paymentDialogLoan = d },
            onShareReceiptClick = { payment, d ->
              val receiptText = ShareAndExportHelper.buildPaymentReceiptText(payment, d)
              ShareAndExportHelper.shareText(context, receiptText, "RCVB Payment Receipt ${payment.receiptNumber}")
            },
            onShareApplicationSummary = { d ->
              val summaryText = ShareAndExportHelper.buildApplicationSummaryText(d)
              ShareAndExportHelper.shareText(context, summaryText, "RCVB Loan Application ${d.loan.loanCode}")
            },
            onSendOverdueReminder = { d ->
              val reminderText = ShareAndExportHelper.buildOverdueReminderText(d)
              ShareAndExportHelper.shareText(context, reminderText, "RCVB Overdue Payment Reminder")
            },
            onDeletePayment = { payment -> viewModel.deletePayment(payment) },
            onDeleteLoan = {
              viewModel.deleteLoan(loanId) {
                navController.popBackStack()
              }
            },
          )
        }

        composable(
          route = RcvbRoute.BorrowerDetail.route,
          arguments = listOf(navArgument("borrowerId") { type = NavType.LongType }),
        ) { backStackEntry ->
          val borrowerId = backStackEntry.arguments?.getLong("borrowerId") ?: 0L
          val borrowerWithLoans by viewModel.observeBorrower(borrowerId).collectAsStateWithLifecycle(initialValue = null)
          BorrowerDetailScreen(
            borrowerWithLoans = borrowerWithLoans,
            allLoans = allLoans,
            onBack = { navController.popBackStack() },
            onLoanClick = { loanId ->
              navController.navigate(RcvbRoute.LoanDetail.createRoute(loanId))
            },
          )
        }
      }
    }
  }
}
