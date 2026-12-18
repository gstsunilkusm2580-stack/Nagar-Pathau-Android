package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.localization.AppLanguage
import com.example.data.local.*
import com.example.ui.AccountingSummary
import com.example.ui.components.MetricStatCard
import com.example.ui.components.NagarTopBar
import com.example.ui.components.formatNpr
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.BrandCrimson
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandSaffron

@Composable
fun AccountingDashboardScreen(
  language: AppLanguage,
  accounting: AccountingSummary,
  payments: List<PaymentEntity>,
  expenses: List<ExpenseEntity>,
  commissionRecords: List<CommissionRecordEntity>,
  isSuperAdmin: Boolean,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onRecordExpense: (String, String, Double, String) -> Unit,
  onRefundPayment: (PaymentEntity) -> Unit,
) {
  var showAddExpense by remember { mutableStateOf(false) }
  var expTitle by remember { mutableStateOf("") }
  var expCategory by remember { mutableStateOf("OPERATIONAL") }
  var expAmount by remember { mutableStateOf("") }
  var expNotes by remember { mutableStateOf("") }

  if (showAddExpense) {
    AlertDialog(
      onDismissRequest = { showAddExpense = false },
      title = { Text("Record Company Expense") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("OPERATIONAL", "STAFF", "MAINTENANCE").forEach { cat ->
              FilterChip(selected = expCategory == cat, onClick = { expCategory = cat }, label = { Text(cat, style = MaterialTheme.typography.labelSmall) })
            }
          }
          OutlinedTextField(value = expTitle, onValueChange = { expTitle = it }, label = { Text("Expense Title") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(
            value = expAmount,
            onValueChange = { expAmount = it },
            label = { Text("Amount (NPR)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(value = expNotes, onValueChange = { expNotes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          onRecordExpense(expTitle, expCategory, expAmount.toDoubleOrNull() ?: 0.0, expNotes)
          expTitle = ""
          expAmount = ""
          expNotes = ""
          showAddExpense = false
        }) { Text("Save Expense") }
      },
      dismissButton = { TextButton(onClick = { showAddExpense = false }) { Text("Cancel") } },
    )
  }

  Scaffold(
    topBar = { NagarTopBar("Company Accounting", "Financial P&L & Ledger", onBack, language, onLanguageChange) },
    floatingActionButton = {
      FloatingActionButton(onClick = { showAddExpense = true }, containerColor = BrandEmerald) {
        Icon(Icons.Filled.Add, contentDescription = "Add Expense", tint = androidx.compose.ui.graphics.Color.White)
      }
    },
  ) { pad ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(pad),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          MetricStatCard("Net Profit / Loss", formatNpr(accounting.netProfit), Icons.Filled.AccountBalance, if (accounting.netProfit >= 0) BrandEmerald else BrandCrimson, Modifier.weight(1f))
          MetricStatCard("Company Commission", formatNpr(accounting.companyCommission), Icons.Filled.Percent, BrandSaffron, Modifier.weight(1f))
        }
      }
      item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          MetricStatCard("Driver Earnings", formatNpr(accounting.driverEarnings), Icons.Filled.TwoWheeler, BrandEmerald, Modifier.weight(1f))
          MetricStatCard("Total Expenses", formatNpr(accounting.totalExpenses), Icons.Filled.MoneyOff, BrandCrimson, Modifier.weight(1f))
        }
      }

      item {
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Income Breakdown", fontWeight = FontWeight.Bold)
            Text("Daily: ${formatNpr(accounting.dailyIncome)} | Weekly: ${formatNpr(accounting.weeklyIncome)}")
            Text("Monthly: ${formatNpr(accounting.monthlyIncome)} | Yearly: ${formatNpr(accounting.yearlyIncome)}")
            HorizontalDivider(Modifier.padding(vertical = 6.dp))
            Text("Cash Payments: ${formatNpr(accounting.cashTotal)} | Digital (eSewa/Khalti): ${formatNpr(accounting.digitalTotal)}")
            Text("Staff Expenses: ${formatNpr(accounting.staffExpenses)} | Operational: ${formatNpr(accounting.operationalExpenses)}")
            Text("Refunds: ${formatNpr(accounting.refundTotal)} | Driver Due: ${formatNpr(accounting.outstandingDriverCommission)}", color = BrandCrimson)
          }
        }
      }

      item { Text("Payments Ledger (${payments.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
      items(payments, key = { it.id }) { p ->
        Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
              Text("${p.method} • ${p.transactionRef} (${p.status})", fontWeight = FontWeight.Bold)
              Text("Gross: ${formatNpr(p.grossAmount)} | Comm: ${formatNpr(p.companyCommission)} | Driver: ${formatNpr(p.driverEarning)}", style = MaterialTheme.typography.bodyMedium)
              Text(formatTimestamp(p.timestamp), style = MaterialTheme.typography.labelSmall)
            }
            if (isSuperAdmin && p.status == PaymentStatus.PAID.name) {
              TextButton(onClick = { onRefundPayment(p) }) { Text("Refund", color = BrandCrimson) }
            }
          }
        }
      }

      item { Text("Expenses (${expenses.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
      items(expenses, key = { it.id }) { e ->
        Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
          Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
              Text("${e.title} (${e.category})", fontWeight = FontWeight.Bold)
              Text("By ${e.recordedBy} • ${e.notes}", style = MaterialTheme.typography.bodyMedium)
            }
            Text("-${formatNpr(e.amount)}", color = BrandCrimson, fontWeight = FontWeight.Bold)
          }
        }
      }

      item { Text("Commission Collection Receipts (${commissionRecords.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
      items(commissionRecords, key = { it.id }) { c ->
        Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
          Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
              Text("${c.driverName} • ${c.receiptNumber}", fontWeight = FontWeight.Bold)
              Text("Verified by ${c.verifiedByAdmin} • ${c.notes}", style = MaterialTheme.typography.bodyMedium)
            }
            Text("+${formatNpr(c.amountPaid)}", color = BrandEmerald, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
fun ReportsScreen(
  language: AppLanguage,
  users: List<UserEntity>,
  profiles: List<DriverProfileEntity>,
  rides: List<RideEntity>,
  accounting: AccountingSummary,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  val tabs = listOf("Ride Summary", "Driver Performance", "Customer Activity", "Financials")
  val driverMap = profiles.associateBy { it.userId }
  val drivers = users.filter { it.role == UserRole.DRIVER.name }
  val customers = users.filter { it.role == UserRole.CUSTOMER.name }

  Scaffold(
    topBar = { NagarTopBar("Reports & Analytics", "Barbardiya Operational Reports", onBack, language, onLanguageChange) },
  ) { pad ->
    Column(modifier = Modifier.fillMaxSize().padding(pad)) {
      ScrollableTabRow(selectedTabIndex = selectedTab) {
        tabs.forEachIndexed { idx, label ->
          Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(label) })
        }
      }
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        when (selectedTab) {
          0 -> {
            item {
              Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text("Ride Volume Breakdown", fontWeight = FontWeight.Bold)
                  Text("Total Rides: ${rides.size}")
                  Text("Completed: ${rides.count { it.status == RideStatus.COMPLETED.name }}")
                  Text("Cancelled: ${rides.count { it.status == RideStatus.CANCELLED.name }}")
                  Text("Bike Rides: ${rides.count { it.vehicleCategory == VehicleCategory.BIKE.name }}")
                  Text("Auto Rides: ${rides.count { it.vehicleCategory == VehicleCategory.AUTO.name }}")
                }
              }
            }
          }
          1 -> {
            items(drivers, key = { it.id }) { d ->
              val p = driverMap[d.id]
              Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                  Text("${d.fullName} (${p?.vehicleCategory ?: ""})", fontWeight = FontWeight.Bold)
                  Text("Trips: ${p?.completedRides ?: 0} • Rating: ★ ${d.ratingAvg} (${d.ratingCount})")
                  Text("Earned: ${formatNpr(p?.totalEarnings ?: 0.0)} • Commission Due: ${formatNpr(p?.commissionDue ?: 0.0)}", color = BrandEmerald)
                }
              }
            }
          }
          2 -> {
            items(customers, key = { it.id }) { c ->
              val cRides = rides.filter { it.customerId == c.id }
              val spent = cRides.filter { it.paymentStatus == PaymentStatus.PAID.name }.sumOf { it.finalFare }
              Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                  Text("${c.fullName} (Ward ${c.wardNumber})", fontWeight = FontWeight.Bold)
                  Text("Total Rides: ${cRides.size} • Total Spent: NPR $spent • Rating: ★ ${c.ratingAvg}")
                }
              }
            }
          }
          else -> {
            item {
              Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text("Revenue & Profit Summary", fontWeight = FontWeight.Bold)
                  Text("Daily Gross Income: ${formatNpr(accounting.dailyIncome)}")
                  Text("Weekly Gross Income: ${formatNpr(accounting.weeklyIncome)}")
                  Text("Monthly Gross Income: ${formatNpr(accounting.monthlyIncome)}")
                  Text("Yearly Gross Income: ${formatNpr(accounting.yearlyIncome)}")
                  Text("Total Commission Earned: ${formatNpr(accounting.companyCommission)}")
                  Text("Total Company Expenses: ${formatNpr(accounting.totalExpenses)}")
                  Text("Net Profit: ${formatNpr(accounting.netProfit)}", fontWeight = FontWeight.Bold, color = BrandEmerald)
                }
              }
            }
          }
        }
      }
    }
  }
}
