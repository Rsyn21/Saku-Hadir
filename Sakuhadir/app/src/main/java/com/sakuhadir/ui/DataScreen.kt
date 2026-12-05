package com.sakuhadir.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sakuhadir.AbsensiViewModel
import com.sakuhadir.Config
import com.sakuhadir.DataDetailDisplayRow
import com.sakuhadir.data.RekapMuridRow
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

private fun formatShortDayDate(date: LocalDate): String {
    val day = date.dayOfWeek
        .getDisplayName(TextStyle.SHORT_STANDALONE, AbsensiViewModel.LOCALE_ID)
        .replace(".", "")
        .take(3)
        .replaceFirstChar { it.titlecase(AbsensiViewModel.LOCALE_ID) }
    val month = date.month
        .getDisplayName(TextStyle.SHORT_STANDALONE, AbsensiViewModel.LOCALE_ID)
        .replace(".", "")
        .take(3)
        .replaceFirstChar { it.titlecase(AbsensiViewModel.LOCALE_ID) }
    return "$day, ${date.dayOfMonth} $month ${date.year}"
}

private fun formatShortMonthYear(date: LocalDate): String {
    val month = date.month
        .getDisplayName(TextStyle.SHORT_STANDALONE, AbsensiViewModel.LOCALE_ID)
        .replace(".", "")
        .take(3)
        .replaceFirstChar { it.titlecase(AbsensiViewModel.LOCALE_ID) }
    return "$month ${date.year}"
}

private val hhMmFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val hhMmRegex = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

