@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ir.niooshablue.personalaccounting

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AccountingApplication : Application()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AccountingApp() }
    }
}

enum class Page(val title: String) {
    HOME("خانه"), TRANSACTIONS("تراکنش"), CHEQUES("چک‌ها"), PEOPLE("اشخاص"), REPORT("گزارش")
}

private val Brand = Color(0xFF006B5F)
private val IncomeColor = Color(0xFF176B45)
private val ExpenseColor = Color(0xFFB3261E)
private val LightColors = lightColorScheme(
    primary = Brand,
    background = Color(0xFFF7F8FA),
    surface = Color.White,
    onSurface = Color(0xFF17212B),
    error = ExpenseColor
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFF75D8C6),
    background = Color(0xFF111816),
    surface = Color(0xFF18211F),
    onSurface = Color(0xFFE7EFEC),
    error = Color(0xFFFFB4AB)
)
private val numberFormat = NumberFormat.getNumberInstance(Locale("fa", "IR"))

private fun Long.money(): String = "${numberFormat.format(this)} تومان"
private fun Long.dateText(): String = SimpleDateFormat("yyyy/MM/dd", Locale("fa", "IR")).format(Date(this))
private fun String.amountValue(): Long = map { char ->
    when (char) {
        in '۰'..'۹' -> ('0'.code + char.code - '۰'.code).toChar()
        in '٠'..'٩' -> ('0'.code + char.code - '٠'.code).toChar()
        else -> char
    }
}.joinToString("").filter(Char::isDigit).toLongOrNull() ?: 0L
private fun TxType.fa(): String = if (this == TxType.INCOME) "دریافت" else "پرداخت"
private fun ChequeStatus.fa(): String = when (this) {
    ChequeStatus.PENDING -> "در انتظار"
    ChequeStatus.CLEARED -> "وصول‌شده"
    ChequeStatus.PAID -> "پرداخت‌شده"
    ChequeStatus.BOUNCED -> "برگشتی"
    ChequeStatus.CANCELLED -> "لغوشده"
}

