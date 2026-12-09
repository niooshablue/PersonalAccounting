@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ir.niooshablue.personalaccounting

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

class AccountingApplication : Application()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: AccountingViewModel = viewModel()
            PersonalAccountingTheme(darkTheme = false) { AccountingApp(vm) }
        }
    }
}

private enum class Destination(val title: String, val icon: ImageVector) {
    HOME("خانه", Icons.Outlined.Home),
    TRANSACTIONS("تراکنش‌ها", Icons.Outlined.ReceiptLong),
    CHEQUES("چک‌ها", Icons.Outlined.AccountBalanceWallet),
    PEOPLE("اشخاص", Icons.Outlined.People),
    MORE("بیشتر", Icons.Outlined.GridView)
}

private enum class Sheet { TRANSACTION, CHEQUE, PERSON, CATEGORY }

@Composable
private fun AccountingApp(vm: AccountingViewModel) {
    val transactions by vm.transactions.collectAsState()
    val cheques by vm.cheques.collectAsState()
    val people by vm.people.collectAsState()
    val categories by vm.categories.collectAsState()
    val dashboard by vm.dashboard.collectAsState()
    var destination by remember { mutableStateOf(Destination.HOME) }
    var sheet by remember { mutableStateOf<Sheet?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                    Destination.entries.forEach { item ->
                        NavigationBarItem(
                            selected = destination == item,
                            onClick = { destination = item },
                            icon = { Icon(item.icon, item.title) },
                            label = { Text(item.title) },
                            colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer)
                        )
                    }
                }
            },
            floatingActionButton = {
                if (destination == Destination.HOME || destination == Destination.TRANSACTIONS) {
                    ExtendedFloatingActionButton(
                        onClick = { sheet = Sheet.TRANSACTION },
                        icon = { Icon(Icons.Outlined.Add, null) },
                        text = { Text("تراکنش جدید") },
                        shape = RoundedCornerShape(18.dp)
                    )
                }
            }
        ) { padding ->
            AnimatedContent(destination, label = "destination") { current ->
                when (current) {
                    Destination.HOME -> HomeScreen(dashboard, transactions, cheques, Modifier.padding(padding))
                    Destination.TRANSACTIONS -> TransactionsScreen(transactions, Modifier.padding(padding), { sheet = Sheet.TRANSACTION }, vm::deleteTransaction)
                    Destination.CHEQUES -> ChequesScreen(cheques, Modifier.padding(padding), { sheet = Sheet.CHEQUE }, vm::settleCheque, vm::deleteCheque)
                    Destination.PEOPLE -> PeopleScreen(people, Modifier.padding(padding), { sheet = Sheet.PERSON }, vm::archivePerson)
                    Destination.MORE -> MoreScreen(categories, Modifier.padding(padding), { sheet = Sheet.CATEGORY }, vm::removeCategory)
                }
            }
        }

        when (sheet) {
            Sheet.TRANSACTION -> TransactionSheet(categories, people, { sheet = null }) { vm.addTransaction(it); sheet = null }
            Sheet.CHEQUE -> ChequeSheet(people, { sheet = null }) { vm.addCheque(it); sheet = null }
            Sheet.PERSON -> PersonSheet({ sheet = null }) { vm.addPerson(it); sheet = null }
            Sheet.CATEGORY -> CategorySheet({ sheet = null }) { vm.addCategory(it); sheet = null }
            null -> Unit
        }
    }
}

@Composable
private fun ScreenHeader(title: String, subtitle: String? = null, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        action?.invoke()
    }
}

@Composable
private fun HomeScreen(state: DashboardState, transactions: List<Transaction>, cheques: List<Cheque>, modifier: Modifier = Modifier) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 24.dp, 20.dp, 112.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item { ScreenHeader("امروز چطور پیش می‌رود؟", "خلاصه مالی شخصی شما") }
        item { BalanceHero(state.net, state.confirmedIncome, state.confirmedExpense) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("چک‌های باز", state.openChequeAmount, Icons.Outlined.EventNote, WarningAmber, Modifier.weight(1f))
                MetricCard("تعداد چک", state.openChequeCount.toLong(), Icons.Outlined.PendingActions, AppTeal, Modifier.weight(1f), false)
            }
        }
        item { SectionTitle("آخرین تراکنش‌ها") }
        if (transactions.isEmpty()) item { EmptyCard("هنوز تراکنشی ثبت نشده", Icons.Outlined.ReceiptLong) }
        else items(transactions.take(5), key = { it.id }) { TransactionRow(it) }
        item { SectionTitle("نزدیک‌ترین سررسیدها") }
        val open = cheques.filter { it.status == ChequeStatus.PENDING }.take(3)
        if (open.isEmpty()) item { EmptyCard("چک بازی ندارید", Icons.Outlined.TaskAlt) }
        else items(open, key = { it.id }) { ChequeRow(it) }
    }
}

