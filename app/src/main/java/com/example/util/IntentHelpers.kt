package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

fun formatInr(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"))
    return "₹${formatter.format(amount)}"
}

fun formatPostedDate(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Just now"
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    return sdf.format(date)
}

fun buildDialUriString(phone: String): String? {
    val clean = phone.replace(Regex("[^0-9+]"), "")
    return if (clean.isBlank()) null else "tel:$clean"
}

fun buildWhatsAppUrlString(phone: String, roomTitle: String): String? =
    buildWhatsAppDirectUrlString(
        phone = phone,
        customMessage = "Hello! I saw your room \"$roomTitle\" on Mancherial To-Let. Is it available?"
    )

fun buildWhatsAppDirectUrlString(phone: String, customMessage: String): String? {
    val digits = phone.filter { it.isDigit() }
    if (digits.isBlank()) return null
    val international = if (digits.length == 10) "91$digits" else digits
    val message = java.net.URLEncoder.encode(customMessage, "UTF-8").replace("+", "%20")
    return "https://wa.me/$international?text=$message"
}

fun dialPhone(context: Context, phone: String) {
    val uriString = buildDialUriString(phone)
    if (uriString == null) {
        Toast.makeText(context, "Phone number unavailable", Toast.LENGTH_SHORT).show()
        return
    }
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse(uriString))
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(context, "No dialer app found", Toast.LENGTH_SHORT).show()
    }
}

fun openWhatsApp(context: Context, phone: String, roomTitle: String) {
    openWhatsAppDirect(
        context = context,
        phone = phone,
        customMessage = "Hello! I saw your room \"$roomTitle\" on Mancherial To-Let. Is it available?"
    )
}

fun openWhatsAppDirect(context: Context, phone: String, customMessage: String) {
    val url = buildWhatsAppDirectUrlString(phone, customMessage)
    if (url == null) {
        Toast.makeText(context, "WhatsApp number unavailable", Toast.LENGTH_SHORT).show()
        return
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(context, "Could not open WhatsApp", Toast.LENGTH_SHORT).show()
    }
}

fun buildGoogleMapsGeoUri(
    lat: Double,
    lng: Double,
    label: String,
    addressQuery: String = "",
    useAddressSearchFirst: Boolean = false
): String {
    val cleanQuery = addressQuery.trim()
    return if (useAddressSearchFirst && cleanQuery.isNotBlank()) {
        val encodedQuery = Uri.encode(cleanQuery)
        "geo:0,0?q=$encodedQuery"
    } else {
        val pinLabel = if (cleanQuery.isNotBlank()) "$label — $cleanQuery" else label
        val encodedLabel = Uri.encode(pinLabel.trim())
        "geo:$lat,$lng?q=$lat,$lng($encodedLabel)"
    }
}

fun buildGoogleMapsWebUrl(
    lat: Double,
    lng: Double,
    addressQuery: String = "",
    useAddressSearchFirst: Boolean = false
): String {
    val cleanQuery = addressQuery.trim()
    return if (useAddressSearchFirst && cleanQuery.isNotBlank()) {
        val encoded = java.net.URLEncoder.encode(cleanQuery, "UTF-8").replace("+", "%20")
        "https://www.google.com/maps/search/?api=1&query=$encoded"
    } else {
        "https://www.google.com/maps/search/?api=1&query=$lat,$lng"
    }
}

fun openGoogleMaps(
    context: Context,
    lat: Double,
    lng: Double,
    label: String,
    addressQuery: String = "",
    useAddressSearchFirst: Boolean = false
) {
    val geoUri = Uri.parse(buildGoogleMapsGeoUri(lat, lng, label, addressQuery, useAddressSearchFirst))
    val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
    runCatching { context.startActivity(mapIntent) }.onFailure {
        val webUri = Uri.parse(buildGoogleMapsWebUrl(lat, lng, addressQuery, useAddressSearchFirst))
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }.onFailure {
            Toast.makeText(context, "No Maps app found", Toast.LENGTH_SHORT).show()
        }
    }
}

fun buildUpiPaymentUriString(
    upiId: String,
    payeeName: String = "Mancherial To-Let",
    amountInr: Long,
    transactionNote: String
): String? {
    val cleanUpi = upiId.trim()
    if (cleanUpi.isBlank() || !cleanUpi.contains("@")) return null
    val safeAmount = amountInr.coerceAtLeast(1L)
    val pn = java.net.URLEncoder.encode(payeeName.trim().ifBlank { "Mancherial To-Let" }, "UTF-8").replace("+", "%20")
    val tn = java.net.URLEncoder.encode(transactionNote.trim().ifBlank { "Mancherial To-Let Pass" }, "UTF-8").replace("+", "%20")
    return "upi://pay?pa=$cleanUpi&pn=$pn&am=$safeAmount&cu=INR&tn=$tn"
}

fun openUpiPaymentApp(
    context: Context,
    upiId: String,
    amountInr: Long,
    transactionNote: String
) {
    val uriStr = buildUpiPaymentUriString(upiId = upiId, amountInr = amountInr, transactionNote = transactionNote)
    if (uriStr == null) {
        Toast.makeText(context, "Pay to Support phone or UPI ID shown above", Toast.LENGTH_SHORT).show()
        return
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriStr))
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(context, "No UPI app (PhonePe/GPay/Paytm) found on this device", Toast.LENGTH_SHORT).show()
    }
}
