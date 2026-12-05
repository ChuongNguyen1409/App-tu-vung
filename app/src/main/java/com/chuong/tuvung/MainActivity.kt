package com.chuong.tuvung

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import java.time.LocalDate

private val Ink = Color(0xFF111111)
private val Muted = Color(0xFF666666)
private val Faint = Color(0xFFBBBBBB)
private val Line = Color(0xFFDDDDDD)
private val Track = Color(0xFFEEEEEE)
private val Soft = Color(0xFFF5F5F5)
private val Good = Color(0xFF1B7F3A)
private val Bad = Color(0xFFC42B2B)

class MainActivity : ComponentActivity() {
    private val vm: AppVm by viewModels()

    override fun onResume() {
        super.onResume()
        vm.version++ // sang ngày mới thì số từ cần ôn được tính lại
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val white = android.graphics.Color.WHITE
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(white, white),
            navigationBarStyle = SystemBarStyle.light(white, white),
        )
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Ink, onPrimary = Color.White,
                    background = Color.White, onBackground = Ink,
                    surface = Color.White, onSurface = Ink,
                ),
            ) {
                App(vm)
            }
        }
    }
}

@Composable
fun App(vm: AppVm) {
    Surface(Modifier.fillMaxSize(), color = Color.White) {
        Box(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            when (vm.screen) {
                Screen.HOME -> Home(vm)
                Screen.SESSION -> Session(vm)
                Screen.DONE -> Done(vm)
                Screen.SETTINGS -> Settings(vm)
                Screen.SPEAK -> Practice(vm)
                Screen.NEWS -> NewsList(vm)
                Screen.ARTICLE -> ArticleView(vm)
            }
        }
    }
}

// ---------------------------------------------------------------- Trang chủ

@Composable
fun Home(vm: AppVm) {
    val s = remember(vm.version) { vm.stats() }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Từ vựng", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            IconButton(onClick = { vm.screen = Screen.SETTINGS }) {
                Icon(Icons.Filled.Settings, contentDescription = "Cài đặt", tint = Ink)
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center) {
            Label("Cần ôn hôm nay")
            Spacer(Modifier.height(8.dp))
            Text(
                "${s.due}", fontSize = 64.sp, lineHeight = 64.sp, fontWeight = FontWeight.SemiBold,
                color = if (s.due == 0) Faint else Ink,
            )
            Spacer(Modifier.height(8.dp))
            if (s.due > 0) {
                Label("từ")
            } else {
                Spacer(Modifier.height(8.dp))
                Text(if (s.learned == 0) "Chưa có từ nào để ôn." else "Hôm nay đã ôn xong.", fontSize = 16.sp)
                s.next?.let { Spacer(Modifier.height(4.dp)); Label("Lần ôn tiếp theo: $it") }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Label("Đã học", Modifier.weight(1f))
            Text("${s.learned} / ${s.total}", fontSize = 13.sp, color = Ink)
        }
        Spacer(Modifier.height(12.dp))
        Bar(if (s.total == 0) 0f else s.learned.toFloat() / s.total)
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth()) {
            s.levels.forEachIndexed { i, n ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$n", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Label("C${i + 1}")
                }
            }
        }
        Spacer(Modifier.height(32.dp))
        if (s.due > 0) {
            Primary("Ôn tập · ${s.due}", Modifier.fillMaxWidth()) { vm.startReview() }
            Spacer(Modifier.height(12.dp))
            Secondary("Học từ mới", Modifier.fillMaxWidth()) { vm.startLearn() }
        } else {
            Primary("Học từ mới", Modifier.fillMaxWidth()) { vm.startLearn() }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Secondary("Phát âm", Modifier.weight(1f)) { vm.startPractice() }
            Secondary("Tin hôm nay", Modifier.weight(1f)) { vm.openNews() }
        }
    }
}

// ---------------------------------------------------------------- Học / Ôn

