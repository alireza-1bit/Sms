package com.example.iossms

import android.provider.Telephony
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val IosBlue = Color(0xFF007AFF)
private val Grey = Color(0xFF8E8E93)
private val Red = Color(0xFFFF3B30)

@Composable
fun IosTheme(content: @Composable () -> Unit) {
    val scheme = if (isSystemInDarkTheme())
        darkColorScheme(primary = IosBlue, background = Color.Black, surface = Color(0xFF1C1C1E),
            onBackground = Color.White, onSurface = Color.White)
    else
        lightColorScheme(primary = IosBlue, background = Color.White, surface = Color(0xFFF2F2F7),
            onBackground = Color.Black, onSurface = Color.Black)
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
fun Root(
    vm: SmsViewModel, hasPerms: Boolean, isDefault: Boolean,
    onPerms: () -> Unit, onRole: () -> Unit, onSettings: () -> Unit
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when {
            !(hasPerms && isDefault) -> SetupScreen(hasPerms, isDefault, onPerms, onRole, onSettings)
            vm.openAddress != null -> {
                BackHandler { vm.close() }
                ChatScreen(vm)
            }
            else -> ConvoList(vm)
        }
    }
}

@Composable
fun StatusRow(ok: Boolean, label: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (ok) "✓" else "✗", color = if (ok) Color(0xFF34C759) else Red, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(10.dp))
        Text(label, fontSize = 16.sp)
    }
}

@Composable
fun SetupScreen(
    hasPerms: Boolean, isDefault: Boolean,
    onPerms: () -> Unit, onRole: () -> Unit, onSettings: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("💬", fontSize = 72.sp)
        Spacer(Modifier.height(16.dp))
        Text("پیام‌ها", fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "برای ارسال و دریافت پیامک، این دو مرحله لازم است:",
            color = Grey, textAlign = TextAlign.Center, fontSize = 16.sp
        )
        Spacer(Modifier.height(20.dp))
        StatusRow(hasPerms, "۱) مجوز دسترسی به پیامک")
        StatusRow(isDefault, "۲) برنامه‌ی پیش‌فرض پیامک")
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { if (!hasPerms) onPerms() else onRole() },
            colors = ButtonDefaults.buttonColors(containerColor = IosBlue, contentColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(
                if (!hasPerms) "اجازه‌ی دسترسی" else "پیش‌فرض کردن برنامه",
                fontSize = 17.sp, fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onSettings) { Text("باز کردن تنظیمات برنامه", color = IosBlue) }
        Spacer(Modifier.height(8.dp))
        Text(
            "اگر مجوز یا پیش‌فرض شدن کار نکرد: تنظیمات برنامه ← سه نقطه‌ی بالا ← Allow restricted settings",
            color = Grey, textAlign = TextAlign.Center, fontSize = 13.sp
        )
    }
}

@Composable
fun Avatar(name: String, size: Int) {
    val ch = name.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "#"
    Box(
        Modifier.size(size.dp).clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFA5ABB8), Color(0xFF858993)))),
        contentAlignment = Alignment.Center
    ) { Text(ch, color = Color.White, fontSize = (size * 0.42).sp, fontWeight = FontWeight.Medium) }
}

private fun fmt(d: Long): String =
    if (DateUtils.isToday(d)) SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(d))
    else SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()).format(Date(d))

