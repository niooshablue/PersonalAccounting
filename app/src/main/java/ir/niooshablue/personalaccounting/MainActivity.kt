package ir.niooshablue.personalaccounting

import android.app.Application
import android.content.*
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class AccountingApplication : Application()
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { AccountingApp() } }
}

enum class Page(val title: String) { DASHBOARD("خانه"), TRANSACTIONS("تراکنش‌ها"), CHEQUES("چک‌ها"), PEOPLE("اشخاص"), CATEGORIES("دسته‌ها"), REPORTS("گزارش") }
private val Blue = Color(0xFF3157D5); private val Green = Color(0xFF168A67); private val Red = Color(0xFFD34848)
fun Long.money() = NumberFormat.getNumberInstance(Locale("fa", "IR")).format(this) + " تومان"
fun Long.dateText() = SimpleDateFormat("yyyy/MM/dd", Locale("fa", "IR")).format(Date(this))
fun String.amount() = replace(",", "").replace("٬", "").trim().toLongOrNull() ?: 0

@Composable fun AccountingApp(vm: AccountingViewModel = viewModel()) {
    var page by remember { mutableStateOf(Page.DASHBOARD) }
    MaterialTheme(colorScheme = lightColorScheme(primary = Blue, secondary = Green, background = Color(0xFFF7F8FC), surface = Color.White, error = Red)) {
        CompositionLocalProvider(androidx.compose.ui.unit.LayoutDirection.Rtl provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
            Scaffold(bottomBar = { NavigationBar { listOf(Page.DASHBOARD, Page.TRANSACTIONS, Page.CHEQUES, Page.PEOPLE, Page.REPORTS).forEach { p -> NavigationBarItem(page == p, { page = p }, { Icon(when(p){Page.DASHBOARD->Icons.Default.Home;Page.TRANSACTIONS->Icons.Default.ReceiptLong;Page.CHEQUES->Icons.Default.AccountBalance;Page.PEOPLE->Icons.Default.People;else->Icons.Default.BarChart}, null) }, { Text(p.title) }) } } }) { pad -> Box(Modifier.padding(pad)) { when(page) { Page.DASHBOARD -> Dashboard(vm) { page = it }; Page.TRANSACTIONS -> Transactions(vm); Page.CHEQUES -> Cheques(vm); Page.PEOPLE -> People(vm); Page.CATEGORIES -> Categories(vm); Page.REPORTS -> Reports(vm) } } }
        }
    }
}

@Composable fun Dashboard(vm: AccountingViewModel, go: (Page)->Unit) {
    val tx by vm.transactions.collectAsState(); val checks by vm.cheques.collectAsState()
    val income = tx.filter { it.type == TxType.INCOME }.sumOf { it.amount }; val expense = tx.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    LazyColumn(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("حسابداری شخصی", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold); Text("نمای کلی وضعیت مالی شما", color = Color.Gray) }
        item { SummaryCard("مانده فعلی", (income-expense).money(), Blue) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Box(Modifier.weight(1f)){SummaryCard("دریافتی", income.money(), Green)}; Box(Modifier.weight(1f)){SummaryCard("پرداختی", expense.money(), Red)} } }
        item { SummaryCard("چک‌های در جریان", checks.filter{it.status==ChequeStatus.PENDING}.sumOf{it.amount}.money(), Color(0xFFE18B20)) }
        item { Text("دسترسی سریع", fontWeight = FontWeight.Bold); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { AssistChip({go(Page.TRANSACTIONS)}, {Text("ثبت تراکنش")}); AssistChip({go(Page.CHEQUES)}, {Text("ثبت چک")}); AssistChip({go(Page.CATEGORIES)}, {Text("دسته‌ها")}) } }
        item { Text("آخرین تراکنش‌ها", fontWeight = FontWeight.Bold) }
        items(tx.take(5)) { TxRow(it) { vm.deleteTransaction(it) } }
    }
}
@Composable fun SummaryCard(title:String,value:String,color:Color){ Card(shape=RoundedCornerShape(22.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(18.dp)){Text(title,color=Color.Gray);Spacer(Modifier.height(6.dp));Text(value,color=color,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge)}} }

