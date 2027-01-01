package com.example.sarisari.ui.inventory

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.sarisari.data.local.ProductImageStorage
import com.example.sarisari.data.local.dto.parsePesoToCents
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.ui.theme.StoreTheme
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductFormSheet(
    existing: ProductEntity? = null,
    prefillBarcode: String? = null,
    prefillName: String? = null,
    prefillCostPriceCents: Long? = null,
    prefillStockQty: Int? = null,
    isUnknownBarcodeMode: Boolean = false,
    onDismiss: () -> Unit,
    onDelete: ((ProductEntity) -> Unit)? = null,
    onSave: (
        name: String,
        barcode: String?,
        unitsPerPack: Int,
        costPriceCents: Long,
        sellingPriceCents: Long,
        stockQty: Int,
        reorderThreshold: Int,
        isFavorite: Boolean,
        imagePath: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showImagePreviewModal by remember { mutableStateOf(false) }

    var name by remember(existing, prefillName) { mutableStateOf(existing?.name ?: prefillName.orEmpty()) }
    var barcode by remember(existing, prefillBarcode) {
        mutableStateOf(prefillBarcode ?: existing?.barcode ?: "")
    }
    var costText by remember(existing, prefillCostPriceCents) {
        mutableStateOf(
            when {
                existing != null -> "%.2f".format(existing.costPriceCents / 100.0)
                prefillCostPriceCents != null && prefillCostPriceCents > 0L -> "%.2f".format(prefillCostPriceCents / 100.0)
                else -> ""
            }
        )
    }
    var priceText by remember(existing) {
        mutableStateOf(
            existing?.let { "%.2f".format(it.sellingPriceCents / 100.0) } ?: ""
        )
    }
    var stockText by remember(existing, prefillStockQty) {
        mutableStateOf((existing?.stockQty ?: prefillStockQty ?: 10).toString())
    }
    var isFavorite by remember(existing, prefillBarcode) {
        mutableStateOf(existing?.isFavorite ?: prefillBarcode.isNullOrBlank())
    }
    var userTouchedFavorite by remember(existing) { mutableStateOf(false) }
    var imagePath by remember(existing) { mutableStateOf(existing?.imagePath) }
    var isSavingImage by remember { mutableStateOf(false) }
    var cameraMessage by remember { mutableStateOf<String?>(null) }
    var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }
    val newlyCreatedPaths = remember(existing) { mutableStateListOf<String>() }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            cameraMessage = null
            scope.launch {
                isSavingImage = true
                val savedPath = ProductImageStorage.saveFromUri(context, uri)
                isSavingImage = false
                if (savedPath != null) {
                    newlyCreatedPaths.add(savedPath)
                    imagePath = savedPath
                } else {
                    cameraMessage = "Could not load selected photo"
                }
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val tempPath = pendingCameraPath
        pendingCameraPath = null
        val tempFile = tempPath?.let { File(it) }
        if (success && tempFile != null && tempFile.exists()) {
            cameraMessage = null
            scope.launch {
                isSavingImage = true
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    tempFile
                )
                val savedPath = ProductImageStorage.saveFromUri(context, uri)
                tempFile.delete()
                isSavingImage = false
                if (savedPath != null) {
                    newlyCreatedPaths.add(savedPath)
                    imagePath = savedPath
                } else {
                    cameraMessage = "Could not save captured photo"
                }
            }
        } else {
            tempFile?.delete()
        }
    }

    val launchCameraCapture: () -> Unit = {
        try {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            val tempFile = File(dir, "capture_${UUID.randomUUID()}.jpg")
            pendingCameraPath = tempFile.absolutePath
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                tempFile
            )
            cameraMessage = null
            takePictureLauncher.launch(contentUri)
        } catch (_: Exception) {
            pendingCameraPath = null
            cameraMessage = "Camera is unavailable on this device"
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            cameraMessage = "Camera permission is needed to take a photo"
        }
    }

    val requestCameraPhoto: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val dismissWithCleanup: () -> Unit = {
        pendingCameraPath?.let { File(it).delete() }
        pendingCameraPath = null
        newlyCreatedPaths.forEach { path ->
            ProductImageStorage.deleteIfInternal(context, path)
        }
        newlyCreatedPaths.clear()
        onDismiss()
    }

    val saveWithCleanup: () -> Unit = {
        val chosenPath = imagePath
        newlyCreatedPaths.filter { it != chosenPath }.forEach { orphan ->
            ProductImageStorage.deleteIfInternal(context, orphan)
        }
        newlyCreatedPaths.clear()
        onSave(
            name.trim(),
            barcode.trim().takeIf { it.isNotEmpty() },
            existing?.unitsPerPack ?: 1,
            parsePesoToCents(costText) ?: 0L,
            parsePesoToCents(priceText) ?: 0L,
            if (existing == null) stockText.toIntOrNull() ?: 0 else existing.stockQty,
            existing?.reorderThreshold ?: 5,
            isFavorite,
            chosenPath
        )
    }

    val costCents = parsePesoToCents(costText) ?: 0L
    val priceCents = parsePesoToCents(priceText) ?: 0L
    val profitCents = priceCents - costCents
    val canSave = name.isNotBlank() && priceCents > 0L && !isSavingImage
    val currentImageFile = remember(imagePath) {
        imagePath?.let { File(it) }?.takeIf { it.exists() }
    }

    ModalBottomSheet(
        onDismissRequest = dismissWithCleanup,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isUnknownBarcodeMode -> "New Barcode Item"
                            existing != null -> "Edit Product"
                            else -> "Add Product"
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (isUnknownBarcodeMode) {
                        Text(
                            text = "Barcode captured! Fill in details to save and add to cart.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = {
                        userTouchedFavorite = true
                        isFavorite = !isFavorite
                    },
                    modifier = Modifier.testTag("product_favorite_toggle")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Pin to quick-tap grid",
                        tint = if (isFavorite) StoreTheme.semantics.warning else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Square product image picker (zero-permission Android Photo Picker)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StoreTheme.semantics.cardSubtle,
                    border = BorderStroke(0.5.dp, StoreTheme.semantics.divider),
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .then(
                            if (currentImageFile != null && !isSavingImage) {
                                Modifier.clickable { showImagePreviewModal = true }
                            } else {
                                Modifier
                            }
                        )
                        .testTag("product_image_preview")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        when {
                            isSavingImage -> {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(24.dp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            currentImageFile != null -> {
                                AsyncImage(
                                    model = currentImageFile,
                                    contentDescription = "Selected product image",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Rounded.Inventory2,
                                    contentDescription = "Product image placeholder",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Product Photo",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (currentImageFile != null) "Tap image to enlarge" else "Optional · Snap live or choose a photo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (cameraMessage != null) {
                        Text(
                            text = cameraMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = StoreTheme.semantics.danger
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !isSavingImage) { requestCameraPhoto() }
                                .testTag("take_product_photo_button")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StoreTheme.semantics.brandContainer,
                                modifier = Modifier.height(40.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CameraAlt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = "Take Photo",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !isSavingImage) {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("pick_product_image_button")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StoreTheme.semantics.cardSubtle,
                                border = BorderStroke(0.5.dp, StoreTheme.semantics.divider),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = if (currentImageFile != null) "Change" else "Gallery",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    if (currentImageFile != null && !isSavingImage) {
                        TextButton(
                            onClick = {
                                imagePath = null
                                cameraMessage = null
                            },
                            modifier = Modifier.testTag("remove_product_image_button")
                        ) {
                            Text(
                                text = "Remove photo",
                                style = MaterialTheme.typography.labelMedium,
                                color = StoreTheme.semantics.danger
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Product name *") },
                placeholder = { Text("e.g. Kopiko Blanca Twin Pack") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input")
            )

            OutlinedTextField(
                value = barcode,
                onValueChange = { raw ->
                    val cleaned = raw.trim()
                    barcode = cleaned
                    if (existing == null && !userTouchedFavorite) {
                        isFavorite = cleaned.isEmpty()
                    }
                },
                label = { Text("Barcode (optional)") },
                leadingIcon = {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_barcode_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it },
                    label = { Text("Cost (Puhunan)") },
                    prefix = { Text("₱") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_cost_input")
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Selling price *") },
                    prefix = { Text("₱") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_price_input")
                )
            }

            // Live margin preview pill
            if (priceCents > 0L) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (profitCents >= 0L) {
                        StoreTheme.semantics.profitContainer
                    } else {
                        StoreTheme.semantics.dangerContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Profit per piece",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val pct = if (costCents > 0L) (profitCents * 100L) / costCents else 0L
                        Text(
                            text = "${profitCents.toPesoString(includeSign = true)}${if (costCents > 0L) " ($pct%)" else ""}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = if (profitCents >= 0L) {
                                StoreTheme.semantics.profit
                            } else {
                                StoreTheme.semantics.danger
                            }
                        )
                    }
                }
            }

            if (existing == null) {
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Stock") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_stock_input")
                )
            }

            if (existing != null && onDelete != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { showDeleteConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StoreTheme.semantics.danger,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("delete_product_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Delete", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = saveWithCleanup,
                        enabled = canSave,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(52.dp)
                            .testTag("save_product_button")
                    ) {
                        Text("Save Changes", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                Button(
                    onClick = saveWithCleanup,
                    enabled = canSave,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_product_button")
                ) {
                    Text(
                        text = if (isUnknownBarcodeMode) "Save & Add to Cart" else "Save Product",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showDeleteConfirm && existing != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${existing.name}?") },
            text = {
                Text(
                    "This removes the item from your Stock list. Items linked to past sales or restocks are protected so your records stay accurate."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existing)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StoreTheme.semantics.danger
                    ),
                    modifier = Modifier.testTag("confirm_delete_product_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showImagePreviewModal && currentImageFile != null) {
        Dialog(
            onDismissRequest = { showImagePreviewModal = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.88f))
                    .clickable { showImagePreviewModal = false }
                    .padding(horizontal = 20.dp, vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                        .testTag("product_image_preview_modal")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = name.trim().ifEmpty { "Product Photo" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { showImagePreviewModal = false },
                                modifier = Modifier.testTag("close_image_preview_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close image preview",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 240.dp, max = 520.dp)
                                .padding(start = 12.dp, end = 12.dp, bottom = 14.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(StoreTheme.semantics.cardSubtle),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = currentImageFile,
                                contentDescription = name.trim().ifEmpty { "Product photo preview" },
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

