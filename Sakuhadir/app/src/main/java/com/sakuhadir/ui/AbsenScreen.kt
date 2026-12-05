package com.sakuhadir.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sakuhadir.AbsenRowItem
import com.sakuhadir.AbsenSummary
import com.sakuhadir.AbsensiViewModel
import com.sakuhadir.Config
import java.time.format.DateTimeFormatter

private val absenDateDisplayFormatter =
    DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", AbsensiViewModel.LOCALE_ID)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AbsenScreen(
    viewModel: AbsensiViewModel,
    onShowUndoMessage: (message: String, onUndo: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.absenUiState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.absenSearchQuery.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<AbsenRowItem?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                KelasHeader(
                    viewModel = viewModel,
                    trailingContent = {
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DateRange,
                                contentDescription = "Pilih tanggal",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = uiState.tanggal.format(absenDateDisplayFormatter),
                                maxLines = 1
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                SummaryStrip(
                    summary = uiState.summary,
                    activeFilter = uiState.statusFilter,
                    onToggleFilter = viewModel::toggleAbsenStatusFilter
                )

                Spacer(modifier = Modifier.height(10.dp))

                SearchField(
                    query = searchQuery,
                    onQueryChange = viewModel::setAbsenSearchQuery
                )
            }
        }

        val activeFilter = uiState.statusFilter
        val isSearchEmpty = uiState.totalMuridAktif > 0 &&
            activeFilter == null &&
            uiState.belumAbsenRows.isEmpty() &&
            uiState.sudahAbsenRows.isEmpty()

        when {
            uiState.totalMuridAktif == 0 -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada murid aktif.\nTambahkan murid di tab Murid.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            isSearchEmpty -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tidak ada murid yang cocok.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            activeFilter != null -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    stickyHeader(key = "header_filter_$activeFilter") {
                        SectionHeaderRow(
                            title = "$activeFilter (${uiState.filteredStatusRows.size})"
                        )
                    }

                    if (uiState.filteredStatusRows.isEmpty()) {
                        item(key = "empty_filter") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Tidak ada murid pada kategori $activeFilter.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(
                            items = uiState.filteredStatusRows,
                            key = { it.murid.id }
                        ) { item ->
                            if (activeFilter == AbsensiViewModel.STATUS_BELUM) {
                                BelumAbsenRow(
                                    item = item,
                                    onTandaiHadir = {
                                        val tanggal = viewModel.tandaiHadir(item.murid.id)
                                        onShowUndoMessage(
                                            "${item.murid.nama} ditandai ${AbsensiViewModel.STATUS_HADIR}"
                                        ) {
                                            viewModel.pulihkanAbsensi(
                                                tanggal,
                                                item.murid.id,
                                                item.absensi
                                            )
                                        }
                                    },
                                    onOpenTidakHadir = { editingItem = item }
                                )
                            } else {
                                SudahAbsenRow(
                                    item = item,
                                    onClick = { editingItem = item }
                                )
                            }
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    stickyHeader(key = "header_belum") {
                        SectionHeaderRow(
                            title = "Belum absen (${uiState.belumAbsenRows.size})"
                        )
                    }

                    items(
                        items = uiState.belumAbsenRows,
                        key = { it.murid.id }
                    ) { item ->
                        BelumAbsenRow(
                            item = item,
                            onTandaiHadir = {
                                val tanggal = viewModel.tandaiHadir(item.murid.id)
                                onShowUndoMessage(
                                    "${item.murid.nama} ditandai ${AbsensiViewModel.STATUS_HADIR}"
                                ) {
                                    viewModel.pulihkanAbsensi(
                                        tanggal,
                                        item.murid.id,
                                        item.absensi
                                    )
                                }
                            },
                            onOpenTidakHadir = { editingItem = item }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }

                    stickyHeader(key = "header_sudah") {
                        SectionHeaderRow(
                            title = "Sudah absen (${uiState.sudahAbsenRows.size})"
                        )
                    }

                    items(
                        items = uiState.sudahAbsenRows,
                        key = { it.murid.id }
                    ) { item ->
                        SudahAbsenRow(
                            item = item,
                            onClick = { editingItem = item }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        KalenderDialog(
            tanggalAwal = uiState.tanggal,
            mode = KalenderMode.HARI,
            onPilih = { selected ->
                viewModel.setAbsenDate(selected)
                showDatePicker = false
            },
            onBatal = { showDatePicker = false }
        )
    }

    val activeEdit = editingItem
    if (activeEdit != null) {
        AbsenStatusBottomSheet(
            item = activeEdit,
            onDismiss = { editingItem = null },
            onSave = { status, keterangan ->
                val tanggal = viewModel.simpanStatusAbsensi(activeEdit, status, keterangan)
                editingItem = null
                onShowUndoMessage("${activeEdit.murid.nama} ditandai $status") {
                    viewModel.pulihkanAbsensi(tanggal, activeEdit.murid.id, activeEdit.absensi)
                }
            },
            onKembalikanBelumAbsen = {
                viewModel.hapusAbsensi(activeEdit.murid.id)
                editingItem = null
            }
        )
    }
}

@Composable
private fun SectionHeaderRow(title: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun SummaryStrip(
    summary: AbsenSummary,
    activeFilter: String?,
    onToggleFilter: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SummaryBadge(
            label = AbsensiViewModel.STATUS_HADIR,
            count = summary.hadir,
            selected = activeFilter == AbsensiViewModel.STATUS_HADIR,
            onClick = { onToggleFilter(AbsensiViewModel.STATUS_HADIR) }
        )
        SummaryBadge(
            label = "Sakit",
            count = summary.sakit,
            selected = activeFilter == "Sakit",
            onClick = { onToggleFilter("Sakit") }
        )
        SummaryBadge(
            label = "Izin",
            count = summary.izin,
            selected = activeFilter == "Izin",
            onClick = { onToggleFilter("Izin") }
        )
        SummaryBadge(
            label = "Alfa",
            count = summary.alfa,
            selected = activeFilter == "Alfa",
            onClick = { onToggleFilter("Alfa") }
        )
        SummaryBadge(
            label = AbsensiViewModel.STATUS_BELUM,
            count = summary.belum,
            selected = activeFilter == AbsensiViewModel.STATUS_BELUM,
            onClick = { onToggleFilter(AbsensiViewModel.STATUS_BELUM) }
        )
    }
}

@Composable
private fun SummaryBadge(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val container = StatusColors.badgeContainer(label)
    val content = StatusColors.badgeContent(label)
    val shape = RoundedCornerShape(10.dp)

    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(container)
            .then(
                if (selected) {
                    Modifier.border(width = 2.dp, color = content, shape = shape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Filter aktif",
                tint = content,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = "$label: $count",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = content
        )
    }
}

@Composable
private fun BelumAbsenRow(
    item: AbsenRowItem,
    onTandaiHadir: () -> Unit,
    onOpenTidakHadir: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = item.murid.nama,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        )

        FilledTonalButton(
            onClick = onOpenTidakHadir,
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            Text("Tidak hadir", maxLines = 1)
        }

        Spacer(modifier = Modifier.width(8.dp))

        FilledTonalIconButton(
            onClick = onTandaiHadir,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Tandai ${item.murid.nama} Hadir"
            )
        }
    }
}

@Composable
private fun SudahAbsenRow(
    item: AbsenRowItem,
    onClick: () -> Unit
) {
    val record = item.absensi ?: return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = item.murid.nama,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            if (record.jam.isNotEmpty()) {
                Text(
                    text = record.jam,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(StatusColors.badgeContainer(record.status))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = record.status,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = StatusColors.badgeContent(record.status)
                )
            }
            if (record.keterangan.isNotBlank()) {
                Text(
                    text = record.keterangan,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AbsenStatusBottomSheet(
    item: AbsenRowItem,
    onDismiss: () -> Unit,
    onSave: (status: String, keterangan: String) -> Unit,
    onKembalikanBelumAbsen: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditingExisting = item.absensi != null
    val statusOptions = remember(isEditingExisting) {
        if (isEditingExisting) {
            listOf(AbsensiViewModel.STATUS_HADIR) + Config.statusTidakHadir
        } else {
            Config.statusTidakHadir
        }
    }
    val initialStatus = item.absensi?.status?.takeIf { it in statusOptions }
        ?: statusOptions.first()
    val initialKeterangan = item.absensi?.keterangan.orEmpty()

    var selectedStatus by remember(item.murid.id, item.absensi) { mutableStateOf(initialStatus) }
    var keterangan by remember(item.murid.id, item.absensi) { mutableStateOf(initialKeterangan) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = item.murid.nama,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (isEditingExisting) "Ubah Status" else "Status Tidak Hadir",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                statusOptions.forEach { status ->
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = { selectedStatus = status },
                        label = { Text(status) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = keterangan,
                onValueChange = { keterangan = it },
                label = { Text("Keterangan (opsional)") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Batal")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onSave(selectedStatus, keterangan) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Simpan")
                }
            }

            if (isEditingExisting) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = onKembalikanBelumAbsen,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = "Kembalikan ke belum absen",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