@OptIn(ExperimentalMaterial3Api::class) @Composable fun Transactions(vm: AccountingViewModel){ val data by vm.transactions.collectAsState(); var add by remember{mutableStateOf(false)}; Scaffold(topBar={TopAppBar({Text("دریافتی‌ها و پرداختی‌ها")})},floatingActionButton={FloatingActionButton({add=true}){Icon(Icons.Default.Add,null)}}){p->LazyColumn(Modifier.padding(p).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){items(data){TxRow(it){vm.deleteTransaction(it)}}}}; if(add) TransactionDialog({add=false}){vm.addTransaction(it);add=false} }
@Composable fun TxRow(v:Transaction, delete:()->Unit){Card{ListItem(headlineContent={Text(v.title,fontWeight=FontWeight.SemiBold)},supportingContent={Text("${v.category}  ${v.date.dateText()}\n${v.note}")},trailingContent={Column{Text(v.amount.money(),color=if(v.type==TxType.INCOME)Green else Red);IconButton(delete){Icon(Icons.Default.Delete,null)}}})}}
@Composable fun TransactionDialog(close:()->Unit,save:(Transaction)->Unit){var title by remember{mutableStateOf("")};var sum by remember{mutableStateOf("")};var category by remember{mutableStateOf("")};var person by remember{mutableStateOf("")};var note by remember{mutableStateOf("")};var type by remember{mutableStateOf(TxType.EXPENSE)};AlertDialog(close,{Button({save(Transaction(title=title,amount=sum.amount(),type=type,category=category,person=person,note=note))},enabled=title.isNotBlank()&&sum.amount()>0){Text("ذخیره")}},dismissButton={TextButton(close){Text("انصراف")}},title={Text("تراکنش جدید")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){OutlinedTextField(title,{title=it},label={Text("عنوان")});OutlinedTextField(sum,{sum=it},label={Text("مبلغ تومان")});Row{FilterChip(type==TxType.INCOME,{type=TxType.INCOME},{Text("دریافتی")});Spacer(Modifier.width(8.dp));FilterChip(type==TxType.EXPENSE,{type=TxType.EXPENSE},{Text("پرداختی")})};OutlinedTextField(category,{category=it},label={Text("دسته‌بندی")});OutlinedTextField(person,{person=it},label={Text("طرف حساب")});OutlinedTextField(note,{note=it},label={Text("توضیحات")})}}) }

@OptIn(ExperimentalMaterial3Api::class) @Composable fun Cheques(vm:AccountingViewModel){val data by vm.cheques.collectAsState();var add by remember{mutableStateOf(false)};Scaffold(topBar={TopAppBar({Text("چک‌های مدت‌دار")})},floatingActionButton={FloatingActionButton({add=true}){Icon(Icons.Default.Add,null)}}){p->LazyColumn(Modifier.padding(p).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){items(data){v->Card{ListItem(headlineContent={Text(v.title)},supportingContent={Text("${v.bank} • سررسید ${v.dueDate.dateText()} • ${v.status}")},trailingContent={Column{Text(v.amount.money());Row{IconButton({vm.updateCheque(v.copy(status=ChequeStatus.CLEARED))}){Icon(Icons.Default.Done,null)};IconButton({vm.deleteCheque(v)}){Icon(Icons.Default.Delete,null)}}}})}}};if(add)ChequeDialog({add=false}){vm.addCheque(it);add=false}}
@Composable fun ChequeDialog(close:()->Unit,save:(Cheque)->Unit){var title by remember{mutableStateOf("")};var sum by remember{mutableStateOf("")};var bank by remember{mutableStateOf("")};var number by remember{mutableStateOf("")};var person by remember{mutableStateOf("")};var days by remember{mutableStateOf("30")};AlertDialog(close,{Button({save(Cheque(title=title,amount=sum.amount(),bank=bank,number=number,person=person,dueDate=System.currentTimeMillis()+days.amount()*86400000))},enabled=title.isNotBlank()&&sum.amount()>0){Text("ذخیره")}},dismissButton={TextButton(close){Text("انصراف")}},title={Text("چک جدید")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){OutlinedTextField(title,{title=it},label={Text("عنوان")});OutlinedTextField(sum,{sum=it},label={Text("مبلغ")});OutlinedTextField(bank,{bank=it},label={Text("بانک")});OutlinedTextField(number,{number=it},label={Text("شماره چک")});OutlinedTextField(person,{person=it},label={Text("طرف حساب")});OutlinedTextField(days,{days=it},label={Text("تعداد روز تا سررسید")})}})}