@Composable
fun SearchField(value: String, onChange: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("🔍", fontSize = 14.sp)
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text("جستجو", color = Grey, fontSize = 17.sp)
            BasicTextField(
                value = value, onValueChange = onChange, singleLine = true,
                textStyle = TextStyle(color = MaterialTheme.colorScheme.onBackground, fontSize = 17.sp),
                cursorBrush = SolidColor(IosBlue), modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            Text("✕", color = Grey, fontSize = 16.sp, modifier = Modifier.clickable { onChange("") })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConvoList(vm: SmsViewModel) {
    var toDelete by remember { mutableStateOf<Convo?>(null) }
    val list = vm.shownConvos

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("پیام‌ها", fontSize = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface)
                        .clickable { vm.openNew() },
                    contentAlignment = Alignment.Center
                ) { Text("✎", color = IosBlue, fontSize = 18.sp) }
            }
        }
        item { SearchField(vm.query) { vm.query = it } }
        if (list.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(top = 80.dp), contentAlignment = Alignment.Center) {
                    Text(if (vm.query.isBlank()) "پیامی وجود ندارد" else "نتیجه‌ای پیدا نشد", color = Grey)
                }
            }
        }
        items(list, key = { it.key }) { c ->
            Column(
                Modifier.combinedClickable(
                    onClick = { vm.open(c.address) },
                    onLongClick = { toDelete = c }
                )
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Avatar(c.name, 48)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                c.name, fontWeight = FontWeight.SemiBold, fontSize = 17.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                            )
                            Text(fmt(c.date), color = Grey, fontSize = 14.sp)
                            if (c.unread > 0) {
                                Spacer(Modifier.width(8.dp))
                                Box(Modifier.size(10.dp).clip(CircleShape).background(IosBlue))
                            }
                        }
                        Text(c.last, color = Grey, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                HorizontalDivider(Modifier.padding(start = 76.dp), thickness = 0.5.dp, color = Grey.copy(alpha = 0.3f))
            }
        }
    }

    toDelete?.let { c ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("حذف گفتگو؟") },
            text = { Text("همه‌ی پیام‌های «${c.name}» حذف می‌شود.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteConvo(c.key); toDelete = null }) { Text("حذف", color = Red) }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("انصراف") } }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Bubble(m: Sms, onLong: () -> Unit) {
    val out = m.type != Telephony.Sms.MESSAGE_TYPE_INBOX
    val bg = if (out) IosBlue else if (isSystemInDarkTheme()) Color(0xFF262629) else Color(0xFFE9E9EB)
    val fg = if (out) Color.White else MaterialTheme.colorScheme.onBackground
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (out) Arrangement.End else Arrangement.Start
    ) {
        Text(
            m.body, color = fg, fontSize = 17.sp,
            modifier = Modifier.widthIn(max = 290.dp).clip(RoundedCornerShape(20.dp))
                .background(bg)
                .combinedClickable(onClick = {}, onLongClick = onLong)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun ChatScreen(vm: SmsViewModel) {
    val isNew = vm.openAddress == ""
    var to by remember { mutableStateOf(vm.openAddress ?: "") }
    var text by remember { mutableStateOf(vm.pendingText) }
    var selected by remember { mutableStateOf<Sms?>(null) }
    val state = rememberLazyListState()
    val density = LocalDensity.current
    var headerH by remember { mutableStateOf(0.dp) }
    var inputH by remember { mutableStateOf(0.dp) }
    val clipboard = LocalClipboardManager.current
    val onBg = MaterialTheme.colorScheme.onBackground
    val style = TextStyle(color = onBg, fontSize = 17.sp)
    // نوارهای نیمه‌شفاف بالا و پایین؛ پیام‌ها از زیرشان رد می‌شوند
    val glass = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)

    LaunchedEffect(vm.messages.size) {
        if (vm.messages.isNotEmpty()) state.scrollToItem(vm.messages.size - 1)
    }

    Box(Modifier.fillMaxSize().imePadding()) {
        LazyColumn(
            state = state, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = headerH + 8.dp, bottom = inputH + 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(vm.messages, key = { it.id }) { m -> Bubble(m) { selected = m } }
        }

        // هدر شیشه‌ای
        Box(
            Modifier.align(Alignment.TopCenter).fillMaxWidth()
                .onSizeChanged { headerH = with(density) { it.height.toDp() } }
                .background(glass).statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                "‹ پیام‌ها", color = IosBlue, fontSize = 17.sp,
                modifier = Modifier.align(Alignment.CenterStart).clickable { vm.close() }
            )
            if (isNew) {
                Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
                    Text("به: ", color = Grey, fontSize = 17.sp)
                    BasicTextField(
                        value = to, onValueChange = { to = it }, singleLine = true,
                        textStyle = style, cursorBrush = SolidColor(IosBlue),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.widthIn(min = 120.dp, max = 200.dp)
                    )
                }
            } else {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Avatar(vm.nameOf(to), 36)
                    Text(vm.nameOf(to), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // نوار ورودی شناور
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .onSizeChanged { inputH = with(density) { it.height.toDp() } }
                .navigationBarsPadding().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Box(
                Modifier.weight(1f)
                    .shadow(4.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                    .border(0.5.dp, Grey.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                if (text.isEmpty()) Text("پیام", color = Grey, fontSize = 17.sp)
                BasicTextField(
                    value = text, onValueChange = { text = it }, textStyle = style,
                    cursorBrush = SolidColor(IosBlue), maxLines = 5, modifier = Modifier.fillMaxWidth()
                )
            }
            if (text.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(IosBlue)
                        .clickable { vm.send(to, text); text = "" },
                    contentAlignment = Alignment.Center
                ) { Text("↑", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }

    selected?.let { m ->
        AlertDialog(
            onDismissRequest = { selected = null },
            text = { Text(m.body, maxLines = 8, overflow = TextOverflow.Ellipsis) },
            confirmButton = {
                TextButton(onClick = { vm.deleteMessage(m.id); selected = null }) { Text("حذف", color = Red) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { clipboard.setText(AnnotatedString(m.body)); selected = null }) { Text("کپی") }
                    TextButton(onClick = { selected = null }) { Text("انصراف") }
                }
            }
        )
    }
}
