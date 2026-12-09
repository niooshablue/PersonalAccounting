package ir.niooshablue.personalaccounting

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun ScreenHeader(title: String, subtitle: String? = null, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        action?.invoke()
    }
}

@Composable
fun HomeScreen(state: DashboardState, transactions: List<Transaction>, cheques: List<Cheque>, modifier: Modifier = Modifier) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 24.dp, 20.dp, 112.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item { ScreenHeader("امروز چطور پیش می‌رود؟", "خلاصه مالی شخصی شما") }
        item { BalanceHero(state.net, state.confirmedIncome, state.confirmedExpense) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("چک‌های باز", state.openChequeAmount, Icons.Outlined.EventNote, WarningAmber, Modifier.weight(1f))
                MetricCard("تعداد چک", state.openChequeCount.toLong(), Icons.Outlined.PendingActions, AppTeal, Modifier.weight(1f), false)
            }
        }
        item { Text("آخرین تراکنش‌ها", style = MaterialTheme.typography.titleLarge) }
        if (transactions.isEmpty()) item { EmptyCard("هنوز تراکنشی ثبت نشده", Icons.Outlined.ReceiptLong) }
        else items(transactions.take(5), key = { it.id }) { TransactionRow(it) }
        item { Text("نزدیک‌ترین سررسیدها", style = MaterialTheme.typography.titleLarge) }
        val open = cheques.filter { it.status == ChequeStatus.PENDING }.take(3)
        if (open.isEmpty()) item { EmptyCard("چک بازی ندارید", Icons.Outlined.TaskAlt) }
        else items(open, key = { it.id }) { ChequeRow(it) }
    }
}

