package com.sakuhadir.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sakuhadir.AbsensiViewModel
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields

enum class KalenderMode {
    HARI,
    BULAN
}

private enum class KalenderTampilan {
    HARI,
    BULAN,
    TAHUN
}

@Composable
fun KalenderDialog(
    tanggalAwal: LocalDate,
    mode: KalenderMode,
    onPilih: (LocalDate) -> Unit,
    onBatal: () -> Unit
) {
    val today = remember { LocalDate.now() }
    var selectedDate by remember(tanggalAwal) { mutableStateOf(tanggalAwal) }
    var displayedMonth by remember(tanggalAwal) { mutableStateOf(YearMonth.from(tanggalAwal)) }
    var tampilan by remember(mode, tanggalAwal) {
        mutableStateOf(
            if (mode == KalenderMode.HARI) KalenderTampilan.HARI else KalenderTampilan.BULAN
        )
    }

    Dialog(onDismissRequest = onBatal) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                KalenderHeaderBar(
                    mode = mode,
                    displayedMonth = displayedMonth,
                    tampilan = tampilan,
                    onPrev = {
                        displayedMonth = if (mode == KalenderMode.HARI) {
                            displayedMonth.minusMonths(1)
                        } else {
                            displayedMonth.minusYears(1)
                        }
                    },
                    onNext = {
                        displayedMonth = if (mode == KalenderMode.HARI) {
                            displayedMonth.plusMonths(1)
                        } else {
                            displayedMonth.plusYears(1)
                        }
                    },
                    onToggleBulan = {
                        if (mode == KalenderMode.HARI) {
                            tampilan = if (tampilan == KalenderTampilan.BULAN) {
                                KalenderTampilan.HARI
                            } else {
                                KalenderTampilan.BULAN
                            }
                        }
                    },
                    onToggleTahun = {
                        tampilan = if (tampilan == KalenderTampilan.TAHUN) {
                            if (mode == KalenderMode.HARI) KalenderTampilan.HARI else KalenderTampilan.BULAN
                        } else {
                            KalenderTampilan.TAHUN
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                when (tampilan) {
                    KalenderTampilan.HARI -> {
                        KalenderHariGrid(
                            displayedMonth = displayedMonth,
                            selectedDate = selectedDate,
                            today = today,
                            onSelectDay = { date ->
                                selectedDate = date
                            }
                        )
                    }

                    KalenderTampilan.BULAN -> {
                        KalenderBulanGrid(
                            displayedMonth = displayedMonth,
                            today = today,
                            onSelectMonth = { monthNum ->
                                val updated = displayedMonth.withMonth(monthNum)
                                displayedMonth = updated
                                if (mode == KalenderMode.BULAN) {
                                    selectedDate = updated.atDay(1)
                                } else {
                                    tampilan = KalenderTampilan.HARI
                                }
                            }
                        )
                    }

                    KalenderTampilan.TAHUN -> {
                        KalenderTahunGrid(
                            selectedYear = displayedMonth.year,
                            todayYear = today.year,
                            onSelectYear = { year ->
                                val updated = displayedMonth.withYear(year)
                                displayedMonth = updated
                                if (mode == KalenderMode.BULAN) {
                                    selectedDate = updated.atDay(1)
                                    tampilan = KalenderTampilan.BULAN
                                } else {
                                    tampilan = KalenderTampilan.HARI
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onBatal,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Batal")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            val result = if (mode == KalenderMode.BULAN) {
                                displayedMonth.atDay(1)
                            } else {
                                selectedDate
                            }
                            onPilih(result)
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Pilih", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun KalenderHeaderBar(
    mode: KalenderMode,
    displayedMonth: YearMonth,
    tampilan: KalenderTampilan,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleBulan: () -> Unit,
    onToggleTahun: () -> Unit
) {
    val monthName = remember(displayedMonth.month) {
        displayedMonth.month
            .getDisplayName(TextStyle.FULL_STANDALONE, AbsensiViewModel.LOCALE_ID)
            .replaceFirstChar { it.titlecase(AbsensiViewModel.LOCALE_ID) }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onPrev,
            enabled = tampilan != KalenderTampilan.TAHUN,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = if (mode == KalenderMode.HARI) {
                    "Bulan sebelumnya"
                } else {
                    "Tahun sebelumnya"
                }
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.weight(1f)
        ) {
            if (mode == KalenderMode.HARI) {
                HeaderSelectorChip(
                    label = monthName,
                    active = tampilan == KalenderTampilan.BULAN,
                    onClick = onToggleBulan
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            HeaderSelectorChip(
                label = displayedMonth.year.toString(),
                active = tampilan == KalenderTampilan.TAHUN,
                onClick = onToggleTahun
            )
        }

        IconButton(
            onClick = onNext,
            enabled = tampilan != KalenderTampilan.TAHUN,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = if (mode == KalenderMode.HARI) {
                    "Bulan berikutnya"
                } else {
                    "Tahun berikutnya"
                }
            )
        }
    }
}

@Composable
private fun HeaderSelectorChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (active) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        Color.Transparent
    }
    val textColor = if (active) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = textColor,
            maxLines = 1
        )
        Icon(
            imageVector = Icons.Filled.ArrowDropDown,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun KalenderHariGrid(
    displayedMonth: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    onSelectDay: (LocalDate) -> Unit
) {
    val firstDayOfWeek = remember {
        WeekFields.of(AbsensiViewModel.LOCALE_ID).firstDayOfWeek
    }
    val dayHeaders = remember(firstDayOfWeek) {
        (0 until 7).map { offset ->
            firstDayOfWeek.plus(offset.toLong())
                .getDisplayName(TextStyle.SHORT_STANDALONE, AbsensiViewModel.LOCALE_ID)
                .replace(".", "")
                .take(3)
        }
    }
    val cells = remember(displayedMonth) {
        val firstOfMonth = displayedMonth.atDay(1)
        val leadingBlanks = (firstOfMonth.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
        val daysInMonth = displayedMonth.lengthOfMonth()
        val list = ArrayList<LocalDate?>(42)
        repeat(leadingBlanks) { list.add(null) }
        for (day in 1..daysInMonth) {
            list.add(displayedMonth.atDay(day))
        }
        while (list.size < 42) {
            list.add(null)
        }
        list
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            dayHeaders.forEach { title ->
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 6.dp)
                )
            }
        }

        val weeks = remember(cells) { cells.chunked(7) }
        weeks.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    if (date == null) {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        )
                    } else {
                        val isSelected = date == selectedDate
                        val isToday = date == today
                        val bgColor = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Transparent
                        }
                        val textColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(bgColor)
                                .then(
                                    if (isToday && !isSelected) {
                                        Modifier.border(
                                            width = 1.5.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = CircleShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { onSelectDay(date) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected || isToday) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                },
                                color = textColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KalenderBulanGrid(
    displayedMonth: YearMonth,
    today: LocalDate,
    onSelectMonth: (Int) -> Unit
) {
    val months = remember {
        (1..12).map { m ->
            val label = Month.of(m)
                .getDisplayName(TextStyle.SHORT_STANDALONE, AbsensiViewModel.LOCALE_ID)
                .replace(".", "")
                .replaceFirstChar { it.titlecase(AbsensiViewModel.LOCALE_ID) }
            m to label
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        months.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { (monthNum, label) ->
                    val isSelected = displayedMonth.monthValue == monthNum
                    val isCurrentMonth = today.year == displayedMonth.year &&
                        today.monthValue == monthNum

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                }
                            )
                            .then(
                                if (isCurrentMonth && !isSelected) {
                                    Modifier.border(
                                        width = 1.5.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { onSelectMonth(monthNum) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected || isCurrentMonth) {
                                FontWeight.Bold
                            } else {
                                FontWeight.Medium
                            },
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KalenderTahunGrid(
    selectedYear: Int,
    todayYear: Int,
    onSelectYear: (Int) -> Unit
) {
    val years = remember(selectedYear) {
        ((selectedYear - 10)..(selectedYear + 10)).toList()
    }
    val gridState = rememberLazyGridState()

    LaunchedEffect(years, selectedYear) {
        val idx = years.indexOf(selectedYear)
        if (idx >= 0) {
            gridState.scrollToItem((idx - 3).coerceAtLeast(0))
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        state = gridState,
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items = years, key = { it }) { year ->
            val isSelected = year == selectedYear
            val isCurrentYear = year == todayYear

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                    )
                    .then(
                        if (isCurrentYear && !isSelected) {
                            Modifier.border(
                                width = 1.5.dp,
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(10.dp)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onSelectYear(year) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = year.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected || isCurrentYear) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Medium
                    },
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
}
