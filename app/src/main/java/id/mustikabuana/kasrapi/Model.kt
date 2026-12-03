package id.mustikabuana.kasrapi

enum class JenisKas { MASUK, KELUAR, TRANSFER }

val JenisKas.label: String
    get() = when (this) {
        JenisKas.MASUK -> "Pemasukan"
        JenisKas.KELUAR -> "Pengeluaran"
        JenisKas.TRANSFER -> "Transfer"
    }

data class Dompet(val id: Long, val nama: String)

data class TransaksiKas(
    val id: Long,
    val tanggal: Long,
    val keterangan: String,
    val nominal: Long,
    val jenis: JenisKas,
    val dompetId: Long,
    val dompetTujuanId: Long? = null,
    val kategori: String = ""
)

data class DataKas(
    val dompet: List<Dompet>,
    val kategori: List<String>,
    val transaksi: List<TransaksiKas>
)

val KATEGORI_BAWAAN = listOf(
    "Iuran", "Donasi", "Konsumsi", "Transport", "Perlengkapan", "Lain-lain"
)

fun dataKosong() = DataKas(
    dompet = listOf(Dompet(1, "Kas Utama")),
    kategori = KATEGORI_BAWAAN,
    transaksi = emptyList()
)

/** Pengaruh transaksi terhadap saldo dompet tertentu (null = semua dompet). */
fun TransaksiKas.efek(dompetId: Long?): Long = when (jenis) {
    JenisKas.MASUK -> if (dompetId == null || this.dompetId == dompetId) nominal else 0L
    JenisKas.KELUAR -> if (dompetId == null || this.dompetId == dompetId) -nominal else 0L
    JenisKas.TRANSFER -> when {
        dompetId == null -> 0L
        this.dompetId == dompetId -> -nominal
        dompetTujuanId == dompetId -> nominal
        else -> 0L
    }
}

fun TransaksiKas.terkait(dompetId: Long?): Boolean =
    dompetId == null || this.dompetId == dompetId || dompetTujuanId == dompetId

fun TransaksiKas.labelKategori(dompetId: Long?): String = when (jenis) {
    JenisKas.TRANSFER -> when {
        dompetId == null -> "Transfer"
        this.dompetId == dompetId -> "Transfer keluar"
        else -> "Transfer masuk"
    }
    else -> kategori.ifBlank { "Tanpa kategori" }
}

fun DataKas.saldo(dompetId: Long?, sebelum: Long = Long.MAX_VALUE): Long =
    transaksi.filter { it.tanggal < sebelum }.sumOf { it.efek(dompetId) }

fun DataKas.namaDompet(id: Long?): String =
    dompet.firstOrNull { it.id == id }?.nama ?: "-"

fun DataKas.labelDompet(t: TransaksiKas): String =
    if (t.jenis == JenisKas.TRANSFER) "${namaDompet(t.dompetId)} → ${namaDompet(t.dompetTujuanId)}"
    else namaDompet(t.dompetId)

/** id 0 = transaksi baru. */
fun DataKas.simpanTransaksi(t: TransaksiKas): DataKas =
    if (t.id == 0L) {
        val idBaru = (transaksi.maxOfOrNull { it.id } ?: 0L) + 1
        copy(transaksi = listOf(t.copy(id = idBaru)) + transaksi)
    } else {
        copy(transaksi = transaksi.map { if (it.id == t.id) t else it })
    }

data class Laporan(
    val periode: String,
    val namaDompet: String,
    val saldoAwal: Long,
    val masuk: Long,
    val keluar: Long,
    val transaksi: List<TransaksiKas>,
    val rekapMasuk: List<Pair<String, Long>>,
    val rekapKeluar: List<Pair<String, Long>>
) {
    val saldoAkhir: Long get() = saldoAwal + masuk - keluar
}

fun DataKas.buatLaporan(p: Periode, dompetId: Long?): Laporan {
    val awal = p.awal()
    val akhir = p.akhir()
    val daftar = transaksi
        .filter { it.tanggal >= awal && it.tanggal < akhir && it.terkait(dompetId) }
        .sortedBy { it.tanggal }

    fun rekap(positif: Boolean): List<Pair<String, Long>> = daftar
        .filter { if (positif) it.efek(dompetId) > 0 else it.efek(dompetId) < 0 }
        .groupBy { it.labelKategori(dompetId) }
        .map { (k, v) -> k to kotlin.math.abs(v.sumOf { it.efek(dompetId) }) }
        .sortedByDescending { it.second }

    val rekapMasuk = rekap(true)
    val rekapKeluar = rekap(false)
    return Laporan(
        periode = p.nama(),
        namaDompet = if (dompetId == null) "Semua dompet" else namaDompet(dompetId),
        saldoAwal = saldo(dompetId, awal),
        masuk = rekapMasuk.sumOf { it.second },
        keluar = rekapKeluar.sumOf { it.second },
        transaksi = daftar,
        rekapMasuk = rekapMasuk,
        rekapKeluar = rekapKeluar
    )
}
