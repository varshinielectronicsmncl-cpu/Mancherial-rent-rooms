# Mancherial To-Let — Play Store Upload Ready Pack

మీ $25 Google Play Console డబ్బులు రెడీ అయిన తర్వాత, **ఒకే రోజులో అప్‌లోడ్ చేసుకోవడానికి** కావాల్సినవన్నీ ఇక్కడ రెడీగా ఉన్నాయి.

---

## 1. ఇక్కడే రెడీగా ఉన్న ఫైల్స్ (`playstore-assets/` ఫోల్డర్)
1. **App Icon (512 × 512 PNG):** `playstore-assets/app_icon_512x512.png`
2. **Feature Graphic (1024 × 500 PNG):** `playstore-assets/feature_graphic_1024x500.png`
3. **Privacy Policy HTML Page:** `playstore-assets/privacy-policy.html`
4. **Testing APK (ఇప్పటి మొబైల్ టెస్టింగ్ కోసం):** `app/src/MancherialToLet.apk`
5. **App Package ID:** `com.aistudio.mancherialtolet.mnclxq` (`targetSdk = 36`, `versionCode = 1`, `versionName = "1.0"`)

---

## 2. Play Console లో కాపీ-పేస్ట్ చేయాల్సిన వివరాలు

### App Name (17/30 characters)
`Mancherial To-Let`

### Short Description (78/80 characters)
`Find direct owner rental rooms, 1BHK, 2BHK & hostels in Mancherial directly.`

### Full Description (Copy-Paste)
```text
Mancherial To-Let helps tenants and room owners in Mancherial, Telangana connect directly for rental rooms, houses, 1BHK/2BHK/3BHK portions, PGs, and commercial spaces without middleman brokerage.

Key Features:
• Browse Verified Local Listings: Search rooms across Mancherial, ACC, R.P. Road, Market Area, Naspur, CCC, Hajipur, and Garmilla.
• Smart Rent & Facility Filters: Filter by monthly rent, tenant preference (Family, Bachelors, Students, Ladies), room type, furnishing, Wi-Fi, AC, parking, and water facility.
• Direct Owner Contact: Call, WhatsApp, or send in-app enquiries directly to room owners.
• Easy Owner Panel: Post rooms with up to 10 photos, rent/deposit details, map pin, and live Available/Booked toggle.
• Bilingual Support: Switch anytime between English, Telugu (తెలుగు), or Bilingual (EN+తె).
• Safe Community Reporting: Report booked or misleading listings directly for review.

Safety Note: Please inspect the room and meet the owner in person before paying any advance or rent.
```

### App Category & Details
- **App or Game:** `App`
- **Free or Paid:** `Free`
- **Category:** `House & Home`
- **Developer Contact Email:** `varshinielectronics.mncl@gmail.com`

---

## 3. Data Safety Form — Exact Answers (Play Console)
1. **Does your app collect or share any of the required user data types?** → `Yes`
2. **Is all user data collected encrypted in transit?** → `Yes` (Firebase HTTPS/TLS)
3. **Do you provide a way for users to request that their data is deleted?** → `Yes` (Email `varshinielectronics.mncl@gmail.com` / in-app listing delete)
4. **Data types to select (`Collected`, NOT Shared, Required for App Functionality):**
   - **Personal info:** `Name`, `Email address`, `Phone number` (Account management & App functionality)
   - **Photos and videos:** `Photos` (User-uploaded room photos — App functionality)
   - **Location:** `Approximate location` / `Precise location` (Only when Owner pins room location — App functionality, Optional)
   - **Financial info:** `Purchase history` / User-entered UTR note (only if Paid Passes enabled — App functionality)
   - **App activity:** `In-app search history` / User-generated favourites & enquiries (App functionality)

---

## 4. 10 రోజుల్లో $25 రెడీ అయ్యాక చేయాల్సిన 4 సులభమైన స్టెప్స్

1. **Privacy Policy లింక్ (Free 2 Minutes):**
   - మీ GitHub లో ఒక పబ్లిక్ రిపోజిటరీ (ఉదా: `mancherial-tolet-privacy`) క్రియేట్ చేసి `playstore-assets/privacy-policy.html` ని `index.html` పేరుతో అప్‌లోడ్ చేయండి → **Settings → Pages → Main Branch → Save** నొక్కితే ఉచిత `https://...github.io/...` లింక్ వస్తుంది. అదే Play Console Privacy Policy లో పేస్ట్ చేయండి.
2. **Play Console $25 Account క్రియేట్ చేయండి:**
   - [play.google.com/console](https://play.google.com/console) లో `varshinielectronics.mncl@gmail.com` తో $25 చెల్లించి Developer Profile పూర్తి చేయండి (Personal లేదా Organization).
   - గమనిక: కొత్త Personal accounts కు Google rules ప్రకారం Play Store Production కి ముందు **12 మంది testers తో 14 రోజులు Closed Testing** అడుగుతుంది (Organization account అయితే నేరుగా Production వస్తుంది).
3. **Signed `.aab` ఫైల్ తీయడం:**
   - **AI Studio → Settings / Export** మెనూ నుండి **Generate Release AAB** చేయండి (లేదా GitHub లోకి ఎక్స్‌పోర్ట్ చేసి `./gradlew bundleRelease` తో మీ Upload Keystore ఉపయోగించి `.aab` తీసుకోండి).
4. **Firebase లో Play Store SHA-1 / SHA-256 యాడ్ చేయడం (చాలా ముఖ్యం!):**
   - `.aab` అప్‌లోడ్ చేసిన తర్వాత **Play Console → Setup → App Signing** లో కనిపించే **App signing key certificate (SHA-1 మరియు SHA-256)** కాపీ చేసి **Firebase Console → Project Settings → Your Android App → Add Fingerprint** లో పేస్ట్ చేయండి. అప్పుడు Play Store నుండి డౌన్‌లోడ్ చేసుకున్న ప్రతి ఒక్కరికీ **Google Sign-In** 100% పనిచేస్తుంది!
5. **Store Graphics & Screenshots అప్‌లోడ్ చేయండి:**
   - Icon → `playstore-assets/app_icon_512x512.png`
   - Feature Graphic → `playstore-assets/feature_graphic_1024x500.png`
   - Screenshots → మీ ఫోన్‌లో తీసిన Home, Search, Room Details, Add Room, Admin Panel స్క్రీన్‌షాట్లు (కనీసం 2–6).