@Composable
fun Session(vm: AppVm) {
    BackHandler { vm.goHome() }
    val w = vm.current
    val a = vm.answer
    val learn = vm.mode == Mode.LEARN
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(56.dp)) {
                IconButton(onClick = { vm.goHome() }, modifier = Modifier.padding(start = 0.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Thoát", tint = Ink)
                }
            }
            Text(
                if (learn) "Học từ mới" else "Ôn tập", fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
            )
            val counter = if (learn) "${vm.learnedInSession} từ"
            else "${(vm.reviewIndex + if (a == null) 1 else 0).coerceAtMost(vm.reviewTotal)} / ${vm.reviewTotal}"
            Text(counter, fontSize = 13.sp, color = Muted, textAlign = TextAlign.End, modifier = Modifier.width(56.dp))
        }
        if (!learn && vm.reviewTotal > 0) {
            Spacer(Modifier.height(8.dp))
            Bar(vm.reviewIndex.toFloat() / vm.reviewTotal)
        }
        when {
            w == null -> {
                Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center) {
                    Text(
                        if (learn) "Bạn đã học hết danh sách từ." else "Không có từ cần ôn.",
                        fontSize = 16.sp,
                    )
                }
                Primary("Về trang chủ", Modifier.fillMaxWidth()) { vm.goHome() }
            }
            a != null -> ResultView(vm, a)
            else -> QuestionView(vm, w)
        }
    }
}

@Composable
fun ColumnScope.QuestionView(vm: AppVm, w: Word) {
    val learn = vm.mode == Mode.LEARN
    val focus = remember { FocusRequester() }
    LaunchedEffect(w.id) { runCatching { focus.requestFocus() } }

    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Center) {
        Spacer(Modifier.height(24.dp))
        val level = vm.repo.cards[w.id]?.level
        val meta = listOfNotNull(
            w.type.ifBlank { null },
            w.level.ifBlank { null },
            if (!learn && level != null) levelName(level) else null,
        ).joinToString(" · ")
        if (meta.isNotEmpty()) {
            Label(meta)
            Spacer(Modifier.height(12.dp))
        }
        Text(w.vi, fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(24.dp))
    }
    Label("Tiếng Anh")
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
        value = vm.input,
        onValueChange = { vm.input = it },
        singleLine = true,
        placeholder = { Text("Nhập từ…", color = Faint) },
        textStyle = TextStyle(fontSize = 16.sp, color = Ink),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Ink, unfocusedBorderColor = Line, cursorColor = Ink,
        ),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { vm.check() }),
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
    )
    Spacer(Modifier.height(24.dp))
    Row(Modifier.fillMaxWidth()) {
        Secondary(if (learn) "Không biết" else "Không nhớ", Modifier.weight(1f)) { vm.dontKnow() }
        Spacer(Modifier.width(12.dp))
        Primary("Kiểm tra", Modifier.weight(2f), enabled = vm.input.isNotBlank()) { vm.check() }
    }
    if (learn) {
        TextButton(onClick = { vm.skip() }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Bỏ qua – tôi đã biết từ này", fontSize = 13.sp, color = Muted)
        }
    }
}

