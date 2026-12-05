package com.example.iossms

data class Sms(val id: Long, val address: String, val body: String, val date: Long, val type: Int, val read: Boolean)

data class Convo(val key: String, val address: String, val name: String, val last: String, val date: Long, val unread: Int)

/** شماره‌های مختلفِ یک نفر (مثلاً 0912... و +98912...) را یکی می‌کند */
fun normKey(a: String): String {
    val digits = a.filter { it.isDigit() }
    return if (a.any { it.isLetter() } || digits.length < 4) a.lowercase() else digits.takeLast(9)
}