@Composable
private fun BalanceHero(balance: Long, income: Long, expense: Long) {
    Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text("خالص دارایی ثبت‌شده", color = Color.White.copy(.78f))
            Text("${balance.formatAmount()} تومان", color = Color.White, style = MaterialTheme.typography.displaySmall)
            HorizontalDivider(color = Color.White.copy(.16f))
            Row {
                HeroStat("دریافت", income, Icons.Outlined.SouthWest, Modifier.weight(1f))
                HeroStat("پرداخت", expense, Icons.Outlined.NorthEast, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HeroStat(label: String, amount: Long, icon: ImageVector, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(42.dp).background(Color.White.copy(.14f), CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Color.White) }
        Column { Text(label, color = Color.White.copy(.72f)); Text(amount.formatAmount(), color = Color.White, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
private fun MetricCard(title: String, amount: Long, icon: ImageVector, color: Color, modifier: Modifier, money: Boolean = true) {
    Card(modifier, shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(42.dp).background(color.copy(.12f), CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, tint = color) }
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(if (money) amount.formatAmount() else amount.toString().toPersianDigits(), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
fun TransactionsScreen(items: List<Transaction>, modifier: Modifier, onAdd: () -> Unit, onDelete: (Transaction) -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = items.filter { query.isBlank() || it.title.contains(query, true) || it.category.contains(query, true) || it.person.contains(query, true) }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 24.dp, 20.dp, 112.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { ScreenHeader("تراکنش‌ها", "${filtered.size.toString().toPersianDigits()} رکورد") { FilledIconButton(onClick = onAdd) { Icon(Icons.Outlined.Add, null) } } }
        item { SearchField(query, { query = it }, "جست‌وجوی عنوان، دسته یا شخص") }
        if (filtered.isEmpty()) item { EmptyCard("نتیجه‌ای پیدا نشد", Icons.Outlined.SearchOff) }
        else items(filtered, key = { it.id }) { tx ->
            var confirm by remember { mutableStateOf(false) }
            Box { TransactionRow(tx); IconButton({ confirm = true }, Modifier.align(Alignment.CenterStart).padding(6.dp)) { Icon(Icons.Outlined.DeleteOutline, "حذف", tint = MaterialTheme.colorScheme.error) } }
            if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("حذف تراکنش؟") }, text = { Text("این عملیات قابل بازگشت نیست.") }, confirmButton = { TextButton({ onDelete(tx); confirm = false }) { Text("حذف", color = MaterialTheme.colorScheme.error) } }, dismissButton = { TextButton({ confirm = false }) { Text("انصراف") } })
        }
    }
}

@Composable
fun ChequesScreen(items: List<Cheque>, modifier: Modifier, onAdd: () -> Unit, onSettle: (Cheque) -> Unit, onDelete: (Cheque) -> Unit) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 24.dp, 20.dp, 112.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { ScreenHeader("چک‌ها", "پیگیری سررسید و وضعیت") { FilledIconButton(onClick = onAdd) { Icon(Icons.Outlined.Add, null) } } }
        if (items.isEmpty()) item { EmptyCard("هنوز چکی ثبت نشده", Icons.Outlined.AccountBalanceWallet) }
        else items(items, key = { it.id }) { cheque ->
            Card(shape = RoundedCornerShape(20.dp)) {
                Column {
                    ChequeRow(cheque)
                    if (cheque.status == ChequeStatus.PENDING) {
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                        Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.End) {
                            TextButton({ onDelete(cheque) }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
                            Button({ onSettle(cheque) }) { Text(if (cheque.chequeType == ChequeType.RECEIVABLE) "ثبت وصول" else "ثبت پرداخت") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PeopleScreen(items: List<Person>, modifier: Modifier, onAdd: () -> Unit, onArchive: (Person) -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = items.filter { query.isBlank() || it.name.contains(query, true) || it.phone.contains(query) }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 24.dp, 20.dp, 112.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { ScreenHeader("اشخاص", "طرف‌حساب‌های شما") { FilledIconButton(onClick = onAdd) { Icon(Icons.Outlined.PersonAdd, null) } } }
        item { SearchField(query, { query = it }, "جست‌وجوی نام یا شماره تماس") }
        if (filtered.isEmpty()) item { EmptyCard("شخصی ثبت نشده", Icons.Outlined.People) }
        else items(filtered, key = { it.id }) { person ->
            ListCard(Icons.Outlined.Person, AppTeal, person.name, person.phone.ifBlank { "بدون شماره تماس" }) { IconButton({ onArchive(person) }) { Icon(Icons.Outlined.Archive, "بایگانی") } }
        }
    }
}

@Composable
fun MoreScreen(transactions: List<Transaction>, categories: List<Category>, modifier: Modifier, onAddCategory: () -> Unit, onRemoveCategory: (Category) -> Unit, onExport: () -> Unit, onBackup: () -> Unit, onRestore: () -> Unit) {
    val report = remember(transactions) { buildFinancialReport(transactions) }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 24.dp, 20.dp, 112.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { ScreenHeader("گزارش و ابزارها", "مدیریت داده‌های حسابداری") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ReportMetric("دریافت", report.income, IncomeGreen, Modifier.weight(1f))
                ReportMetric("پرداخت", report.expense, ExpenseRed, Modifier.weight(1f))
                ReportMetric("خالص", report.net, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }
        }
        item { Text("هزینه بر اساس دسته", style = MaterialTheme.typography.titleLarge) }
        if (report.expenseByCategory.isEmpty()) item { EmptyCard("برای گزارش، پرداختی ثبت کنید", Icons.Outlined.BarChart) }
        else items(report.expenseByCategory, key = { it.name }) { row ->
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row { Text(row.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Text("${row.amount.formatAmount()} تومان") }
                    LinearProgressIndicator(progress = { row.share }, Modifier.fillMaxWidth().height(7.dp), strokeCap = androidx.compose.ui.graphics.StrokeCap.Round)
                }
            }
        }
        item { Text("فایل‌ها و پشتیبان", style = MaterialTheme.typography.titleLarge) }
        item { ToolCard(Icons.Outlined.TableView, "خروجی اکسل", "فایل CSV فارسی سازگار با Excel", onExport) }
        item { ToolCard(Icons.Outlined.Backup, "ساخت نسخه پشتیبان", "ذخیره کامل تراکنش‌ها، چک‌ها، اشخاص و دسته‌ها", onBackup) }
        item { ToolCard(Icons.Outlined.Restore, "بازیابی پشتیبان", "پیش‌نمایش محتوا پیش از جایگزینی داده‌ها", onRestore) }
        item { ScreenHeader("دسته‌بندی‌ها", "مدیریت دسته‌های دریافت و پرداخت") { FilledIconButton(onClick = onAddCategory) { Icon(Icons.Outlined.Add, null) } } }
        items(categories, key = { it.id }) { category ->
            val color = if (category.type == TxType.INCOME) IncomeGreen else ExpenseRed
            ListCard(if (category.type == TxType.INCOME) Icons.Outlined.SouthWest else Icons.Outlined.NorthEast, color, category.name, if (category.type == TxType.INCOME) "دسته دریافت" else "دسته پرداخت") {
                IconButton({ onRemoveCategory(category) }) { Icon(Icons.Outlined.DeleteOutline, "بایگانی") }
            }
        }
    }
}

@Composable
private fun ReportMetric(title: String, amount: Long, color: Color, modifier: Modifier) {
    Card(modifier, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = color.copy(.10f))) {
        Column(Modifier.padding(12.dp)) { Text(title, color = color); Text(amount.formatAmount(), fontWeight = FontWeight.Bold, maxLines = 1) }
    }
}

@Composable
private fun ToolCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(48.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) }
            Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleMedium); Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
            Icon(Icons.Outlined.ChevronLeft, null)
        }
    }
}

@Composable
fun SearchField(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    OutlinedTextField(value, onValueChange, Modifier.fillMaxWidth(), placeholder = { Text(placeholder) }, leadingIcon = { Icon(Icons.Outlined.Search, null) }, singleLine = true, shape = RoundedCornerShape(18.dp))
}

@Composable
fun TransactionRow(tx: Transaction) {
    val income = tx.type == TxType.INCOME
    ListCard(if (income) Icons.Outlined.SouthWest else Icons.Outlined.NorthEast, if (income) IncomeGreen else ExpenseRed, tx.title, listOf(tx.category, tx.person, tx.date.jalaliLabel()).filter(String::isNotBlank).joinToString(" • ")) {
        Text((if (income) "+" else "−") + tx.amount.formatAmount(), color = if (income) IncomeGreen else ExpenseRed, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ChequeRow(cheque: Cheque) {
    ListCard(Icons.Outlined.EventNote, if (cheque.status == ChequeStatus.PENDING) WarningAmber else IncomeGreen, cheque.title, "سررسید ${cheque.dueDate.jalaliLabel()}${if (cheque.person.isNotBlank()) " • ${cheque.person}" else ""}") {
        Column(horizontalAlignment = Alignment.End) { Text(cheque.amount.formatAmount(), fontWeight = FontWeight.Bold); Text(if (cheque.status == ChequeStatus.PENDING) "در انتظار" else "تسویه‌شده", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
fun ListCard(icon: ImageVector, iconColor: Color, title: String, subtitle: String, trailing: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(46.dp).background(iconColor.copy(.12f), CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, tint = iconColor) }
            Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleMedium); Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1) }
            trailing()
        }
    }
}

@Composable
fun EmptyCard(text: String, icon: ImageVector) {
    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(.55f)) {
        Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, null, Modifier.size(38.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant); Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
