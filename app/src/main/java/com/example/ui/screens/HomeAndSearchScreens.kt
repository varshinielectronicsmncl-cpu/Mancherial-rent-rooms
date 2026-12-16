package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import coil.compose.AsyncImage
import com.example.R
import com.example.util.decodeRoomImageModel
import com.example.i18n.Strings
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.RENT_FILTER_STEPS
import com.example.model.RoomFilterState
import com.example.model.RoomListing
import com.example.model.RoomSortOption
import com.example.model.TENANT_PREFERENCES
import com.example.model.UiState
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MancherialGradientHeader
import com.example.ui.components.MoreFiltersBottomSheet
import com.example.ui.components.PhysicalInspectionDisclaimerCard
import com.example.ui.components.RoomListingCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.model.applySearchRoomLimit
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldAvailable
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.LavenderBackground
import com.example.ui.theme.LavenderSurfaceVariant
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletPrimary
import com.example.util.dialPhone
import com.example.util.formatInr
import com.example.util.openWhatsApp

@Composable
fun HomeScreen(
    roomsUiState: UiState<List<RoomListing>>,
    filteredRooms: List<RoomListing>,
    favouriteRoomIds: Set<String>,
    filter: RoomFilterState,
    settings: AppSettings,
    language: AppLanguage,
    unreadNotifications: Int,
    onLanguageSelected: (AppLanguage) -> Unit,
    onNotificationsClick: () -> Unit,
    onUpdateFilter: ((RoomFilterState) -> RoomFilterState) -> Unit,
    onResetFilters: () -> Unit,
    onRoomClick: (RoomListing) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onReportRoom: (RoomListing) -> Unit,
    onPostRoomClick: () -> Unit,
    hasActivePaidPass: Boolean = false,
    isAdminUser: Boolean = false,
    adminPreviewLimit: Boolean = true,
    onToggleAdminPreviewLimit: (Boolean) -> Unit = {},
    requiresPaidContactPass: Boolean = false,
    onRequirePaidPass: () -> Unit = {},
    onRequireMoreRoomsPass: () -> Unit = {},
    onQuickEnableSearchLimit: () -> Unit = {},
    onOpenSearchClick: () -> Unit = {},
    onOpenFavouritesClick: () -> Unit = {},
    onOpenProfileClick: () -> Unit = {}
) {
    val context = LocalContext.current
    var showMoreFilters by remember { mutableStateOf(false) }
    var filtersExpanded by remember { mutableStateOf(true) }
    val effectivePaidPassForHome = if (isAdminUser && adminPreviewLimit) false else hasActivePaidPass
    val homeLimitResult = remember(filteredRooms, settings, effectivePaidPassForHome) {
        applySearchRoomLimit(filteredRooms, settings, effectivePaidPassForHome)
    }
    val moreRoomsFee = settings.effectiveSearchPaidAmount

    val dynamicRoomLocalities = (roomsUiState as? UiState.Success)?.data
        ?.map { it.locality.trim() }
        ?.filter { it.isNotEmpty() }
        ?: emptyList()
    val areas = remember(settings.localities, dynamicRoomLocalities) {
        (listOf("All Areas") + settings.localities + dynamicRoomLocalities).distinct()
    }
    val roomTypes = remember(settings.roomCategories) { listOf("All") + settings.roomCategories }

    if (showMoreFilters) {
        MoreFiltersBottomSheet(
            filter = filter,
            onUpdateFilter = onUpdateFilter,
            onReset = onResetFilters,
            onDismiss = { showMoreFilters = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LavenderBackground)
    ) {
        MancherialGradientHeader(
            title = Strings.appTitle.get(language),
            subtitle = Strings.tagline.get(language),
            language = language,
            onLanguageSelected = onLanguageSelected,
            unreadNotifications = unreadNotifications,
            onNotificationsClick = onNotificationsClick,
            showLogoBadge = true
        ) {
            if (settings.appNotice.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = settings.appNotice,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Landmark Carousel Card
            item {
                HomeLandmarkHeroCarousel(
                    customHeroBanner = settings.heroBannerImage,
                    language = language,
                    onPostRoomClick = onPostRoomClick
                )
            }

            // Stylish 2x2 Quick Action Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeQuickActionTile(
                            icon = Icons.Default.Home,
                            title = if (language == AppLanguage.TE) "గదులు వెతకండి" else "Search Rooms",
                            accentColor = VioletPrimary,
                            onClick = onOpenSearchClick,
                            modifier = Modifier.weight(1f).testTag("home_quick_search")
                        )
                        HomeQuickActionTile(
                            icon = Icons.Default.Add,
                            title = if (language == AppLanguage.TE) "గది పోస్ట్ చేయండి" else "Add Room (Owner)",
                            accentColor = TealAccent,
                            onClick = onPostRoomClick,
                            modifier = Modifier.weight(1f).testTag("home_quick_add_room")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeQuickActionTile(
                            icon = Icons.Default.Favorite,
                            title = if (language == AppLanguage.TE) "ఇష్టమైనవి" else "Saved Rooms",
                            accentColor = com.example.ui.theme.PinkDeep,
                            onClick = onOpenFavouritesClick,
                            modifier = Modifier.weight(1f).testTag("home_quick_favourites")
                        )
                        HomeQuickActionTile(
                            icon = Icons.Default.Person,
                            title = if (language == AppLanguage.TE) "నా ప్రొఫైల్" else "My Profile",
                            accentColor = VioletPrimary,
                            onClick = onOpenProfileClick,
                            modifier = Modifier.weight(1f).testTag("home_quick_profile")
                        )
                    }
                }
            }

            // Physical Verification & Responsibility Note
            item {
                PhysicalInspectionDisclaimerCard(language = language)
            }

            // White Rounded Filter Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { filtersExpanded = !filtersExpanded }
                            ) {
                                Icon(Icons.Default.FilterList, contentDescription = null, tint = VioletPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Room Filters • ఫిల్టర్లు",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = onResetFilters) {
                                    Text(Strings.resetFilters.en)
                                }
                                TextButton(onClick = { filtersExpanded = !filtersExpanded }) {
                                    Text(if (filtersExpanded) "Hide" else "Show")
                                }
                            }
                        }

                        AnimatedVisibility(visible = filtersExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = filter.searchQuery,
                                    onValueChange = { q -> onUpdateFilter { it.copy(searchQuery = q) } },
                                    placeholder = { Text(Strings.searchRoomsHint.get(language)) },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (filter.searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { onUpdateFilter { it.copy(searchQuery = "") } }) {
                                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("home_search_input")
                                )

                                DropdownSelector(
                                    label = Strings.areaLabel.get(language),
                                    selectedValue = filter.locality,
                                    options = areas,
                                    onSelected = { area -> onUpdateFilter { it.copy(locality = area) } },
                                    displayMapper = { Strings.localizeOption(it, language) },
                                    modifier = Modifier.fillMaxWidth().testTag("filter_area_dropdown")
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DropdownSelector(
                                        label = Strings.minRentLabel.get(language),
                                        selectedValue = filter.minRent?.toString() ?: "Any",
                                        options = RENT_FILTER_STEPS.map { it?.toString() ?: "Any" },
                                        onSelected = { raw ->
                                            onUpdateFilter { it.copy(minRent = raw.toLongOrNull()) }
                                        },
                                        displayMapper = { raw -> raw.toLongOrNull()?.let { formatInr(it) } ?: "Any" },
                                        modifier = Modifier.weight(1f).testTag("filter_min_rent_dropdown")
                                    )
                                    DropdownSelector(
                                        label = Strings.maxRentLabel.get(language),
                                        selectedValue = filter.maxRent?.toString() ?: "Any",
                                        options = RENT_FILTER_STEPS.map { it?.toString() ?: "Any" },
                                        onSelected = { raw ->
                                            onUpdateFilter { it.copy(maxRent = raw.toLongOrNull()) }
                                        },
                                        displayMapper = { raw -> raw.toLongOrNull()?.let { formatInr(it) } ?: "Any" },
                                        modifier = Modifier.weight(1f).testTag("filter_max_rent_dropdown")
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DropdownSelector(
                                        label = Strings.forWhoLabel.get(language),
                                        selectedValue = filter.tenantPreference,
                                        options = TENANT_PREFERENCES,
                                        onSelected = { pref -> onUpdateFilter { it.copy(tenantPreference = pref) } },
                                        displayMapper = { Strings.localizeOption(it, language) },
                                        modifier = Modifier.weight(1f).testTag("filter_tenant_dropdown")
                                    )
                                    DropdownSelector(
                                        label = Strings.roomTypeLabel.get(language),
                                        selectedValue = filter.roomType,
                                        options = roomTypes,
                                        onSelected = { rt -> onUpdateFilter { it.copy(roomType = rt) } },
                                        displayMapper = { Strings.localizeOption(it, language) },
                                        modifier = Modifier.weight(1f).testTag("filter_room_type_dropdown")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DropdownSelector(
                                        label = Strings.sortLabel.en,
                                        selectedValue = filter.sortOption.name,
                                        options = RoomSortOption.entries.map { it.name },
                                        onSelected = { name ->
                                            val opt = RoomSortOption.entries.firstOrNull { it.name == name }
                                                ?: RoomSortOption.NEWEST
                                            onUpdateFilter { it.copy(sortOption = opt) }
                                        },
                                        displayMapper = { name ->
                                            val opt = RoomSortOption.entries.firstOrNull { it.name == name }
                                                ?: RoomSortOption.NEWEST
                                            if (language == AppLanguage.TE) opt.labelTe else opt.labelEn
                                        },
                                        modifier = Modifier.weight(1f)
                                    )

                                    OutlinedButton(
                                        onClick = { showMoreFilters = true },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.height(54.dp).testTag("more_filters_button")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (filter.activeExtraFilterCount > 0) {
                                                    Badge(containerColor = VioletPrimary) {
                                                        Text("${filter.activeExtraFilterCount}")
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Default.Tune, contentDescription = "More Filters")
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text("More")
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = Strings.showBooked.get(language),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Switch(
                                        checked = filter.showBooked,
                                        onCheckedChange = { checked ->
                                            onUpdateFilter { it.copy(showBooked = checked) }
                                        },
                                        modifier = Modifier.testTag("show_booked_switch")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Admin Quick Preview / Live Status Toggle on Home too
            if (isAdminUser) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (settings.searchLimitEnabled) {
                            FilterChip(
                                selected = adminPreviewLimit,
                                onClick = { onToggleAdminPreviewLimit(true) },
                                label = { Text("Preview Limit (${settings.freeSearchRoomLimit})") }
                            )
                            FilterChip(
                                selected = !adminPreviewLimit,
                                onClick = { onToggleAdminPreviewLimit(false) },
                                label = { Text("Show All (Admin)") }
                            )
                        } else {
                            Surface(
                                color = AmberContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Room Limit is OFF in Settings",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberPending,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            FilterChip(
                                selected = false,
                                onClick = onQuickEnableSearchLimit,
                                label = { Text("Enable ${settings.freeSearchRoomLimit}-Room Limit") }
                            )
                        }
                    }
                }
            }

            // Results Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            homeLimitResult.isLimited ->
                                "Showing ${homeLimitResult.visibleRooms.size} of ${homeLimitResult.totalCount} Rooms"
                            settings.searchLimitEnabled && !effectivePaidPassForHome ->
                                "${homeLimitResult.totalCount} Rooms Found (Limit: ${settings.freeSearchRoomLimit})"
                            else -> "${homeLimitResult.totalCount} Rooms Found • గదులు"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (filter.locality != "All Areas" ||
                            filter.roomType != "All" ||
                            filter.maxRent != null ||
                            filter.minRent != null ||
                            filter.searchQuery.isNotBlank() ||
                            filter.showBooked ||
                            filter.activeExtraFilterCount > 0
                        ) {
                            Text(
                                text = "Filtered",
                                style = MaterialTheme.typography.labelMedium,
                                color = TealAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (homeLimitResult.isLimited) {
                            if (settings.searchPaidUnlockEnabled) {
                                Surface(
                                    color = VioletPrimary,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onRequireMoreRoomsPass() }
                                        .testTag("home_top_unlock_more_rooms_pill")
                                ) {
                                    Text(
                                        text = "+${homeLimitResult.lockedExtraCount} More (${formatInr(moreRoomsFee)})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = "+${homeLimitResult.lockedExtraCount} locked",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VioletPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else if (!isAdminUser && hasActivePaidPass && settings.searchLimitEnabled &&
                            filteredRooms.size > settings.freeSearchRoomLimit
                        ) {
                            Surface(
                                color = EmeraldContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "More Rooms Pass Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldAvailable,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        } else if (filteredRooms.isNotEmpty()) {
                            TextButton(
                                onClick = onOpenSearchClick,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "View All →",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = VioletPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            when (roomsUiState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = VioletPrimary)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        EmptyStateView(
                            title = "Could not load rooms",
                            subtitle = roomsUiState.message,
                            actionLabel = "Reset Filters",
                            onAction = onResetFilters
                        )
                    }
                }
                is UiState.Success -> {
                    if (filteredRooms.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = if (language == AppLanguage.TE) "గదులు లభించలేదు" else "No Matching Rooms Found",
                                subtitle = "Try changing your locality, budget, or room type filters — or post the first room in this area!",
                                actionLabel = "Reset Filters",
                                onAction = onResetFilters
                            )
                        }
                    } else {
                        items(homeLimitResult.visibleRooms, key = { it.roomId }) { room ->
                            RoomListingCard(
                                room = room,
                                isFavourite = favouriteRoomIds.contains(room.roomId),
                                language = language,
                                onViewDetails = { onRoomClick(room) },
                                onCallOwner = {
                                    if (requiresPaidContactPass) onRequirePaidPass()
                                    else dialPhone(context, room.ownerPhone)
                                },
                                onWhatsAppOwner = {
                                    if (requiresPaidContactPass) onRequirePaidPass()
                                    else openWhatsApp(context, room.ownerPhone, room.title)
                                },
                                onToggleFavourite = { onToggleFavourite(room.roomId) },
                                onReportListing = { onReportRoom(room) }
                            )
                        }

                        if (homeLimitResult.isLimited) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = LavenderSurfaceVariant),
                                    modifier = Modifier.fillMaxWidth().testTag("home_more_rooms_limit_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Lock, contentDescription = null, tint = VioletPrimary)
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (settings.searchPaidUnlockEnabled) {
                                                    "${homeLimitResult.lockedExtraCount} More Rooms Available • అదనపు గదులు"
                                                } else {
                                                    "Showing Top ${homeLimitResult.visibleRooms.size} of ${homeLimitResult.totalCount} Rooms"
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = VioletPrimary
                                            )
                                        }
                                        Text(
                                            text = if (settings.searchPaidUnlockEnabled) {
                                                if (language == AppLanguage.TE) {
                                                    "ఉచిత వ్యూలో ${homeLimitResult.visibleRooms.size} గదులు మాత్రమే కనిపిస్తాయి. మొత్తం ${homeLimitResult.totalCount} గదులు చూడటానికి ${formatInr(moreRoomsFee)} చెల్లించి పాస్ పొందండి."
                                                } else {
                                                    "Free view shows up to ${homeLimitResult.visibleRooms.size} rooms. Unlock all ${homeLimitResult.totalCount} rooms for ${formatInr(moreRoomsFee)}."
                                                }
                                            } else {
                                                "Admin has set display to ${homeLimitResult.visibleRooms.size} rooms (Paid unlock is currently OFF). Refine your area or rent filter to narrow results."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (settings.searchPaidUnlockEnabled) {
                                            Button(
                                                onClick = onRequireMoreRoomsPass,
                                                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("home_unlock_more_search_rooms_button")
                                            ) {
                                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Unlock All ${homeLimitResult.totalCount} Rooms (${formatInr(moreRoomsFee)})")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchRoomsScreen(
    roomsUiState: UiState<List<RoomListing>> = UiState.Success(emptyList()),
    filteredRooms: List<RoomListing>,
    favouriteRoomIds: Set<String>,
    filter: RoomFilterState,
    settings: AppSettings,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onUpdateFilter: ((RoomFilterState) -> RoomFilterState) -> Unit,
    onResetFilters: () -> Unit,
    onRoomClick: (RoomListing) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onReportRoom: (RoomListing) -> Unit,
    hasActivePaidPass: Boolean = false,
    isAdminUser: Boolean = false,
    adminPreviewLimit: Boolean = true,
    onToggleAdminPreviewLimit: (Boolean) -> Unit = {},
    requiresPaidContactPass: Boolean = false,
    onRequirePaidPass: () -> Unit = {},
    onRequireMoreRoomsPass: () -> Unit = {},
    onQuickEnableSearchLimit: () -> Unit = {}
) {
    val context = LocalContext.current
    val dynamicRoomLocalities = (roomsUiState as? UiState.Success)?.data
        ?.map { it.locality.trim() }
        ?.filter { it.isNotEmpty() }
        ?: emptyList()
    val areas = remember(settings.localities, dynamicRoomLocalities) {
        (listOf("All Areas") + settings.localities + dynamicRoomLocalities).distinct()
    }
    val effectivePaidPassForSearch = if (isAdminUser && adminPreviewLimit) false else hasActivePaidPass
    val searchLimitResult = remember(filteredRooms, settings, effectivePaidPassForSearch) {
        applySearchRoomLimit(filteredRooms, settings, effectivePaidPassForSearch)
    }
    val moreRoomsFee = settings.effectiveSearchPaidAmount

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LavenderBackground)
    ) {
        MancherialGradientHeader(
            title = Strings.navSearch.get(language),
            subtitle = "Search by area, landmark, rent or facilities",
            language = language,
            onLanguageSelected = onLanguageSelected
        ) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = filter.searchQuery,
                onValueChange = { q -> onUpdateFilter { it.copy(searchQuery = q) } },
                placeholder = { Text("Search R.P. Road, 1BHK, Naspur, Wi-Fi...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (filter.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onUpdateFilter { it.copy(searchQuery = "") } }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth().testTag("search_rooms_input")
            )
        }

        // Locality Quick Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            areas.forEach { area ->
                FilterChip(
                    selected = filter.locality == area,
                    onClick = { onUpdateFilter { it.copy(locality = area) } },
                    label = { Text(Strings.localizeOption(area, language)) }
                )
            }
        }

        // Admin Quick Preview / Live Status Toggle so Admin always sees whether Room Limit is ON or OFF
        if (isAdminUser) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (settings.searchLimitEnabled) {
                    FilterChip(
                        selected = adminPreviewLimit,
                        onClick = { onToggleAdminPreviewLimit(true) },
                        label = { Text("Preview Limit (${settings.freeSearchRoomLimit})") }
                    )
                    FilterChip(
                        selected = !adminPreviewLimit,
                        onClick = { onToggleAdminPreviewLimit(false) },
                        label = { Text("Show All (Admin)") }
                    )
                } else {
                    Surface(
                        color = AmberContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Room Limit is OFF in Settings",
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberPending,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = onQuickEnableSearchLimit,
                        label = { Text("Enable ${settings.freeSearchRoomLimit}-Room Limit") }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filteredRooms.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No Rooms Match \"${filter.searchQuery}\"",
                        subtitle = "Clear your search or choose another locality in Mancherial.",
                        actionLabel = "Clear Search",
                        onAction = onResetFilters
                    )
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                searchLimitResult.isLimited ->
                                    "Showing ${searchLimitResult.visibleRooms.size} of ${searchLimitResult.totalCount} Rooms"
                                settings.searchLimitEnabled && !effectivePaidPassForSearch ->
                                    "${searchLimitResult.totalCount} Matching Rooms (Limit: ${settings.freeSearchRoomLimit})"
                                else -> "${searchLimitResult.totalCount} Matching Rooms"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (searchLimitResult.isLimited) {
                            if (settings.searchPaidUnlockEnabled) {
                                Surface(
                                    color = VioletPrimary,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onRequireMoreRoomsPass() }
                                        .testTag("top_unlock_more_rooms_pill")
                                ) {
                                    Text(
                                        text = "+${searchLimitResult.lockedExtraCount} More (${formatInr(moreRoomsFee)})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = "+${searchLimitResult.lockedExtraCount} locked",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VioletPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else if (!isAdminUser && hasActivePaidPass && settings.searchLimitEnabled &&
                            filteredRooms.size > settings.freeSearchRoomLimit
                        ) {
                            Surface(
                                color = EmeraldContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "More Rooms Pass Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldAvailable,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                items(searchLimitResult.visibleRooms, key = { it.roomId }) { room ->
                    RoomListingCard(
                        room = room,
                        isFavourite = favouriteRoomIds.contains(room.roomId),
                        language = language,
                        onViewDetails = { onRoomClick(room) },
                        onCallOwner = {
                            if (requiresPaidContactPass) onRequirePaidPass()
                            else dialPhone(context, room.ownerPhone)
                        },
                        onWhatsAppOwner = {
                            if (requiresPaidContactPass) onRequirePaidPass()
                            else openWhatsApp(context, room.ownerPhone, room.title)
                        },
                        onToggleFavourite = { onToggleFavourite(room.roomId) },
                        onReportListing = { onReportRoom(room) }
                    )
                }

                if (searchLimitResult.isLimited) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = LavenderSurfaceVariant),
                            modifier = Modifier.fillMaxWidth().testTag("search_more_rooms_limit_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = VioletPrimary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (settings.searchPaidUnlockEnabled) {
                                            "${searchLimitResult.lockedExtraCount} More Rooms Available • అదనపు గదులు"
                                        } else {
                                            "Showing Top ${searchLimitResult.visibleRooms.size} of ${searchLimitResult.totalCount} Rooms"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = VioletPrimary
                                    )
                                }
                                Text(
                                    text = if (settings.searchPaidUnlockEnabled) {
                                        if (language == AppLanguage.TE) {
                                            "ఉచిత సెర్చ్‌లో ${searchLimitResult.visibleRooms.size} గదులు మాత్రమే కనిపిస్తాయి. మొత్తం ${searchLimitResult.totalCount} గదులు చూడటానికి ${formatInr(moreRoomsFee)} చెల్లించి పాస్ పొందండి."
                                        } else {
                                            "Free search shows up to ${searchLimitResult.visibleRooms.size} rooms. Unlock all ${searchLimitResult.totalCount} matching rooms for ${formatInr(moreRoomsFee)}."
                                        }
                                    } else {
                                        "Admin has set search display to ${searchLimitResult.visibleRooms.size} rooms (Paid unlock is currently OFF). Refine your area or rent filter to narrow results."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (settings.searchPaidUnlockEnabled) {
                                    Button(
                                        onClick = onRequireMoreRoomsPass,
                                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("unlock_more_search_rooms_button")
                                    ) {
                                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Unlock All ${searchLimitResult.totalCount} Rooms (${formatInr(moreRoomsFee)})")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class HomeBannerSlide(
    val drawableRes: Int? = null,
    val imageUrl: String? = null,
    val headline: String,
    val subline: String
)

@Composable
private fun HomeLandmarkHeroCarousel(
    customHeroBanner: String,
    language: AppLanguage,
    onPostRoomClick: () -> Unit
) {
    val slides = remember(customHeroBanner, language) {
        buildList {
            if (customHeroBanner.isNotBlank()) {
                add(
                    HomeBannerSlide(
                        imageUrl = customHeroBanner,
                        headline = if (language == AppLanguage.TE) "మంచిర్యాలలో మీకు తగిన గది" else "Find Your Perfect Home in Mancherial",
                        subline = "Direct Owners • Zero Brokerage"
                    )
                )
            }
            add(
                HomeBannerSlide(
                    drawableRes = R.drawable.img_mancherial_chowrasta,
                    headline = if (language == AppLanguage.TE) "మంచిర్యాల టౌన్ • బ్రోకరేజ్ లేదు" else "Find Your Perfect Home in Mancherial",
                    subline = "IB Chowrasta • R.P. Road • Market Area"
                )
            )
            add(
                HomeBannerSlide(
                    drawableRes = R.drawable.img_mancherial_hanuman,
                    headline = if (language == AppLanguage.TE) "గదులు & ఫ్లాట్లు సులభంగా" else "Zero Brokerage • Direct Owners",
                    subline = "Naspur • ACC • CCC • Ramnagar"
                )
            )
            add(
                HomeBannerSlide(
                    drawableRes = R.drawable.img_hero_mancherial,
                    headline = if (language == AppLanguage.TE) "వెరిఫైడ్ యజమానుల గదులు" else "Safe & Verified Local Listings",
                    subline = "Hajipur • Kyathanpally • IB Colony"
                )
            )
        }
    }
    val pagerState = rememberPagerState(pageCount = { slides.size })

    LaunchedEffect(slides.size) {
        if (slides.size > 1) {
            while (true) {
                delay(4000)
                val next = (pagerState.currentPage + 1) % slides.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val slide = slides[page]
                Box(modifier = Modifier.fillMaxSize()) {
                    if (!slide.imageUrl.isNullOrBlank()) {
                        val bannerModel = remember(slide.imageUrl) { decodeRoomImageModel(slide.imageUrl) }
                        AsyncImage(
                            model = bannerModel,
                            contentDescription = slide.headline,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            error = painterResource(id = R.drawable.img_hero_mancherial),
                            placeholder = painterResource(id = R.drawable.img_hero_mancherial)
                        )
                    } else if (slide.drawableRes != null) {
                        Image(
                            painter = painterResource(id = slide.drawableRes),
                            contentDescription = slide.headline,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.08f),
                                        Color.Black.copy(alpha = 0.68f)
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 14.dp, end = 128.dp, bottom = 22.dp)
                    ) {
                        Text(
                            text = slide.headline,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = slide.subline,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Surface(
                color = TealAccent,
                shape = RoundedCornerShape(50),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onPostRoomClick() }
                    .minimumInteractiveComponentSize()
                    .testTag("hero_post_room_button")
            ) {
                Text(
                    text = "+ Post Room",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            if (slides.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 14.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    repeat(slides.size) { idx ->
                        val selected = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .height(5.dp)
                                .width(if (selected) 18.dp else 5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (selected) Color(0xFFFDE047) else Color.White.copy(alpha = 0.55f)
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeQuickActionTile(
    icon: ImageVector,
    title: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, LavenderSurfaceVariant),
        shadowElevation = 2.dp,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.14f),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

