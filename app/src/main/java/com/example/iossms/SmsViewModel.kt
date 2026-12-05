package com.example.iossms

import android.app.Application
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SmsViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = SmsRepository(app)
    private var all: List<Sms> = emptyList()

    var convos by mutableStateOf<List<Convo>>(emptyList()); private set
    var messages by mutableStateOf<List<Sms>>(emptyList()); private set
    /** null = لیست گفتگوها، "" = پیام جدید، غیر از این = شماره‌ی گفتگوی باز */
    var openAddress by mutableStateOf<String?>(null); private set
    var pendingText = ""
    var query by mutableStateOf("")

    /** لیست گفتگوها بعد از اعمال جستجو (روی نام، شماره و متن همه‌ی پیام‌ها) */
    val shownConvos: List<Convo>
        get() {
            val q = query.trim()
            if (q.isEmpty()) return convos
            return convos.filter { c ->
                c.name.contains(q, true) || c.address.contains(q, true) ||
                    all.any { normKey(it.address) == c.key && it.body.contains(q, true) }
            }
        }

    private val obs = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) { refresh() }
    }

    init {
        app.contentResolver.registerContentObserver(Uri.parse("content://sms"), true, obs)
    }

    override fun onCleared() {
        getApplication<Application>().contentResolver.unregisterContentObserver(obs)
    }

    fun refresh() {
        viewModelScope.launch {
            val (a, c) = withContext(Dispatchers.IO) {
                val list = repo.loadAll()
                list to repo.convos(list)
            }
            all = a
            convos = c
            recompute()
        }
    }

    private fun recompute() {
        val o = openAddress
        messages = if (o.isNullOrEmpty()) emptyList()
        else {
            val k = normKey(o)
            all.filter { normKey(it.address) == k }.sortedBy { it.date }
        }
    }

    fun open(a: String) {
        openAddress = a
        recompute()
        if (a.isNotEmpty()) viewModelScope.launch(Dispatchers.IO) { repo.markRead(a) }
        refresh()
    }

    fun openNew() { pendingText = ""; open("") }

    fun close() { openAddress = null; messages = emptyList(); pendingText = "" }

    fun nameOf(address: String): String =
        convos.firstOrNull { it.key == normKey(address) }?.name ?: address

    fun send(to: String, text: String) {
        val t = to.trim()
        val body = text.trim()
        if (t.isEmpty() || body.isEmpty()) return
        if (openAddress == "") openAddress = t
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { repo.send(t, body) }
            if (!ok) Toast.makeText(getApplication(), "ارسال نشد", Toast.LENGTH_SHORT).show()
            refresh()
        }
    }

    fun deleteMessage(id: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.deleteIds(listOf(id)) }
            refresh()
        }
    }

    fun deleteConvo(key: String) {
        val ids = all.filter { normKey(it.address) == key }.map { it.id }
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.deleteIds(ids) }
            refresh()
        }
    }
}
