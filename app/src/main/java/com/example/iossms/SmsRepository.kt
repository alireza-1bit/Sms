package com.example.iossms

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Telephony
import android.telephony.SmsManager

class SmsRepository(private val ctx: Context) {
    private val names = HashMap<String, String>()

    fun isDefault(): Boolean = Telephony.Sms.getDefaultSmsPackage(ctx) == ctx.packageName

    fun loadAll(): List<Sms> {
        val out = ArrayList<Sms>()
        try {
            ctx.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                arrayOf("_id", "address", "body", "date", "type", "read"),
                null, null, "date DESC"
            )?.use { c ->
                while (c.moveToNext() && out.size < 5000) {
                    out.add(
                        Sms(
                            c.getLong(0), c.getString(1) ?: "", c.getString(2) ?: "",
                            c.getLong(3), c.getInt(4), c.getInt(5) == 1
                        )
                    )
                }
            }
        } catch (e: SecurityException) {
        }
        return out
    }

    fun convos(all: List<Sms>): List<Convo> =
        all.groupBy { normKey(it.address) }.map { (k, list) ->
            val f = list.first()
            Convo(
                k, f.address, nameFor(f.address), f.body, f.date,
                list.count { !it.read && it.type == Telephony.Sms.MESSAGE_TYPE_INBOX }
            )
        }.sortedByDescending { it.date }

    fun nameFor(a: String): String = names.getOrPut(a) {
        try {
            val u = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(a))
            ctx.contentResolver.query(u, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: a
        } catch (e: Exception) {
            a
        }
    }

    fun send(to: String, text: String): Boolean {
        return try {
            val sm = ctx.getSystemService(SmsManager::class.java)
            val parts = sm.divideMessage(text)
            sm.sendMultipartTextMessage(to, null, parts, null, null)
            if (isDefault()) {
                val v = ContentValues().apply {
                    put(Telephony.Sms.ADDRESS, to)
                    put(Telephony.Sms.BODY, text)
                    put(Telephony.Sms.DATE, System.currentTimeMillis())
                    put(Telephony.Sms.READ, 1)
                    put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
                }
                ctx.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, v)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    fun insertInbox(address: String, body: String) {
        val v = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, System.currentTimeMillis())
            put(Telephony.Sms.READ, 0)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
        }
        try {
            ctx.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, v)
        } catch (e: Exception) {
        }
    }

    fun markRead(address: String) {
        try {
            val v = ContentValues().apply { put(Telephony.Sms.READ, 1) }
            ctx.contentResolver.update(Telephony.Sms.Inbox.CONTENT_URI, v, "read=0 AND address=?", arrayOf(address))
        } catch (e: Exception) {
        }
    }

    fun deleteIds(ids: List<Long>) {
        for (id in ids) {
            try {
                ctx.contentResolver.delete(Uri.parse("content://sms/$id"), null, null)
            } catch (e: Exception) {
            }
        }
    }
}
