package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    onPostRoomClick: () -> Unit
) {
    val context = LocalContext.current
    var showMoreFilters by remember { mutableStateOf(false) }
    var filtersExpanded by remember { mutableStateOf(true) }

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
            onNotificationsClick = onNotificationsClick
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
            // Hero Banner Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                        if (settings.heroBannerImage.isNotBlank()) {
                            val bannerModel = remember(settings.heroBannerImage) {
                                decodeRoomImageModel(settings.heroBannerImage)
                            }
                            AsyncImage(
                                model = bannerModel,
                                contentDescription = "Mancherial Town Banner",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                error = painterResource(id = R.drawable.img_hero_mancherial),
                                placeholder = painterResource(id = R.drawable.img_hero_mancherial)
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_mancherial),
                                contentDescription = "Mancherial Town Banner",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.38f))
                                .padding(14.dp)
                        ) {
                            Column(modifier = Modifier.align(Alignment.CenterStart)) {
                                Text(
                                    text = if (language == AppLanguage.TE) "బ్రోకరేజ్ లేని గదులు" else "Zero Brokerage • Direct Owners",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Mancherial • Naspur • R.P. Road • CCC • Hajipur",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                            Surface(
                                color = TealAccent,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onPostRoomClick() }
                                    .testTag("hero_post_room_button")
                            ) {
                                Text(
                                    text = "+ Post Room",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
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

            // Results Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${filteredRooms.size} Rooms Found • గదులు",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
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
                        items(filteredRooms, key = { it.roomId }) { room ->
                            RoomListingCard(
                                room = room,
                                isFavourite = favouriteRoomIds.contains(room.roomId),
                                language = language,
                                onViewDetails = { onRoomClick(room) },
                                onCallOwner = { dialPhone(context, room.ownerPhone) },
                                onWhatsAppOwner = { openWhatsApp(context, room.ownerPhone, room.title) },
                                onToggleFavourite = { onToggleFavourite(room.roomId) },
                                onReportListing = { onReportRoom(room) }
                            )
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
    onReportRoom: (RoomListing) -> Unit
) {
    val context = LocalContext.current
    val dynamicRoomLocalities = (roomsUiState as? UiState.Success)?.data
        ?.map { it.locality.trim() }
        ?.filter { it.isNotEmpty() }
        ?: emptyList()
    val areas = remember(settings.localities, dynamicRoomLocalities) {
        (listOf("All Areas") + settings.localities + dynamicRoomLocalities).distinct()
    }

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
                .padding(horizontal = 14.dp, vertical = 10.dp),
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
                items(filteredRooms, key = { it.roomId }) { room ->
                    RoomListingCard(
                        room = room,
                        isFavourite = favouriteRoomIds.contains(room.roomId),
                        language = language,
                        onViewDetails = { onRoomClick(room) },
                        onCallOwner = { dialPhone(context, room.ownerPhone) },
                        onWhatsAppOwner = { openWhatsApp(context, room.ownerPhone, room.title) },
                        onToggleFavourite = { onToggleFavourite(room.roomId) },
                        onReportListing = { onReportRoom(room) }
                    )
                }
            }
        }
    }
}