@Composable
private fun BalanceHero(balance: Long, income: Long, expense: Long) {
    Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text("خالص دارایی ثبت‌شده", color = Color.White.copy(.78f), style = MaterialTheme.typography.bodyMedium)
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
        Column { Text(label, color = Color.White.copy(.72f), style = MaterialTheme.typography.bodyMedium); Text(amount.formatAmount(), color = Color.White, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
private fun MetricCard(title: String, amount: Long, icon: ImageVector, color: Color, modifier: Modifier, money: Boolean = true) {
    Card(modifier, shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(42.dp).background(color.copy(.12f), CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, tint = color) }
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Text(if (money) amount.formatAmount() else amount.toString().toPersianDigits(), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun TransactionsScreen(items: List<Transaction>, modifier: Modifier, onAdd: () -> Unit, onDelete: (Transaction) -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = items.filter { query.isBlank() || it.title.contains(query, true) || it.category.contains(query, true) || it.person.contains(query, true) }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 24.dp, 20.dp, 112.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { ScreenHeader("تراکنش‌ها", "${filtered.size.toString().toPersianDigits()} رکورد") { FilledIconButton(onAdd) { Icon(Icons.Outlined.Add, null) } } }
        item { SearchField(query, { query = it }, "جست‌وجوی عنوان، دسته یا شخص") }
        if (filtered.isEmpty()) item { EmptyCard("نتیجه‌ای پیدا نشد", Icons.Outlined.SearchOff) }
        else items(filtered, key = { it.id }) { tx -> SwipeToDismissRow(onDelete = { onDelete(tx) }) { TransactionRow(tx) } }
    }
}

@Composable
private fun ChequesScreen(items: List<Cheque>, modifier: Modifier, onAdd: () -> Unit, onSettle: (Cheque) -> Unit, onDelete: (Cheque) -> Unit) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 24.dp, 20.dp, 112.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { ScreenHeader("چک‌ها", "پیگیری سررسید و وضعیت") { FilledIconButton(onAdd) { Icon(Icons.Outlined.Add, null) } } }
        if (items.isEmpty()) item { EmptyCard("هنوز چکی ثبت نشده", Icons.Outlined.AccountBalanceWallet) }
        else items(items, key = { it.id }) { cheque ->
            Card(shape = RoundedCornerShape(20.dp)) {
                Column {
                    ChequeRow(cheque)
                    if (cheque.status == ChequeStatus.PENDING) {
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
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
private fun PeopleScreen(items: List<Person>, modifier: Modifier, onAdd: () -> Unit, onArchive: (Person) -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = items.filter { query.isBlank() || it.name.contains(query, true) || it.phone.contains(query) }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 24.dp, 20.dp, 112.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { ScreenHeader("اشخاص", "طرف‌حساب‌های شما") { FilledIconButton(onAdd) { Icon(Icons.Outlined.PersonAdd, null) } } }
        item { SearchField(query, { query = it }, "جست‌وجوی نام یا شماره تماس") }
        if (filtered.isEmpty()) item { EmptyCard("شخصی ثبت نشده", Icons.Outlined.People) }
        else items(filtered, key = { it.id }) { person ->
            ListCard(icon = Icons.Outlined.Person, iconColor = AppTeal, title = person.name, subtitle = person.phone.ifBlank { "بدون شماره تماس" }, trailing = {
                IconButton({ onArchive(person) }) { Icon(Icons.Outlined.Archive, "بایگانی") }
            })
        }
    }
}

@Composable
private fun MoreScreen(items: List<Category>, modifier: Modifier, onAdd: () -> Unit, onRemove: (Category) -> Unit) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 24.dp, 20.dp, 112.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { ScreenHeader("دسته‌بندی‌ها", "مدیریت درآمد و هزینه") { FilledIconButton(onAdd) { Icon(Icons.Outlined.Add, null) } } }
        items(items, key = { it.id }) { category ->
            val color = if (category.type == TxType.INCOME) IncomeGreen else ExpenseRed
            ListCard(icon = if (category.type == TxType.INCOME) Icons.Outlined.SouthWest else Icons.Outlined.NorthEast, iconColor = color, title = category.name, subtitle = if (category.type == TxType.INCOME) "دسته دریافت" else "دسته پرداخت", trailing = {
                IconButton({ onRemove(category) }) { Icon(Icons.Outlined.DeleteOutline, "حذف") }
            })
        }
    }
}

@Composable
private fun SectionTitle(text: String) { Text(text, style = MaterialTheme.typography.titleLarge) }

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    OutlinedTextField(value, onValueChange, Modifier.fillMaxWidth(), placeholder = { Text(placeholder) }, leadingIcon = { Icon(Icons.Outlined.Search, null) }, singleLine = true, shape = RoundedCornerShape(18.dp))
}

@Composable
private fun TransactionRow(tx: Transaction) {
    val income = tx.type == TxType.INCOME
    ListCard(
        icon = if (income) Icons.Outlined.SouthWest else Icons.Outlined.NorthEast,
        iconColor = if (income) IncomeGreen else ExpenseRed,
        title = tx.title,
        subtitle = listOf(tx.category, tx.person, tx.date.jalaliLabel()).filter(String::isNotBlank).joinToString(" • "),
        trailing = { Text((if (income) "+" else "−") + tx.amount.formatAmount(), color = if (income) IncomeGreen else ExpenseRed, fontWeight = FontWeight.Bold) }
    )
}

@Composable
private fun ChequeRow(cheque: Cheque) {
    ListCard(
        icon = Icons.Outlined.EventNote,
        iconColor = if (cheque.status == ChequeStatus.PENDING) WarningAmber else IncomeGreen,
        title = cheque.title,
        subtitle = "سررسید ${cheque.dueDate.jalaliLabel()}${if (cheque.person.isNotBlank()) " • ${cheque.person}" else ""}",
        trailing = { Column(horizontalAlignment = Alignment.End) { Text(cheque.amount.formatAmount(), fontWeight = FontWeight.Bold); Text(if (cheque.status == ChequeStatus.PENDING) "در انتظار" else "تسویه‌شده", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) } }
    )
}

@Composable
private fun ListCard(icon: ImageVector, iconColor: Color, title: String, subtitle: String, trailing: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(46.dp).background(iconColor.copy(.12f), CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, tint = iconColor) }
            Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleMedium); Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1) }
            trailing()
        }
    }
}

