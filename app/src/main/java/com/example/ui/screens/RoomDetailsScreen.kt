package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.util.decodeRoomImageModel
import com.example.i18n.Strings
import com.example.model.AppLanguage
import com.example.model.RoomAvailability
import com.example.model.RoomListing
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.MancherialGradientHeader
import com.example.ui.components.PhysicalInspectionDisclaimerCard
import com.example.ui.components.RentBadge
import com.example.ui.components.RoomLocationMapCard
import com.example.ui.components.StatusChip
import com.example.ui.components.VerifiedOwnerBadge
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldAvailable
import com.example.ui.theme.LavenderBackground
import com.example.ui.theme.LavenderSurfaceVariant
import com.example.ui.theme.PinkDeep
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WhatsAppGreen
import com.example.util.dialPhone
import com.example.util.formatInr
import com.example.util.formatPostedDate
import com.example.util.openWhatsApp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomDetailsScreen(
    room: RoomListing,
    isFavourite: Boolean,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onBack: () -> Unit,
    onRecordView: () -> Unit,
    onToggleFavourite: () -> Unit,
    onOpenContactDialog: () -> Unit,
    onOpenReportDialog: () -> Unit,
    requiresPaidContactPass: Boolean = false,
    onRequirePaidPass: () -> Unit = {}
) {
    val context = LocalContext.current
    LaunchedEffect(room.roomId) {
        onRecordView()
    }

    Scaffold(
        containerColor = LavenderBackground,
        topBar = {
            MancherialGradientHeader(
                title = Strings.viewDetails.get(language),
                subtitle = "${room.locality} • ${room.roomType}",
                language = language,
                onLanguageSelected = onLanguageSelected,
                onBackClick = onBack
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            if (requiresPaidContactPass) onRequirePaidPass()
                            else dialPhone(context, room.ownerPhone)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("details_call_button")
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Call", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            if (requiresPaidContactPass) onRequirePaidPass()
                            else openWhatsApp(context, room.ownerPhone, room.title)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("details_whatsapp_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("WhatsApp", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            if (requiresPaidContactPass) onRequirePaidPass()
                            else onOpenContactDialog()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("details_enquiry_button")
                    ) {
                        Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Enquire", maxLines = 1)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Photo Gallery
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(250.dp)) {
                    if (room.images.isNotEmpty()) {
                        val pagerState = rememberPagerState(pageCount = { room.images.size })
                        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                            val photoSource = room.images[page]
                            val imageModel = remember(photoSource) { decodeRoomImageModel(photoSource) }
                            AsyncImage(
                                model = imageModel,
                                contentDescription = "Room photo ${page + 1}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                error = painterResource(id = R.drawable.img_room_placeholder),
                                placeholder = painterResource(id = R.drawable.img_room_placeholder)
                            )
                        }
                        if (room.images.size > 1) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = "${pagerState.currentPage + 1} / ${room.images.size}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_room_placeholder),
                            contentDescription = room.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.92f)) {
                            IconButton(onClick = onToggleFavourite) {
                                Icon(
                                    imageVector = if (isFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Toggle Favourite",
                                    tint = if (isFavourite) PinkDeep else VioletPrimary
                                )
                            }
                        }
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.92f)) {
                            IconButton(onClick = onOpenReportDialog) {
                                Icon(
                                    imageVector = Icons.Default.Flag,
                                    contentDescription = "Report Listing",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    RentBadge(
                        monthlyRent = room.monthlyRent,
                        modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                    )
                }
            }

            // Title, Badges, Address
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AvailabilityBadge(
                            isAvailable = room.availabilityEnum == RoomAvailability.AVAILABLE,
                            language = language
                        )
                        StatusChip(
                            text = Strings.localizeOption(room.roomType, language),
                            containerColor = LavenderSurfaceVariant,
                            contentColor = VioletPrimary
                        )
                        if (room.ownerVerified) {
                            VerifiedOwnerBadge(language = language)
                        }
                    }

                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = PinkDeep, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${room.locality} — ${room.address}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = "Posted: ${formatPostedDate(room.createdAt)} • Views: ${room.viewCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Financial & Room Specifications Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Rent & Room Details • వివరాలు",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider()
                    SpecRow("Monthly Rent", "${formatInr(room.monthlyRent)} / month")
                    SpecRow(
                        "Advance / Deposit",
                        "${formatInr(room.advanceAmount)} (${if (room.depositRefundable) "Refundable" else "Non-Refundable"})"
                    )
                    SpecRow("Maintenance Charges", if (room.maintenance == 0L) "No extra charges" else "${formatInr(room.maintenance)} / month")
                    SpecRow("Electricity Charges", room.electricityCharges.ifBlank { "As per meter" })
                    SpecRow("Water Availability", room.waterFacility.ifBlank { "Available" })
                    SpecRow("Room Size", room.roomSize.ifBlank { "Standard" })
                    SpecRow("Bedrooms / Bathrooms", "${room.bedrooms} Bed • ${room.bathrooms} Bath")
                    SpecRow("Furnishing", room.furnishing)
                    SpecRow("Parking", room.parking)
                    SpecRow("Preferred Tenants", room.tenantPreference)
                    SpecRow("Available From", room.availableFrom.ifBlank { "Immediate" })
                }
            }

            // Facilities & Description
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (room.facilities.isNotEmpty()) {
                        Text(
                            text = "Facilities • సదుపాయాలు",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            room.facilities.forEach { facility ->
                                AssistChip(
                                    onClick = {},
                                    label = { Text(facility) }
                                )
                            }
                        }
                    }
                    if (room.description.isNotBlank()) {
                        Text(
                            text = "Description",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = room.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Google Maps / Location Card
            RoomLocationMapCard(
                title = room.title,
                locality = room.locality,
                address = room.address,
                latitude = room.latitude,
                longitude = room.longitude
            )

            // Owner Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = CircleShape,
                            color = LavenderSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = VioletPrimary)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = room.ownerName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Phone: ${room.ownerPhone}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (room.ownerVerified) {
                                Spacer(Modifier.height(4.dp))
                                StatusChip(
                                    text = "Verified Direct Owner",
                                    containerColor = EmeraldContainer,
                                    contentColor = EmeraldAvailable,
                                    showVerifiedIcon = true
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            if (requiresPaidContactPass) onRequirePaidPass()
                            else onOpenContactDialog()
                        }
                    ) {
                        Text("Contact")
                    }
                }
            }

            PhysicalInspectionDisclaimerCard(language = language)

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(0.55f)
        )
    }
}
