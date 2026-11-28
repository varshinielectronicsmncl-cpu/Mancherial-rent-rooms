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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.AuthManager
import com.example.i18n.Strings
import com.example.model.AppLanguage
import com.example.model.UserRole
import com.example.ui.components.GoogleSignInButton
import com.example.ui.components.LanguageTogglePill
import com.example.ui.theme.EmeraldAvailable
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.HeaderGradientBrush
import com.example.ui.theme.LavenderBackground
import com.example.ui.theme.LavenderSurfaceVariant
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletPrimary
import com.google.firebase.auth.PhoneAuthProvider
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

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var language by remember { mutableStateOf(AppLanguage.BOTH) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var phoneDigits by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var isOtpBusy by remember { mutableStateOf(false) }
    var resendCooldown by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        AuthManager.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    LaunchedEffect(resendCooldown) {
        if (resendCooldown > 0) {
            delay(1000)
            resendCooldown -= 1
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
                .padding(20.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Strings.appTitle.en,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    LanguageTogglePill(current = language, onSelect = { language = it })
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = Strings.tagline.get(language),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Spacer(Modifier.height(16.dp))
                Image(
                    painter = painterResource(id = R.drawable.img_hero_mancherial),
                    contentDescription = "Mancherial homes and rooms",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(20.dp)),
                    contentScale = ContentScale.Crop
                )
            }
        }

        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = when (language) {
                            AppLanguage.EN -> "Login & Registration"
                            AppLanguage.TE -> "లాగిన్ & రిజిస్ట్రేషన్"
                            AppLanguage.BOTH -> "Login & Registration • లాగిన్ & రిజిస్ట్రేషన్"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    FeatureHighlightRow(
                        icon = Icons.Default.HomeWork,
                        text = "Direct Owner Rooms • Zero Brokerage (బ్రోకరేజ్ లేదు)"
                    )
                    FeatureHighlightRow(
                        icon = Icons.Default.VerifiedUser,
                        text = "Admin-Approved Listings & Owner Verification"
                    )
                    FeatureHighlightRow(
                        icon = Icons.Default.CheckCircle,
                        text = "Call, WhatsApp, Save Favourites & Map Navigation"
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                    // Indian Mobile Number (+91) OTP Login
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = VioletPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = Strings.phoneOtpTitle.get(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (verificationId == null) {
                        OutlinedTextField(
                            value = phoneDigits,
                            onValueChange = { input ->
                                phoneDigits = input.filter { it.isDigit() }.take(10)
                            },
                            label = { Text("10-Digit Mobile Number / మొబైల్ నంబర్") },
                            placeholder = { Text("9876543210") },
                            prefix = {
                                Surface(
                                    color = LavenderSurfaceVariant,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.padding(end = 6.dp)
                                ) {
                                    Text(
                                        text = "+91",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = VioletPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            enabled = !isOtpBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phone_number_input")
                        )

                        Button(
                            onClick = {
                                errorMessage = null
                                isOtpBusy = true
                                AuthManager.sendIndianPhoneOtp(
                                    context = context,
                                    rawPhoneInput = phoneDigits,
                                    onAutoVerified = {
                                        isOtpBusy = false
                                        onAuthSuccess()
                                    },
                                    onCodeSent = { verId, token ->
                                        isOtpBusy = false
                                        verificationId = verId
                                        resendToken = token
                                        resendCooldown = 60
                                    },
                                    onError = { msg ->
                                        isOtpBusy = false
                                        errorMessage = msg
                                    },
                                    scope = scope
                                )
                            },
                            enabled = !isOtpBusy && phoneDigits.length == 10,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("send_otp_button")
                        ) {
                            if (isOtpBusy) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(Strings.sendOtp.get(language), fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Surface(
                            color = EmeraldContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "OTP sent to +91 $phoneDigits",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldAvailable,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = { otpCode = it.filter { ch -> ch.isDigit() }.take(6) },
                            label = { Text("Enter 6-Digit OTP / 6 అంకెల ఓటీపీ") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            enabled = !isOtpBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_code_input")
                        )

                        Button(
                            onClick = {
                                val verId = verificationId ?: return@Button
                                errorMessage = null
                                isOtpBusy = true
                                AuthManager.verifyPhoneOtp(
                                    verificationId = verId,
                                    otpCode = otpCode,
                                    onAuthSuccess = {
                                        isOtpBusy = false
                                        onAuthSuccess()
                                    },
                                    onError = { msg ->
                                        isOtpBusy = false
                                        errorMessage = msg
                                    },
                                    scope = scope
                                )
                            },
                            enabled = !isOtpBusy && otpCode.length == 6,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("verify_otp_button")
                        ) {
                            if (isOtpBusy) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(Strings.verifyOtp.get(language), fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    verificationId = null
                                    otpCode = ""
                                    errorMessage = null
                                },
                                enabled = !isOtpBusy
                            ) {
                                Text("Change Number")
                            }
                            OutlinedButton(
                                onClick = {
                                    errorMessage = null
                                    isOtpBusy = true
                                    AuthManager.sendIndianPhoneOtp(
                                        context = context,
                                        rawPhoneInput = phoneDigits,
                                        resendToken = resendToken,
                                        onAutoVerified = {
                                            isOtpBusy = false
                                            onAuthSuccess()
                                        },
                                        onCodeSent = { verId, token ->
                                            isOtpBusy = false
                                            verificationId = verId
                                            resendToken = token
                                            resendCooldown = 60
                                        },
                                        onError = { msg ->
                                            isOtpBusy = false
                                            errorMessage = msg
                                        },
                                        scope = scope
                                    )
                                },
                                enabled = !isOtpBusy && resendCooldown == 0
                            ) {
                                Text(
                                    if (resendCooldown > 0) "Resend (${resendCooldown}s)"
                                    else "Resend OTP"
                                )
                            }
                        }
                    }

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

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f))
                        Text(
                            text = "  OR • లేదా  ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f))
                    }

                    GoogleSignInButton(
                        text = Strings.signInGoogle.get(language),
                        onAuthSuccess = {
                            errorMessage = null
                            onAuthSuccess()
                        },
                        onAuthError = { msg -> errorMessage = msg }
                    )
                    Text(
                        text = "Tip: Google Sign-In works for Tenants, Owners & authorized Admin.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TealAccent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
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