@Composable
fun DataScreen(
    viewModel: AbsensiViewModel,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selectedDate by viewModel.selectedDataDate.collectAsStateWithLifecycle()
    val detailRows by viewModel.dataDetailRows.collectAsStateWithLifecycle()
    val rekapList by viewModel.dataRekapBulanan.collectAsStateWithLifecycle()
    val searchQuery by viewModel.dataSearchQuery.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()
    val isEditMode by viewModel.isDataEditMode.collectAsStateWithLifecycle()
    val hasDraftChanges by viewModel.dataHasDraftChanges.collectAsStateWithLifecycle()

    var selectedMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Per hari, 1 = Rekap
    var showKalender by remember { mutableStateOf(false) }
    var editingRow by remember { mutableStateOf<DataDetailDisplayRow?>(null) }
    var showCancelConfirm by remember { mutableStateOf(false) }

    val handleBatalEdit = {
        if (hasDraftChanges) {
            showCancelConfirm = true
        } else {
            viewModel.batalDataEdit()
        }
    }

    BackHandler(enabled = isEditMode) {
        handleBatalEdit()
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val periodLabel = if (selectedMode == 0) {
                    formatShortDayDate(selectedDate)
                } else {
                    formatShortMonthYear(selectedDate)
                }
                val periodTextColor = if (isEditMode) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                }

                // Baris 1: KelasHeader + kontrol periode ringkas di slot kanan
                KelasHeader(
                    viewModel = viewModel,
                    enabled = !isEditMode,
                    minHeight = 40.dp,
                    trailingContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (selectedMode == 0) viewModel.prevDataDay() else viewModel.prevDataMonth()
                                },
                                enabled = !isEditMode,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = if (selectedMode == 0) {
                                        "Hari sebelumnya"
                                    } else {
                                        "Bulan sebelumnya"
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = !isEditMode) { showKalender = true }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = periodLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = periodTextColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Icon(
                                    imageVector = Icons.Filled.ArrowDropDown,
                                    contentDescription = if (selectedMode == 0) {
                                        "Pilih tanggal"
                                    } else {
                                        "Pilih bulan"
                                    },
                                    tint = periodTextColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (selectedMode == 0) viewModel.nextDataDay() else viewModel.nextDataMonth()
                                },
                                enabled = !isEditMode,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = if (selectedMode == 0) {
                                        "Hari berikutnya"
                                    } else {
                                        "Bulan berikutnya"
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                )

                // Baris 2: SegmentedButton + tombol aksi dalam satu Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val modes = listOf("Per hari", "Rekap")
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        modes.forEachIndexed { index, label ->
                            SegmentedButton(
                                selected = selectedMode == index,
                                onClick = { selectedMode = index },
                                enabled = !isEditMode,
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = modes.size
                                ),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                icon = {},
                                modifier = Modifier.height(40.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (selectedMode == 0 && isEditMode) {
                        OutlinedButton(
                            onClick = handleBatalEdit,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 1.dp, minHeight = 40.dp)
                                .height(40.dp)
                        ) {
                            Text(
                                text = "Batal",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Button(
                            onClick = {
                                viewModel.simpanDataEdit {
                                    onShowMessage("Perubahan absensi disimpan.")
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 1.dp, minHeight = 40.dp)
                                .height(40.dp)
                        ) {
                            Text(
                                text = "Simpan",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else {
                        if (selectedMode == 0) {
                            FilledTonalButton(
                                onClick = { viewModel.mulaiDataEdit() },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 1.dp, minHeight = 40.dp)
                                    .height(40.dp)
                            ) {
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Button(
                            onClick = {
                                viewModel.exportBulanTerpilih(context, onShowMessage)
                            },
                            enabled = !isExporting,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 1.dp, minHeight = 40.dp)
                                .height(40.dp)
                        ) {
                            if (isExporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Export",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Baris 3: SearchField
                SearchField(
                    query = searchQuery,
                    onQueryChange = viewModel::setDataSearchQuery
                )
            }
        }

        if (selectedMode == 0) {
            PerHariContent(
                detailRows = detailRows,
                isEditMode = isEditMode,
                hasSearchQuery = searchQuery.isNotBlank(),
                onEditRow = { row -> editingRow = row }
            )
        } else {
            RekapContent(
                rekapList = rekapList,
                hasSearchQuery = searchQuery.isNotBlank()
            )
        }
    }

    if (showKalender) {
        KalenderDialog(
            tanggalAwal = selectedDate,
            mode = if (selectedMode == 0) KalenderMode.HARI else KalenderMode.BULAN,
            onPilih = { picked ->
                if (selectedMode == 0) {
                    viewModel.setDataDate(picked)
                } else {
                    viewModel.setDataMonth(picked)
                }
                showKalender = false
            },
            onBatal = { showKalender = false }
        )
    }

    val activeEditRow = editingRow
    if (activeEditRow != null) {
        DataEditBottomSheet(
            row = activeEditRow,
            onDismiss = { editingRow = null },
            onSave = { status, jam, keterangan ->
                viewModel.updateDataDraft(
                    baseRow = activeEditRow.baseRow,
                    newStatus = status,
                    newJam = jam,
                    newKeterangan = keterangan
                )
                editingRow = null
            }
        )
    }

    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text("Batalkan Perubahan?") },
            text = { Text("Perubahan yang belum disimpan akan dibuang.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelConfirm = false
                        viewModel.batalDataEdit()
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Buang", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCancelConfirm = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Lanjut edit")
                }
            }
        )
    }
}

@Composable
private fun PerHariContent(
    detailRows: List<DataDetailDisplayRow>,
    isEditMode: Boolean,
    hasSearchQuery: Boolean,
    onEditRow: (DataDetailDisplayRow) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        DetailTableHeader(isEditMode = isEditMode)
        HorizontalDivider()

        if (detailRows.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (hasSearchQuery) {
                        "Tidak ada murid yang cocok."
                    } else {
                        "Belum ada murid di kelas ini."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(
                    items = detailRows,
                    key = { "${it.baseRow.tanggal}_${it.baseRow.muridId}" }
                ) { row ->
                    DetailTableRow(
                        row = row,
                        isEditMode = isEditMode,
                        onEditClick = { onEditRow(row) }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailTableHeader(isEditMode: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Nama",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(2f)
        )
        Text(
            text = "Status",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "Jam",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "Keterangan",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1.5f)
        )
        if (isEditMode) {
            Spacer(modifier = Modifier.width(48.dp))
        }
    }
}

@Composable
private fun DetailTableRow(
    row: DataDetailDisplayRow,
    isEditMode: Boolean,
    onEditClick: () -> Unit
) {
    val rowBg = if (row.isModified) {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .defaultMinSize(minHeight = 52.dp)
            .padding(
                start = 16.dp,
                end = if (isEditMode) 8.dp else 16.dp,
                top = 8.dp,
                bottom = 8.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = row.baseRow.nama,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (row.isModified) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(2f)
                .padding(end = 6.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(StatusColors.badgeContainer(row.displayStatus))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = row.displayStatus,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = StatusColors.badgeContent(row.displayStatus),
                    maxLines = 1
                )
            }
        }
        Text(
            text = row.displayJam.ifBlank { "-" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = row.displayKeterangan.ifBlank { "-" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.5f)
        )
        if (isEditMode) {
            IconButton(
                onClick = onEditClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Ubah ${row.baseRow.nama}",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun RekapContent(
    rekapList: List<RekapMuridRow>,
    hasSearchQuery: Boolean
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Nama",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(2.4f)
            )
            Text(
                text = "Hadir",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(0.9f)
            )
            Text(
                text = "Sakit",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(0.9f)
            )
            Text(
                text = "Izin",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(0.9f)
            )
            Text(
                text = "Alfa",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(0.9f)
            )
        }
        HorizontalDivider()

        if (rekapList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (hasSearchQuery) {
                        "Tidak ada murid yang cocok."
                    } else {
                        "Belum ada data murid untuk direkap."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(
                    items = rekapList,
                    key = { it.muridId }
                ) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = row.nama,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(2.4f)
                                .padding(end = 6.dp)
                        )
                        Text(
                            text = row.hadir.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.9f)
                        )
                        Text(
                            text = row.sakit.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.9f)
                        )
                        Text(
                            text = row.izin.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.9f)
                        )
                        Text(
                            text = row.alfa.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DataEditBottomSheet(
    row: DataDetailDisplayRow,
    onDismiss: () -> Unit,
    onSave: (status: String, jam: String, keterangan: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val statuses = remember {
        listOf(AbsensiViewModel.STATUS_HADIR) +
            Config.statusTidakHadir +
            listOf(AbsensiViewModel.STATUS_BELUM)
    }

    val currentJamFull = row.displayJam
    val initialJamHHmm = remember(row) {
        if (currentJamFull.length >= 5) {
            currentJamFull.substring(0, 5)
        } else {
            LocalTime.now().format(hhMmFormatter)
        }
    }

    var selectedStatus by remember(row) { mutableStateOf(row.displayStatus) }
    var jamInput by remember(row) { mutableStateOf(initialJamHHmm) }
    var keterangan by remember(row) { mutableStateOf(row.displayKeterangan) }
    var jamError by remember(row) { mutableStateOf<String?>(null) }

    val isStatusBelum = selectedStatus == AbsensiViewModel.STATUS_BELUM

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
                text = row.baseRow.nama,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Status",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                statuses.forEach { status ->
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = {
                            selectedStatus = status
                            if (status == AbsensiViewModel.STATUS_BELUM) {
                                jamError = null
                            } else if (jamInput.isBlank()) {
                                jamInput = LocalTime.now().format(hhMmFormatter)
                            }
                        },
                        label = { Text(status) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = if (isStatusBelum) "" else jamInput,
                onValueChange = {
                    jamInput = it
                    if (jamError != null) jamError = null
                },
                enabled = !isStatusBelum,
                label = { Text("Jam (HH:mm)") },
                placeholder = { Text("07:30") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                isError = jamError != null,
                supportingText = jamError?.let { msg -> { Text(msg) } },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = if (isStatusBelum) "" else keterangan,
                onValueChange = { keterangan = it },
                enabled = !isStatusBelum,
                label = { Text("Keterangan (opsional)") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Batal")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (isStatusBelum) {
                            onSave(AbsensiViewModel.STATUS_BELUM, "", "")
                        } else {
                            val trimmedJam = jamInput.trim()
                            if (!hhMmRegex.matches(trimmedJam)) {
                                jamError = "Format jam harus HH:mm (00:00 - 23:59)"
                                return@Button
                            }
                            val finalJam = if (trimmedJam == initialJamHHmm && currentJamFull.isNotBlank()) {
                                currentJamFull
                            } else {
                                "$trimmedJam:00"
                            }
                            onSave(selectedStatus, finalJam, keterangan)
                        }
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Simpan")
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
