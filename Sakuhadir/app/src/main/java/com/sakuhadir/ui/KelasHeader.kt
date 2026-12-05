package com.sakuhadir.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sakuhadir.AbsensiViewModel
import com.sakuhadir.Config
import com.sakuhadir.data.Kelas

@Composable
fun KelasHeader(
    viewModel: AbsensiViewModel,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
    trailingContent: @Composable () -> Unit = {}
) {
    val kelasList by viewModel.kelasList.collectAsStateWithLifecycle()
    val selectedKelas by viewModel.selectedKelas.collectAsStateWithLifecycle()
    var showPickerDialog by remember { mutableStateOf(false) }

    val contentColor = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = minHeight)
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = enabled) { showPickerDialog = true }
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedKelas?.nama ?: Config.namaKelas,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Filled.ArrowDropDown,
                contentDescription = "Pilih kelas",
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))
        trailingContent()
    }

    if (showPickerDialog) {
        KelasPickerDialog(
            kelasList = kelasList,
            selectedId = selectedKelas?.id,
            onDismiss = { showPickerDialog = false },
            onSelectKelas = { kelas ->
                viewModel.pilihKelas(kelas.id)
                showPickerDialog = false
            },
            onTambahKelas = { nama, onResult ->
                viewModel.tambahKelas(nama, onResult)
            },
            onUbahNamaKelas = { id, nama, onResult ->
                viewModel.ubahNamaKelas(id, nama, onResult)
            }
        )
    }
}

@Composable
private fun KelasPickerDialog(
    kelasList: List<Kelas>,
    selectedId: Long?,
    onDismiss: () -> Unit,
    onSelectKelas: (Kelas) -> Unit,
    onTambahKelas: (String, (String?) -> Unit) -> Unit,
    onUbahNamaKelas: (Long, String, (String?) -> Unit) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingKelas by remember { mutableStateOf<Kelas?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) {
                Text(
                    text = "Pilih Kelas",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(
                        items = kelasList,
                        key = { it.id }
                    ) { kelas ->
                        val isSelected = kelas.id == selectedId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clickable { onSelectKelas(kelas) }
                                .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Kelas aktif",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                            } else {
                                Spacer(modifier = Modifier.width(32.dp))
                            }

                            Text(
                                text = kelas.nama,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            IconButton(
                                onClick = { editingKelas = kelas },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Ubah nama ${kelas.nama}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tambah kelas")
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Tutup")
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        KelasNameInputDialog(
            title = "Tambah Kelas",
            initialName = "",
            onDismiss = { showAddDialog = false },
            onSubmit = { name, onError ->
                onTambahKelas(name) { err ->
                    if (err == null) {
                        showAddDialog = false
                    } else {
                        onError(err)
                    }
                }
            }
        )
    }

    val targetEdit = editingKelas
    if (targetEdit != null) {
        KelasNameInputDialog(
            title = "Ubah Nama Kelas",
            initialName = targetEdit.nama,
            onDismiss = { editingKelas = null },
            onSubmit = { name, onError ->
                onUbahNamaKelas(targetEdit.id, name) { err ->
                    if (err == null) {
                        editingKelas = null
                    } else {
                        onError(err)
                    }
                }
            }
        )
    }
}

@Composable
private fun KelasNameInputDialog(
    title: String,
    initialName: String,
    onDismiss: () -> Unit,
    onSubmit: (name: String, onError: (String) -> Unit) -> Unit
) {
    var input by remember(initialName) { mutableStateOf(initialName) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        if (errorMessage != null) errorMessage = null
                    },
                    label = { Text("Nama kelas") },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSubmit(input) { err -> errorMessage = err }
                },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Batal")
            }
        }
    )
}