@Composable
fun ColumnScope.ResultView(vm: AppVm, a: Answer) {
    val keyboard = LocalSoftwareKeyboardController.current
    val wrong = a.outcome == Outcome.WRONG
    val retypeFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(a) {
        // Luôn ẩn bàn phím để thấy ngay đáp án và câu ví dụ.
        // Khi sai, bấm vào ô "Gõ lại đáp án" thì bàn phím mới hiện lên.
        focusManager.clearFocus()
        keyboard?.hide()
    }
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (wrong) Icons.Filled.Close else Icons.Filled.Check, contentDescription = null,
                tint = if (wrong) Bad else Good, modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (wrong) "Chưa đúng" else "Đúng", fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                color = if (wrong) Bad else Good,
            )
        }
        if (wrong && a.typed.isNotEmpty()) {
            Column {
                Label("Bạn gõ")
                Spacer(Modifier.height(8.dp))
                Text(a.typed, fontSize = 16.sp, color = Muted, textDecoration = TextDecoration.LineThrough)
            }
        }
        Column {
            if (wrong) {
                Label("Đáp án")
                Spacer(Modifier.height(8.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    a.word.en.joinToString(", "), fontSize = 32.sp, lineHeight = 40.sp,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                SpeakButton("Nghe từ") { vm.speak(a.word) }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                listOfNotNull(a.word.type.ifBlank { null }, a.word.level.ifBlank { null }, a.word.vi).joinToString(" · "),
                fontSize = 16.sp, color = Muted,
            )
        }
        if (a.word.ex.isNotBlank()) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Soft).padding(16.dp)) {
                Label("Ví dụ")
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(highlight(a.word.ex, a.word.en), fontSize = 16.sp, lineHeight = 24.sp, color = Ink)
                        if (a.word.exVi.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(a.word.exVi, fontSize = 13.sp, lineHeight = 20.sp, color = Muted)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    SpeakButton("Nghe câu ví dụ", background = Color.White) { vm.speakExample(a.word) }
                }
            }
        }
        ReadAloud(vm, a.word)
        if (a.outcome == Outcome.TYPO) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Soft).padding(16.dp)) {
                Label("Bạn gõ: ${a.typed}")
                Spacer(Modifier.height(4.dp))
                Text("Sai 1 ký tự – vẫn tính đúng, chú ý chính tả.", fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    val status = when {
        vm.mode == Mode.LEARN -> "Đã thêm vào Cấp 1 · ôn lại ${vm.daysText(a.days)}"
        wrong -> "Về Cấp 1 · ôn lại ${vm.daysText(a.days)}"
        a.newLevel >= Srs.MASTERED -> "Đã thuộc · ôn lại ${vm.daysText(a.days)}"
        else -> "Lên Cấp ${a.newLevel} · ôn lại ${vm.daysText(a.days)}"
    }
    Text(status, fontSize = 13.sp, color = Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(16.dp))
    val ok = vm.canContinue()
    if (wrong) {
        Label("Gõ lại đáp án để tiếp tục")
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = vm.retype,
            onValueChange = { vm.retype = it },
            singleLine = true,
            placeholder = { Text(a.word.en.first(), color = Faint) },
            textStyle = TextStyle(fontSize = 16.sp, color = Ink),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = if (ok) Good else Ink,
                unfocusedBorderColor = if (ok) Good else Line,
                cursorColor = Ink,
            ),
            trailingIcon = if (ok) {
                { Icon(Icons.Filled.Check, contentDescription = "Đã đúng", tint = Good) }
            } else null,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { vm.proceed() }),
            modifier = Modifier.fillMaxWidth().focusRequester(retypeFocus),
        )
        Spacer(Modifier.height(16.dp))
    }
    Primary("Tiếp", Modifier.fillMaxWidth(), enabled = ok) { vm.proceed() }
}

private fun levelName(level: Int) = if (level >= Srs.MASTERED) "Đã thuộc" else "Cấp $level"

/** Nút loa tròn 48dp. */
@Composable
private fun SpeakButton(description: String, background: Color = Color.Transparent, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = CircleShape,
        border = BorderStroke(1.dp, Line),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = background, contentColor = Ink),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        modifier = Modifier.size(48.dp),
    ) {
        Icon(SpeakerIcon, contentDescription = description, tint = Ink, modifier = Modifier.size(22.dp))
    }
}

/** In đậm từ đang học trong câu ví dụ (nếu tìm thấy nguyên văn). */
private fun highlight(sentence: String, answers: List<String>): AnnotatedString {
    val lower = sentence.lowercase()
    val hit = answers.map { it.lowercase().trimEnd('.', '-') }
        .filter { it.isNotEmpty() }
        .mapNotNull { a ->
            Regex("(?<![a-z])" + Regex.escape(a)).find(lower)?.let { it.range.first to it.range.last + 1 }
        }
        .maxByOrNull { it.second - it.first }
    return buildAnnotatedString {
        append(sentence)
        if (hit != null) addStyle(SpanStyle(fontWeight = FontWeight.SemiBold), hit.first, hit.second)
    }
}

// ---------------------------------------------------------------- Phát âm

