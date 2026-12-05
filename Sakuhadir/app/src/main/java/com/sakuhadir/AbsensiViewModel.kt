package com.sakuhadir

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sakuhadir.data.Absensi
import com.sakuhadir.data.AppDatabase
import com.sakuhadir.data.DetailAbsensiRow
import com.sakuhadir.data.Kelas
import com.sakuhadir.data.Murid
import com.sakuhadir.data.RekapMuridRow
import com.sakuhadir.export.ExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Collator
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

data class AbsenRowItem(
    val murid: Murid,
    val absensi: Absensi?
)

data class AbsenSummary(
    val hadir: Int = 0,
    val sakit: Int = 0,
    val izin: Int = 0,
    val alfa: Int = 0,
    val belum: Int = 0
)

data class AbsenUiState(
    val tanggal: LocalDate = LocalDate.now(),
    val totalMuridAktif: Int = 0,
    val statusFilter: String? = null,
    val belumAbsenRows: List<AbsenRowItem> = emptyList(),
    val sudahAbsenRows: List<AbsenRowItem> = emptyList(),
    val filteredStatusRows: List<AbsenRowItem> = emptyList(),
    val summary: AbsenSummary = AbsenSummary()
)

data class DataDetailDisplayRow(
    val baseRow: DetailAbsensiRow,
    val displayStatus: String,
    val displayJam: String,
    val displayKeterangan: String,
    val isModified: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class AbsensiViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).absensiDao()
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
    private val monthDisplayFormatter =
        DateTimeFormatter.ofPattern("MMMM yyyy", LOCALE_ID)

    private val _requestedKelasId = MutableStateFlow(prefs.getLong(KEY_SELECTED_KELAS_ID, -1L))

    private val _selectedAbsenDate = MutableStateFlow(LocalDate.now())
    val selectedAbsenDate: StateFlow<LocalDate> = _selectedAbsenDate.asStateFlow()

    private val _selectedDataDate = MutableStateFlow(LocalDate.now())
    val selectedDataDate: StateFlow<LocalDate> = _selectedDataDate.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _absenSearchQuery = MutableStateFlow("")
    val absenSearchQuery: StateFlow<String> = _absenSearchQuery.asStateFlow()

    private val _absenStatusFilter = MutableStateFlow<String?>(null)
    val absenStatusFilter: StateFlow<String?> = _absenStatusFilter.asStateFlow()

    private val _muridSearchQuery = MutableStateFlow("")
    val muridSearchQuery: StateFlow<String> = _muridSearchQuery.asStateFlow()

    private val _dataSearchQuery = MutableStateFlow("")
    val dataSearchQuery: StateFlow<String> = _dataSearchQuery.asStateFlow()

    private val _isDataEditMode = MutableStateFlow(false)
    val isDataEditMode: StateFlow<Boolean> = _isDataEditMode.asStateFlow()

    private val _dataDraftMap = MutableStateFlow<Map<Long, Absensi?>>(emptyMap())

    val dataHasDraftChanges: StateFlow<Boolean> = _dataDraftMap
        .map { it.isNotEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    val kelasList: StateFlow<List<Kelas>> = dao.observeAllKelas()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val selectedKelas: StateFlow<Kelas?> = combine(kelasList, _requestedKelasId) { list, requestedId ->
        if (list.isEmpty()) {
            null
        } else {
            list.find { it.id == requestedId } ?: list.first()
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    private val activeKelasIdFlow = selectedKelas
        .filterNotNull()
        .map { it.id }
        .distinctUntilChanged()

    init {
        viewModelScope.launch {
            var currentList = dao.getAllKelas()
            if (currentList.isEmpty()) {
                val id = dao.insertKelas(Kelas(nama = Config.namaKelas))
                _requestedKelasId.value = id
                prefs.edit().putLong(KEY_SELECTED_KELAS_ID, id).apply()
            } else {
                val saved = _requestedKelasId.value
                if (currentList.none { it.id == saved }) {
                    val fallbackId = currentList.first().id
                    _requestedKelasId.value = fallbackId
                    prefs.edit().putLong(KEY_SELECTED_KELAS_ID, fallbackId).apply()
                }
            }
        }
    }

    private val muridAktifSorted = activeKelasIdFlow
        .flatMapLatest { kelasId ->
            dao.observeMuridAktif(kelasId)
        }
        .map { list ->
            val collator = createIndonesianCollator()
            list.sortedWith { a, b -> collator.compare(a.nama, b.nama) }
        }

    val muridAktif: StateFlow<List<Murid>> = muridAktifSorted
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val muridFiltered: StateFlow<List<Murid>> = combine(
        muridAktifSorted,
        _muridSearchQuery
    ) { list, query ->
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            list
        } else {
            list.filter { it.nama.contains(trimmed, ignoreCase = true) }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val absensiTanggalFlow = combine(activeKelasIdFlow, _selectedAbsenDate) { kelasId, date ->
        kelasId to date
    }.flatMapLatest { (kelasId, date) ->
        dao.observeAbsensiTanggal(kelasId, date.format(dateFormatter))
    }

    val absenUiState: StateFlow<AbsenUiState> = combine(
        _selectedAbsenDate,
        muridAktifSorted,
        absensiTanggalFlow,
        _absenSearchQuery,
        _absenStatusFilter
    ) { date, muridList, absensiList, query, statusFilter ->
        val byMuridId = absensiList.associateBy { it.muridId }
        var hadir = 0
        var sakit = 0
        var izin = 0
        var alfa = 0
        var belum = 0

        val allRows = muridList.map { murid ->
            val record = byMuridId[murid.id]
            when (record?.status) {
                STATUS_HADIR -> hadir++
                "Sakit" -> sakit++
                "Izin" -> izin++
                "Alfa" -> alfa++
                null -> belum++
                else -> belum++
            }
            AbsenRowItem(murid = murid, absensi = record)
        }

        val trimmedQuery = query.trim()
        val searchedRows = if (trimmedQuery.isEmpty()) {
            allRows
        } else {
            allRows.filter { it.murid.nama.contains(trimmedQuery, ignoreCase = true) }
        }

        val collator = createIndonesianCollator()
        val latestFirstComparator = Comparator<AbsenRowItem> { a, b ->
            val jamA = a.absensi?.jam.orEmpty()
            val jamB = b.absensi?.jam.orEmpty()
            val jamCmp = jamB.compareTo(jamA)
            if (jamCmp != 0) jamCmp else collator.compare(a.murid.nama, b.murid.nama)
        }

        val belumAbsenRows: List<AbsenRowItem>
        val sudahAbsenRows: List<AbsenRowItem>
        val filteredStatusRows: List<AbsenRowItem>

        if (statusFilter != null) {
            val matching = if (statusFilter == STATUS_BELUM) {
                searchedRows.filter { it.absensi == null }
            } else {
                searchedRows
                    .filter { it.absensi?.status == statusFilter }
                    .sortedWith(latestFirstComparator)
            }
            belumAbsenRows = emptyList()
            sudahAbsenRows = emptyList()
            filteredStatusRows = matching
        } else {
            belumAbsenRows = searchedRows.filter { it.absensi == null }
            sudahAbsenRows = searchedRows
                .filter { it.absensi != null }
                .sortedWith(latestFirstComparator)
            filteredStatusRows = emptyList()
        }

        AbsenUiState(
            tanggal = date,
            totalMuridAktif = muridList.size,
            statusFilter = statusFilter,
            belumAbsenRows = belumAbsenRows,
            sudahAbsenRows = sudahAbsenRows,
            filteredStatusRows = filteredStatusRows,
            summary = AbsenSummary(
                hadir = hadir,
                sakit = sakit,
                izin = izin,
                alfa = alfa,
                belum = belum
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AbsenUiState()
    )

    private val rawDataDetailHarian = combine(activeKelasIdFlow, _selectedDataDate) { kelasId, date ->
        kelasId to date
    }.flatMapLatest { (kelasId, date) ->
        dao.observeDetailTanggal(kelasId, date.format(dateFormatter))
    }.map { list ->
        val collator = createIndonesianCollator()
        list.sortedWith { a, b -> collator.compare(a.nama, b.nama) }
    }

    val dataDetailRows: StateFlow<List<DataDetailDisplayRow>> = combine(
        rawDataDetailHarian,
        _isDataEditMode,
        _dataDraftMap,
        _dataSearchQuery
    ) { list, editMode, draftMap, query ->
        val mapped = list.map { base ->
            if (editMode && draftMap.containsKey(base.muridId)) {
                val draft = draftMap[base.muridId]
                if (draft == null) {
                    DataDetailDisplayRow(
                        baseRow = base,
                        displayStatus = STATUS_BELUM,
                        displayJam = "",
                        displayKeterangan = "",
                        isModified = true
                    )
                } else {
                    DataDetailDisplayRow(
                        baseRow = base,
                        displayStatus = draft.status,
                        displayJam = draft.jam,
                        displayKeterangan = draft.keterangan,
                        isModified = true
                    )
                }
            } else {
                DataDetailDisplayRow(
                    baseRow = base,
                    displayStatus = base.status,
                    displayJam = base.jam,
                    displayKeterangan = base.keterangan,
                    isModified = false
                )
            }
        }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            mapped
        } else {
            mapped.filter { it.baseRow.nama.contains(trimmed, ignoreCase = true) }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val selectedDataMonthFlow = _selectedDataDate
        .map { YearMonth.from(it) }
        .distinctUntilChanged()

    private val rawDataRekapBulanan = combine(activeKelasIdFlow, selectedDataMonthFlow) { kelasId, ym ->
        kelasId to ym
    }.flatMapLatest { (kelasId, ym) ->
        val start = ym.atDay(1).format(dateFormatter)
        val end = ym.atEndOfMonth().format(dateFormatter)
        dao.observeRekapBulan(kelasId, start, end)
    }.map { list ->
        val collator = createIndonesianCollator()
        list.sortedWith { a, b -> collator.compare(a.nama, b.nama) }
    }

    val dataRekapBulanan: StateFlow<List<RekapMuridRow>> = combine(
        rawDataRekapBulanan,
        _dataSearchQuery
    ) { list, query ->
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            list
        } else {
            list.filter { it.nama.contains(trimmed, ignoreCase = true) }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun pilihKelas(kelasId: Long) {
        if (_requestedKelasId.value != kelasId) {
            _absenSearchQuery.value = ""
            _muridSearchQuery.value = ""
            _dataSearchQuery.value = ""
        }
        _requestedKelasId.value = kelasId
        prefs.edit().putLong(KEY_SELECTED_KELAS_ID, kelasId).apply()
    }

    fun tambahKelas(rawNama: String, onResult: (error: String?) -> Unit) {
        val trimmed = rawNama.trim()
        if (trimmed.isEmpty()) {
            onResult("Nama kelas tidak boleh kosong.")
            return
        }
        viewModelScope.launch {
            val existing = dao.getAllKelas()
            val duplicate = existing.any {
                it.nama.lowercase(LOCALE_ID) == trimmed.lowercase(LOCALE_ID)
            }
            if (duplicate) {
                onResult("Nama kelas sudah ada.")
                return@launch
            }
            dao.insertKelas(Kelas(nama = trimmed, dibuat = System.currentTimeMillis()))
            onResult(null)
        }
    }

    fun ubahNamaKelas(id: Long, rawNama: String, onResult: (error: String?) -> Unit) {
        val trimmed = rawNama.trim()
        if (trimmed.isEmpty()) {
            onResult("Nama kelas tidak boleh kosong.")
            return
        }
        viewModelScope.launch {
            val existing = dao.getAllKelas()
            val duplicate = existing.any {
                it.id != id && it.nama.lowercase(LOCALE_ID) == trimmed.lowercase(LOCALE_ID)
            }
            if (duplicate) {
                onResult("Nama kelas sudah ada.")
                return@launch
            }
            dao.updateNamaKelas(id, trimmed)
            onResult(null)
        }
    }

    fun setAbsenDate(date: LocalDate) {
        if (_selectedAbsenDate.value != date) {
            _absenSearchQuery.value = ""
        }
        _selectedAbsenDate.value = date
    }

    fun setAbsenSearchQuery(query: String) {
        _absenSearchQuery.value = query
    }

    fun toggleAbsenStatusFilter(status: String) {
        _absenStatusFilter.value = if (_absenStatusFilter.value == status) null else status
    }

    fun setMuridSearchQuery(query: String) {
        _muridSearchQuery.value = query
    }

    fun tandaiHadir(muridId: Long): String {
        val tanggal = _selectedAbsenDate.value.format(dateFormatter)
        val jam = LocalTime.now().format(timeFormatter)
        viewModelScope.launch {
            dao.upsertAbsensi(
                Absensi(
                    tanggal = tanggal,
                    muridId = muridId,
                    status = STATUS_HADIR,
                    jam = jam,
                    keterangan = ""
                )
            )
        }
        return tanggal
    }

    fun simpanStatusAbsensi(item: AbsenRowItem, newStatus: String, keterangan: String): String {
        val tanggal = _selectedAbsenDate.value.format(dateFormatter)
        val old = item.absensi
        val jam = if (old != null && old.status == newStatus && old.jam.isNotEmpty()) {
            old.jam
        } else {
            LocalTime.now().format(timeFormatter)
        }
        val trimmedKet = if (newStatus == STATUS_HADIR && old == null) "" else keterangan.trim()
        viewModelScope.launch {
            dao.upsertAbsensi(
                Absensi(
                    tanggal = tanggal,
                    muridId = item.murid.id,
                    status = newStatus,
                    jam = jam,
                    keterangan = trimmedKet
                )
            )
        }
        return tanggal
    }

    fun pulihkanAbsensi(tanggal: String, muridId: Long, previous: Absensi?) {
        viewModelScope.launch {
            if (previous == null) {
                dao.deleteAbsensi(tanggal, muridId)
            } else {
                dao.upsertAbsensi(previous)
            }
        }
    }

    fun hapusAbsensi(muridId: Long) {
        val tanggal = _selectedAbsenDate.value.format(dateFormatter)
        viewModelScope.launch {
            dao.deleteAbsensi(tanggal, muridId)
        }
    }

    fun prevDataDay() {
        _selectedDataDate.value = _selectedDataDate.value.minusDays(1)
    }

    fun nextDataDay() {
        _selectedDataDate.value = _selectedDataDate.value.plusDays(1)
    }

    fun prevDataMonth() {
        _selectedDataDate.value = _selectedDataDate.value.minusMonths(1)
    }

    fun nextDataMonth() {
        _selectedDataDate.value = _selectedDataDate.value.plusMonths(1)
    }

    fun setDataDate(date: LocalDate) {
        _selectedDataDate.value = date
    }

    fun setDataMonth(dateInMonth: LocalDate) {
        val ym = YearMonth.from(dateInMonth)
        val day = _selectedDataDate.value.dayOfMonth
        _selectedDataDate.value = ym.atDay(minOf(day, ym.lengthOfMonth()))
    }

    fun setDataSearchQuery(query: String) {
        _dataSearchQuery.value = query
    }

    fun mulaiDataEdit() {
        _dataDraftMap.value = emptyMap()
        _isDataEditMode.value = true
    }

    fun updateDataDraft(
        baseRow: DetailAbsensiRow,
        newStatus: String,
        newJam: String,
        newKeterangan: String
    ) {
        val tanggal = baseRow.tanggal
        val trimmedKet = newKeterangan.trim()
        val candidate: Absensi? = if (newStatus == STATUS_BELUM) {
            null
        } else {
            Absensi(
                tanggal = tanggal,
                muridId = baseRow.muridId,
                status = newStatus,
                jam = newJam,
                keterangan = trimmedKet
            )
        }
        val original: Absensi? = if (baseRow.status == STATUS_BELUM) {
            null
        } else {
            Absensi(
                tanggal = tanggal,
                muridId = baseRow.muridId,
                status = baseRow.status,
                jam = baseRow.jam,
                keterangan = baseRow.keterangan
            )
        }
        val nextMap = _dataDraftMap.value.toMutableMap()
        if (candidate == original) {
            nextMap.remove(baseRow.muridId)
        } else {
            nextMap[baseRow.muridId] = candidate
        }
        _dataDraftMap.value = nextMap
    }

    fun simpanDataEdit(onDone: () -> Unit = {}) {
        val tanggal = _selectedDataDate.value.format(dateFormatter)
        val snapshot = _dataDraftMap.value
        if (snapshot.isEmpty()) {
            _isDataEditMode.value = false
            onDone()
            return
        }
        viewModelScope.launch {
            dao.applyAbsensiDraft(tanggal, snapshot)
            _dataDraftMap.value = emptyMap()
            _isDataEditMode.value = false
            onDone()
        }
    }

    fun batalDataEdit() {
        _dataDraftMap.value = emptyMap()
        _isDataEditMode.value = false
    }

    fun tambahMurid(rawText: String, onResult: (message: String, addedAny: Boolean) -> Unit) {
        val lines = rawText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (lines.isEmpty()) {
            onResult("Masukkan minimal satu nama murid.", false)
            return
        }

        val kelasId = selectedKelas.value?.id
            ?: _requestedKelasId.value.takeIf { it > 0L }
            ?: 1L

        viewModelScope.launch {
            val existingNames = dao.getNamaMuridAktif(kelasId)
                .map { it.lowercase(LOCALE_ID) }
                .toHashSet()

            val toInsert = mutableListOf<Murid>()
            var duplicateCount = 0
            val now = System.currentTimeMillis()

            for (name in lines) {
                val key = name.lowercase(LOCALE_ID)
                if (existingNames.add(key)) {
                    toInsert.add(Murid(kelasId = kelasId, nama = name, aktif = true, dibuat = now))
                } else {
                    duplicateCount++
                }
            }

            if (toInsert.isNotEmpty()) {
                dao.insertMurid(toInsert)
            }

            val message = when {
                toInsert.isNotEmpty() && duplicateCount > 0 ->
                    "${toInsert.size} murid ditambahkan, $duplicateCount duplikat dilewati."
                toInsert.isNotEmpty() ->
                    "${toInsert.size} murid ditambahkan."
                else ->
                    "Semua nama sudah ada dalam daftar murid aktif."
            }
            onResult(message, toInsert.isNotEmpty())
        }
    }

    fun ubahNamaMurid(murid: Murid, rawNama: String, onResult: (error: String?) -> Unit) {
        val trimmed = rawNama.trim()
        if (trimmed.isEmpty()) {
            onResult("Nama murid tidak boleh kosong.")
            return
        }
        viewModelScope.launch {
            val activeList = dao.getMuridAktif(murid.kelasId)
            val duplicate = activeList.any {
                it.id != murid.id && it.nama.lowercase(LOCALE_ID) == trimmed.lowercase(LOCALE_ID)
            }
            if (duplicate) {
                onResult("Nama murid sudah ada di kelas ini.")
                return@launch
            }
            dao.updateNamaMurid(murid.id, trimmed)
            onResult(null)
        }
    }

    fun hapusMurid(id: Long, permanen: Boolean) {
        viewModelScope.launch {
            if (permanen) {
                dao.deleteMuridPermanen(id)
            } else {
                dao.softDeleteMurid(id)
            }
        }
    }

    fun exportBulanTerpilih(context: Context, onMessage: (String) -> Unit) {
        if (_isExporting.value) return
        val ym = YearMonth.from(_selectedDataDate.value)
        val start = ym.atDay(1).format(dateFormatter)
        val end = ym.atEndOfMonth().format(dateFormatter)
        val kelas = selectedKelas.value
        val kelasId = kelas?.id ?: 1L
        val namaKelas = kelas?.nama ?: Config.namaKelas

        viewModelScope.launch {
            _isExporting.value = true
            try {
                val (detail, rekap) = withContext(Dispatchers.IO) {
                    val rawDetail = dao.getDetailBulan(kelasId, start, end)
                    val rawRekap = dao.getRekapBulan(kelasId, start, end)
                    val collator = createIndonesianCollator()
                    val sortedDetail = rawDetail.sortedWith { a, b ->
                        val dateCmp = a.tanggal.compareTo(b.tanggal)
                        if (dateCmp != 0) dateCmp else collator.compare(a.nama, b.nama)
                    }
                    val sortedRekap = rawRekap.sortedWith { a, b ->
                        collator.compare(a.nama, b.nama)
                    }
                    sortedDetail to sortedRekap
                }

                if (detail.isEmpty()) {
                    val bulanLabel = ym.format(monthDisplayFormatter)
                    onMessage("Tidak ada data absensi $namaKelas untuk $bulanLabel.")
                    return@launch
                }

                val file = ExportHelper.writeXlsx(context, namaKelas, ym, detail, rekap)
                ExportHelper.shareXlsx(context, file, namaKelas, ym)
            } catch (e: Exception) {
                onMessage("Gagal export Excel: ${e.message ?: "terjadi kesalahan"}")
            } finally {
                _isExporting.value = false
            }
        }
    }

    companion object {
        const val STATUS_HADIR = "Hadir"
        const val STATUS_BELUM = "Belum"
        private const val PREFS_NAME = "absensi_prefs"
        private const val KEY_SELECTED_KELAS_ID = "selected_kelas_id"
        val LOCALE_ID: Locale = Locale.forLanguageTag("id-ID")

        fun createIndonesianCollator(): Collator =
            Collator.getInstance(LOCALE_ID).apply {
                strength = Collator.PRIMARY
            }
    }
}