@Composable
private fun EmptyCard(text: String, icon: ImageVector) {
    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(.55f)) {
        Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, null, Modifier.size(38.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SwipeToDismissRow(onDelete: () -> Unit, content: @Composable () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Box {
        content()
        IconButton({ confirm = true }, Modifier.align(Alignment.CenterStart).padding(6.dp)) { Icon(Icons.Outlined.DeleteOutline, "حذف", tint = MaterialTheme.colorScheme.error) }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("حذف تراکنش؟") }, text = { Text("این عملیات قابل بازگشت نیست.") }, confirmButton = { TextButton({ onDelete(); confirm = false }) { Text("حذف", color = MaterialTheme.colorScheme.error) } }, dismissButton = { TextButton({ confirm = false }) { Text("انصراف") } })
}

@Composable
private fun SheetScaffold(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), dragHandle = { BottomSheetDefaults.DragHandle() }) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            content()
        }
    }
}

@Composable
private fun TransactionSheet(categories: List<Category>, people: List<Person>, onDismiss: () -> Unit, onSave: (Transaction) -> Unit) {
    var type by remember { mutableStateOf(TxType.EXPENSE) }
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<Category?>(null) }
    var person by remember { mutableStateOf<Person?>(null) }
    var date by remember { mutableStateOf(JalaliCalendar.fromMillis(System.currentTimeMillis())) }
    var note by remember { mutableStateOf("") }
    var picker by remember { mutableStateOf<String?>(null) }

    SheetScaffold("ثبت تراکنش جدید", onDismiss) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(type == TxType.EXPENSE, { type = TxType.EXPENSE; category = null }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("پرداخت") }
            SegmentedButton(type == TxType.INCOME, { type = TxType.INCOME; category = null }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("دریافت") }
        }
        AmountField(amount) { amount = it.formatAmountInput() }
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("عنوان") }, singleLine = true, shape = RoundedCornerShape(16.dp))
        SelectField("دسته", category?.name ?: "انتخاب دسته", Icons.Outlined.Category) { picker = "category" }
        SelectField("شخص", person?.name ?: "اختیاری", Icons.Outlined.Person) { picker = "person" }
        SelectField("تاریخ", date.label(), Icons.Outlined.CalendarMonth) { picker = "date" }
        OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("یادداشت اختیاری") }, minLines = 2, shape = RoundedCornerShape(16.dp))
        Button(
            onClick = { onSave(Transaction(title = title.trim(), amount = amount.amountValue(), type = type, category = category?.name.orEmpty(), categoryId = category?.id, person = person?.name.orEmpty(), personId = person?.id, date = JalaliCalendar.toMillis(date), note = note.trim())) },
            enabled = title.isNotBlank() && amount.amountValue() > 0 && category != null,
            modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)
        ) { Text("ثبت تراکنش") }
    }

    if (picker == "category") SearchPickerSheet("انتخاب دسته", categories.filter { it.type == type }, { it.name }, { category = it; picker = null }, { picker = null })
    if (picker == "person") SearchPickerSheet("انتخاب شخص", people, { it.name }, { person = it; picker = null }, { picker = null }, allowNone = true) { person = null; picker = null }
    if (picker == "date") PersianDateSheet(date, { date = it; picker = null }, { picker = null })
}