/** Hai nút micro "Đọc từ" / "Đọc câu" + bảng kết quả chấm. */
@Composable
private fun ReadAloud(vm: AppVm, w: Word) {
    val listen = rememberMic(vm)
    val wordTarget = w.en.first()
    Column(Modifier.fillMaxWidth()) {
        Label("Luyện phát âm")
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MicChip("Đọc từ", vm.listening && vm.speakTarget == wordTarget, Modifier.weight(1f)) { listen(wordTarget) }
            if (w.ex.isNotBlank()) {
                MicChip("Đọc câu", vm.listening && vm.speakTarget == w.ex, Modifier.weight(1f)) { listen(w.ex) }
            }
        }
        vm.speakTarget?.let { t ->
            if (t == wordTarget || t == w.ex) {
                Spacer(Modifier.height(12.dp))
                SpeechPanel(vm, t)
            }
        }
    }
}

/** Trả về hàm bắt đầu/dừng nghe, tự xin quyền micro khi cần. */
@Composable
private fun rememberMic(vm: AppVm): (String) -> Unit {
    val context = LocalContext.current
    var pending by remember { mutableStateOf("") }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.toggleListening(pending) else vm.permissionDenied(pending)
    }
    return { target ->
        val has = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (has) vm.toggleListening(target) else { pending = target; launcher.launch(Manifest.permission.RECORD_AUDIO) }
    }
}

@Composable
private fun MicChip(text: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (active) Ink else Line),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (active) Ink else Color.White,
            contentColor = if (active) Color.White else Ink,
        ),
        modifier = modifier.height(48.dp),
    ) {
        Icon(MicIcon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (active) "Dừng" else text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SpeechPanel(vm: AppVm, target: String) {
    run {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(Soft).padding(16.dp),
        ) {
            val r = vm.speechResult
            val err = vm.speechError
            when {
                vm.listening -> {
                    Label("Đang nghe… đọc to rồi bấm Dừng (hoặc chờ tự dừng)")
                    if (vm.partialHeard.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(vm.partialHeard, fontSize = 16.sp, color = Ink)
                    }
                }
                err != null -> Text(err, fontSize = 14.sp, lineHeight = 20.sp, color = Bad)
                r != null -> {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "${r.score}", fontSize = 40.sp, lineHeight = 40.sp, fontWeight = FontWeight.SemiBold,
                            color = if (r.score >= 70) Good else if (r.score >= 40) Ink else Bad,
                        )
                        Text("/100", fontSize = 14.sp, color = Muted, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(Pronunciation.verdict(r.score), fontSize = 15.sp, color = Ink, modifier = Modifier.padding(bottom = 4.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(marked(r), fontSize = 17.sp, lineHeight = 26.sp)
                    Spacer(Modifier.height(8.dp))
                    Label("Máy nghe được: " + r.heard.ifBlank { "(không có)" })
                }
                else -> Label(target)
            }
        }
    }
}

/** Tô xanh từ đọc đúng, đỏ gạch chân từ máy không nhận ra. */
private fun marked(r: SpeechScore): AnnotatedString = buildAnnotatedString {
    r.marks.forEachIndexed { i, m ->
        if (i > 0) append(" ")
        val start = length
        append(m.text)
        addStyle(
            if (m.ok) SpanStyle(color = Good)
            else SpanStyle(color = Bad, fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline),
            start, length,
        )
    }
}

@Composable
fun Practice(vm: AppVm) {
    BackHandler { vm.goHome() }
    val w = vm.practiceWord
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.goHome() }) {
                Icon(Icons.Filled.Close, contentDescription = "Đóng", tint = Ink)
            }
            Text("Luyện phát âm", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        if (w == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Label("Không có từ nào để luyện.")
            }
            return@Column
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        w.en.joinToString(", "), fontSize = 32.sp, lineHeight = 40.sp,
                        fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    SpeakButton("Nghe từ") { vm.speak(w) }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    listOfNotNull(w.type.ifBlank { null }, w.level.ifBlank { null }, w.vi).joinToString(" · "),
                    fontSize = 16.sp, color = Muted,
                )
            }
            if (w.ex.isNotBlank()) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Soft).padding(16.dp)) {
                    Label("Câu để đọc")
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(highlight(w.ex, w.en), fontSize = 18.sp, lineHeight = 26.sp, color = Ink)
                            if (w.exVi.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(w.exVi, fontSize = 13.sp, lineHeight = 20.sp, color = Muted)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        SpeakButton("Nghe câu", background = Color.White) { vm.speakExample(w) }
                    }
                }
            }
            ReadAloud(vm, w)
            Label("Mẹo: nghe mẫu trước, rồi đọc to, rõ, ở nơi yên tĩnh. Điểm dựa trên việc máy nhận ra đúng từng từ.")
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(16.dp))
        Primary("Câu khác", Modifier.fillMaxWidth()) { vm.nextPractice() }
    }
}

