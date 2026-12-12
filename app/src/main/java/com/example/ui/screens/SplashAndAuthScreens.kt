package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.AuthManager
import com.example.i18n.Strings
import com.example.model.AppLanguage
import com.example.model.UserRole
import com.example.ui.components.GoogleSignInButton
import com.example.ui.components.LanguageTogglePill
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldAvailable
import com.example.ui.theme.HeaderGradientBrush
import com.example.ui.theme.LavenderBackground
import com.example.ui.theme.LavenderSurfaceVariant
import com.example.ui.theme.PinkDeep
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletPrimary
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val scale = remember { Animatable(0.82f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        alpha.animateTo(1f, animationSpec = tween(450))
        delay(1100)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush = HeaderGradientBrush)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(28.dp)
                .scale(scale.value)
                .alpha(alpha.value),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 10.dp,
                modifier = Modifier.size(104.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_icon_fg_img),
                    contentDescription = "Mancherial To-Let Logo",
                    modifier = Modifier.fillMaxSize().padding(6.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = "Mancherial To-Let",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "మంచిర్యాల టూ-లెట్",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White.copy(alpha = 0.94f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = Strings.tagline.en,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = Strings.tagline.te,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(32.dp))
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 3.dp,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

private data class WelcomeLandmarkSlide(
    val drawableRes: Int,
    val title: String,
    val subtitle: String
)

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var language by remember { mutableStateOf(AppLanguage.BOTH) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val landmarkSlides = remember {
        listOf(
            WelcomeLandmarkSlide(
                drawableRes = R.drawable.img_mancherial_chowrasta,
                title = "Mancherial Town • IB Chowrasta",
                subtitle = "Rooms near R.P. Road, Market Area & Bus Stand"
            ),
            WelcomeLandmarkSlide(
                drawableRes = R.drawable.img_mancherial_hanuman,
                title = "Mancherial District Landmarks",
                subtitle = "Verified rentals in Naspur, ACC, CCC & Ramnagar"
            ),
            WelcomeLandmarkSlide(
                drawableRes = R.drawable.img_hero_mancherial,
                title = "Find Your Perfect Room",
                subtitle = "Direct Owners • Zero Brokerage • Instant Call & WhatsApp"
            )
        )
    }
    val pagerState = rememberPagerState(pageCount = { landmarkSlides.size })

    LaunchedEffect(Unit) {
        AuthManager.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    LaunchedEffect(pagerState) {
        while (true) {
            delay(3600)
            val next = (pagerState.currentPage + 1) % landmarkSlides.size
            pagerState.animateScrollToPage(next)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LavenderBackground)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = HeaderGradientBrush,
                    shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
                )
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        // Keep existing Mancherial To-Let app logo intact
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.app_icon_fg_img),
                                contentDescription = "Mancherial To-Let Logo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                        append("Mancherial ")
                                    }
                                    withStyle(SpanStyle(color = Color(0xFFFDE047), fontWeight = FontWeight.ExtraBold)) {
                                        append("To-Let")
                                    }
                                },
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = when (language) {
                                    AppLanguage.EN -> "Find Your Perfect Room"
                                    AppLanguage.TE -> "మీకు తగిన గదిని సులభంగా వెతకండి"
                                    AppLanguage.BOTH -> "Find Your Perfect Room • మంచిర్యాల గదులు"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                    LanguageTogglePill(current = language, onSelect = { language = it })
                }

                Spacer(Modifier.height(14.dp))

                // Stylized Mancherial Landmark Carousel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(178.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val slide = landmarkSlides[page]
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(id = slide.drawableRes),
                                contentDescription = slide.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Black.copy(alpha = 0.08f),
                                                Color.Black.copy(alpha = 0.72f)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 14.dp, end = 14.dp, bottom = 26.dp)
                            ) {
                                Text(
                                    text = slide.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = slide.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        repeat(landmarkSlides.size) { idx ->
                            val selected = pagerState.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(if (selected) 20.dp else 6.dp)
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

        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = when (language) {
                            AppLanguage.EN -> "Sign In & Explore Rooms"
                            AppLanguage.TE -> "లాగిన్ & రిజిస్ట్రేషన్"
                            AppLanguage.BOTH -> "Find • Rent • Direct Owners"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = VioletPrimary
                    )

                    GoogleSignInButton(
                        text = Strings.signInGoogle.get(language),
                        onAuthSuccess = {
                            errorMessage = null
                            onAuthSuccess()
                        },
                        onAuthError = { msg -> errorMessage = msg }
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Text(
                        text = when (language) {
                            AppLanguage.TE -> "మీ Google ఖాతాతో సులభంగా లాగిన్ అవ్వండి. లాగిన్ తర్వాత మీ మొబైల్ నంబర్ జతచేయవచ్చు."
                            AppLanguage.EN -> "Fast & free login with your Google account. Add your contact phone number right after login."
                            AppLanguage.BOTH -> "Fast login with your Google account • లాగిన్ తర్వాత ఫోన్ నంబర్ ఇవ్వొచ్చు."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                    FeatureHighlightPill(
                        icon = Icons.Default.Search,
                        badgeColor = EmeraldAvailable,
                        text = "Rooms Search (Any Location in Mancherial)"
                    )
                    FeatureHighlightPill(
                        icon = Icons.Default.HomeWork,
                        badgeColor = VioletPrimary,
                        text = "Owners Add Rooms • Zero Brokerage"
                    )
                    FeatureHighlightPill(
                        icon = Icons.Default.VerifiedUser,
                        badgeColor = AmberPending,
                        text = "Admin Approval for Safe Listings"
                    )
                    FeatureHighlightPill(
                        icon = Icons.Default.Favorite,
                        badgeColor = PinkDeep,
                        text = "Save Favourite Rooms"
                    )
                    FeatureHighlightPill(
                        icon = Icons.Default.Call,
                        badgeColor = TealAccent,
                        text = "Contact Owner (Call / WhatsApp / Maps)"
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureHighlightPill(
    icon: ImageVector,
    badgeColor: Color,
    text: String
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = LavenderSurfaceVariant.copy(alpha = 0.42f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = badgeColor,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun RegistrationOnboardingScreen(
    defaultName: String,
    defaultEmail: String,
    defaultPhone: String = "",
    defaultRole: UserRole? = null,
    defaultLanguage: AppLanguage = AppLanguage.BOTH,
    isEditMode: Boolean = false,
    onBackClick: (() -> Unit)? = null,
    isAdminAccount: Boolean,
    isSubmitting: Boolean,
    onSubmitProfile: (name: String, phone: String, role: UserRole, language: AppLanguage) -> Unit
) {
    var name by remember(defaultName) { mutableStateOf(defaultName) }
    var phone by remember(defaultPhone) { mutableStateOf(defaultPhone) }
    var selectedRole by remember(defaultRole, isAdminAccount) {
        mutableStateOf(defaultRole ?: if (isAdminAccount) UserRole.ADMIN else UserRole.USER)
    }
    var selectedLang by remember(defaultLanguage) { mutableStateOf(defaultLanguage) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LavenderBackground)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = HeaderGradientBrush,
                    shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                )
                .statusBarsPadding()
                .padding(22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBackClick != null) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                }
                Column {
                    Text(
                        text = if (isEditMode) "Edit Profile" else "Complete Registration",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    val contactBadge = defaultEmail.ifBlank { defaultPhone }
                    Text(
                        text = (if (isEditMode) "ప్రొఫైల్ సవరించండి" else "రిజిస్ట్రేషన్ పూర్తి చేయండి") +
                            if (contactBadge.isNotBlank()) " • $contactBadge" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name / పూర్తి పేరు *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_name_input")
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(14) },
                        label = { Text("Mobile Number / మొబైల్ నంబర్ *") },
                        placeholder = { Text("10-digit mobile number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_phone_input")
                    )

                    Text(
                        text = "Register As / ఖాతా రకం:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = selectedRole == UserRole.USER,
                            onClick = { selectedRole = UserRole.USER },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text("Tenant / User\nఅద్దెదారు") },
                            modifier = Modifier.weight(1f).testTag("role_user_chip")
                        )
                        FilterChip(
                            selected = selectedRole == UserRole.OWNER,
                            onClick = { selectedRole = UserRole.OWNER },
                            leadingIcon = { Icon(Icons.Default.Apartment, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text("Room Owner\nగది యజమాని") },
                            modifier = Modifier.weight(1f).testTag("role_owner_chip")
                        )
                    }

                    if (isAdminAccount) {
                        FilterChip(
                            selected = selectedRole == UserRole.ADMIN,
                            onClick = { selectedRole = UserRole.ADMIN },
                            leadingIcon = { Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text("Authorized Admin Account") }
                        )
                    }

                    Text(
                        text = "Preferred Language / భాష:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = selectedLang == lang,
                                onClick = { selectedLang = lang },
                                label = { Text(lang.label) }
                            )
                        }
                    }

                    if (!validationError.isNullOrBlank()) {
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            val trimmedName = name.trim()
                            val digits = phone.filter { it.isDigit() }
                            when {
                                trimmedName.length < 2 -> validationError = "Please enter your full name."
                                digits.length < 10 -> validationError = "Please enter a valid 10-digit mobile number."
                                else -> {
                                    validationError = null
                                    onSubmitProfile(trimmedName, phone.trim(), selectedRole, selectedLang)
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("complete_registration_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                        } else {
                            Text("Continue to Mancherial To-Let", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
