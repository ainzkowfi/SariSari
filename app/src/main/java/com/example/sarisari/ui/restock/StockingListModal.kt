package com.example.sarisari.ui.restock

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.sarisari.data.local.dto.parsePesoToCents
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.local.entity.StockingListItemEntity
import com.example.sarisari.ui.components.DashedTicketDivider
import com.example.sarisari.ui.components.MoneyText
import com.example.ui.theme.StoreTheme

@Composable
fun StockingListModal(
    histories: List<StockingListWithItems>,
    selectedListId: Long?,
    allProducts: List<ProductEntity>,
    suggestedLowStock: List<ProductEntity>,
    lowStockThreshold: Int,
    onOpenEntry: (Long) -> Unit,
    onBackToHistory: () -> Unit,
    onStartNewList: () -> Unit,
    onDuplicateAsNew: (Long) -> Unit,
    onDeleteList: (Long) -> Unit,
    onAddProduct: (listId: Long, ProductEntity) -> Unit,
    onAddCustom: (listId: Long, name: String) -> Unit,
    onToggleChecked: (StockingListItemEntity) -> Unit,
    onUpdateQty: (StockingListItemEntity, Int) -> Unit,
    onUpdateUnitCost: (StockingListItemEntity, Long) -> Unit,
    onDeleteItem: (StockingListItemEntity) -> Unit,
    onCommitChecked: (listId: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var query by remember { mutableStateOf("") }
    var pendingDeleteItem by remember { mutableStateOf<StockingListItemEntity?>(null) }
    var pendingDeleteList by remember { mutableStateOf<StockingListWithItems?>(null) }

    val selectedEntry = remember(histories, selectedListId) {
        selectedListId?.takeIf { it > 0L }?.let { id -> histories.find { it.list.id == id } }
    }
    val isNewDraft = selectedListId == 0L
    val isViewingEntry = isNewDraft || selectedEntry != null

    LaunchedEffect(selectedListId) {
        query = ""
    }

    val handleBackOrOutside: () -> Unit = {
        if (isViewingEntry) {
            query = ""
            focusManager.clearFocus()
            onBackToHistory()
        } else {
            onDismiss()
        }
    }

    val productById = remember(allProducts) { allProducts.associateBy { it.id } }
    val fuzzyMatches = remember(allProducts, query) { fuzzyMatchProducts(allProducts, query, limit = 6) }

    Dialog(
        onDismissRequest = handleBackOrOutside,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = handleBackOrOutside)

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.36f))
                .clickable(onClick = handleBackOrOutside)
                .windowInsetsPadding(
                    WindowInsets.statusBars
                        .union(WindowInsets.navigationBars)
                        .union(WindowInsets.ime)
                )
                .padding(vertical = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.5.dp, StoreTheme.semantics.divider),
                modifier = Modifier
                    .fillMaxWidth(0.96f)
                    .widthIn(max = 600.dp)
                    .fillMaxHeight(0.94f)
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.12f)
                    )
                    .clickable(enabled = false) {}
                    .testTag("stocking_list_modal")
            ) {
                if (!isViewingEntry) {
                    StockingHistoryView(
                        histories = histories,
                        onOpenEntry = onOpenEntry,
                        onStartNewList = onStartNewList,
                        onRequestDeleteList = { pendingDeleteList = it },
                        onDismiss = onDismiss
                    )
                } else {
                    val activeListId = selectedEntry?.list?.id ?: 0L
                    val isCompletedEntry = selectedEntry?.list?.isCompleted == true
                    val items = selectedEntry?.items.orEmpty()
                    val subtotals = remember(items) { computeStockingSubtotals(items) }
                    val formattedTimestamp = remember(selectedEntry?.displayTimestampMillis, isNewDraft) {
                        if (selectedEntry != null) {
                            formatFullStockingTimestamp(selectedEntry.displayTimestampMillis)
                        } else {
                            "New list · Saves when you add an item"
                        }
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        StockingEntryHeader(
                            title = if (isCompletedEntry) "Past Stocking List" else "Stocking List",
                            timestampText = formattedTimestamp,
                            onBack = handleBackOrOutside,
                            onDismiss = onDismiss
                        )

                        if (isCompletedEntry) {
                            Surface(
                                color = StoreTheme.semantics.profitContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .padding(bottom = 8.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "Completed · Any edit starts a new stocking list",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = StoreTheme.semantics.profit,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Pinned search / add bar
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = {
                                Text(
                                    text = if (isCompletedEntry) "Add item to start new list..." else "Search product or add item...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(
                                        onClick = { query = "" },
                                        modifier = Modifier.testTag("stocking_clear_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Clear,
                                            contentDescription = "Clear search",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    val trimmed = query.trim()
                                    if (trimmed.isNotEmpty()) {
                                        onAddCustom(activeListId, trimmed)
                                        query = ""
                                        focusManager.clearFocus()
                                    }
                                }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedBorderColor = StoreTheme.semantics.divider
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .testTag("stocking_search_input")
                        )

                        Spacer(Modifier.height(6.dp))
                        DashedTicketDivider(color = StoreTheme.semantics.divider)

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 6.dp, bottom = 12.dp)
                            ) {
                                if (query.isBlank() && suggestedLowStock.isNotEmpty()) {
                                    item(key = "low_stock_strip") {
                                        SuggestedLowStockStrip(
                                            products = suggestedLowStock,
                                            onAdd = { product -> onAddProduct(activeListId, product) }
                                        )
                                    }
                                }

                                if (items.isEmpty()) {
                                    item(key = "empty_state") {
                                        EmptyStockingContent(modifier = Modifier.padding(vertical = 52.dp))
                                    }
                                } else {
                                    itemsIndexed(items, key = { _, item -> "item_${item.id}" }) { index, item ->
                                        CompactReceiptRow(
                                            item = item,
                                            isHistorySnapshot = isCompletedEntry,
                                            linkedProduct = item.productId?.let { productById[it] },
                                            lowStockThreshold = lowStockThreshold,
                                            onToggleChecked = { onToggleChecked(item) },
                                            onUpdateQty = { qty -> onUpdateQty(item, qty) },
                                            onUpdateUnitCost = { cents -> onUpdateUnitCost(item, cents) },
                                            onDelete = { pendingDeleteItem = item }
                                        )
                                        if (index < items.lastIndex) {
                                            HorizontalDivider(
                                                color = StoreTheme.semantics.divider,
                                                thickness = 0.5.dp,
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = query.isNotBlank(),
                                enter = fadeIn(tween(120)),
                                exit = fadeOut(tween(100)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                ProductSearchDropdown(
                                    query = query.trim(),
                                    matches = fuzzyMatches,
                                    lowStockThreshold = lowStockThreshold,
                                    onSelectProduct = { product ->
                                        onAddProduct(activeListId, product)
                                        query = ""
                                        focusManager.clearFocus()
                                    },
                                    onAddCustom = {
                                        onAddCustom(activeListId, query.trim())
                                        query = ""
                                        focusManager.clearFocus()
                                    }
                                )
                            }
                        }

                        DashedTicketDivider(color = StoreTheme.semantics.divider)
                        val completedEntry = selectedEntry?.takeIf { it.list.isCompleted }
                        if (completedEntry != null) {
                            CompletedEntryFooter(
                                totalCents = completedEntry.totalEstimateCents,
                                onReuseAsNew = { onDuplicateAsNew(activeListId) }
                            )
                        } else {
                            StockingSummaryFooter(
                                restockEstCents = subtotals.checkedTotalCents,
                                checkedCount = subtotals.checkedCount,
                                onCommit = { onCommitChecked(activeListId) }
                            )
                        }
                    }
                }
            }
        }

        val itemToDelete = pendingDeleteItem
        if (itemToDelete != null) {
            val deletingFromHistory = selectedEntry?.list?.isCompleted == true
            AlertDialog(
                onDismissRequest = { pendingDeleteItem = null },
                title = { Text("Remove ${itemToDelete.name}?") },
                text = {
                    Text(
                        if (deletingFromHistory) {
                            "This starts a new stocking list without this item. The past history entry won't change."
                        } else {
                            "This removes the item from your stocking list."
                        }
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            pendingDeleteItem = null
                            onDeleteItem(itemToDelete)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StoreTheme.semantics.danger,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.testTag("confirm_delete_stocking_item_button")
                    ) {
                        Text("Remove")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteItem = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        val listToDelete = pendingDeleteList
        if (listToDelete != null) {
            val ts = formatFullStockingTimestamp(listToDelete.displayTimestampMillis)
            AlertDialog(
                onDismissRequest = { pendingDeleteList = null },
                title = { Text("Delete stocking list?") },
                text = {
                    Text("This permanently removes the list from $ts from your stocking history.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            pendingDeleteList = null
                            onDeleteList(listToDelete.list.id)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StoreTheme.semantics.danger,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.testTag("confirm_delete_stocking_list_button")
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteList = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun StockingEntryHeader(
    title: String,
    timestampText: String,
    onBack: () -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("stocking_back_to_history_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to stocking history",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = timestampText,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("stocking_list_close_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close stocking list",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SuggestedLowStockStrip(
    products: List<ProductEntity>,
    onAdd: (ProductEntity) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "LOW STOCK",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = StoreTheme.semantics.warning,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(products, key = { "suggest_${it.id}" }) { product ->
                val isOut = product.stockQty <= 0
                Surface(
                    onClick = { onAdd(product) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isOut) StoreTheme.semantics.dangerContainer else StoreTheme.semantics.warningContainer,
                    border = BorderStroke(
                        0.5.dp,
                        if (isOut) StoreTheme.semantics.danger.copy(alpha = 0.3f) else StoreTheme.semantics.warning.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("stocking_suggest_${product.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add ${product.name}",
                            tint = if (isOut) StoreTheme.semantics.danger else StoreTheme.semantics.warning,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 128.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isOut) "Out" else "${product.stockQty}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (isOut) StoreTheme.semantics.danger else StoreTheme.semantics.warning
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactReceiptRow(
    item: StockingListItemEntity,
    isHistorySnapshot: Boolean,
    linkedProduct: ProductEntity?,
    lowStockThreshold: Int,
    onToggleChecked: () -> Unit,
    onUpdateQty: (Int) -> Unit,
    onUpdateUnitCost: (Long) -> Unit,
    onDelete: () -> Unit
) {
    // History snapshots stay fully readable (no strikethrough or dim opacity) until edited into a new list
    val showAsPicked = !isHistorySnapshot && item.isChecked
    val rowAlpha by animateFloatAsState(
        targetValue = if (showAsPicked) 0.48f else 1f,
        animationSpec = tween(160),
        label = "stockingRowAlpha"
    )
    val strike = if (showAsPicked) TextDecoration.LineThrough else TextDecoration.None
    var showCostDialog by remember(item.id) { mutableStateOf(false) }

    val subtitleText = when {
        linkedProduct == null -> "Unlisted"
        linkedProduct.stockQty <= 0 -> "Out of stock"
        linkedProduct.stockQty <= lowStockThreshold -> "${linkedProduct.stockQty} left · Low"
        else -> "${linkedProduct.stockQty} in stock"
    }
    val subtitleColor = when {
        linkedProduct != null && linkedProduct.stockQty <= 0 -> StoreTheme.semantics.danger
        linkedProduct != null && linkedProduct.stockQty <= lowStockThreshold -> StoreTheme.semantics.warning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (showAsPicked) StoreTheme.semantics.cardSubtle.copy(alpha = 0.55f)
                else Color.Transparent
            )
            .alpha(rowAlpha)
            .padding(horizontal = 14.dp, vertical = 7.dp)
            .testTag("stocking_item_${item.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleChecked)
                .padding(vertical = 2.dp)
                .testTag("stocking_toggle_${item.id}")
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                        textDecoration = strike
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = item.lineTotalCents.toPesoString(),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                    textDecoration = strike
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(
                        color = StoreTheme.semantics.cardSubtle,
                        shape = RoundedCornerShape(8.dp)
                    )
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clickable(enabled = item.plannedQty > 1) {
                            onUpdateQty(item.plannedQty - 1)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("stocking_qty_minus_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease quantity",
                        tint = if (item.plannedQty > 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = "${item.plannedQty}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = strike
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clickable { onUpdateQty(item.plannedQty + 1) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("stocking_qty_plus_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase quantity",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            val missingCost = item.unitCostCents <= 0L
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (missingCost) StoreTheme.semantics.brandContainer else Color.Transparent,
                border = BorderStroke(
                    width = 0.5.dp,
                    color = if (missingCost) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else StoreTheme.semantics.divider
                ),
                modifier = Modifier
                    .clickable { showCostDialog = true }
                    .testTag("stocking_cost_${item.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (missingCost) "Set cost" else "@ ${item.unitCostCents.toPesoString()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (missingCost) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit unit cost",
                        tint = if (missingCost) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            if (showCostDialog) {
                EditStockingCostDialog(
                    itemName = item.name,
                    plannedQty = item.plannedQty,
                    initialUnitCostCents = item.unitCostCents,
                    onDismiss = { showCostDialog = false },
                    onSaveUnitCost = { unitCostCents ->
                        onUpdateUnitCost(unitCostCents)
                        showCostDialog = false
                    }
                )
            }

            Spacer(Modifier.weight(1f))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clickable(onClick = onDelete)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("stocking_delete_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove ${item.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ProductSearchDropdown(
    query: String,
    matches: List<ProductEntity>,
    lowStockThreshold: Int,
    onSelectProduct: (ProductEntity) -> Unit,
    onAddCustom: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, StoreTheme.semantics.divider),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 300.dp)
            .testTag("stocking_search_dropdown")
    ) {
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            if (matches.isNotEmpty()) {
                item(key = "dd_header") {
                    Text(
                        text = "INVENTORY MATCHES",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
                items(matches, key = { "dd_prod_${it.id}" }) { product ->
                    val isLow = product.stockQty <= lowStockThreshold
                    val isOut = product.stockQty <= 0
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectProduct(product) }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                            .testTag("stocking_match_${product.id}")
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = product.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isOut) "Out of stock" else "${product.stockQty} left",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = when {
                                    isOut -> StoreTheme.semantics.danger
                                    isLow -> StoreTheme.semantics.warning
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        MoneyText(
                            cents = product.costPriceCents,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = StoreTheme.semantics.divider, thickness = 0.5.dp)
                }
            }

            item(key = "dd_custom_add") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onAddCustom)
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                        .testTag("stocking_add_custom")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "+ Add \"$query\" to Stocking List",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStockingContent(
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Checklist,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.size(36.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Your stocking list is empty",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Search inventory above or tap a low-stock suggestion.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CompletedEntryFooter(
    totalCents: Long,
    onReuseAsNew: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "List Total",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MoneyText(
                cents = totalCents,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Button(
            onClick = onReuseAsNew,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("stocking_reuse_list_button")
        ) {
            Text(
                text = "Start New List from This",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun StockingSummaryFooter(
    restockEstCents: Long,
    checkedCount: Int,
    onCommit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Restock Est.",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MoneyText(
                cents = restockEstCents,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Button(
            onClick = onCommit,
            enabled = checkedCount > 0,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("stocking_commit_button")
        ) {
            Text(
                text = "Receive Stock & Clear Picked",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun EditStockingCostDialog(
    itemName: String,
    plannedQty: Int,
    initialUnitCostCents: Long,
    onDismiss: () -> Unit,
    onSaveUnitCost: (Long) -> Unit
) {
    val safeQty = plannedQty.coerceAtLeast(1)
    var isTotalMode by remember { mutableStateOf(false) }
    var amountText by remember {
        mutableStateOf(
            if (initialUnitCostCents > 0L) "%.2f".format(initialUnitCostCents / 100.0) else ""
        )
    }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val enteredCents = parsePesoToCents(amountText) ?: 0L
    val computedUnitCents = if (isTotalMode) {
        if (safeQty > 0) (enteredCents + safeQty / 2) / safeQty else 0L
    } else {
        enteredCents
    }
    val computedTotalCents = computedUnitCents * safeQty

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = itemName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isTotalMode,
                        onClick = {
                            if (isTotalMode) {
                                isTotalMode = false
                                amountText = if (computedUnitCents > 0L) "%.2f".format(computedUnitCents / 100.0) else ""
                            }
                        },
                        label = { Text("Per piece") },
                        modifier = Modifier.testTag("stocking_cost_mode_unit")
                    )
                    FilterChip(
                        selected = isTotalMode,
                        onClick = {
                            if (!isTotalMode) {
                                isTotalMode = true
                                val total = computedUnitCents * safeQty
                                amountText = if (total > 0L) "%.2f".format(total / 100.0) else ""
                            }
                        },
                        label = { Text("Total ($safeQty pcs)") },
                        modifier = Modifier.testTag("stocking_cost_mode_total")
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) {
                            amountText = filtered
                        }
                    },
                    label = { Text(if (isTotalMode) "Total paid" else "Unit cost") },
                    prefix = { Text("₱") },
                    placeholder = { Text("0.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onSaveUnitCost(computedUnitCents) }
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("stocking_cost_dialog_input")
                )

                Text(
                    text = "$safeQty × ${computedUnitCents.toPesoString()} = ${computedTotalCents.toPesoString()}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveUnitCost(computedUnitCents) },
                modifier = Modifier.testTag("stocking_cost_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
