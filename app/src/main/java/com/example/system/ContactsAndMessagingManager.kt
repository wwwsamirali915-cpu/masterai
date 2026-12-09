package com.example.system

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat

data class ContactEntry(
    val name: String,
    val phoneNumber: String
)

enum class MessageChannel(val label: String) {
    SMS("SMS"),
    WHATSAPP("WhatsApp"),
    INSTAGRAM("Instagram")
}

data class PendingMessageDraft(
    val channel: MessageChannel,
    val recipientName: String,
    val phoneNumber: String?,
    val messageBody: String
)

class ContactsAndMessagingManager(private val context: Context) {

    fun hasReadContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    fun hasCallPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
            PackageManager.PERMISSION_GRANTED

    fun searchContacts(query: String): List<ContactEntry> {
        if (!hasReadContactsPermission() || query.isBlank()) return emptyList()
        val normalized = query.trim().lowercase()
        val results = mutableListOf<ContactEntry>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext()) {
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val num = if (numIdx >= 0) cursor.getString(numIdx).orEmpty() else ""
                    if (name.isNotBlank() && num.isNotBlank()) {
                        val lowerName = name.lowercase()
                        if (lowerName.contains(normalized) || normalized.contains(lowerName)) {
                            results.add(ContactEntry(name = name, phoneNumber = num))
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
        return results.distinctBy { it.phoneNumber.replace(Regex("[^0-9+]"), "") }.take(8)
    }

    fun initiateCall(phoneNumber: String): Boolean {
        val uri = Uri.parse("tel:${Uri.encode(phoneNumber)}")
        val action = if (hasCallPermission()) Intent.ACTION_CALL else Intent.ACTION_DIAL
        return try {
            val intent = Intent(action, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun dispatchConfirmedMessage(draft: PendingMessageDraft): ActionResult {
        return when (draft.channel) {
            MessageChannel.SMS -> {
                val target = draft.phoneNumber?.takeIf { it.isNotBlank() } ?: ""
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(target)}")).apply {
                    putExtra("sms_body", draft.messageBody)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (startSafe(intent)) {
                    ActionResult.Success("${draft.recipientName} के लिए SMS तैयार होकर खुल गया है।")
                } else {
                    ActionResult.Failure("SMS ऐप उपलब्ध नहीं है।")
                }
            }
            MessageChannel.WHATSAPP -> {
                val digits = draft.phoneNumber?.replace(Regex("[^0-9+]"), "").orEmpty()
                val launched = if (digits.isNotBlank()) {
                    val uri = Uri.parse("https://wa.me/$digits?text=${Uri.encode(draft.messageBody)}")
                    startSafe(Intent(Intent.ACTION_VIEW, uri).apply { setPackage("com.whatsapp") }) ||
                        startSafe(Intent(Intent.ACTION_VIEW, uri))
                } else {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, draft.messageBody)
                        setPackage("com.whatsapp")
                    }
                    startSafe(shareIntent)
                }
                if (launched) {
                    ActionResult.Success("${draft.recipientName} के लिए WhatsApp संदेश तैयार है।")
                } else {
                    ActionResult.Failure("आपके फ़ोन में WhatsApp इंस्टॉल नहीं मिला।")
                }
            }
            MessageChannel.INSTAGRAM -> {
                val igShare = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, draft.messageBody)
                    setPackage("com.instagram.android")
                }
                val launched = startSafe(igShare) ||
                    (context.packageManager.getLaunchIntentForPackage("com.instagram.android")?.let { startSafe(it) } == true)
                if (launched) {
                    ActionResult.Success("Instagram खोला गया है। गोपनीयता नीति के कारण अंतिम Send आपको Instagram में दबाना होगा।")
                } else {
                    ActionResult.Failure("आपके फ़ोन में Instagram इंस्टॉल नहीं मिला।")
                }
            }
        }
    }

    private fun startSafe(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
