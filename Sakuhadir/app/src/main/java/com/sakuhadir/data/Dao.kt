package com.sakuhadir.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AbsensiDao {

    @Query("SELECT * FROM kelas ORDER BY id ASC")
    fun observeAllKelas(): Flow<List<Kelas>>

    @Query("SELECT * FROM kelas ORDER BY id ASC")
    suspend fun getAllKelas(): List<Kelas>

    @Insert
    suspend fun insertKelas(kelas: Kelas): Long

    @Query("UPDATE kelas SET nama = :nama WHERE id = :id")
    suspend fun updateNamaKelas(id: Long, nama: String)

    @Query("DELETE FROM absensi WHERE muridId IN (SELECT id FROM murid WHERE kelasId = :kelasId)")
    suspend fun deleteAbsensiByKelas(kelasId: Long)

    @Query("DELETE FROM murid WHERE kelasId = :kelasId")
    suspend fun deleteMuridByKelas(kelasId: Long)

    @Query("DELETE FROM kelas WHERE id = :kelasId")
    suspend fun deleteKelasById(kelasId: Long)

    @Transaction
    suspend fun deleteKelasCascade(kelasId: Long) {
        deleteAbsensiByKelas(kelasId)
        deleteMuridByKelas(kelasId)
        deleteKelasById(kelasId)
    }

    @Query("SELECT * FROM murid WHERE kelasId = :kelasId AND aktif = 1")
    fun observeMuridAktif(kelasId: Long): Flow<List<Murid>>

    @Query("SELECT * FROM murid WHERE kelasId = :kelasId AND aktif = 1")
    suspend fun getMuridAktif(kelasId: Long): List<Murid>

    @Query("SELECT nama FROM murid WHERE kelasId = :kelasId AND aktif = 1")
    suspend fun getNamaMuridAktif(kelasId: Long): List<String>

    @Insert
    suspend fun insertMurid(murid: List<Murid>)

    @Query("UPDATE murid SET nama = :nama WHERE id = :id")
    suspend fun updateNamaMurid(id: Long, nama: String)

    @Query("UPDATE murid SET aktif = 0 WHERE id = :id")
    suspend fun softDeleteMurid(id: Long)

    @Query("DELETE FROM absensi WHERE muridId = :muridId")
    suspend fun deleteAbsensiByMurid(muridId: Long)

    @Query("DELETE FROM murid WHERE id = :muridId")
    suspend fun deleteMuridById(muridId: Long)

    @Transaction
    suspend fun deleteMuridPermanen(muridId: Long) {
        deleteAbsensiByMurid(muridId)
        deleteMuridById(muridId)
    }

    @Upsert
    suspend fun upsertAbsensi(absensi: Absensi)

    @Query("DELETE FROM absensi WHERE tanggal = :tanggal AND muridId = :muridId")
    suspend fun deleteAbsensi(tanggal: String, muridId: Long)

    @Transaction
    suspend fun applyAbsensiDraft(tanggal: String, changes: Map<Long, Absensi?>) {
        for ((muridId, absensi) in changes) {
            if (absensi == null) {
                deleteAbsensi(tanggal, muridId)
            } else {
                upsertAbsensi(absensi)
            }
        }
    }

    @Query(
        """
        SELECT a.*
        FROM absensi a
        INNER JOIN murid m ON m.id = a.muridId
        WHERE m.kelasId = :kelasId AND a.tanggal = :tanggal
        """
    )
    fun observeAbsensiTanggal(kelasId: Long, tanggal: String): Flow<List<Absensi>>

    @Query(
        """
        SELECT :tanggal AS tanggal,
               m.id AS muridId,
               m.nama AS nama,
               COALESCE(a.status, 'Belum') AS status,
               COALESCE(a.jam, '') AS jam,
               COALESCE(a.keterangan, '') AS keterangan
        FROM murid m
        LEFT JOIN absensi a
            ON m.id = a.muridId
            AND a.tanggal = :tanggal
        WHERE m.kelasId = :kelasId AND (m.aktif = 1 OR a.muridId IS NOT NULL)
        ORDER BY m.nama COLLATE NOCASE ASC
        """
    )
    fun observeDetailTanggal(kelasId: Long, tanggal: String): Flow<List<DetailAbsensiRow>>

    @Query(
        """
        SELECT m.id AS muridId, m.nama AS nama,
               COALESCE(SUM(CASE WHEN a.status = 'Hadir' THEN 1 ELSE 0 END), 0) AS hadir,
               COALESCE(SUM(CASE WHEN a.status = 'Sakit' THEN 1 ELSE 0 END), 0) AS sakit,
               COALESCE(SUM(CASE WHEN a.status = 'Izin' THEN 1 ELSE 0 END), 0) AS izin,
               COALESCE(SUM(CASE WHEN a.status = 'Alfa' THEN 1 ELSE 0 END), 0) AS alfa
        FROM murid m
        LEFT JOIN absensi a
            ON m.id = a.muridId
            AND a.tanggal >= :startDate
            AND a.tanggal <= :endDate
        WHERE m.kelasId = :kelasId AND (m.aktif = 1 OR a.muridId IS NOT NULL)
        GROUP BY m.id, m.nama
        ORDER BY m.nama COLLATE NOCASE ASC
        """
    )
    fun observeRekapBulan(kelasId: Long, startDate: String, endDate: String): Flow<List<RekapMuridRow>>

    @Query(
        """
        SELECT m.id AS muridId, m.nama AS nama,
               COALESCE(SUM(CASE WHEN a.status = 'Hadir' THEN 1 ELSE 0 END), 0) AS hadir,
               COALESCE(SUM(CASE WHEN a.status = 'Sakit' THEN 1 ELSE 0 END), 0) AS sakit,
               COALESCE(SUM(CASE WHEN a.status = 'Izin' THEN 1 ELSE 0 END), 0) AS izin,
               COALESCE(SUM(CASE WHEN a.status = 'Alfa' THEN 1 ELSE 0 END), 0) AS alfa
        FROM murid m
        LEFT JOIN absensi a
            ON m.id = a.muridId
            AND a.tanggal >= :startDate
            AND a.tanggal <= :endDate
        WHERE m.kelasId = :kelasId AND (m.aktif = 1 OR a.muridId IS NOT NULL)
        GROUP BY m.id, m.nama
        ORDER BY m.nama COLLATE NOCASE ASC
        """
    )
    suspend fun getRekapBulan(kelasId: Long, startDate: String, endDate: String): List<RekapMuridRow>

    @Query(
        """
        SELECT a.tanggal AS tanggal, m.id AS muridId, m.nama AS nama,
               a.status AS status, a.jam AS jam, a.keterangan AS keterangan
        FROM absensi a
        INNER JOIN murid m ON m.id = a.muridId
        WHERE m.kelasId = :kelasId AND a.tanggal >= :startDate AND a.tanggal <= :endDate
        ORDER BY a.tanggal ASC, m.nama COLLATE NOCASE ASC
        """
    )
    suspend fun getDetailBulan(kelasId: Long, startDate: String, endDate: String): List<DetailAbsensiRow>
}
