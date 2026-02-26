package com.grandma.voiceassist

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
/**
 * 拨号与接听电话工具。
 */
object PhoneHelper {

    /**
     * 根据联系人姓名或号码查找号码并拨号。若 nameOrNumber 已是数字则直接拨打。
     * @return true 表示已发起拨号意图
     */
    fun dial(context: Context, nameOrNumber: String): Boolean {
        val number = parseNumber(context, nameOrNumber.trim()) ?: nameOrNumber.trim()
        if (number.isBlank()) return false
        val intent = Intent(Intent.ACTION_CALL).apply { data = Uri.parse("tel:$number") }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }

    /**
     * 从通讯录按姓名查号码，若 input 全为数字则直接返回。
     */
    fun parseNumber(context: Context, input: String): String? {
        if (input.all { it.isDigit() || it == '+' || it == '-' || it == ' ' }) return input.filter { it.isDigit() || it == '+' }.ifBlank { null }
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER)
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_ALTERNATIVE} LIKE ?"
        val selectionArgs = arrayOf("%$input%", "%$input%")
        context.contentResolver.query(uri, projection, selection, selectionArgs, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                if (idx >= 0) return cursor.getString(idx).orEmpty().filter { it.isDigit() || it == '+' }.ifBlank { null }
            }
        }
        return null
    }

    /**
     * 接听来电。Android 8.0+ 使用 TelecomManager.answerRingingCall()，否则尝试反射 ITelephony。
     */
    fun answer(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager ?: return false
            return telecom.answerRingingCall()
        }
        return answerViaReflection(context)
    }

    @Suppress("DEPRECATION")
    private fun answerViaReflection(context: Context): Boolean {
        try {
            val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager ?: return false
            val getITelephony = telephony.javaClass.getDeclaredMethod("getITelephony")
            getITelephony.isAccessible = true
            val iTelephony = getITelephony.invoke(telephony) ?: return false
            val answer = iTelephony.javaClass.getDeclaredMethod("answerRingingCall")
            answer.isAccessible = true
            answer.invoke(iTelephony)
            return true
        } catch (e: Exception) {
            return false
        }
    }
}