// ---------------------------------------------------------------- Tin hôm nay

@Composable
fun NewsList(vm: AppVm) {
    BackHandler { vm.goHome() }
    val list = vm.newsList.filter { vm.newsTopic == null || it.topic == vm.newsTopic }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.goHome() }) { Icon(Icons.Filled.Close, contentDescription = "Đóng", tint = Ink) }
            Text("Tin hôm nay", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (vm.newsLoading) {
                CircularProgressIndicator(color = Ink, strokeWidth = 2.dp, modifier = Modifier.padding(12.dp).size(24.dp))
            } else {
                IconButton(onClick = { vm.refreshNews() }) { Icon(Icons.Filled.Refresh, contentDescription = "Tải lại", tint = Ink) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Track).padding(4.dp)) {
            Segment("Tất cả", vm.newsTopic == null, Modifier.weight(1f)) { vm.newsTopic = null }
            for (t in Topic.entries) Segment(t.label, vm.newsTopic == t, Modifier.weight(1f)) { vm.newsTopic = t }
        }
        vm.newsMessage?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, fontSize = 13.sp, color = Bad)
        }
        Spacer(Modifier.height(8.dp))
        if (list.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Label(if (vm.newsLoading) "Đang tải tin…" else "Chưa có tin. Bấm nút tải lại ở góc trên.")
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                items(list, key = { it.id }) { a ->
                    val read = a.id in vm.readIds
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                            .pointerInput(a.id) { detectTapGestures { vm.openArticle(a) } }
                            .padding(vertical = 16.dp),
                    ) {
                        Label("${a.source} · ${a.topic.label} · ${ago(a.date)}")
                        Spacer(Modifier.height(6.dp))
                        Text(
                            a.title, fontSize = 17.sp, lineHeight = 24.sp,
                            fontWeight = if (read) FontWeight.Normal else FontWeight.SemiBold,
                            color = if (read) Muted else Ink, maxLines = 3, overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        Label("Khoảng ${((a.words + 149) / 150).coerceAtLeast(1)} phút đọc" + if (read) " · đã mở" else "")
                    }
                    HorizontalDivider(color = Line)
                }
            }
        }
    }
}

private fun ago(t: Long): String {
    if (t <= 0) return ""
    val m = (System.currentTimeMillis() - t) / 60_000
    return when {
        m < 1 -> "vừa xong"
        m < 60 -> "$m phút trước"
        m < 24 * 60 -> "${m / 60} giờ trước"
        m < 48 * 60 -> "hôm qua"
        else -> java.time.Instant.ofEpochMilli(t).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"))
    }
}