@OptIn(ExperimentalMaterial3Api::class) @Composable fun People(vm:AccountingViewModel){val data by vm.people.collectAsState();var add by remember{mutableStateOf(false)};Scaffold(topBar={TopAppBar({Text("اشخاص طرف حساب")},actions={IconButton({add=true}){Icon(Icons.Default.PersonAdd,null)}})}){p->LazyColumn(Modifier.padding(p).padding(12.dp)){items(data){v->ListItem(headlineContent={Text(v.name)},supportingContent={Text("${v.phone}  ${v.note}")},trailingContent={IconButton({vm.deletePerson(v)}){Icon(Icons.Default.Delete,null)}})}}};if(add)SimpleDialog("شخص جدید",listOf("نام","تلفن","یادداشت"),{add=false}){vm.addPerson(Person(name=it[0],phone=it[1],note=it[2]));add=false}}
@OptIn(ExperimentalMaterial3Api::class) @Composable fun Categories(vm:AccountingViewModel){val data by vm.categories.collectAsState();var add by remember{mutableStateOf(false)};Scaffold(topBar={TopAppBar({Text("دسته‌بندی‌ها")},actions={IconButton({add=true}){Icon(Icons.Default.Add,null)}})}){p->LazyColumn(Modifier.padding(p).padding(12.dp)){items(data){v->ListItem(headlineContent={Text(v.name)},supportingContent={Text(if(v.type==TxType.INCOME)"دریافتی" else "پرداختی")},trailingContent={IconButton({vm.deleteCategory(v)}){Icon(Icons.Default.Delete,null)}})}}};if(add)SimpleDialog("دسته جدید",listOf("نام دسته"),{add=false}){vm.addCategory(Category(name=it[0],type=TxType.EXPENSE));add=false}}
@Composable fun SimpleDialog(title:String,fields:List<String>,close:()->Unit,save:(List<String>)->Unit){val values=remember{fields.map{mutableStateOf("")}};AlertDialog(close,{Button({save(values.map{it.value})},enabled=values.first().value.isNotBlank()){Text("ذخیره")}},dismissButton={TextButton(close){Text("انصراف")}},title={Text(title)},text={Column{fields.forEachIndexed{i,f->OutlinedTextField(values[i].value,{values[i].value=it},label={Text(f)})}}})}

@OptIn(ExperimentalMaterial3Api::class) @Composable fun Reports(vm:AccountingViewModel){val tx by vm.transactions.collectAsState();val checks by vm.cheques.collectAsState();val context=LocalContext.current;val grouped=tx.filter{it.type==TxType.EXPENSE}.groupBy{it.category.ifBlank{"بدون دسته"}}.mapValues{it.value.sumOf{x->x.amount}};Scaffold(topBar={TopAppBar({Text("گزارش‌ها")},actions={IconButton({exportCsv(context,tx,checks)}){Icon(Icons.Default.FileDownload,null)}})}){p->LazyColumn(Modifier.padding(p).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){item{Text("هزینه بر اساس دسته",fontWeight=FontWeight.Bold)};items(grouped.toList()){(name,sum)->Card{ListItem(headlineContent={Text(name)},trailingContent={Text(sum.money(),color=Red)})}};item{Button({exportCsv(context,tx,checks)},Modifier.fillMaxWidth()){Icon(Icons.Default.FileDownload,null);Spacer(Modifier.width(8.dp));Text("خروجی CSV برای Excel")}}}}}
fun exportCsv(context:Context,tx:List<Transaction>,checks:List<Cheque>){val dir=File(context.cacheDir,"exports").apply{mkdirs()};val file=File(dir,"personal-accounting.csv");file.writeText("\uFEFFنوع,عنوان,مبلغ,دسته,طرف حساب,تاریخ,وضعیت\n"+tx.joinToString("\n"){"${it.type},${it.title},${it.amount},${it.category},${it.person},${it.date.dateText()},"}+"\n"+checks.joinToString("\n"){"CHEQUE,${it.title},${it.amount},${it.bank},${it.person},${it.dueDate.dateText()},${it.status}"});val uri=FileProvider.getUriForFile(context,"${context.packageName}.fileprovider",file);context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/csv";putExtra(Intent.EXTRA_STREAM,uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)},"خروجی اکسل"))}
