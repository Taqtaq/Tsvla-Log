package ge.tsvla.log

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val localZone = ZoneId.of("Asia/Tbilisi")
private fun today() = LocalDate.now(localZone)
internal fun supportedUiLocale(locale: Locale): Locale =
    if (locale.language in setOf("ka", "ru", "en")) locale else Locale.ENGLISH

private val mintDay = lightColorScheme(
    primary = Color(0xFF206E4B), onPrimary = Color.White,
    primaryContainer = Color(0xFFE5F1E4), onPrimaryContainer = Color(0xFF163A29),
    background = Color(0xFFF8FAF6), onBackground = Color(0xFF182B22),
    surface = Color.White, onSurface = Color(0xFF203B2D),
    surfaceVariant = Color(0xFFE9EFE8), onSurfaceVariant = Color(0xFF506758),
    outline = Color(0xFF6C8274), outlineVariant = Color(0xFFD6E2D7),
)
private val mintNight = darkColorScheme(
    primary = Color(0xFFA6DCBB), onPrimary = Color(0xFF002113),
    primaryContainer = Color(0xFF213D2D), onPrimaryContainer = Color(0xFFDAF3E1),
    background = Color(0xFF121B16), onBackground = Color(0xFFE5F2E8),
    surface = Color(0xFF1B2921), onSurface = Color(0xFFE4F2E7),
    surfaceVariant = Color(0xFF273A2E), onSurfaceVariant = Color(0xFFBCCFC1),
    outline = Color(0xFF8AA491), outlineVariant = Color(0xFF3F5647),
)

data class MonthData(val month: YearMonth, val shifts: List<Shift> = emptyList(), val receipt: Receipt? = null)

