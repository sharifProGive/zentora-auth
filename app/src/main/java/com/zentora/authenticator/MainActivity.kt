package com.zentora.authenticator

import android.Manifest
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.delay

private val AmoledBlack = Color(0xFF000000)
private val CardDarkGray = Color(0xFF121212)
private val CardElevatedGray = Color(0xFF1B1B1B)
private val CardBorderGray = Color(0xFF222222)
private val ZentoraGreen = Color(0xFF00E676)
private val ZentoraGreenMuted = Color(0x2400E676)
private val WarningRed = Color(0xFFFF5252)
private val TextPrimary = Color(0xFFFFFFFF)
private val TextSecondary = Color(0xFF9E9E9E)
private val TrackGray = Color(0xFF262626)

private val ZentoraAmoledColorScheme = darkColorScheme(
    primary = ZentoraGreen,
    onPrimary = AmoledBlack,
    primaryContainer = ZentoraGreenMuted,
    onPrimaryContainer = ZentoraGreen,
    secondary = ZentoraGreen,
    onSecondary = AmoledBlack,
    background = AmoledBlack,
    onBackground = TextPrimary,
    surface = CardDarkGray,
    onSurface = TextPrimary,
    surfaceVariant = CardElevatedGray,
    onSurfaceVariant = TextSecondary,
    outline = CardBorderGray,
    error = WarningRed,
    onError = TextPrimary
)