@Composable
fun AccountingApp(vm: AccountingViewModel = viewModel()) {
    var page by remember { mutableStateOf(Page.HOME) }
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Scaffold(
                bottomBar = {
                    NavigationBar {
                        val destinations = listOf(
                            Page.HOME to Icons.Default.Home,
                            Page.TRANSACTIONS to Icons.Default.ReceiptLong,
                            Page.CHEQUES to Icons.Default.AccountBalanceWallet,
                            Page.PEOPLE to Icons.Default.People,
                            Page.REPORT to Icons.Default.BarChart
                        )
                        destinations.forEach { (destination, icon) ->
                            NavigationBarItem(
                                selected = page == destination,
                                onClick = { page = destination },
                                icon = { Icon(icon, contentDescription = destination.title) },
                                label = { Text(destination.title, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            ) { padding ->
                Box(Modifier.padding(padding).fillMaxSize()) {
                    when (page) {
                        Page.HOME -> HomeScreen(vm) { page = it }
                        Page.TRANSACTIONS -> TransactionsScreen(vm)
                        Page.CHEQUES -> ChequesScreen(vm)
                        Page.PEOPLE -> PeopleScreen(vm)
                        Page.REPORT -> ReportScreen(vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(title: String, subtitle: String, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
        }
        action?.invoke()
    }
}

@Composable
private fun CardBox(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) { Column(Modifier.padding(16.dp), content = content) }
}

@Composable
private fun EmptyState(text: String) {
    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
    }
}

@Composable
private fun HomeScreen(vm: AccountingViewModel, go: (Page) -> Unit) {
    val state by vm.dashboard.collectAsState()
    val transactions by vm.transactions.collectAsState()
    val cheques by vm.cheques.collectAsState()
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Header("حسابداری شخصی", "اطلاعات فقط روی دستگاه شماست") }
        item {
            CardBox {
                Text("خالص قطعی", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                Text(state.net.money(), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCard("دریافت قطعی", state.confirmedIncome, IncomeColor, Modifier.weight(1f))
                MetricCard("پرداخت قطعی", state.confirmedExpense, ExpenseColor, Modifier.weight(1f))
            }
        }
        item {
            CardBox {
                Text("چک‌های باز: ${state.openChequeCount}", fontWeight = FontWeight.Bold)
                Text(state.openChequeAmount.money())
                Text("چک باز در جمع قطعی محاسبه نمی‌شود", fontSize = 12.sp)
            }
        }
        item {
            Button(onClick = { go(Page.TRANSACTIONS) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text(" ثبت تراکنش")
            }
        }
        item { Text("تراکنش‌های اخیر", fontWeight = FontWeight.Bold) }
        if (transactions.isEmpty()) item { EmptyState("هنوز تراکنشی ثبت نشده است") }
        else items(transactions.take(5), key = { it.id }) { TransactionRow(it) }
        item { Text("نزدیک‌ترین چک‌های باز", fontWeight = FontWeight.Bold) }
        items(cheques.filter { it.status == ChequeStatus.PENDING }.take(3), key = { it.id }) {
            Text("${it.title} • ${it.dueDate.dateText()} • ${it.amount.money()}")
        }
    }
}

@Composable
private fun MetricCard(title: String, value: Long, color: Color, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(14.dp)) {
            Text(title, fontSize = 12.sp)
            Text(value.money(), fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun TransactionRow(transaction: Transaction, onClick: (() -> Unit)? = null) {
    ListItem(
        modifier = Modifier.clickable(enabled = onClick != null) { onClick?.invoke() },
        headlineContent = { Text(transaction.title) },
        supportingContent = { Text("${transaction.type.fa()} • ${transaction.category.ifBlank { "بدون دسته" }} • ${transaction.date.dateText()}") },
        trailingContent = {
            Text(
                transaction.amount.money(),
                color = if (transaction.type == TxType.INCOME) IncomeColor else MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold
            )
        }
    )
}

@Composable
private fun TransactionsScreen(vm: AccountingViewModel) {
    val all by vm.transactions.collectAsState()
    var query by remember { mutableStateOf("") }
    var type by remember { mutableStateOf<TxType?>(null) }
    var editing by remember { mutableStateOf<Transaction?>(null) }
    var adding by remember { mutableStateOf(false) }
    val filtered = all.filter { transaction ->
        (type == null || transaction.type == type) &&
            (query.isBlank() || listOf(transaction.title, transaction.note, transaction.category, transaction.person).any { it.contains(query, true) })
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Header("تراکنش‌ها", "برای ویرایش روی ردیف بزنید") { IconButton(onClick = { adding = true }) { Icon(Icons.Default.Add, "ثبت تراکنش") } } }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("جست‌وجوی عنوان، یادداشت، دسته یا شخص") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = type == null, onClick = { type = null }, label = { Text("همه") })
                FilterChip(selected = type == TxType.INCOME, onClick = { type = TxType.INCOME }, label = { Text("دریافت") })
                FilterChip(selected = type == TxType.EXPENSE, onClick = { type = TxType.EXPENSE }, label = { Text("پرداخت") })
            }
        }
        if (filtered.isEmpty()) item { EmptyState("نتیجه‌ای پیدا نشد") }
        else items(filtered, key = { it.id }) { transaction -> TransactionRow(transaction) { editing = transaction } }
    }
    if (adding) TransactionDialog(null, { adding = false }, { vm.addTransaction(it); adding = false })
    editing?.let { old ->
        TransactionDialog(old, { editing = null }, { vm.updateTransaction(it); editing = null }) {
            vm.deleteTransaction(old)
            editing = null
        }
    }
}

@Composable
private fun TransactionDialog(
    old: Transaction?,
    close: () -> Unit,
    save: (Transaction) -> Unit,
    delete: (() -> Unit)? = null
) {
    var title by remember { mutableStateOf(old?.title ?: "") }
    var amount by remember { mutableStateOf(old?.amount?.toString() ?: "") }
    var note by remember { mutableStateOf(old?.note ?: "") }
    var category by remember { mutableStateOf(old?.category ?: "") }
    var person by remember { mutableStateOf(old?.person ?: "") }
    var type by remember { mutableStateOf(old?.type ?: TxType.EXPENSE) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (old == null) "تراکنش جدید" else "ویرایش تراکنش") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row {
                    FilterChip(selected = type == TxType.INCOME, onClick = { type = TxType.INCOME }, label = { Text("دریافت") })
                    Spacer(Modifier.width(8.dp))
                    FilterChip(selected = type == TxType.EXPENSE, onClick = { type = TxType.EXPENSE }, label = { Text("پرداخت") })
                }
                OutlinedTextField(amount, { amount = it }, label = { Text("مبلغ (تومان)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(title, { title = it }, label = { Text("عنوان") })
                OutlinedTextField(category, { category = it }, label = { Text("دسته") })
                OutlinedTextField(person, { person = it }, label = { Text("شخص، اختیاری") })
                OutlinedTextField(note, { note = it }, label = { Text("یادداشت، اختیاری") })
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val base = old ?: Transaction(title = "", amount = 0, type = type)
                    save(base.copy(title = title.trim(), amount = amount.amountValue(), type = type, category = category.trim(), person = person.trim(), note = note.trim()))
                },
                enabled = title.isNotBlank() && amount.amountValue() > 0
            ) { Text("ذخیره") }
        },
        dismissButton = {
            Row {
                delete?.let { action -> TextButton(onClick = action) { Text("حذف", color = MaterialTheme.colorScheme.error) } }
                TextButton(onClick = close) { Text("انصراف") }
            }
        }
    )
}

@Composable
private fun ChequesScreen(vm: AccountingViewModel) {
    val all by vm.cheques.collectAsState()
    var add by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf<ChequeStatus?>(ChequeStatus.PENDING) }
    val filtered = all.filter { filter == null || it.status == filter }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Header("چک‌ها", "تسویه فقط یک‌بار تراکنش قطعی می‌سازد") { IconButton(onClick = { add = true }) { Icon(Icons.Default.Add, "ثبت چک") } } }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = filter == ChequeStatus.PENDING, onClick = { filter = ChequeStatus.PENDING }, label = { Text("باز") })
                FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("همه") })
            }
        }
        if (filtered.isEmpty()) item { EmptyState("چکی در این وضعیت وجود ندارد") }
        else items(filtered, key = { it.id }) { cheque ->
            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(cheque.title, fontWeight = FontWeight.Bold)
                        Text("${if (cheque.chequeType == ChequeType.RECEIVABLE) "دریافتی" else "پرداختی"} • ${cheque.status.fa()}")
                        Text("سررسید ${cheque.dueDate.dateText()} • ${cheque.amount.money()}")
                    }
                    if (cheque.status == ChequeStatus.PENDING) IconButton(onClick = { vm.settleCheque(cheque) }) { Icon(Icons.Default.CheckCircle, "ثبت تسویه", tint = IncomeColor) }
                    IconButton(onClick = { vm.deleteCheque(cheque) }) { Icon(Icons.Default.DeleteOutline, "حذف چک") }
                }
            }
        }
    }
    if (add) ChequeDialog({ add = false }) { vm.addCheque(it); add = false }
}

