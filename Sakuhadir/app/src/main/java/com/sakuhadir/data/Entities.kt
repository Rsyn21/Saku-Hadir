package com.sakuhadir.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "kelas")
data class Kelas(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nama: String,
    val dibuat: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "murid",
    indices = [Index(value = ["kelasId"])]
)
data class Murid(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(defaultValue = "1")
    val kelasId: Long = 1L,
    val nama: String,
    val aktif: Boolean = true,
    val dibuat: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "absensi",
    primaryKeys = ["tanggal", "muridId"],
    indices = [Index(value = ["tanggal"])]
)
data class Absensi(
    val tanggal: String,
    val muridId: Long,
    val status: String,
    val jam: String = "",
    val keterangan: String = ""
)

data class DetailAbsensiRow(
    val tanggal: String,
    val muridId: Long,
    val nama: String,
    val status: String,
    val jam: String,
    val keterangan: String
)

data class RekapMuridRow(
    val muridId: Long,
    val nama: String,
    val hadir: Int,
    val sakit: Int,
    val izin: Int,
    val alfa: Int
)
