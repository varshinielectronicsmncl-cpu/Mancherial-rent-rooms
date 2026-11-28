package com.example.i18n

import com.example.model.AppLanguage

data class BiText(val en: String, val te: String) {
    fun get(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> en
        AppLanguage.TE -> te
        AppLanguage.BOTH -> "$en • $te"
    }

    fun compact(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> en
        AppLanguage.TE -> te
        AppLanguage.BOTH -> "$en\n$te"
    }
}

object Strings {
    val appTitle = BiText("Mancherial To-Let", "మంచిర్యాల టూ-లెట్")
    val tagline = BiText(
        "Vacant Rooms in Mancherial – Direct from Owners.",
        "మంచిర్యాలలో ఖాళీ గదులు – నేరుగా యజమానుల నుండి."
    )

    // Bottom Navigation
    val navHome = BiText("Home", "హోమ్")
    val navSearch = BiText("Search", "వెతకండి")
    val navFavourites = BiText("Favourites", "ఇష్టమైనవి")
    val navMyListings = BiText("My Rooms", "నా గదులు")
    val navProfile = BiText("Profile", "ప్రొఫైల్")
    val navDashboard = BiText("Dashboard", "డాష్‌బోర్డ్")
    val navAddRoom = BiText("Add Room", "గది చేర్చండి")
    val navEnquiries = BiText("Enquiries", "విచారణలు")
    val navAdminRooms = BiText("Rooms", "గదులు")
    val navAdminUsers = BiText("Users", "యూజర్లు")
    val navAdminReports = BiText("Reports", "రిపోర్టులు")
    val navAdminSettings = BiText("Settings", "సెట్టింగులు")

    // Filter labels
    val areaLabel = BiText("Area / Locality", "ప్రాంతం / ఏరియా")
    val minRentLabel = BiText("Min Rent", "కనిష్ట అద్దె")
    val maxRentLabel = BiText("Max Monthly Rent", "గరిష్ట నెల అద్దె")
    val forWhoLabel = BiText("For", "ఎవరి కోసం")
    val roomTypeLabel = BiText("Room Type", "గది రకం")
    val sortLabel = BiText("Sort By", "క్రమం")
    val showBooked = BiText("Show Booked", "బుక్ అయినవి చూపు")
    val moreFilters = BiText("More Filters", "మరిన్ని ఫిల్టర్లు")
    val resetFilters = BiText("Reset", "రీసెట్")

    // Card & Details labels
    val monthlyRent = BiText("Monthly Rent", "నెల అద్దె")
    val advanceDeposit = BiText("Advance / Deposit", "అడ్వాన్స్ / డిపాజిట్")
    val maintenance = BiText("Maintenance", "మెయింటెనెన్స్")
    val electricity = BiText("Electricity", "కరెంట్ బిల్లు")
    val water = BiText("Water", "నీటి సదుపాయం")
    val furnished = BiText("Furnishing", "ఫర్నిషింగ్")
    val available = BiText("Available", "ఖాళీగా ఉంది")
    val booked = BiText("Booked", "బుక్ అయింది")
    val verifiedOwner = BiText("Owner Verified", "యజమాని ధృవీకరించబడింది")
    val pendingApproval = BiText("Pending Approval", "ఆమోదం కోసం వేచి ఉంది")
    val rejected = BiText("Rejected", "తిరస్కరించబడింది")
    val blocked = BiText("Blocked", "నిరోధించబడింది")

    // Buttons
    val viewDetails = BiText("View Details", "వివరాలు")
    val callOwner = BiText("Call Owner", "ఫోన్ చేయండి")
    val whatsappOwner = BiText("WhatsApp", "వాట్సాప్")
    val sendEnquiry = BiText("Send Enquiry", "సందేశం పంపండి")
    val reportListing = BiText("Report", "రిపోర్ట్")
    val openMaps = BiText("Open in Google Maps", "గూగుల్ మ్యాప్స్‌లో చూడండి")
    val sendOtp = BiText("Send OTP", "ఓటీపీ పంపండి")
    val verifyOtp = BiText("Verify OTP & Sign In", "ఓటీపీ ధృవీకరించండి")
    val phoneOtpTitle = BiText("Indian Mobile OTP (+91)", "భారతీయ మొబైల్ ఓటీపీ (+91)")
    val searchRoomsHint = BiText("Search area, title, Wi-Fi...", "ప్రాంతం, గది పేరు వెతకండి...")
    val signInGoogle = BiText("Sign in with Google", "గూగుల్‌తో సైన్ ఇన్ చేయండి")
    val logout = BiText("Logout", "లాగ్ అవుట్")

    // Sections
    val myEnquiries = BiText("My Enquiries", "నా విచారణలు")
    val notifications = BiText("Notifications", "నోటిఫికేషన్లు")
    val helpSupport = BiText("Help & Support", "సహాయం & మద్దతు")
    val ownerPanel = BiText("Owner Panel", "యజమాని ప్యానెల్")
    val adminPanel = BiText("Admin Panel", "అడ్మిన్ ప్యానెల్")
    val physicalInspectionTitle = BiText(
        "Important Note • Inspect Physically",
        "ముఖ్య గమనిక • నేరుగా పరిశీలించండి"
    )
    val physicalInspectionNote = BiText(
        "Do not finalize or pay money just by viewing details in this app. Always visit and inspect the room & owner physically in person. All rental deals, payments, and responsibilities belong solely to the Room Owner and Renter.",
        "యాప్‌లో ఫోటోలు లేదా వివరాలు చూసి మాత్రమే గదిని ఓకే చేయకండి, డబ్బులు పంపకండి. తప్పనిసరిగా నేరుగా (Physical గా) గదిని మరియు యజమానిని స్వయంగా కలిసి పరిశీలించిన తర్వాతే నిర్ణయం తీసుకోండి. దీనికి పూర్తి బాధ్యత రూమ్ ఓనర్ (Owner) మరియు అద్దెదారుదే (Renter)."
    )

    fun localizeOption(option: String, lang: AppLanguage): String {
        if (lang == AppLanguage.EN) return option
        val te = when (option) {
            "All Areas" -> "అన్ని ప్రాంతాలు"
            "Any" -> "ఏదైనా"
            "All" -> "అన్నీ"
            "Family" -> "కుటుంబం"
            "Bachelors" -> "బ్యాచిలర్స్"
            "Students" -> "విద్యార్థులు"
            "Working Professionals" -> "ఉద్యోగులు"
            "Ladies" -> "మహిళలు"
            "Single Room" -> "సింగిల్ రూమ్"
            "1BHK" -> "1BHK"
            "2BHK" -> "2BHK"
            "3BHK" -> "3BHK"
            "PG / Hostel" -> "పీజీ / హాస్టల్"
            "Shared Room" -> "షేర్డ్ రూమ్"
            "Shop / Commercial Space" -> "షాప్ / వాణిజ్య స్థలం"
            "Unfurnished" -> "అన్‌ఫర్నిష్డ్"
            "Semi-Furnished" -> "సెమీ-ఫర్నిష్డ్"
            "Furnished" -> "ఫర్నిష్డ్"
            else -> option
        }
        return if (lang == AppLanguage.TE) te else if (te == option) option else "$option ($te)"
    }
}