@Composable
fun ArticleView(vm: AppVm) {
    BackHandler { vm.backToNews() }
    val a = vm.article ?: return
    val context = LocalContext.current
    val listen = rememberMic(vm)
    val chunk = vm.chunks.getOrNull(vm.chunkIndex) ?: ""
    val total = vm.chunks.size
    val last = vm.chunkIndex >= total - 1
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.backToNews() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = Ink)
            }
            Text(a.source, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Label("${vm.chunkIndex + 1} / $total")
        }
        Spacer(Modifier.height(4.dp))
        Bar(if (total == 0) 0f else (vm.chunkIndex + 1f) / total)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            Text(a.title, fontSize = 15.sp, lineHeight = 21.sp, color = Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Soft).padding(16.dp)) {
                TappableText(vm, chunk)
                Spacer(Modifier.height(12.dp))
                Label("Chạm vào một từ để tra nghĩa hoặc thêm vào ôn")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                SpeakButton("Nghe đoạn này") { vm.speakText(chunk) }
                Spacer(Modifier.width(12.dp))
                MicChip("Đọc đoạn này", vm.listening && vm.speakTarget == chunk, Modifier.weight(1f)) { listen(chunk) }
            }
            if (vm.speakTarget == chunk) SpeechPanel(vm, chunk)
            vm.pick?.let { p -> if (p.chunk == vm.chunkIndex) WordCard(vm, p) }
            Column {
                Label(listOf("Nguồn: ${a.source}", a.author.ifBlank { null }, sourceLicense(a.source)).filterNotNull().joinToString(" · "))
                TextButton(
                    onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(a.link))) } },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                ) { Text("Mở bài gốc", fontSize = 13.sp, color = Ink, textDecoration = TextDecoration.Underline) }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Secondary("Trước", Modifier.weight(1f), enabled = vm.chunkIndex > 0) { vm.moveChunk(-1) }
            Primary(if (last) "Xong" else "Tiếp", Modifier.weight(2f)) { if (last) vm.backToNews() else vm.moveChunk(1) }
        }
    }
}

private fun sourceLicense(name: String) = SOURCES.firstOrNull { it.name == name }?.license

/** Đoạn văn chạm được từng từ; từ đang chọn được tô nền. */
@Composable
private fun TappableText(vm: AppVm, text: String) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val sel = vm.pick?.takeIf { it.chunk == vm.chunkIndex }?.range
    val styled = buildAnnotatedString {
        append(text)
        if (sel != null && sel.last < text.length) {
            addStyle(SpanStyle(background = Color(0xFFFFE9A8), fontWeight = FontWeight.SemiBold), sel.first, sel.last + 1)
        }
    }
    Text(
        styled, fontSize = 19.sp, lineHeight = 30.sp, color = Ink,
        onTextLayout = { layout = it },
        modifier = Modifier.fillMaxWidth().pointerInput(text) {
            detectTapGestures { pos ->
                val l = layout ?: return@detectTapGestures
                TextKit.wordAt(text, l.getOffsetForPosition(pos))?.let { vm.pickWord(text, it) }
            }
        },
    )
}

/** Thẻ tra từ: từ có sẵn thì đưa vào ôn; từ mới thì nhập nghĩa để thêm. */
@Composable
private fun WordCard(vm: AppVm, p: WordPick) {
    val context = LocalContext.current
    run {
        run {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Line, RoundedCornerShape(12.dp)).padding(16.dp),
            ) {
                val w = p.match
                if (w != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(w.en.joinToString(", "), fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                listOfNotNull(w.type.ifBlank { null }, w.level.ifBlank { null }, w.vi).joinToString(" · "),
                                fontSize = 15.sp, color = Muted,
                            )
                        }
                        SpeakButton("Nghe từ", background = Color.White) { vm.speak(w) }
                        IconButton(onClick = { vm.pick = null }) { Icon(Icons.Filled.Close, contentDescription = "Đóng", tint = Muted) }
                    }
                    Spacer(Modifier.height(12.dp))
                    val c = vm.cardOf(w)
                    val today = vm.repo.today()
                    val status = when {
                        c == null || c.level < 1 -> "Chưa học"
                        c.level >= Srs.MASTERED -> "Đã thuộc"
                        else -> "Đang ở Cấp ${c.level}"
                    }
                    Label(status)
                    Spacer(Modifier.height(12.dp))
                    if (c != null && c.level >= 1 && c.due <= today) {
                        Text("Đã có trong lượt ôn hôm nay.", fontSize = 14.sp, color = Good)
                    } else {
                        Primary("Thêm vào ôn hôm nay", Modifier.fillMaxWidth()) { vm.queueToday(w) }
                    }
                } else {
                    var en by remember(p) { mutableStateOf(p.token.lowercase()) }
                    var vi by remember(p) { mutableStateOf("") }
                    var type by remember(p) { mutableStateOf("") }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.token, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Label("Chưa có trong danh sách Oxford – nhập nghĩa để tự thêm")
                        }
                        IconButton(onClick = { vm.pick = null }) { Icon(Icons.Filled.Close, contentDescription = "Đóng", tint = Muted) }
                    }
                    Spacer(Modifier.height(12.dp))
                    SmallField(en, { en = it }, "Từ tiếng Anh (dạng gốc)")
                    Spacer(Modifier.height(8.dp))
                    SmallField(vi, { vi = it }, "Nghĩa tiếng Việt")
                    Spacer(Modifier.height(8.dp))
                    SmallField(type, { type = it }, "Loại từ (không bắt buộc)")
                    Spacer(Modifier.height(8.dp))
                    Label("Câu ví dụ: ${p.sentence}")
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Secondary("Tra Google Dịch", Modifier.weight(1f)) {
                            val url = "https://translate.google.com/?sl=en&tl=vi&op=translate&text=" + Uri.encode(p.token)
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        }
                        Primary("Thêm", Modifier.weight(1f), enabled = en.isNotBlank() && vi.isNotBlank()) {
                            vm.addCustomWord(en, vi, type, p.sentence)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallField(value: String, onChange: (String) -> Unit, hint: String) {
    OutlinedTextField(
        value = value, onValueChange = onChange, singleLine = true,
        placeholder = { Text(hint, color = Faint, fontSize = 15.sp) },
        textStyle = TextStyle(fontSize = 15.sp, color = Ink),
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Ink, unfocusedBorderColor = Line, cursorColor = Ink,
            focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
        ),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
    )
}