@Composable
private fun ChequeDialog(close: () -> Unit, save: (Cheque) -> Unit) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var days by remember { mutableStateOf("30") }
    var bank by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(ChequeType.RECEIVABLE) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("چک جدید") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row {
                    FilterChip(selected = type == ChequeType.RECEIVABLE, onClick = { type = ChequeType.RECEIVABLE }, label = { Text("دریافتی") })
                    Spacer(Modifier.width(8.dp))
                    FilterChip(selected = type == ChequeType.PAYABLE, onClick = { type = ChequeType.PAYABLE }, label = { Text("پرداختی") })
                }
                OutlinedTextField(title, { title = it }, label = { Text("عنوان") })
                OutlinedTextField(amount, { amount = it }, label = { Text("مبلغ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(days, { days = it }, label = { Text("چند روز تا سررسید") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(bank, { bank = it }, label = { Text("بانک، اختیاری") })
                OutlinedTextField(number, { number = it }, label = { Text("شماره چک، اختیاری") })
            }
        },
        confirmButton = {
            Button(
                onClick = { save(Cheque(title = title.trim(), amount = amount.amountValue(), dueDate = System.currentTimeMillis() + days.amountValue() * 86_400_000L, bank = bank.trim(), number = number.trim(), chequeType = type)) },
                enabled = title.isNotBlank() && amount.amountValue() > 0
            ) { Text("ثبت") }
        },
        dismissButton = { TextButton(onClick = close) { Text("انصراف") } }
    )
}

@Composable
private fun PeopleScreen(vm: AccountingViewModel) {
    val people by vm.people.collectAsState()
    val categories by vm.categories.collectAsState()
    var addPerson by remember { mutableStateOf(false) }
    var addCategory by remember { mutableStateOf(false) }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Header("اشخاص و دسته‌ها", "مدیریت اطلاعات پایه") }
        item {
            Row {
                Button(onClick = { addPerson = true }, modifier = Modifier.weight(1f)) { Text("شخص جدید") }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = { addCategory = true }, modifier = Modifier.weight(1f)) { Text("دسته جدید") }
            }
        }
        item { Text("اشخاص", fontWeight = FontWeight.Bold) }
        if (people.isEmpty()) item { EmptyState("شخصی ثبت نشده") }
        else items(people, key = { it.id }) { person ->
            ListItem(
                headlineContent = { Text(person.name) },
                supportingContent = { Text(person.phone) },
                trailingContent = { IconButton(onClick = { vm.archivePerson(person) }) { Icon(Icons.Default.Archive, "بایگانی") } }
            )
        }
        item { Text("دسته‌ها", fontWeight = FontWeight.Bold) }
        items(categories, key = { it.id }) { category ->
            ListItem(
                headlineContent = { Text(category.name) },
                supportingContent = { Text(category.type.fa()) },
                trailingContent = { IconButton(onClick = { vm.removeCategory(category) }) { Icon(Icons.Default.Archive, "بایگانی") } }
            )
        }
    }
    if (addPerson) PersonDialog({ addPerson = false }) { vm.addPerson(it); addPerson = false }
    if (addCategory) CategoryDialog({ addCategory = false }) { vm.addCategory(it); addCategory = false }
}

