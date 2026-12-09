@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ir.niooshablue.personalaccounting

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
private fun SheetScaffold(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium); content()
        }
    }
}

@Composable
fun TransactionSheet(categories: List<Category>, people: List<Person>, onDismiss: () -> Unit, onSave: (Transaction) -> Unit) {
    var type by remember { mutableStateOf(TxType.EXPENSE) }; var title by remember { mutableStateOf("") }; var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<Category?>(null) }; var person by remember { mutableStateOf<Person?>(null) }; var date by remember { mutableStateOf(JalaliCalendar.fromMillis(System.currentTimeMillis())) }
    var note by remember { mutableStateOf("") }; var picker by remember { mutableStateOf<String?>(null) }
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
        Button({ onSave(Transaction(title = title.trim(), amount = amount.amountValue(), type = type, category = category?.name.orEmpty(), categoryId = category?.id, person = person?.name.orEmpty(), personId = person?.id, date = JalaliCalendar.toMillis(date), note = note.trim())) }, enabled = title.isNotBlank() && amount.amountValue() > 0 && category != null, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)) { Text("ثبت تراکنش") }
    }
    if (picker == "category") SearchPickerSheet("انتخاب دسته", categories.filter { it.type == type }, { it.name }, { category = it; picker = null }, { picker = null })
    if (picker == "person") SearchPickerSheet("انتخاب شخص", people, { it.name }, { person = it; picker = null }, { picker = null }, true) { person = null; picker = null }
    if (picker == "date") PersianDateSheet(date, { date = it; picker = null }, { picker = null })
}

@Composable
fun ChequeSheet(people: List<Person>, onDismiss: () -> Unit, onSave: (Cheque) -> Unit) {
    var type by remember { mutableStateOf(ChequeType.RECEIVABLE) }; var title by remember { mutableStateOf("") }; var amount by remember { mutableStateOf("") }
    var bank by remember { mutableStateOf("") }; var number by remember { mutableStateOf("") }; var person by remember { mutableStateOf<Person?>(null) }
    var date by remember { mutableStateOf(JalaliCalendar.fromMillis(System.currentTimeMillis())) }; var picker by remember { mutableStateOf<String?>(null) }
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
    if (picker == "person") SearchPickerSheet("انتخاب شخص", people, { it.name }, { person = it; picker = null }, { picker = null }, true) { person = null; picker = null }
    if (picker == "date") PersianDateSheet(date, { date = it; picker = null }, { picker = null })
}

@Composable
fun PersonSheet(onDismiss: () -> Unit, onSave: (Person) -> Unit) {
    var name by remember { mutableStateOf("") }; var phone by remember { mutableStateOf("") }; var note by remember { mutableStateOf("") }
    SheetScaffold("شخص جدید", onDismiss) {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("نام و نام خانوادگی") }, singleLine = true, shape = RoundedCornerShape(16.dp))
        OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), label = { Text("شماره تماس") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), shape = RoundedCornerShape(16.dp))
        OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("یادداشت") }, minLines = 2, shape = RoundedCornerShape(16.dp))
        Button({ onSave(Person(name = name.trim(), phone = phone.trim(), note = note.trim())) }, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)) { Text("ذخیره شخص") }
    }
}

@Composable
fun CategorySheet(onDismiss: () -> Unit, onSave: (Category) -> Unit) {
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
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary); Column(Modifier.weight(1f)) { Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant); Text(value) }; Icon(Icons.Outlined.KeyboardArrowDown, null)
        }
    }
}

@Composable
private fun <T> SearchPickerSheet(title: String, items: List<T>, label: (T) -> String, onSelect: (T) -> Unit, onDismiss: () -> Unit, allowNone: Boolean = false, onNone: () -> Unit = {}) {
    var query by remember { mutableStateOf("") }; val filtered = items.filter { label(it).contains(query, true) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium); SearchField(query, { query = it }, "جست‌وجو")
            if (allowNone) ListItem(headlineContent = { Text("بدون انتخاب") }, leadingContent = { Icon(Icons.Outlined.Close, null) }, modifier = Modifier.clickable { onNone() })
            androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                items(filtered.size) { index -> val item = filtered[index]; ListItem(headlineContent = { Text(label(item)) }, leadingContent = { Icon(Icons.Outlined.CheckCircleOutline, null) }, modifier = Modifier.clickable { onSelect(item) }) }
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
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant); IconButton(onMinus) { Icon(Icons.Outlined.RemoveCircleOutline, "کاهش") }; Text(value, Modifier.widthIn(min = 100.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge); IconButton(onPlus) { Icon(Icons.Outlined.AddCircleOutline, "افزایش") }
    }
}