// ---------------------------------------------------------------- Hết phiên ôn

@Composable
fun Done(vm: AppVm) {
    BackHandler { vm.goHome() }
    val next = remember(vm.version) { vm.stats().next }
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(48.dp))
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center) {
            Label("Xong phiên ôn tập")
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${vm.reviewCorrect}", fontSize = 64.sp, lineHeight = 64.sp, fontWeight = FontWeight.SemiBold)
                Text("/${vm.reviewTotal}", fontSize = 64.sp, lineHeight = 64.sp, fontWeight = FontWeight.SemiBold, color = Muted)
            }
            Spacer(Modifier.height(8.dp))
            Text("từ trả lời đúng", fontSize = 16.sp, color = Muted)
            Spacer(Modifier.height(32.dp))
            StatRow("Lên cấp", "${vm.reviewCorrect}")
            HorizontalDivider(color = Track)
            StatRow("Về Cấp 1", "${vm.reviewTotal - vm.reviewCorrect}")
            HorizontalDivider(color = Track)
            StatRow("Lần ôn tiếp theo", next?.replaceFirstChar { it.uppercase() } ?: "—")
        }
        Primary("Về trang chủ", Modifier.fillMaxWidth()) { vm.goHome() }
        Spacer(Modifier.height(12.dp))
        Secondary("Học từ mới", Modifier.fillMaxWidth()) { vm.startLearn() }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------------- Cài đặt