@OptIn(ExperimentalCoroutinesApi::class)
class LogModel(private val repo: LogRepository) : ViewModel() {
    private val month = MutableStateFlow(YearMonth.from(today()))
    val data = month.flatMapLatest { m ->
        combine(repo.watchShifts(m.atDay(1).toString(), m.plusMonths(1).atDay(1).toString()), repo.watchReceipt(m.toString())) { s,r ->
            MonthData(m,s,r)
        }.onStart { emit(MonthData(m)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MonthData(month.value))
    fun step(value: Long) { month.update { it.plusMonths(value) } }
    fun write(shift: Shift, finished: (Boolean) -> Unit) = act(finished) {
        repo.put(shift); month.value = YearMonth.from(LocalDate.parse(shift.workDate))
    }
    fun delete(shift: Shift, finished: (Boolean) -> Unit) = act(finished) { repo.remove(shift) }
    fun receipt(m: YearMonth, value: Long?, finished: (Boolean) -> Unit) = act(finished) {
        if (value == null) repo.removeReceipt(m.toString()) else repo.put(Receipt(m.toString(),value))
    }
    private fun act(finished: (Boolean) -> Unit, action: suspend () -> Unit) {
        viewModelScope.launch {
            val ok = try { action(); true } catch (e: CancellationException) { throw e } catch (_: Exception) { false }
            finished(ok)
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = (application as TsvlaApplication).repository
        setContent {
            val model: LogModel = viewModel(factory = viewModelFactory { initializer { LogModel(repo) } })
            val colors = if (isSystemInDarkTheme()) mintNight else mintDay
            MaterialTheme(colorScheme = colors) { LogScreen(model) }
        }
    }
}

@Composable
private fun LogScreen(model: LogModel) {
    val data by model.data.collectAsStateWithLifecycle()
    var editor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Shift?>(null) }
    var deleting by remember { mutableStateOf<Shift?>(null) }
    var receipt by remember { mutableStateOf(false) }
    var receiptError by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportText by remember { mutableStateOf<String?>(null) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val body = exportText
        exportText = null
        if (uri != null && body != null) scope.launch {
            failure = !withContext(Dispatchers.IO) {
                runCatching {
                    requireNotNull(context.contentResolver.openOutputStream(uri)).use { it.write(body.toByteArray(Charsets.UTF_8)) }
                }.isSuccess
            }
        }
    }
    val expected = data.shifts.sumOf { it.result().expectedTet }
    val paid = data.receipt?.receivedTet
    var chosenIso by rememberSaveable { mutableStateOf<String?>(null) }
    val currentDate = today()
    val selectedDay = chosenIso?.let(LocalDate::parse)?.takeIf { YearMonth.from(it)==data.month }
        ?: currentDate.takeIf { YearMonth.from(it)==data.month } ?: data.month.atDay(1)
    val grouped = remember(data.shifts) { data.shifts.groupBy(Shift::workDate) }
    val counts = remember(grouped) { grouped.mapValues { (_, rows) -> rows.size } }
    val selectedShifts = grouped[selectedDay.toString()].orEmpty()
    val locale = supportedUiLocale(LocalConfiguration.current.locales[0])
    val dayLabel = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(selectedDay)
    val colors = MaterialTheme.colorScheme
    val minutes = data.shifts.sumOf { it.result().minutes }
    Scaffold(containerColor = colors.background, contentWindowInsets = WindowInsets.safeDrawing) { inset ->
        LazyColumn(
            Modifier.padding(inset).fillMaxSize().testTag("log-screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.app_name), Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(
                        enabled = data.shifts.isNotEmpty() && exportText == null,
                        onClick = { exportText = buildCsv(data.shifts); export.launch("tsvla-${data.month}.csv") },
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) { Text(stringResource(R.string.export)) }
                }
            }
            item {
                Card(
                    Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.primaryContainer, contentColor = colors.onPrimaryContainer),
                ) {
                    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 13.dp, bottom = 5.dp)) {
                        Text(stringResource(R.string.expected_month), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.money, ShiftMath.amount(expected)), Modifier.testTag("month-expected"),
                            style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                        Text(pluralStringResource(R.plurals.shift_summary, data.shifts.size, data.shifts.size, minutes / 60, minutes % 60),
                            style = MaterialTheme.typography.bodySmall)
                        if (paid != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(stringResource(R.string.actual, ShiftMath.amount(paid)), style = MaterialTheme.typography.bodyMedium)
                            Text(stringResource(R.string.delta, ShiftMath.amount(paid - expected)),
                                color = if (paid < expected) colors.error else colors.onPrimaryContainer,
                                style = MaterialTheme.typography.bodyMedium)
                        }
                        TextButton(onClick = { receipt = true; receiptError = false }, contentPadding = PaddingValues(horizontal = 0.dp)) {
                            Text(stringResource(R.string.enter_payment), color = colors.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            item { MonthCalendar(data.month, selectedDay, currentDate, counts, model::step) { chosenIso = it.toString() } }
            item {
                Text(dayLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (failure) Text(stringResource(R.string.write_error), color = colors.error)
                if (selectedShifts.isEmpty()) Text(stringResource(R.string.no_shifts_day),
                    modifier = Modifier.padding(top = 5.dp), color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium)
            }
            items(selectedShifts, key = { it.id }) { s ->
                OutlinedCard(
                    Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.outlinedCardColors(containerColor = colors.surface),
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(s.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                val suffix = if (s.endMinute < s.startMinute) " (+1)" else ""
                                Text("${ShiftMath.time(s.startMinute)}–${ShiftMath.time(s.endMinute)}$suffix",
                                    color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(stringResource(R.string.money, ShiftMath.amount(s.result().expectedTet)),
                                color = colors.primary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Row {
                            TextButton(onClick = { editing = s; editor = true }) { Text(stringResource(R.string.edit)) }
                            TextButton(onClick = { deleting = s }) { Text(stringResource(R.string.delete)) }
                        }
                    }
                }
            }
            item {
                Button(onClick = { editing = null; editor = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp)) {
                    Text("+", fontSize = 19.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.add), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    if(editor) ShiftEditor(editing,selectedDay,data.shifts.firstOrNull(),busy,onDismiss={if(!busy)editor=false}) {
        busy=true; failure=false
        model.write(it) { ok -> busy=false;if(ok){chosenIso=it.workDate;editor=false}else failure=true }
    }
    deleting?.let { target ->
        AlertDialog(onDismissRequest={if(!busy)deleting=null},title={Text(stringResource(R.string.confirm_delete))},
            confirmButton={TextButton(enabled=!busy,onClick={busy=true;model.delete(target){ok->busy=false;failure=!ok;if(ok) deleting=null}}){Text(stringResource(R.string.delete))}},
            dismissButton={TextButton(enabled=!busy,onClick={deleting=null}){Text(stringResource(R.string.cancel))}},
            text={if(failure)Text(stringResource(R.string.write_error))})
    }
    if(receipt) {
        var text by rememberSaveable(data.month.toString()) { mutableStateOf(paid?.let(ShiftMath::amount) ?: "") }
        AlertDialog(onDismissRequest={if(!busy)receipt=false},title={Text(stringResource(R.string.enter_payment))},
            text={Column { Text(stringResource(R.string.estimate_note),style=MaterialTheme.typography.bodySmall); OutlinedTextField(text,{text=it;receiptError=false},label={Text(stringResource(R.string.payment_label))},singleLine=true,
                isError=receiptError,supportingText={if(receiptError)Text(stringResource(R.string.amount_error)) else Text(stringResource(R.string.clear_hint))}) } },
            confirmButton={TextButton(enabled=!busy,onClick={
                val parsed=runCatching { text.trim().takeIf { it.isNotEmpty() }?.let(ShiftMath::tetri) }
                if(parsed.isFailure)receiptError=true else {busy=true;model.receipt(data.month,parsed.getOrNull()){ok->busy=false;if(ok)receipt=false else receiptError=true}}
            }){Text(stringResource(R.string.save))}},
            dismissButton={TextButton(enabled=!busy,onClick={receipt=false}){Text(stringResource(R.string.cancel))}})
    }
}

@Composable
private fun ShiftEditor(current: Shift?,selectedDay: LocalDate, last: Shift?,busy: Boolean,onDismiss:()->Unit,onSave:(Shift)->Unit) {
    var date by rememberSaveable { mutableStateOf(current?.workDate ?: selectedDay.toString()) }
    var label by rememberSaveable { mutableStateOf(current?.label ?: last?.label.orEmpty()) }
    var start by rememberSaveable { mutableStateOf(ShiftMath.time(current?.startMinute ?: last?.startMinute ?: 540)) }
    var end by rememberSaveable { mutableStateOf(ShiftMath.time(current?.endMinute ?: last?.endMinute ?: 1020)) }
    var pause by rememberSaveable { mutableStateOf((current?.breakMinutes ?: last?.breakMinutes ?: 0).toString()) }
    var rate by rememberSaveable { mutableStateOf(ShiftMath.amount(current?.rateTet ?: last?.rateTet ?: 0)) }
    var tips by rememberSaveable { mutableStateOf(ShiftMath.amount(current?.tipsTet ?: 0)) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    AlertDialog(onDismissRequest=onDismiss,title={Text(stringResource(if(current==null)R.string.add else R.string.edit))},
        text={Column(Modifier.heightIn(max=430.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Field(label,{label=it},R.string.job);Field(date,{date=it},R.string.date)
            Field(start,{start=it},R.string.start);Field(end,{end=it},R.string.end)
            Field(pause,{pause=it},R.string.pause);Field(rate,{rate=it},R.string.rate);Field(tips,{tips=it},R.string.tips)
            if(invalid) Text(stringResource(R.string.invalid_shift),color=MaterialTheme.colorScheme.error)
        }},
        confirmButton={TextButton(enabled=!busy,onClick={
            val candidate=runCatching {
                require(label.trim().length in 1..80)
                val workDate=LocalDate.parse(date.trim())
                require(workDate.year in 2000..2100)
                val s=Shift(current?.id ?: 0,workDate.toString(),label.trim(),ShiftMath.minutes(start.trim()),ShiftMath.minutes(end.trim()),
                    pause.trim().toInt(),ShiftMath.tetri(rate),ShiftMath.tetri(tips))
                s.result();s
            }.getOrNull()
            if(candidate==null)invalid=true else {invalid=false;onSave(candidate)}
        }){Text(stringResource(R.string.save))}},
        dismissButton={TextButton(enabled=!busy,onClick=onDismiss){Text(stringResource(R.string.cancel))}})
}
@Composable private fun Field(value:String,change:(String)->Unit,name:Int) {
    OutlinedTextField(value,change,Modifier.fillMaxWidth(),label={Text(stringResource(name))},singleLine=true)
}
internal fun buildCsv(shifts: List<Shift>): String = buildString {
    append("\uFEFFdate,job,start,end,break_minutes,paid_minutes,rate,tips,expected,currency\r\n")
    shifts.forEach { s ->
        val r=s.result()
        append(listOf(s.workDate, ShiftMath.csvText(s.label), ShiftMath.time(s.startMinute), ShiftMath.time(s.endMinute),
            s.breakMinutes,r.minutes,ShiftMath.amount(s.rateTet),ShiftMath.amount(s.tipsTet),ShiftMath.amount(r.expectedTet),"GEL").joinToString(","))
        append("\r\n")
    }
}