@Composable
private fun PersonDialog(close: () -> Unit, save: (Person) -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("شخص جدید") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("نام") })
                OutlinedTextField(phone, { phone = it }, label = { Text("تلفن") })
                OutlinedTextField(note, { note = it }, label = { Text("یادداشت") })
            }
        },
        confirmButton = { Button(onClick = { save(Person(name = name.trim(), phone = phone.trim(), note = note.trim())) }, enabled = name.isNotBlank()) { Text("ذخیره") } },
        dismissButton = { TextButton(onClick = close) { Text("انصراف") } }
    )
}

@Composable
private fun CategoryDialog(close: () -> Unit, save: (Category) -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TxType.EXPENSE) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("دسته جدید") },
        text = {
            Column {
                Row {
                    FilterChip(selected = type == TxType.INCOME, onClick = { type = TxType.INCOME }, label = { Text("دریافت") })
                    Spacer(Modifier.width(8.dp))
                    FilterChip(selected = type == TxType.EXPENSE, onClick = { type = TxType.EXPENSE }, label = { Text("پرداخت") })
                }
                OutlinedTextField(name, { name = it }, label = { Text("نام دسته") })
            }
        },
        confirmButton = { Button(onClick = { save(Category(name = name.trim(), type = type)) }, enabled = name.isNotBlank()) { Text("ذخیره") } },
        dismissButton = { TextButton(onClick = close) { Text("انصراف") } }
    )
}

@Composable
private fun ReportScreen(vm: AccountingViewModel) {
    val transactions by vm.transactions.collectAsState()
    val cheques by vm.cheques.collectAsState()
    val context = LocalContext.current
    var preview by remember { mutableStateOf<BackupData?>(null) }
    val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { context.contentResolver.openOutputStream(it)?.bufferedWriter()?.use { writer -> writer.write(BackupCodec.encode(vm.backupSnapshot())) } }
    }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let {
            context.contentResolver.openOutputStream(it)?.use { output ->
                output.write("\uFEFFعنوان,نوع,مبلغ,تاریخ,دسته,شخص,یادداشت\n".toByteArray())
                transactions.forEach { transaction ->
                    val fields = listOf(transaction.title, transaction.type.fa(), transaction.amount, transaction.date.dateText(), transaction.category, transaction.person, transaction.note)
                    val line = fields.joinToString(",") { field -> "\"${field.toString().replace("\"", "\"\"")}\"" } + "\n"
                    output.write(line.toByteArray())
                }
            }
        }
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            runCatching { context.contentResolver.openInputStream(it)!!.bufferedReader().use { reader -> BackupCodec.decode(reader.readText()) } }
                .onSuccess { data -> preview = data }
        }
    }
    val income = transactions.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val expense = transactions.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    val groups = transactions.filter { it.type == TxType.EXPENSE }
        .groupBy { it.category.ifBlank { "بدون دسته" } }
        .mapValues { entry -> entry.value.sumOf { it.amount } }
        .toList().sortedByDescending { it.second }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Header("گزارش و داده‌ها", "خروجی CSV با پشتیبان کامل متفاوت است") }
        item {
            CardBox {
                Text("دریافت ${income.money()}")
                Text("پرداخت ${expense.money()}")
                Text("خالص ${(income - expense).money()}", fontWeight = FontWeight.Bold)
                Text("چک باز ${cheques.count { it.status == ChequeStatus.PENDING }} مورد")
            }
        }
        item { Text("هزینه بر اساس دسته", fontWeight = FontWeight.Bold) }
        items(groups) { (name, value) -> ListItem(headlineContent = { Text(name) }, trailingContent = { Text(value.money()) }) }
        item { Button(onClick = { exportCsv.launch("transactions-${System.currentTimeMillis()}.csv") }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.TableView, null); Text(" خروجی CSV") } }
        item { OutlinedButton(onClick = { exportBackup.launch("accounting-backup-${System.currentTimeMillis()}.json") }, modifier = Modifier.fillMaxWidth()) { Text("ساخت پشتیبان کامل") } }
        item { OutlinedButton(onClick = { importBackup.launch(arrayOf("application/json", "text/plain")) }, modifier = Modifier.fillMaxWidth()) { Text("بازیابی از فایل") } }
    }
    preview?.let { backup ->
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text("پیش‌نمایش بازیابی") },
            text = { Text("${backup.transactions.size} تراکنش، ${backup.cheques.size} چک، ${backup.people.size} شخص و ${backup.categories.size} دسته. داده فعلی جایگزین می‌شود.") },
            confirmButton = { Button(onClick = { vm.restore(backup); preview = null }) { Text("تأیید بازیابی") } },
            dismissButton = { TextButton(onClick = { preview = null }) { Text("لغو") } }
        )
    }
}