@Composable
private fun ZentoraAuthTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ZentoraAmoledColorScheme,
        content = content
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            ZentoraAuthTheme {
                ZentoraAuthApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ZentoraAuthApp() {
    val context = LocalContext.current
    val storage = remember(context) { AccountStorage(context) }

    var accounts by remember { mutableStateOf(storage.loadAccounts()) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var isFabMenuExpanded by remember { mutableStateOf(false) }
    var isScannerOpen by remember { mutableStateOf(false) }
    var isManualDialogOpen by remember { mutableStateOf(false) }
    var accountPendingDeletion by remember { mutableStateOf<TotpAccount?>(null) }

    // Continuous real-time clock for smooth countdown ring and exact 1-second & 30-second transitions
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(100L)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isScannerOpen = true
        } else {
            Toast.makeText(
                context,
                "Camera permission is required to scan QR codes",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun openQrScanner() {
        isFabMenuExpanded = false
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            isScannerOpen = true
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (isScannerOpen) {
        BackHandler { isScannerOpen = false }
        QrCodeScannerScreen(
            onQrCodeScanned = { scannedAccount ->
                try {
                    accounts = storage.addAccount(scannedAccount)
                    isScannerOpen = false
                    Toast.makeText(
                        context,
                        "Added ${scannedAccount.issuer}",
                        Toast.LENGTH_SHORT
                    ).show()
                } catch (e: IllegalArgumentException) {
                    Toast.makeText(
                        context,
                        e.message ?: "Failed to save scanned account",
                        Toast.LENGTH_LONG
                    ).show()
                }
            },
            onClose = { isScannerOpen = false }
        )
        return
    }

    if (isFabMenuExpanded) {
        BackHandler { isFabMenuExpanded = false }
    }

    val remainingSeconds = TotpEngine.getRemainingSeconds(nowMillis)
    val remainingProgress = TotpEngine.getRemainingProgress(nowMillis)
    val currentTimeStep = Math.floorDiv(
        Math.floorDiv(nowMillis, 1000L),
        TotpEngine.TIME_STEP_SECONDS
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ZentoraGreenMuted),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "Zentora Auth logo",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Zentora Auth",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.3).sp
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    },
                    actions = {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.padding(end = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = "Offline security indicator",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Offline",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                if (accounts.isEmpty()) {
                    EmptyAccountsState(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 520.dp)
                            .padding(horizontal = 32.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp)
                            .testTag("accounts_list"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 104.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = accounts,
                            key = { it.id }
                        ) { account ->
                            val rawCode = remember(account.secret, currentTimeStep) {
                                runCatching {
                                    TotpEngine.generateCode(account.secret, nowMillis)
                                }.getOrDefault("------")
                            }
                            TotpAccountCard(
                                account = account,
                                rawCode = rawCode,
                                remainingSeconds = remainingSeconds,
                                remainingProgress = remainingProgress,
                                onCopyClick = {
                                    if (rawCode != "------") {
                                        copyCodeToClipboard(context, rawCode)
                                        Toast.makeText(
                                            context,
                                            "Code copied",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                onDeleteClick = { accountPendingDeletion = account }
                            )
                        }
                    }
                }
            }
        }

        // Scrim behind expanded FAB menu
        AnimatedVisibility(
            visible = isFabMenuExpanded,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { isFabMenuExpanded = false }
                    )
            )
        }

        // Expandable Floating Action Button Menu
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedVisibility(
                visible = isFabMenuExpanded,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.88f, animationSpec = tween(180)),
                exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.88f, animationSpec = tween(140))
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FabMenuOption(
                        label = "Scan QR Code",
                        icon = Icons.Rounded.QrCodeScanner,
                        testTag = "scan_qr_option",
                        onClick = { openQrScanner() }
                    )
                    FabMenuOption(
                        label = "Enter Manually",
                        icon = Icons.Rounded.Keyboard,
                        testTag = "manual_entry_option",
                        onClick = {
                            isFabMenuExpanded = false
                            isManualDialogOpen = true
                        }
                    )
                }
            }

            val fabRotation by animateFloatAsState(
                targetValue = if (isFabMenuExpanded) 45f else 0f,
                animationSpec = tween(durationMillis = 200),
                label = "fab_rotation"
            )

            FloatingActionButton(
                onClick = { isFabMenuExpanded = !isFabMenuExpanded },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 6.dp,
                    pressedElevation = 10.dp
                ),
                modifier = Modifier
                    .size(58.dp)
                    .testTag("add_account_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = if (isFabMenuExpanded) "Close add menu" else "Add account",
                    modifier = Modifier
                        .size(28.dp)
                        .rotate(fabRotation)
                )
            }
        }
    }

    if (isManualDialogOpen) {
        ManualAccountEntryDialog(
            onDismiss = { isManualDialogOpen = false },
            onSave = { issuer, accountName, secret ->
                val newAccount = TotpAccount(
                    id = UUID.randomUUID().toString(),
                    issuer = issuer.trim(),
                    accountName = accountName.trim(),
                    secret = TotpEngine.normalizeSecret(secret)
                )
                accounts = storage.addAccount(newAccount)
                isManualDialogOpen = false
                Toast.makeText(context, "Account added", Toast.LENGTH_SHORT).show()
            }
        )
    }

    accountPendingDeletion?.let { targetAccount ->
        DeleteAccountConfirmationDialog(
            account = targetAccount,
            onDismiss = { accountPendingDeletion = null },
            onConfirmDelete = {
                accounts = storage.deleteAccount(targetAccount.id)
                accountPendingDeletion = null
                Toast.makeText(context, "Account deleted", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun EmptyAccountsState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.testTag("empty_state"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            ZentoraGreen.copy(alpha = 0.22f),
                            ZentoraGreen.copy(alpha = 0.04f),
                            Color.Transparent
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.size(68.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ZentoraGreen.copy(alpha = 0.35f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = "No accounts icon",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "No accounts yet. Tap + to add an account",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                lineHeight = 24.sp
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Scan any standard 2FA QR code or enter your Base32 setup key manually. Everything stays 100% offline on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TotpAccountCard(
    account: TotpAccount,
    rawCode: String,
    remainingSeconds: Int,
    remainingProgress: Float,
    onCopyClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val isExpiringSoon = remainingSeconds <= 5
    val accentColor = if (isExpiringSoon) WarningRed else MaterialTheme.colorScheme.primary
    val formattedCode = remember(rawCode) {
        if (rawCode.length == 6) "${rawCode.substring(0, 3)} ${rawCode.substring(3)}" else rawCode
    }
    val initial = remember(account.issuer) {
        account.issuer.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("account_card_${account.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isExpiringSoon) WarningRed.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline
        ),
        onClick = onCopyClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ZentoraGreenMuted),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.issuer,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = account.accountName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("delete_account_${account.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete ${account.issuer}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = formattedCode,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 34.sp,
                            letterSpacing = 2.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = accentColor
                    )
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Tap card to copy code",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(16.dp)
                    )
                }

                CountdownRing(
                    remainingSeconds = remainingSeconds,
                    progress = remainingProgress,
                    ringColor = accentColor
                )
            }
        }
    }
}

@Composable
private fun CountdownRing(
    remainingSeconds: Int,
    progress: Float,
    ringColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(44.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 3.5.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = TrackGray,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Text(
            text = remainingSeconds.toString(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = if (remainingSeconds <= 5) WarningRed else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun FabMenuOption(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 6.dp,
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(ZentoraGreenMuted),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ManualAccountEntryDialog(
    onDismiss: () -> Unit,
    onSave: (issuer: String, accountName: String, secret: String) -> Unit
) {
    var issuer by remember { mutableStateOf("") }
    var accountName by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }

    var issuerError by remember { mutableStateOf<String?>(null) }
    var accountError by remember { mutableStateOf<String?>(null) }
    var secretError by remember { mutableStateOf<String?>(null) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        cursorColor = MaterialTheme.colorScheme.primary,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        errorBorderColor = WarningRed,
        errorLabelColor = WarningRed
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Enter Setup Key",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = issuer,
                    onValueChange = {
                        issuer = it
                        issuerError = null
                    },
                    label = { Text("Issuer (e.g. GitHub, Google)") },
                    singleLine = true,
                    isError = issuerError != null,
                    supportingText = issuerError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_issuer_input")
                )

                OutlinedTextField(
                    value = accountName,
                    onValueChange = {
                        accountName = it
                        accountError = null
                    },
                    label = { Text("Account Name (e.g. email)") },
                    singleLine = true,
                    isError = accountError != null,
                    supportingText = accountError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_account_input")
                )

                OutlinedTextField(
                    value = secret,
                    onValueChange = {
                        secret = it
                        secretError = null
                    },
                    label = { Text("Base32 Secret Key") },
                    singleLine = true,
                    isError = secretError != null,
                    supportingText = {
                        Text(
                            text = secretError ?: "Standard Base32 characters (A–Z, 2–7)",
                            color = if (secretError != null) WarningRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done
                    ),
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_secret_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedIssuer = issuer.trim()
                    val trimmedAccount = accountName.trim()
                    val trimmedSecret = secret.trim()

                    var hasError = false
                    if (trimmedIssuer.isEmpty()) {
                        issuerError = "Issuer is required"
                        hasError = true
                    }
                    if (trimmedAccount.isEmpty()) {
                        accountError = "Account name is required"
                        hasError = true
                    }
                    if (trimmedSecret.isEmpty()) {
                        secretError = "Secret key is required"
                        hasError = true
                    } else if (!TotpEngine.isValidSecret(trimmedSecret)) {
                        secretError = "Invalid Base32 secret key (use A–Z and 2–7)"
                        hasError = true
                    }

                    if (!hasError) {
                        onSave(trimmedIssuer, trimmedAccount, trimmedSecret)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("manual_save_button")
            ) {
                Text(
                    text = "Save",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("manual_cancel_button")
            ) {
                Text(
                    text = "Cancel",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
private fun DeleteAccountConfirmationDialog(
    account: TotpAccount,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Delete Account?",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = "Remove \"${account.issuer}\" (${account.accountName}) from Zentora Auth? Make sure you have disabled 2FA or saved your backup recovery codes before deleting.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WarningRed,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text(
                    text = "Delete",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_delete_button")
            ) {
                Text(
                    text = "Cancel",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
private fun QrCodeScannerScreen(
    onQrCodeScanned: (TotpAccount) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isTorchEnabled by remember { mutableStateOf(false) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    val hasScanned = remember { AtomicBoolean(false) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(options)
    }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)

        cameraProviderFuture.addListener(
            {
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        if (hasScanned.get()) {
                            imageProxy.close()
                            return@setAnalyzer
                        }

                        val mediaImage = imageProxy.image
                        if (mediaImage == null) {
                            imageProxy.close()
                            return@setAnalyzer
                        }

                        val inputImage = InputImage.fromMediaImage(
                            mediaImage,
                            imageProxy.imageInfo.rotationDegrees
                        )

                        barcodeScanner.process(inputImage)
                            .addOnSuccessListener { barcodes ->
                                if (hasScanned.get()) return@addOnSuccessListener
                                for (barcode in barcodes) {
                                    val rawValue = barcode.rawValue?.trim().orEmpty()
                                    if (rawValue.isEmpty()) continue

                                    if (rawValue.lowercase(Locale.US).startsWith("otpauth://totp/")) {
                                        try {
                                            val account = TotpEngine.parseOtpAuthUri(rawValue)
                                            if (hasScanned.compareAndSet(false, true)) {
                                                mainExecutor.execute {
                                                    onQrCodeScanned(account)
                                                }
                                            }
                                            return@addOnSuccessListener
                                        } catch (e: IllegalArgumentException) {
                                            mainExecutor.execute {
                                                statusMessage = e.message ?: "Invalid TOTP QR code"
                                            }
                                        }
                                    } else {
                                        mainExecutor.execute {
                                            statusMessage = "Not a TOTP QR code. Scan an otpauth://totp/ code."
                                        }
                                    }
                                }
                            }
                            .addOnCompleteListener {
                                imageProxy.close()
                            }
                    }

                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                    boundCamera = camera
                    hasFlashUnit = camera.cameraInfo.hasFlashUnit()
                } catch (e: Exception) {
                    statusMessage = "Unable to start camera: ${e.localizedMessage ?: "unknown error"}"
                }
            },
            mainExecutor
        )

        onDispose {
            runCatching {
                if (cameraProviderFuture.isDone) {
                    cameraProviderFuture.get().unbindAll()
                }
            }
            runCatching { barcodeScanner.close() }
            cameraExecutor.shutdown()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .testTag("qr_scanner_screen")
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Scanner viewfinder overlay with clear cutout and green corner brackets
        ScannerViewfinderOverlay(modifier = Modifier.fillMaxSize())

        // Top controls bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = CircleShape,
                color = AmoledBlack.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("scanner_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close scanner",
                        tint = Color.White
                    )
                }
            }

            Text(
                text = "Scan QR Code",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )

            if (hasFlashUnit) {
                Surface(
                    shape = CircleShape,
                    color = AmoledBlack.copy(alpha = 0.65f),
                    border = BorderStroke(
                        1.dp,
                        if (isTorchEnabled) ZentoraGreen else Color.White.copy(alpha = 0.14f)
                    )
                ) {
                    IconButton(
                        onClick = {
                            val nextState = !isTorchEnabled
                            isTorchEnabled = nextState
                            boundCamera?.cameraControl?.enableTorch(nextState)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("scanner_torch_button")
                    ) {
                        Icon(
                            imageVector = if (isTorchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = if (isTorchEnabled) "Turn flash off" else "Turn flash on",
                            tint = if (isTorchEnabled) ZentoraGreen else Color.White
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }

        // Bottom instruction / error banner
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            statusMessage?.let { message ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WarningRed.copy(alpha = 0.92f)
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = AmoledBlack.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Text(
                    text = "Align a 2FA QR code inside the frame",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun ScannerViewfinderOverlay(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
        }
    ) {
        val frameSize = (size.minDimension * 0.68f).coerceAtMost(280.dp.toPx())
        val left = (size.width - frameSize) / 2f
        val top = (size.height - frameSize) / 2f
        val cornerRadius = 22.dp.toPx()

        // Dimmed backdrop
        drawRect(color = Color.Black.copy(alpha = 0.62f))

        // Transparent viewfinder window
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(frameSize, frameSize),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            blendMode = BlendMode.Clear
        )

        // Subtle frame outline
        drawRoundRect(
            color = Color.White.copy(alpha = 0.25f),
            topLeft = Offset(left, top),
            size = Size(frameSize, frameSize),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            style = Stroke(width = 1.dp.toPx())
        )

        // Vibrant emerald corner brackets
        val strokePx = 4.dp.toPx()
        val bracketLength = 30.dp.toPx()
        val right = left + frameSize
        val bottom = top + frameSize

        // Top-left
        drawLine(ZentoraGreen, Offset(left, top + bracketLength), Offset(left, top + cornerRadius / 2f), strokePx, StrokeCap.Round)
        drawLine(ZentoraGreen, Offset(left + cornerRadius / 2f, top), Offset(left + bracketLength, top), strokePx, StrokeCap.Round)

        // Top-right
        drawLine(ZentoraGreen, Offset(right - bracketLength, top), Offset(right - cornerRadius / 2f, top), strokePx, StrokeCap.Round)
        drawLine(ZentoraGreen, Offset(right, top + cornerRadius / 2f), Offset(right, top + bracketLength), strokePx, StrokeCap.Round)

        // Bottom-left
        drawLine(ZentoraGreen, Offset(left, bottom - bracketLength), Offset(left, bottom - cornerRadius / 2f), strokePx, StrokeCap.Round)
        drawLine(ZentoraGreen, Offset(left + cornerRadius / 2f, bottom), Offset(left + bracketLength, bottom), strokePx, StrokeCap.Round)

        // Bottom-right
        drawLine(ZentoraGreen, Offset(right - bracketLength, bottom), Offset(right - cornerRadius / 2f, bottom), strokePx, StrokeCap.Round)
        drawLine(ZentoraGreen, Offset(right, bottom - cornerRadius / 2f), Offset(right, bottom - bracketLength), strokePx, StrokeCap.Round)
    }
}

private fun copyCodeToClipboard(context: Context, code: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("TOTP Code", code)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    clipboard.setPrimaryClip(clip)
}