@Composable
private fun ChequeSheet(people: List<Person>, onDismiss: () -> Unit, onSave: (Cheque) -> Unit) {
    var type by remember { mutableStateOf(ChequeType.RECEIVABLE) }
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var bank by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }
    var person by remember { mutableStateOf<Person?>(null) }
    var date by remember { mutableStateOf(JalaliCalendar.fromMillis(System.currentTimeMillis())) }
    var picker by remember { mutableStateOf<String?>(null) }
    SheetScaffold("ثبت چک مدت‌دار", onDismiss) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(type == ChequeType.PAYABLE, { type = ChequeType.PAYABLE }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("پرداختی") }
            SegmentedButton(type == ChequeType.RECEIVABLE, { type = ChequeType.RECEIVABLE }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("دریافتی") }
        }
        AmountField(amount) { amount = it.formatAmountInput() }
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("عنوان چک") }, singleLine = true, shape = RoundedCornerShape(16.dp))
        SelectField("شخص", person?.name ?: "اختیاری", Icons.Outlined.Person) { picker = "person" }
        SelectField("تاریخ سررسید", date.label(), Icons.Outlined.Event) { picker = "date" }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(bank, { bank = it }, Modifier.weight(1f), label = { Text("بانک") }, singleLine = true, shape = RoundedCornerShape(16.dp))
            OutlinedTextField(number, { number = it }, Modifier.weight(1f), label = { Text("شماره چک") }, singleLine = true, shape = RoundedCornerShape(16.dp))
        }
        Button({ onSave(Cheque(title = title.trim(), amount = amount.amountValue(), dueDate = JalaliCalendar.toMillis(date), bank = bank.trim(), number = number.trim(), person = person?.name.orEmpty(), personId = person?.id, chequeType = type)) }, enabled = title.isNotBlank() && amount.amountValue() > 0, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)) { Text("ثبت چک") }
    }
    if (picker == "person") SearchPickerSheet("انتخاب شخص", people, { it.name }, { person = it; picker = null }, { picker = null }, allowNone = true) { person = null; picker = null }
    if (picker == "date") PersianDateSheet(date, { date = it; picker = null }, { picker = null })
}

