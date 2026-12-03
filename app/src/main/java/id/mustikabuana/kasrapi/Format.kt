package id.mustikabuana.kasrapi

import android.content.Context
import android.widget.Toast
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

val localeID: Locale = Locale("id", "ID")

fun formatRupiah(angka: Long): String {
    val f = NumberFormat.getCurrencyInstance(localeID)
    f.maximumFractionDigits = 0
    return f.format(angka)
}

fun formatTanggal(ms: Long): String =
    SimpleDateFormat("dd MMM yyyy, HH:mm", localeID).format(Date(ms))

fun formatTanggalPendek(ms: Long): String =
    SimpleDateFormat("dd/MM/yyyy", localeID).format(Date(ms))

fun formatTanggalPanjang(ms: Long): String =
    SimpleDateFormat("EEEE, dd MMMM yyyy", localeID).format(Date(ms))

fun formatUntukFile(ms: Long): String =
    SimpleDateFormat("yyyyMMdd-HHmm", localeID).format(Date(ms))

/** bulan 0-11, atau -1 untuk satu tahun penuh. */
data class Periode(val tahun: Int, val bulan: Int) {
    private fun kalenderAwal(): Calendar = Calendar.getInstance().apply {
        clear()
        set(tahun, if (bulan < 0) 0 else bulan, 1)
    }

    fun awal(): Long = kalenderAwal().timeInMillis

    fun akhir(): Long = kalenderAwal().apply {
        add(if (bulan < 0) Calendar.YEAR else Calendar.MONTH, 1)
    }.timeInMillis

    fun nama(): String =
        if (bulan < 0) "Tahun $tahun"
        else SimpleDateFormat("MMMM yyyy", localeID).format(Date(awal()))

    fun namaFile(): String =
        if (bulan < 0) "$tahun" else "$tahun-${(bulan + 1).toString().padStart(2, '0')}"

    fun sebelumnya(): Periode = when {
        bulan < 0 -> copy(tahun = tahun - 1)
        bulan == 0 -> Periode(tahun - 1, 11)
        else -> copy(bulan = bulan - 1)
    }

    fun berikutnya(): Periode = when {
        bulan < 0 -> copy(tahun = tahun + 1)
        bulan == 11 -> Periode(tahun + 1, 0)
        else -> copy(bulan = bulan + 1)
    }

    companion object {
        fun bulanIni(): Periode {
            val c = Calendar.getInstance()
            return Periode(c.get(Calendar.YEAR), c.get(Calendar.MONTH))
        }
    }
}

/** DatePicker Material bekerja dengan tengah malam UTC. */
fun keUtcTengahMalam(lokal: Long): Long {
    val l = Calendar.getInstance().apply { timeInMillis = lokal }
    val u = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    u.clear()
    u.set(l.get(Calendar.YEAR), l.get(Calendar.MONTH), l.get(Calendar.DAY_OF_MONTH))
    return u.timeInMillis
}

/** Ambil tanggal dari hasil DatePicker, jam dari nilai lama. */
fun gabungTanggal(utc: Long, jamDari: Long): Long {
    val u = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utc }
    val l = Calendar.getInstance().apply { timeInMillis = jamDari }
    l.set(u.get(Calendar.YEAR), u.get(Calendar.MONTH), u.get(Calendar.DAY_OF_MONTH))
    return l.timeInMillis
}

fun Context.toast(pesan: String) {
    Toast.makeText(this, pesan, Toast.LENGTH_SHORT).show()
}
