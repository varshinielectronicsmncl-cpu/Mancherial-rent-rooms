package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.i18n.Strings
import com.example.model.AppLanguage
import com.example.model.FURNISHING_OPTIONS
import com.example.model.RENT_FILTER_STEPS
import com.example.model.RoomFilterState
import com.example.model.RoomListing
import com.example.model.UserProfile
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WhatsAppGreen
import com.example.util.dialPhone
import com.example.util.formatInr
import com.example.util.openWhatsApp

@Composable
fun OwnerContactDialog(
    room: RoomListing,
    userProfile: UserProfile?,
    language: AppLanguage,
    isSubmitting: Boolean,
    onSendEnquiry: (name: String, phone: String, message: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(userProfile?.name ?: "") }
    var phone by remember { mutableStateOf(userProfile?.phone ?: "") }
    var message by remember {
        mutableStateOf("Hi ${room.ownerName}, I am interested in \"${room.title}\" in ${room.locality}. When can I visit?")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Contact Owner", fontWeight = FontWeight.Bold)
                Text(
                    text = "${room.ownerName} • ${room.ownerPhone}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (room.ownerVerified) {
                    VerifiedOwnerBadge(language = language)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { dialPhone(context, room.ownerPhone) },
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("dialog_call_button")
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Call")
                    }
                    Button(
                        onClick = { openWhatsApp(context, room.ownerPhone, room.title) },
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("dialog_whatsapp_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("WhatsApp")
                    }
                }
                HorizontalDivider()
                Text(
                    text = "Or send an in-app enquiry:",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Your Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Your Phone Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message to Owner") },
                    minLines = 3,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSendEnquiry(name, phone, message) },
                enabled = !isSubmitting && message.trim().length >= 2,
                modifier = Modifier.testTag("submit_enquiry_button")
            ) {
                Text(if (isSubmitting) "Sending..." else "Send Enquiry")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportListingDialog(
    room: RoomListing,
    isSubmitting: Boolean,
    onSubmitReport: (reason: String, details: String) -> Unit,
    onDismiss: () -> Unit
) {
    val reasons = listOf(
        "Fake Listing",
        "Already Booked",
        "Wrong Rent / Deposit",
        "Wrong Phone Number",
        "Broker / Not Direct Owner",
        "Misleading Photos"
    )
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report Listing", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    reasons.forEach { reason ->
                        FilterChip(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            label = { Text(reason) }
                        )
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Additional details (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmitReport(selectedReason, details) },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("submit_report_button")
            ) {
                Text(if (isSubmitting) "Submitting..." else "Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MoreFiltersBottomSheet(
    filter: RoomFilterState,
    onUpdateFilter: ((RoomFilterState) -> RoomFilterState) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Additional Filters",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onReset) { Text("Reset All") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = filter.minRent?.toString() ?: "",
                    onValueChange = { raw ->
                        val digits = raw.filter(Char::isDigit).take(6)
                        onUpdateFilter { it.copy(minRent = digits.toLongOrNull()) }
                    },
                    label = { Text("Custom Min Rent (₹)") },
                    placeholder = { Text("e.g. 3000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("custom_min_rent_input")
                )
                OutlinedTextField(
                    value = filter.maxRent?.toString() ?: "",
                    onValueChange = { raw ->
                        val digits = raw.filter(Char::isDigit).take(6)
                        onUpdateFilter { it.copy(maxRent = digits.toLongOrNull()) }
                    },
                    label = { Text("Custom Max Rent (₹)") },
                    placeholder = { Text("e.g. 4000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("custom_max_rent_input")
                )
            }

            DropdownSelector(
                label = "Max Advance",
                selectedValue = filter.maxAdvance?.toString() ?: "Any",
                options = listOf("Any", "5000", "10000", "20000", "30000", "50000"),
                onSelected = { valStr ->
                    onUpdateFilter { it.copy(maxAdvance = valStr.toLongOrNull()) }
                },
                displayMapper = { raw -> raw.toLongOrNull()?.let { formatInr(it) } ?: "Any" },
                modifier = Modifier.fillMaxWidth()
            )

            DropdownSelector(
                label = "Furnished / Unfurnished",
                selectedValue = filter.furnishing,
                options = listOf("Any") + FURNISHING_OPTIONS,
                onSelected = { value -> onUpdateFilter { it.copy(furnishing = value) } }
            )

            Text(
                text = "Facilities & Availability",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filter.attachedBathroom,
                    onClick = { onUpdateFilter { it.copy(attachedBathroom = !it.attachedBathroom) } },
                    label = { Text("Attached Bathroom") }
                )
                FilterChip(
                    selected = filter.parkingAvailable,
                    onClick = { onUpdateFilter { it.copy(parkingAvailable = !it.parkingAvailable) } },
                    label = { Text("Parking Available") }
                )
                FilterChip(
                    selected = filter.waterFacility,
                    onClick = { onUpdateFilter { it.copy(waterFacility = !it.waterFacility) } },
                    label = { Text("Water Facility") }
                )
                FilterChip(
                    selected = filter.electricity,
                    onClick = { onUpdateFilter { it.copy(electricity = !it.electricity) } },
                    label = { Text("Electricity") }
                )
                FilterChip(
                    selected = filter.kitchen,
                    onClick = { onUpdateFilter { it.copy(kitchen = !it.kitchen) } },
                    label = { Text("Kitchen") }
                )
                FilterChip(
                    selected = filter.lift,
                    onClick = { onUpdateFilter { it.copy(lift = !it.lift) } },
                    label = { Text("Lift") }
                )
                FilterChip(
                    selected = filter.ac,
                    onClick = { onUpdateFilter { it.copy(ac = !it.ac) } },
                    label = { Text("AC") }
                )
                FilterChip(
                    selected = filter.wifi,
                    onClick = { onUpdateFilter { it.copy(wifi = !it.wifi) } },
                    label = { Text("Wi-Fi") }
                )
                FilterChip(
                    selected = filter.immediateOnly,
                    onClick = { onUpdateFilter { it.copy(immediateOnly = !it.immediateOnly) } },
                    label = { Text("Immediate Availability") }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Show Booked Rooms", style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = filter.showBooked,
                    onCheckedChange = { checked -> onUpdateFilter { it.copy(showBooked = checked) } }
                )
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Apply Filters", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