@Composable
private fun PersonSheet(onDismiss: () -> Unit, onSave: (Person) -> Unit) {
    var name by remember { mutableStateOf("") }; var phone by remember { mutableStateOf("") }; var note by remember { mutableStateOf("") }
    SheetScaffold("شخص جدید", onDismiss) {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("نام و نام خانوادگی") }, singleLine = true, shape = RoundedCornerShape(16.dp))
        OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), label = { Text("شماره تماس") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), shape = RoundedCornerShape(16.dp))
        OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("یادداشت") }, minLines = 2, shape = RoundedCornerShape(16.dp))
        Button({ onSave(Person(name = name.trim(), phone = phone.trim(), note = note.trim())) }, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)) { Text("ذخیره شخص") }
    }
}

@Composable
private fun CategorySheet(onDismiss: () -> Unit, onSave: (Category) -> Unit) {
    var name by remember { mutableStateOf("") }; var type by remember { mutableStateOf(TxType.EXPENSE) }
    SheetScaffold("دسته جدید", onDismiss) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(type == TxType.EXPENSE, { type = TxType.EXPENSE }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("پرداخت") }
            SegmentedButton(type == TxType.INCOME, { type = TxType.INCOME }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("دریافت") }
        }
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("نام دسته") }, singleLine = true, shape = RoundedCornerShape(16.dp))
        Button({ onSave(Category(name = name.trim(), type = type)) }, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)) { Text("ذخیره دسته") }
    }
}

@Composable
private fun AmountField(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(value, onValueChange, Modifier.fillMaxWidth(), label = { Text("مبلغ") }, suffix = { Text("تومان") }, leadingIcon = { Icon(Icons.Outlined.Payments, null) }, singleLine = true, textStyle = MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Start), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(16.dp))
}

@Composable
private fun SelectField(label: String, value: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(16.dp), border = ButtonDefaults.outlinedButtonBorder(enabled = true), color = Color.Transparent) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) { Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant); Text(value, style = MaterialTheme.typography.bodyLarge) }
            Icon(Icons.Outlined.KeyboardArrowDown, null)
        }
    }
}

@Composable
private fun <T> SearchPickerSheet(title: String, items: List<T>, label: (T) -> String, onSelect: (T) -> Unit, onDismiss: () -> Unit, allowNone: Boolean = false, onNone: () -> Unit = {}) {
    var query by remember { mutableStateOf("") }
    val filtered = items.filter { label(it).contains(query, true) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            SearchField(query, { query = it }, "جست‌وجو")
            if (allowNone) ListItem(headlineContent = { Text("بدون انتخاب") }, leadingContent = { Icon(Icons.Outlined.Close, null) }, modifier = Modifier.clickable { onNone() })
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                items(filtered) { item -> ListItem(headlineContent = { Text(label(item)) }, leadingContent = { Icon(Icons.Outlined.CheckCircleOutline, null) }, modifier = Modifier.clickable { onSelect(item) }) }
            }
        }
    }
}

@Composable
private fun PersianDateSheet(initial: JalaliCalendar.Date, onSelect: (JalaliCalendar.Date) -> Unit, onDismiss: () -> Unit) {
    var year by remember { mutableIntStateOf(initial.year) }; var month by remember { mutableIntStateOf(initial.month) }; var day by remember { mutableIntStateOf(initial.day) }
    fun clampDay() { day = day.coerceAtMost(JalaliCalendar.monthLength(year, month)) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text("انتخاب تاریخ شمسی", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth())
            Text(JalaliCalendar.Date(year, month, day).label(), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
            DateStepper("روز", day.toString().toPersianDigits(), { day = if (day <= 1) JalaliCalendar.monthLength(year, month) else day - 1 }, { day = if (day >= JalaliCalendar.monthLength(year, month)) 1 else day + 1 })
            DateStepper("ماه", JalaliCalendar.monthNames[month - 1], { month = if (month == 1) 12 else month - 1; clampDay() }, { month = if (month == 12) 1 else month + 1; clampDay() })
            DateStepper("سال", year.toString().toPersianDigits(), { year--; clampDay() }, { year++; clampDay() })
            Button({ onSelect(JalaliCalendar.Date(year, month, day)) }, Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)) { Text("تأیید تاریخ") }
        }
    }
}

@Composable
private fun DateStepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(.6f)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onMinus) { Icon(Icons.Outlined.Remove, null) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant); Text(value, style = MaterialTheme.typography.titleLarge) }
            IconButton(onPlus) { Icon(Icons.Outlined.Add, null) }
        }
    }
}
