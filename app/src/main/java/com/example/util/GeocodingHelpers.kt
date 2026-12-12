package com.example.util

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

private val PLUS_CODE_REGEX = Regex("^[23456789CFGHJMPQRVWX]{4,8}\\+[23456789CFGHJMPQRVWX]{2,4}$", RegexOption.IGNORE_CASE)

internal fun isLikelyPlusCode(part: String): Boolean {
    val token = part.trim().substringBefore(" ")
    return PLUS_CODE_REGEX.matches(token)
}

fun formatReadableAddressParts(
    featureName: String?,
    thoroughfare: String?,
    subLocality: String?,
    locality: String?,
    subAdminArea: String?,
    adminArea: String?,
    postalCode: String?,
    addressLine0: String?
): String? {
    val parts = mutableListOf<String>()
    fun addUnique(raw: String?) {
        val clean = raw?.trim()?.trim(',') ?: return
        if (clean.isBlank() || isLikelyPlusCode(clean)) return
        if (clean.equals("India", ignoreCase = true)) return
        if (clean.equals("Unnamed Road", ignoreCase = true)) return
        val alreadyIncluded = parts.any {
            it.equals(clean, ignoreCase = true) || it.contains(clean, ignoreCase = true)
        }
        if (!alreadyIncluded) {
            parts.add(clean)
        }
    }

    addUnique(featureName)
    addUnique(thoroughfare)
    addUnique(subLocality)
    addUnique(locality)
    if (parts.size < 2) {
        addUnique(subAdminArea)
    }
    addUnique(adminArea)
    val pin = postalCode?.trim()?.takeIf { it.isNotBlank() }

    val combined = when {
        parts.isNotEmpty() -> {
            val base = parts.joinToString(", ")
            if (pin != null && !base.contains(pin)) "$base - $pin" else base
        }
        !addressLine0.isNullOrBlank() -> {
            addressLine0
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.equals("India", ignoreCase = true) && !isLikelyPlusCode(it) }
                .distinctBy { it.lowercase(Locale.ROOT) }
                .joinToString(", ")
                .ifBlank { addressLine0.trim() }
        }
        else -> null
    }
    return combined?.takeIf { it.isNotBlank() }
}

private fun formatAndroidAddress(address: Address): String? {
    val line0 = runCatching { address.getAddressLine(0) }.getOrNull()
    return formatReadableAddressParts(
        featureName = address.featureName,
        thoroughfare = address.thoroughfare,
        subLocality = address.subLocality,
        locality = address.locality,
        subAdminArea = address.subAdminArea,
        adminArea = address.adminArea,
        postalCode = address.postalCode,
        addressLine0 = line0
    )
}

fun buildGeocodeSearchQueries(address: String, locality: String): List<String> {
    val cleanAddress = address.trim()
    val cleanLocality = locality.trim().takeUnless { it.equals("Other Areas", ignoreCase = true) }.orEmpty()
    val queries = mutableListOf<String>()

    fun addQuery(parts: List<String>) {
        val deduped = mutableListOf<String>()
        parts.forEach { raw ->
            val piece = raw.trim().trim(',')
            if (piece.isNotBlank() && deduped.none { it.equals(piece, ignoreCase = true) }) {
                deduped.add(piece)
            }
        }
        val joined = deduped.joinToString(", ")
        if (joined.isNotBlank() && queries.none { it.equals(joined, ignoreCase = true) }) {
            queries.add(joined)
        }
    }

    if (cleanAddress.isNotBlank()) {
        val hasDistrict = cleanAddress.contains("Mancherial", ignoreCase = true) ||
            cleanLocality.contains("Mancherial", ignoreCase = true)
        addQuery(
            buildList {
                add(cleanAddress)
                if (cleanLocality.isNotBlank() && !cleanAddress.contains(cleanLocality, ignoreCase = true)) {
                    add(cleanLocality)
                }
                if (!hasDistrict) add("Mancherial")
                add("Telangana")
                add("India")
            }
        )

        // Strip house/door prefix (e.g. "H.No 4-2-10, ...") for better street/colony geocoding
        val withoutHouseNo = cleanAddress
            .replace(Regex("(?i)\\b(h\\.?\\s*no\\.?|d\\.?\\s*no\\.?|house\\s*no\\.?|flat\\s*no\\.?|plot\\s*no\\.?)[:\\s#-]*[0-9a-zA-Z/-]+,?\\s*"), "")
            .trim()
            .trim(',')
        if (withoutHouseNo.isNotBlank() && !withoutHouseNo.equals(cleanAddress, ignoreCase = true)) {
            addQuery(
                buildList {
                    add(withoutHouseNo)
                    if (cleanLocality.isNotBlank() && !withoutHouseNo.contains(cleanLocality, ignoreCase = true)) {
                        add(cleanLocality)
                    }
                    if (!hasDistrict) add("Mancherial")
                    add("Telangana")
                    add("India")
                }
            )
        }
    }

    if (cleanLocality.isNotBlank()) {
        val hasDistrict = cleanLocality.contains("Mancherial", ignoreCase = true)
        addQuery(
            buildList {
                add(cleanLocality)
                if (!hasDistrict) add("Mancherial")
                add("Telangana")
                add("India")
            }
        )
    }

    return queries
}

private fun isWithinTelanganaRegion(lat: Double, lng: Double): Boolean {
    return lat in 15.8..20.1 && lng in 77.0..81.6
}

@Suppress("DEPRECATION")
suspend fun reverseGeocodeAddress(context: Context, lat: Double, lng: Double): String? {
    if (!Geocoder.isPresent()) return null
    val geocoder = Geocoder(context, Locale.getDefault())
    val addresses: List<Address> = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(lat, lng, 3, object : Geocoder.GeocodeListener {
                    override fun onGeocode(results: MutableList<Address>) {
                        if (cont.isActive) cont.resume(results)
                    }

                    override fun onError(errorMessage: String?) {
                        if (cont.isActive) cont.resume(emptyList())
                    }
                })
            }
        } else {
            withContext(Dispatchers.IO) {
                geocoder.getFromLocation(lat, lng, 3).orEmpty()
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
    return addresses.firstNotNullOfOrNull(::formatAndroidAddress)
}

@Suppress("DEPRECATION")
suspend fun forwardGeocodeAddress(
    context: Context,
    addressQuery: String,
    locality: String = ""
): Pair<Double, Double>? {
    if (!Geocoder.isPresent()) return null
    val queries = buildGeocodeSearchQueries(addressQuery, locality)
    if (queries.isEmpty()) return null
    val geocoder = Geocoder(context, Locale.getDefault())

    for (query in queries) {
        val matches: List<Address> = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocationName(query, 5, object : Geocoder.GeocodeListener {
                        override fun onGeocode(results: MutableList<Address>) {
                            if (cont.isActive) cont.resume(results)
                        }

                        override fun onError(errorMessage: String?) {
                            if (cont.isActive) cont.resume(emptyList())
                        }
                    })
                }
            } else {
                withContext(Dispatchers.IO) {
                    geocoder.getFromLocationName(query, 5).orEmpty()
                }
            }
        } catch (_: Exception) {
            emptyList()
        }

        val regional = matches.firstOrNull { isWithinTelanganaRegion(it.latitude, it.longitude) }
        if (regional != null) {
            return regional.latitude to regional.longitude
        }
    }
    return null
}
