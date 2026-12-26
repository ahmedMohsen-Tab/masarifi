package com.personalfinance.tracker.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.personalfinance.tracker.data.local.ReceiptStorage
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.CategoryScope
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.domain.util.TagCodec
import com.personalfinance.tracker.ui.components.AppIcons
import com.personalfinance.tracker.ui.components.CustomCategoryDialog
import com.personalfinance.tracker.ui.components.composeColor
import com.personalfinance.tracker.ui.components.icon
import com.personalfinance.tracker.ui.i18n.LocalAppStrings
import com.personalfinance.tracker.ui.i18n.LocalCurrencyCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val QUICK_ADD_EGP_AMOUNTS: List<Long> = listOf(20L, 50L, 100L, 200L, 500L)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionScreen(
    transactionId: Long,
    initialType: TransactionType,
    allCategories: List<CategoryItem>,
    wallets: List<Wallet>,
    availableTags: List<String>,
    loadTransaction: suspend (Long) -> Transaction?,
    onCreateCustomCategory: (displayName: String, colorArgb: Long, scope: CategoryScope) -> String,
    onExternalActivityStarting: () -> Unit,
    onSave: (
        id: Long,
        type: TransactionType,
        amountMinorUnits: Long,
        categoryKey: String,
        walletId: Long,
        toWalletId: Long?,
        note: String,
        date: LocalDate,
        receiptPath: String?,
        tags: List<String>
    ) -> Unit,
    onDelete: (Transaction) -> Unit,
    onDuplicate: (Transaction) -> Unit,
    onNavigateBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val amountFocusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()
    val fullDateFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", strings.locale)
    }

    val isEditing = transactionId > 0L
    val defaultWalletId = wallets.firstOrNull()?.id ?: Wallet.DEFAULT_WALLET_ID
    val secondWalletId = wallets.getOrNull(1)?.id ?: defaultWalletId

    var existingTransaction by remember { mutableStateOf<Transaction?>(null) }
    var hasLoadedExisting by rememberSaveable(transactionId) { mutableStateOf(false) }

    var selectedTypeName by rememberSaveable(transactionId) {
        mutableStateOf(initialType.name)
    }
    var amountText by rememberSaveable(transactionId) { mutableStateOf("") }
    var amountError by rememberSaveable(transactionId) { mutableStateOf<String?>(null) }
    var walletError by rememberSaveable(transactionId) { mutableStateOf<String?>(null) }
    var selectedCategoryKey by rememberSaveable(transactionId) {
        mutableStateOf(
            if (initialType == TransactionType.INCOME) Category.SALARY.name else Category.FOOD.name
        )
    }
    var selectedWalletId by rememberSaveable(transactionId) {
        mutableLongStateOf(defaultWalletId)
    }
    var selectedToWalletId by rememberSaveable(transactionId) {
        mutableLongStateOf(secondWalletId)
    }
    var noteText by rememberSaveable(transactionId) { mutableStateOf("") }
    var selectedTagsCsv by rememberSaveable(transactionId) { mutableStateOf("") }
    var customTagInput by rememberSaveable(transactionId) { mutableStateOf("") }
    var receiptPath by rememberSaveable(transactionId) { mutableStateOf<String?>(null) }
    var pendingCameraPath by rememberSaveable(transactionId) { mutableStateOf<String?>(null) }
    var showReceiptPreview by rememberSaveable(transactionId) { mutableStateOf(false) }
    var selectedEpochDay by rememberSaveable(transactionId) {
        mutableLongStateOf(LocalDate.now().toEpochDay())
    }
    var showDatePicker by rememberSaveable(transactionId) { mutableStateOf(false) }
    var showNewCategoryDialog by rememberSaveable(transactionId) { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    val pickGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                ReceiptStorage.saveFromUri(context, uri)
            }
            if (savedPath != null) {
                receiptPath = savedPath
            }
        }
    }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val path = pendingCameraPath
        pendingCameraPath = null
        if (path == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val finalized = withContext(Dispatchers.IO) {
                val file = File(path)
                if (success) {
                    ReceiptStorage.finalizeCameraFile(file)
                } else {
                    file.delete()
                    null
                }
            }
            if (finalized != null) {
                receiptPath = finalized
            }
        }
    }

    var receiptThumb by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(receiptPath) {
        receiptThumb = withContext(Dispatchers.IO) {
            ReceiptStorage.decodeBitmap(receiptPath, maxDimension = 720)?.asImageBitmap()
        }
    }

    val selectedType = TransactionType.fromNameOrDefault(selectedTypeName)
    val selectedDate = LocalDate.ofEpochDay(selectedEpochDay)

    val availableCategories = remember(selectedType, selectedCategoryKey, allCategories) {
        val base = allCategories.filter { it.matchesType(selectedType) }
        if (base.any { it.key == selectedCategoryKey }) {
            base
        } else {
            val resolved = CategoryItem.resolve(selectedCategoryKey, allCategories)
            if (selectedType == TransactionType.TRANSFER) emptyList() else base + resolved
        }
    }

    LaunchedEffect(transactionId) {
        if (isEditing) {
            val loaded = loadTransaction(transactionId)
            if (loaded != null) {
                existingTransaction = loaded
                if (!hasLoadedExisting) {
                    selectedTypeName = loaded.type.name
                    amountText = MoneyFormatter.formatPlainDecimal(loaded.amountMinorUnits)
                    selectedCategoryKey = loaded.categoryKey
                    selectedWalletId = loaded.walletId
                    selectedToWalletId = loaded.toWalletId ?: secondWalletId
                    noteText = loaded.note
                    selectedTagsCsv = TagCodec.encode(loaded.tags)
                    receiptPath = loaded.receiptPath
                    selectedEpochDay = loaded.date.toEpochDay()
                    hasLoadedExisting = true
                }
            }
        } else {
            runCatching { amountFocusRequester.requestFocus() }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) strings.editTransaction else strings.addTransaction,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        enabled = !isSubmitting,
                        onClick = {
                            if (!isSubmitting) {
                                isSubmitting = true
                                onNavigateBack()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    existingTransaction?.let { tx ->
                        IconButton(
                            enabled = !isSubmitting,
                            onClick = {
                                if (!isSubmitting) {
                                    isSubmitting = true
                                    onDuplicate(tx)
                                    onNavigateBack()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = AppIcons.Copy,
                                contentDescription = "Duplicate transaction"
                            )
                        }
                        IconButton(
                            enabled = !isSubmitting,
                            onClick = {
                                if (!isSubmitting) {
                                    isSubmitting = true
                                    onDelete(tx)
                                    onNavigateBack()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete transaction"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val types = if (wallets.size >= 2) {
                listOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER)
            } else {
                listOf(TransactionType.EXPENSE, TransactionType.INCOME)
            }
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                types.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = selectedType == type,
                        onClick = {
                            selectedTypeName = type.name
                            walletError = null
                            if (type != TransactionType.TRANSFER) {
                                val allowed = allCategories.filter { it.matchesType(type) }
                                if (allowed.none { it.key == selectedCategoryKey }) {
                                    selectedCategoryKey = allowed.firstOrNull()?.key
                                        ?: Category.defaultForType(type).name
                                }
                            } else if (selectedToWalletId == selectedWalletId && wallets.size >= 2) {
                                selectedToWalletId = wallets.first { it.id != selectedWalletId }.id
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = types.size
                        )
                    ) {
                        Text(strings.localizeType(type))
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val hasMathOp = MoneyFormatter.hasMathOperator(amountText)
                val evaluatedPreviewMinor = if (hasMathOp) {
                    MoneyFormatter.evaluateAmountExpressionToMinorUnits(amountText)
                } else {
                    null
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        amountText = MoneyFormatter.sanitizeAmountOrExpressionInput(raw)
                        amountError = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(amountFocusRequester),
                    label = { Text(strings.amount) },
                    prefix = {
                        Text(
                            text = "$currency ",
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    placeholder = { Text("0.00") },
                    trailingIcon = if (evaluatedPreviewMinor != null) {
                        {
                            TextButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    amountText = MoneyFormatter.formatPlainDecimal(evaluatedPreviewMinor)
                                    amountError = null
                                }
                            ) {
                                Text(
                                    text = "= ${MoneyFormatter.formatNumberOnly(evaluatedPreviewMinor)}",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = amountError != null,
                    supportingText = amountError?.let { msg -> { Text(msg) } }
                )

                // Quick inline math operators (+, -, ×, ÷, =)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("+" to "+", "-" to "−", "*" to "×", "/" to "÷")) { (op, label) ->
                        AssistChip(
                            onClick = {
                                if (amountText.isNotEmpty()) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    amountText = MoneyFormatter.sanitizeAmountOrExpressionInput(amountText + op)
                                    amountError = null
                                }
                            },
                            label = { Text(label, fontWeight = FontWeight.Bold) }
                        )
                    }
                    if (evaluatedPreviewMinor != null) {
                        item(key = "eval_math") {
                            AssistChip(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    amountText = MoneyFormatter.formatPlainDecimal(evaluatedPreviewMinor)
                                    amountError = null
                                },
                                label = {
                                    Text(
                                        text = "= ${MoneyFormatter.formatNumberOnly(evaluatedPreviewMinor)}",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            )
                        }
                    }
                    items(QUICK_ADD_EGP_AMOUNTS) { addMajor ->
                        AssistChip(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val currentMinor = MoneyFormatter.evaluateAmountExpressionToMinorUnits(amountText) ?: 0L
                                val addedMinor = addMajor * MoneyFormatter.MINOR_UNITS_PER_MAJOR
                                val nextMinor = try {
                                    Math.addExact(currentMinor, addedMinor)
                                } catch (_: ArithmeticException) {
                                    currentMinor
                                }
                                amountText = MoneyFormatter.formatPlainDecimal(nextMinor)
                                amountError = null
                            },
                            label = { Text("+$addMajor") }
                        )
                    }
                    if (amountText.isNotEmpty()) {
                        item(key = "clear_amount") {
                            AssistChip(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    amountText = ""
                                    amountError = null
                                },
                                label = { Text(strings.clear) }
                            )
                        }
                    }
                }
            }

            if (wallets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (selectedType == TransactionType.TRANSFER) strings.fromWallet else strings.wallet,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        wallets.forEach { wallet ->
                            FilterChip(
                                selected = selectedWalletId == wallet.id,
                                onClick = {
                                    selectedWalletId = wallet.id
                                    walletError = null
                                },
                                label = { Text(strings.localizeWallet(wallet)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = wallet.icon(),
                                        contentDescription = null,
                                        tint = wallet.composeColor(),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            if (selectedType == TransactionType.TRANSFER && wallets.size >= 2) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.toWallet,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        wallets.forEach { wallet ->
                            FilterChip(
                                selected = selectedToWalletId == wallet.id,
                                onClick = {
                                    selectedToWalletId = wallet.id
                                    walletError = null
                                },
                                label = { Text(strings.localizeWallet(wallet)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = wallet.icon(),
                                        contentDescription = null,
                                        tint = wallet.composeColor(),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                        }
                    }
                    walletError?.let { err ->
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (selectedType != TransactionType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.category,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableCategories.forEach { category ->
                            FilterChip(
                                selected = selectedCategoryKey == category.key,
                                onClick = { selectedCategoryKey = category.key },
                                label = { Text(strings.localizeCategory(category)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = category.icon(),
                                        contentDescription = null,
                                        tint = category.composeColor(),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                        }
                        AssistChip(
                            onClick = { showNewCategoryDialog = true },
                            label = { Text(strings.newLabel) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.date,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedCard(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        val prefix = if (selectedDate == LocalDate.now()) "${strings.today} • " else ""
                        Text(
                            text = prefix + selectedDate.format(fullDateFormatter),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { if (it.length <= 120) noteText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(strings.noteOptional) },
                placeholder = {
                    Text(
                        if (selectedType == TransactionType.TRANSFER) {
                            strings.noteHintTransfer
                        } else {
                            strings.noteHintNormal
                        }
                    )
                },
                maxLines = 2
            )

            // Tags Section
            val selectedTags = remember(selectedTagsCsv) { TagCodec.decode(selectedTagsCsv) }
            val tagOptions = remember(availableTags, selectedTags) {
                (TagCodec.SUGGESTED_TAGS + availableTags + selectedTags).distinct()
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.tagsLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tagOptions.forEach { tag ->
                        val isSelected = selectedTags.contains(tag)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                val next = if (isSelected) {
                                    selectedTags.filterNot { it == tag }
                                } else {
                                    selectedTags + tag
                                }
                                selectedTagsCsv = TagCodec.encode(next)
                            },
                            label = { Text("#$tag") }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customTagInput,
                        onValueChange = { if (it.length <= 24) customTagInput = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text(strings.addTagHint) },
                        singleLine = true
                    )
                    OutlinedButton(
                        onClick = {
                            val normalized = TagCodec.normalizeSingle(customTagInput)
                            if (normalized.isNotEmpty()) {
                                selectedTagsCsv = TagCodec.encode(selectedTags + normalized)
                                customTagInput = ""
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = strings.add,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Receipt Photo Attachment
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.receiptPhotoTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                val thumb = receiptThumb
                if (thumb != null) {
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                bitmap = thumb,
                                contentDescription = strings.receiptPhotoTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showReceiptPreview = true }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.tapToViewReceipt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(
                                    onClick = {
                                        val old = receiptPath
                                        receiptPath = null
                                        if (existingTransaction?.receiptPath != old) {
                                            ReceiptStorage.deleteQuietly(old)
                                        }
                                    }
                                ) {
                                    Text(strings.removePhoto)
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val (file, uri) = ReceiptStorage.createCameraCaptureTarget(context)
                                pendingCameraPath = file.absolutePath
                                onExternalActivityStarting()
                                takePhotoLauncher.launch(uri)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = AppIcons.Camera,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.takePhoto)
                        }
                        OutlinedButton(
                            onClick = {
                                onExternalActivityStarting()
                                pickGalleryLauncher.launch("image/*")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = AppIcons.Photo,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.pickGallery)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                enabled = !isSubmitting,
                onClick = {
                    if (isSubmitting) return@Button
                    val minorUnits = MoneyFormatter.evaluateAmountExpressionToMinorUnits(amountText)
                    if (minorUnits == null || minorUnits <= 0L) {
                        amountError = strings.invalidAmountError
                        return@Button
                    }
                    if (selectedType == TransactionType.TRANSFER && selectedToWalletId == selectedWalletId) {
                        walletError = strings.transferSameWalletError
                        return@Button
                    }

                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    isSubmitting = true
                    onSave(
                        if (isEditing) transactionId else 0L,
                        selectedType,
                        minorUnits,
                        if (selectedType == TransactionType.TRANSFER) {
                            CategoryItem.TRANSFER_CATEGORY.key
                        } else {
                            selectedCategoryKey
                        },
                        selectedWalletId,
                        if (selectedType == TransactionType.TRANSFER) selectedToWalletId else null,
                        noteText,
                        selectedDate,
                        receiptPath,
                        TagCodec.decode(selectedTagsCsv)
                    )
                    onNavigateBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = when {
                        isEditing -> strings.updateTransaction
                        selectedType == TransactionType.TRANSFER -> strings.saveTransfer
                        else -> strings.saveTransaction
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedEpochDay = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(strings.ok)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancel)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showNewCategoryDialog) {
        CustomCategoryDialog(
            initialCategory = null,
            defaultScope = if (selectedType == TransactionType.INCOME) {
                CategoryScope.INCOME
            } else {
                CategoryScope.EXPENSE
            },
            onDismiss = { showNewCategoryDialog = false },
            onSave = { _, name, color, scope ->
                val createdKey = onCreateCustomCategory(name, color, scope)
                selectedCategoryKey = createdKey
                showNewCategoryDialog = false
            }
        )
    }

    if (showReceiptPreview && receiptThumb != null) {
        AlertDialog(
            onDismissRequest = { showReceiptPreview = false },
            title = { Text(strings.receiptPhotoTitle) },
            text = {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        bitmap = receiptThumb!!,
                        contentDescription = strings.receiptPhotoTitle,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showReceiptPreview = false }) {
                    Text(strings.close)
                }
            }
        )
    }
}
