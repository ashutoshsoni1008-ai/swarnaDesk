package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.FormatUtils
import com.example.data.model.InventoryItem
import com.example.data.model.MakingChargeType
import com.example.data.model.MetalType
import com.example.data.model.ShopSettings
import com.example.data.model.StockStatus
import com.example.data.model.safeEnumValueOf
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatKpiCard
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.HeritageEmerald
import com.example.ui.theme.NumericMonoFamily
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SilverSurface
import com.example.ui.theme.SoftEmeraldTint
import com.example.ui.theme.WarmGoldTint
import kotlin.math.max

@Composable
fun InventoryScreen(
    settings: ShopSettings,
    inventory: List<InventoryItem>,
    onSaveItem: (InventoryItem) -> Unit,
    onDeleteItem: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }
    var editingItem by remember { mutableStateOf<InventoryItem?>(null) }
    var showForm by remember { mutableStateOf(false) }

    val inStock = remember(inventory) { inventory.filter { it.status == StockStatus.IN_STOCK.name && it.quantity > 0L } }
    val totalGoldNetWt = remember(inStock) {
        inStock.filter { it.metalType == MetalType.GOLD.name }.sumOf { it.netWeightGrams * it.quantity }
    }
    val totalSilverNetWt = remember(inStock) {
        inStock.filter { it.metalType == MetalType.SILVER.name }.sumOf { it.netWeightGrams * it.quantity }
    }
    val totalValuation = remember(inStock, settings) {
        inStock.sumOf { it.estimatedValue(settings) * it.quantity }
    }

    val filtered = remember(inventory, search, filter) {
        inventory.filter { item ->
            val matchesFilter = when (filter) {
                "GOLD" -> item.metalType == MetalType.GOLD.name
                "SILVER" -> item.metalType == MetalType.SILVER.name
                "IN_STOCK" -> item.status == StockStatus.IN_STOCK.name && item.quantity > 0L
                "SOLD" -> item.status == StockStatus.SOLD.name || item.quantity == 0L
                else -> true
            }
            val q = search.trim()
            val matchesQuery = q.isEmpty() ||
                item.name.contains(q, ignoreCase = true) ||
                item.sku.contains(q, ignoreCase = true) ||
                item.huid.contains(q, ignoreCase = true) ||
                item.category.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingItem = null
                    showForm = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_inventory_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Jewellery Stock Item")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = strings.inventoryTitle,
                    subtitle = "Live stock valuation: ${FormatUtils.inr(totalValuation)}"
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatKpiCard(
                        label = strings.goldInStock,
                        value = FormatUtils.weight(totalGoldNetWt),
                        caption = "${inStock.count { it.metalType == MetalType.GOLD.name }} SKUs",
                        icon = Icons.Filled.Inventory2,
                        accentColor = BurnishedGold,
                        containerColor = WarmGoldTint,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        label = strings.silverInStock,
                        value = FormatUtils.weight(totalSilverNetWt),
                        caption = "${inStock.count { it.metalType == MetalType.SILVER.name }} SKUs",
                        icon = Icons.Filled.Inventory2,
                        accentColor = SilverMist,
                        containerColor = SilverSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(strings.searchStockPlaceholder) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = strings.searchStockPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to "All Stock",
                        "IN_STOCK" to "In Stock",
                        "GOLD" to "Gold",
                        "SILVER" to "Silver",
                        "SOLD" to "Sold"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = filter == key,
                            onClick = { filter = key },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyLedgerCard(
                        icon = Icons.Filled.Inventory2,
                        title = strings.inventoryTitle,
                        description = "Tag gold and silver pieces with SKU, HUID, Gross/Net weight, and making charges. Stock auto-deducts when billed.",
                        action = {
                            Button(onClick = { editingItem = null; showForm = true }) {
                                Text(strings.addFirstStock)
                            }
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    StockItemCard(
                        item = item,
                        settings = settings,
                        onEdit = {
                            editingItem = item
                            showForm = true
                        },
                        onDelete = { onDeleteItem(item.id) }
                    )
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showForm) {
        InventoryFormDialog(
            initial = editingItem,
            defaultMakingPercent = settings.defaultMakingPercent,
            onDismiss = { showForm = false },
            onSave = { saved ->
                onSaveItem(saved)
                showForm = false
            }
        )
    }
}

@Composable
private fun StockItemCard(
    item: InventoryItem,
    settings: ShopSettings,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isGold = item.metalType == MetalType.GOLD.name
    val inStock = item.status == StockStatus.IN_STOCK.name && item.quantity > 0L

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.photoUri.isNotBlank()) {
                AsyncImage(
                    model = Uri.parse(item.photoUri),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.width(12.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isGold) WarmGoldTint else SilverSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.purityLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = NumericMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isGold) BurnishedGold else SilverMist
                    )
                }
                Spacer(Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StatusPill(
                        text = if (inStock) "Qty ${item.quantity}" else "SOLD",
                        containerColor = if (inStock) SoftEmeraldTint else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (inStock) HeritageEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "SKU: ${item.sku}${if (item.huid.isNotBlank()) " • HUID: ${item.huid}" else ""} • ${item.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Gross ${FormatUtils.weight(item.grossWeightGrams)} • Net ${FormatUtils.weight(item.netWeightGrams)} • ${item.purityLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Est. ${FormatUtils.inr(item.estimatedValue(settings))}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = NumericMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Column {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit Stock Item", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete Stock Item", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun InventoryFormDialog(
    initial: InventoryItem?,
    defaultMakingPercent: Double,
    onDismiss: () -> Unit,
    onSave: (InventoryItem) -> Unit
) {
    var sku by remember { mutableStateOf(initial?.sku ?: "TAG-${(1000..9999).random()}") }
    var huid by remember { mutableStateOf(initial?.huid ?: "") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Ring") }
    var metal by remember { mutableStateOf(safeEnumValueOf(initial?.metalType, MetalType.GOLD)) }
    var purity by remember { mutableStateOf(initial?.purityLabel ?: "22K") }
    var grossStr by remember { mutableStateOf(initial?.grossWeightGrams?.takeIf { it > 0 }?.toString() ?: "") }
    var stoneWtStr by remember { mutableStateOf(initial?.stoneWeightGrams?.toString() ?: "0") }
    var makingType by remember { mutableStateOf(safeEnumValueOf(initial?.makingChargeType, MakingChargeType.PERCENT)) }
    var makingValStr by remember { mutableStateOf((initial?.makingChargeValue ?: defaultMakingPercent).toString()) }
    var stoneChargeStr by remember { mutableStateOf((initial?.stoneCharge ?: 0.0).toString()) }
    var qtyStr by remember { mutableStateOf((initial?.quantity ?: 1L).toString()) }
    var photoUri by remember { mutableStateOf(initial?.photoUri ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    val gross = grossStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val stoneWt = stoneWtStr.toDoubleOrNull()?.coerceIn(0.0, gross) ?: 0.0
    val netWt = max(0.0, gross - stoneWt)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initial == null) "Add Stock Ornament" else "Edit Stock Item",
                        style = MaterialTheme.typography.titleLarge
                    )
                    TextButton(onClick = onDismiss) { Text("Close") }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sku,
                        onValueChange = { sku = it.uppercase() },
                        label = { Text("SKU / Tag #") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = huid,
                        onValueChange = { huid = it.uppercase() },
                        label = { Text("6-Digit HUID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ornament Name* (e.g. Bridal Necklace)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Ring", "Necklace", "Bangle", "Chain", "Earrings", "Mangalsutra", "Coin", "Anklet", "Silverware")
                        .forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) }
                            )
                        }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetalType.entries.forEach { m ->
                        FilterChip(
                            selected = metal == m,
                            onClick = {
                                metal = m
                                purity = if (m == MetalType.GOLD) "22K" else "999"
                            },
                            label = { Text(m.label) }
                        )
                    }
                }

                val purities = if (metal == MetalType.GOLD) listOf("24K", "22K", "20K", "18K", "14K") else listOf("999", "925")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    purities.forEach { p ->
                        FilterChip(selected = purity == p, onClick = { purity = p }, label = { Text(p) })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = grossStr,
                        onValueChange = { grossStr = it },
                        label = { Text("Gross Wt (g)*") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stoneWtStr,
                        onValueChange = { stoneWtStr = it },
                        label = { Text("Less Stone (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Calculated Net Metal Weight: ${FormatUtils.weight(netWt)}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = NumericMonoFamily),
                    color = MaterialTheme.colorScheme.primary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MakingChargeType.entries.forEach { mt ->
                        FilterChip(
                            selected = makingType == mt,
                            onClick = { makingType = mt },
                            label = { Text(mt.label) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = makingValStr,
                        onValueChange = { makingValStr = it },
                        label = { Text("Making Value") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stoneChargeStr,
                        onValueChange = { stoneChargeStr = it },
                        label = { Text("Stone ₹") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = qtyStr,
                        onValueChange = { qtyStr = it.filter(Char::isDigit) },
                        label = { Text("Qty") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.7f)
                    )
                }

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (photoUri.isBlank()) "Attach Ornament Photo (Photo Picker)" else "Change Ornament Photo")
                }

                if (!errorText.isNullOrBlank()) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = {
                        if (name.isBlank() || gross <= 0.0) {
                            errorText = "Enter ornament name and gross weight (> 0g)."
                            return@Button
                        }
                        val qty = qtyStr.toLongOrNull()?.coerceAtLeast(0L) ?: 1L
                        onSave(
                            (initial ?: InventoryItem()).copy(
                                sku = sku.trim().ifBlank { "TAG-01" },
                                huid = huid.trim(),
                                name = name.trim(),
                                category = category,
                                metalType = metal.name,
                                purityLabel = purity,
                                grossWeightGrams = gross,
                                stoneWeightGrams = stoneWt,
                                netWeightGrams = netWt,
                                makingChargeType = makingType.name,
                                makingChargeValue = makingValStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                                stoneCharge = stoneChargeStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                                quantity = qty,
                                status = if (qty == 0L) StockStatus.SOLD.name else StockStatus.IN_STOCK.name,
                                photoUri = photoUri
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Stock Item")
                }
            }
        }
    }
}
