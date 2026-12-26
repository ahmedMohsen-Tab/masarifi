package com.personalfinance.tracker.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.personalfinance.tracker.BuildConfig
import com.personalfinance.tracker.data.cloud.CloudAccountState
import com.personalfinance.tracker.domain.model.AppLanguage
import com.personalfinance.tracker.domain.util.AuthValidator
import com.personalfinance.tracker.ui.components.AppIcons
import com.personalfinance.tracker.ui.i18n.LocalAppStrings
import com.personalfinance.tracker.ui.theme.BudgetWarningAmber
import com.personalfinance.tracker.ui.theme.ExpenseRed
import com.personalfinance.tracker.ui.theme.HeroGradientEnd
import com.personalfinance.tracker.ui.theme.HeroGradientStart
import com.personalfinance.tracker.ui.theme.IncomeGreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    cloudState: CloudAccountState,
    currentLanguage: AppLanguage,
    isFromSettings: Boolean,
    onLanguageToggle: (AppLanguage) -> Unit,
    onRegister: suspend (name: String, email: String, password: String) -> Result<Unit>,
    onLogin: suspend (email: String, password: String) -> Result<Unit>,
    onGoogleSignIn: suspend () -> Result<Unit>,
    onForgotPassword: suspend (email: String) -> Result<Unit>,
    onContinueOffline: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var isRegisterMode by rememberSaveable { mutableStateOf(true) }
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    var nameError by rememberSaveable { mutableStateOf<String?>(null) }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }
    var passwordError by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmError by rememberSaveable { mutableStateOf<String?>(null) }
    var formError by rememberSaveable { mutableStateOf<String?>(null) }
    var showSetupDialog by rememberSaveable { mutableStateOf(false) }

    val clearErrors: () -> Unit = {
        nameError = null
        emailError = null
        passwordError = null
        confirmError = null
        formError = null
    }

    val submitAuth: () -> Unit = {
        if (!cloudState.isBusy) {
            clearErrors()
            var hasError = false
            val isAdminLogin = !isRegisterMode &&
                AuthValidator.isAdminCredentials(email, password, allowLocalAdmin = BuildConfig.DEBUG)
            if (isRegisterMode && !AuthValidator.isValidDisplayName(fullName)) {
                nameError = strings.invalidNameError
                hasError = true
            }
            if (isRegisterMode) {
                if (!AuthValidator.isValidEmail(email)) {
                    emailError = strings.invalidEmailError
                    hasError = true
                }
            } else if (!AuthValidator.isValidLoginIdentifier(email, allowLocalAdmin = BuildConfig.DEBUG)) {
                emailError = strings.invalidEmailError
                hasError = true
            }
            if (!isAdminLogin && !AuthValidator.isValidPassword(password)) {
                passwordError = strings.weakPasswordError
                hasError = true
            }
            if (isRegisterMode && !AuthValidator.passwordsMatch(password, confirmPassword)) {
                confirmError = strings.passwordMismatchError
                hasError = true
            }

            if (!hasError) {
                keyboardController?.hide()
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                coroutineScope.launch {
                    val result = if (isRegisterMode) {
                        onRegister(fullName, email, password)
                    } else {
                        onLogin(email, password)
                    }
                    result.onFailure { err ->
                        formError = friendlyAuthError(err.localizedMessage, strings.isArabic)
                    }
                }
            }
        }
    }

    val emailLooksValid = if (isRegisterMode) {
        AuthValidator.isValidEmail(email)
    } else {
        AuthValidator.isValidLoginIdentifier(email, allowLocalAdmin = BuildConfig.DEBUG)
    }
    val passwordStrength = AuthValidator.passwordStrength(password)
    val confirmMatches = confirmPassword.isNotEmpty() && AuthValidator.passwordsMatch(password, confirmPassword)

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Curved Gradient Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(HeroGradientStart, HeroGradientEnd)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                // Decorative subtle glow
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f))
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isFromSettings) {
                            IconButton(onClick = onNavigateBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White
                                )
                            }
                        } else {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val nextLang = if (currentLanguage == AppLanguage.ENGLISH) {
                                    AppLanguage.ARABIC
                                } else {
                                    AppLanguage.ENGLISH
                                }
                                onLanguageToggle(nextLang)
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (currentLanguage == AppLanguage.ENGLISH) "العربية" else "English",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Wallet,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    AnimatedContent(
                        targetState = isRegisterMode,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "auth_header_title"
                    ) { registering ->
                        Text(
                            text = if (registering) strings.authRegisterTitle else strings.authLoginTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }

                    Text(
                        text = strings.authWelcomeSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
                    ) {
                        BenefitBadge(strings.benefitCloudBackup)
                        BenefitBadge(strings.benefitAnyDevice)
                        BenefitBadge(strings.benefitPrivate)
                    }
                }
            }

            // Main Form Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = isRegisterMode,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isRegisterMode = true
                                    clearErrors()
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                            ) {
                                Text(strings.registerTab, fontWeight = FontWeight.SemiBold)
                            }
                            SegmentedButton(
                                selected = !isRegisterMode,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isRegisterMode = false
                                    clearErrors()
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                            ) {
                                Text(strings.loginTab, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        AnimatedVisibility(
                            visible = isRegisterMode,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = {
                                    if (it.length <= 50) fullName = it
                                    nameError = null
                                    formError = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                label = { Text(strings.fullNameLabel) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null
                                    )
                                },
                                isError = nameError != null,
                                supportingText = nameError?.let { msg -> { Text(msg) } },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                )
                            )
                        }

                        OutlinedTextField(
                            value = email,
                            onValueChange = {
                                if (it.length <= 100) email = it
                                emailError = null
                                formError = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            label = {
                                Text(
                                    if (isRegisterMode || !BuildConfig.DEBUG) {
                                        strings.emailLabel
                                    } else {
                                        strings.emailOrUsernameLabel
                                    }
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Email,
                                    contentDescription = null
                                )
                            },
                            trailingIcon = if (emailLooksValid) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = IncomeGreen
                                    )
                                }
                            } else {
                                null
                            },
                            isError = emailError != null,
                            supportingText = emailError?.let { msg -> { Text(msg) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            )
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = password,
                                onValueChange = {
                                    if (it.length <= 64) password = it
                                    passwordError = null
                                    formError = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                label = { Text(strings.passwordLabel) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = AppIcons.Lock,
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) {
                                                AppIcons.VisibilityOff
                                            } else {
                                                AppIcons.Visibility
                                            },
                                            contentDescription = null
                                        )
                                    }
                                },
                                isError = passwordError != null,
                                supportingText = passwordError?.let { msg -> { Text(msg) } },
                                singleLine = true,
                                visualTransformation = if (passwordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = if (isRegisterMode) ImeAction.Next else ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                                    onDone = { submitAuth() }
                                )
                            )

                            AnimatedVisibility(
                                visible = isRegisterMode && password.isNotEmpty(),
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                PasswordStrengthBar(strength = passwordStrength)
                            }
                        }

                        AnimatedVisibility(
                            visible = isRegisterMode,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = {
                                    if (it.length <= 64) confirmPassword = it
                                    confirmError = null
                                    formError = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                label = { Text(strings.confirmPasswordLabel) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = AppIcons.Lock,
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = if (confirmMatches) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = IncomeGreen
                                        )
                                    }
                                } else {
                                    null
                                },
                                isError = confirmError != null,
                                supportingText = confirmError?.let { msg -> { Text(msg) } },
                                singleLine = true,
                                visualTransformation = if (passwordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { submitAuth() }
                                )
                            )
                        }

                        AnimatedVisibility(
                            visible = !isRegisterMode,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    enabled = !cloudState.isBusy,
                                    onClick = {
                                        if (!AuthValidator.isValidEmail(email)) {
                                            emailError = strings.invalidEmailError
                                            return@TextButton
                                        }
                                        keyboardController?.hide()
                                        coroutineScope.launch {
                                            val result = onForgotPassword(email)
                                            result.onSuccess {
                                                snackbarHostState.showSnackbar(
                                                    if (strings.isArabic) {
                                                        "تم إرسال رابط إعادة تعيين كلمة المرور إلى بريدك"
                                                    } else {
                                                        "Password reset email sent to ${email.trim()}"
                                                    }
                                                )
                                            }.onFailure { err ->
                                                formError = friendlyAuthError(err.localizedMessage, strings.isArabic)
                                            }
                                        }
                                    }
                                ) {
                                    Text(strings.forgotPasswordButton)
                                }
                            }
                        }

                        formError?.let { err ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Button(
                            enabled = !cloudState.isBusy,
                            onClick = submitAuth,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            if (cloudState.isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text(
                                    text = if (isRegisterMode) {
                                        strings.createAccountButton
                                    } else {
                                        strings.signInButton
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        OutlinedButton(
                            enabled = !cloudState.isBusy,
                            onClick = {
                                keyboardController?.hide()
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                clearErrors()
                                coroutineScope.launch {
                                    val result = onGoogleSignIn()
                                    result.onFailure { err ->
                                        val msg = err.localizedMessage.orEmpty()
                                        if (!msg.contains("cancelled", ignoreCase = true)) {
                                            formError = friendlyAuthError(msg, strings.isArabic)
                                        }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = "G  ",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.continueWithGoogleButton,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isRegisterMode) {
                                    strings.alreadyHaveAccountPrompt
                                } else {
                                    strings.newHerePrompt
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                enabled = !cloudState.isBusy,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isRegisterMode = !isRegisterMode
                                    clearErrors()
                                }
                            ) {
                                Text(
                                    text = if (isRegisterMode) strings.loginTab else strings.registerTab,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (!isFromSettings) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f))
                        Text(
                            text = strings.orDividerLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f))
                    }

                    OutlinedButton(
                        enabled = !cloudState.isBusy,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onContinueOffline()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = strings.continueOfflineButton,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = strings.guestReassuranceHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    )
                }

                if (!cloudState.isFirebaseConfigured) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(onClick = { showSetupDialog = true }) {
                            Text(
                                text = strings.cloudSetupLinkLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showSetupDialog) {
        AlertDialog(
            onDismissRequest = { showSetupDialog = false },
            title = { Text(strings.cloudSetupLinkLabel) },
            text = {
                Text(
                    text = strings.firebaseSetupBanner,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showSetupDialog = false }) {
                    Text(strings.ok)
                }
            }
        )
    }
}

@Composable
private fun BenefitBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun PasswordStrengthBar(strength: Int) {
    val strings = LocalAppStrings.current
    val activeColor = when (strength) {
        3 -> IncomeGreen
        2 -> BudgetWarningAmber
        else -> ExpenseRed
    }
    val label = when (strength) {
        3 -> strings.passwordStrongLabel
        2 -> strings.passwordGoodLabel
        else -> strings.passwordWeakLabel
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (level in 1..3) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (strength >= level) activeColor else MaterialTheme.colorScheme.surfaceVariant
                        )
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = activeColor
        )
    }
}

private fun friendlyAuthError(raw: String?, isArabic: Boolean): String {
    val msg = raw.orEmpty()
    val lower = msg.lowercase()
    return when {
        lower.contains("google-services.json") || lower.contains("firebase is not configured") ->
            if (isArabic) {
                "النسخ السحابي يحتاج ملف app/google-services.json من Firebase أولاً. يمكنك استخدام \"المتابعة بدون حساب\" الآن."
            } else {
                "Cloud accounts need app/google-services.json from Firebase first. Tap \"Continue Offline (Guest)\" to start now."
            }
        lower.contains("invalid_login_credentials") || lower.contains("wrong password") || lower.contains("invalid credential") ->
            if (isArabic) "البريد الإلكتروني أو كلمة المرور غير صحيحة" else "Incorrect email or password. Please try again."
        lower.contains("email-already-in-use") || lower.contains("already in use") ->
            if (isArabic) "هذا البريد مسجل بالفعل. جرّب تسجيل الدخول." else "This email is already registered. Try signing in instead."
        lower.contains("network") ->
            if (isArabic) "لا يوجد اتصال بالإنترنت. تحقق من الشبكة وحاول مجدداً." else "No internet connection. Check your network and try again."
        msg.isNotBlank() -> msg
        else -> if (isArabic) "تعذر إكمال العملية. حاول مرة أخرى." else "Something went wrong. Please try again."
    }
}