@Composable
fun Settings(vm: AppVm) {
    BackHandler { vm.goHome() }
    var confirmReset by remember { mutableStateOf(false) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(vm::exportTo)
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(vm::importFrom)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.goHome() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = Ink)
            }
            Text("Cài đặt", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(24.dp))
        Label("Giọng đọc")
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFF2F2F2)).padding(4.dp),
        ) {
            Segment("Anh-Mỹ", !vm.voiceUk, Modifier.weight(1f)) { vm.changeVoice(false) }
            Spacer(Modifier.width(4.dp))
            Segment("Anh-Anh", vm.voiceUk, Modifier.weight(1f)) { vm.changeVoice(true) }
        }
        Spacer(Modifier.height(16.dp))
        Toggle("Tự đọc sau khi trả lời", null, vm.autoSpeak, vm::changeAutoSpeak)
        HorizontalDivider(color = Track)
        Toggle("Cho phép sai 1 ký tự", "Áp dụng cho từ từ 4 chữ cái", vm.allowTypo, vm::changeAllowTypo)
        HorizontalDivider(color = Track)
        Spacer(Modifier.height(24.dp))
        Label("Sao lưu tiến độ")
        Spacer(Modifier.height(12.dp))
        Secondary("Xuất file sao lưu", Modifier.fillMaxWidth()) {
            exporter.launch("tuvung-saoluu-${LocalDate.now()}.json")
        }
        Spacer(Modifier.height(12.dp))
        Secondary("Nhập file sao lưu", Modifier.fillMaxWidth()) {
            importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*"))
        }
        Spacer(Modifier.height(48.dp))
        TextButton(onClick = { confirmReset = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Xóa toàn bộ tiến độ", fontSize = 16.sp, color = Bad)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Oxford 3000 & 5000 · ${vm.repo.words.size} mục", fontSize = 13.sp, color = Muted,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Xóa toàn bộ tiến độ?") },
            text = { Text("Mọi từ đã học và lịch ôn sẽ bị xóa, không thể hoàn tác. Nên xuất file sao lưu trước.") },
            confirmButton = {
                TextButton(onClick = { confirmReset = false; vm.resetAll() }) { Text("Xóa", color = Bad) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Hủy", color = Ink) }
            },
            containerColor = Color.White,
        )
    }
}

@Composable
private fun Segment(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Color.White else Color.Transparent,
            contentColor = if (selected) Ink else Muted,
        ),
        elevation = null,
        modifier = modifier.height(44.dp),
    ) {
        Text(text, fontSize = 16.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun Toggle(title: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp)
            if (sub != null) {
                Spacer(Modifier.height(4.dp))
                Label(sub)
            }
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = Ink, checkedThumbColor = Color.White,
                uncheckedTrackColor = Track, uncheckedThumbColor = Muted, uncheckedBorderColor = Line,
            ),
        )
    }
}

// ---------------------------------------------------------------- Thành phần chung

@Composable
private fun Label(text: String, modifier: Modifier = Modifier) =
    Text(text, fontSize = 13.sp, color = Muted, modifier = modifier)

@Composable
private fun Bar(fraction: Float) {
    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Track)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f)).background(Ink))
    }
}

@Composable
private fun Primary(text: String, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Ink, contentColor = Color.White,
            disabledContainerColor = Color(0xFFCCCCCC), disabledContentColor = Color.White,
        ),
        modifier = modifier.height(56.dp),
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Secondary(text: String, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Line),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink),
        modifier = modifier.height(56.dp),
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Biểu tượng micro. */
private val MicIcon: ImageVector by lazy {
    ImageVector.Builder("mic", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(12f, 2.5f)
            curveTo(10.3f, 2.5f, 9f, 3.8f, 9f, 5.5f); lineTo(9f, 11.5f)
            curveTo(9f, 13.2f, 10.3f, 14.5f, 12f, 14.5f)
            curveTo(13.7f, 14.5f, 15f, 13.2f, 15f, 11.5f); lineTo(15f, 5.5f)
            curveTo(15f, 3.8f, 13.7f, 2.5f, 12f, 2.5f); close()
        }
        path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
            moveTo(6f, 11f); curveTo(6f, 14.5f, 8.7f, 17.5f, 12f, 17.5f)
            curveTo(15.3f, 17.5f, 18f, 14.5f, 18f, 11f)
            moveTo(12f, 17.5f); lineTo(12f, 21f)
            moveTo(9f, 21f); lineTo(15f, 21f)
        }
    }.build()
}

/** Biểu tượng loa (vẽ tay để không cần thư viện icon mở rộng). */
private val SpeakerIcon: ImageVector by lazy {
    ImageVector.Builder("speaker", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(11f, 5f); lineTo(6f, 9f); lineTo(3f, 9f); lineTo(3f, 15f)
            lineTo(6f, 15f); lineTo(11f, 19f); close()
        }
        path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
            moveTo(15.5f, 8.5f); quadTo(18f, 12f, 15.5f, 15.5f)
            moveTo(18.5f, 5.5f); quadTo(23f, 12f, 18.5f, 18.5f)
        }
    }.build()
}
