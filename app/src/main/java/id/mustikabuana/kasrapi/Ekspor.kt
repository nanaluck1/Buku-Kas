package id.mustikabuana.kasrapi

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

object Ekspor {

    /** CSV dengan pemisah titik koma agar langsung rapi di Excel berbahasa Indonesia. */
    fun csv(data: DataKas, lap: Laporan, dompetId: Long?): String {
        val sb = StringBuilder("﻿")
        fun baris(vararg kolom: String) {
            sb.append(kolom.joinToString(";") { "\"" + it.replace("\"", "\"\"") + "\"" })
            sb.append("\r\n")
        }
        baris("LAPORAN KASRAPI")
        baris("Periode", lap.periode)
        baris("Dompet", lap.namaDompet)
        baris()
        baris("Saldo awal", lap.saldoAwal.toString())
        baris("Total pemasukan", lap.masuk.toString())
        baris("Total pengeluaran", lap.keluar.toString())
        baris("Saldo akhir", lap.saldoAkhir.toString())
        baris()
        baris("Tanggal", "Keterangan", "Kategori", "Dompet", "Masuk", "Keluar", "Saldo")
        var saldo = lap.saldoAwal
        lap.transaksi.forEach { t ->
            val e = t.efek(dompetId)
            saldo += e
            baris(
                formatTanggalPendek(t.tanggal),
                t.keterangan,
                t.labelKategori(dompetId),
                data.labelDompet(t),
                if (e > 0) e.toString() else "",
                if (e < 0) (-e).toString() else "",
                saldo.toString()
            )
        }
        baris()
        baris("REKAP PEMASUKAN")
        lap.rekapMasuk.forEach { (k, v) -> baris(k, v.toString()) }
        baris()
        baris("REKAP PENGELUARAN")
        lap.rekapKeluar.forEach { (k, v) -> baris(k, v.toString()) }
        return sb.toString()
    }

    fun pdf(out: OutputStream, data: DataKas, lap: Laporan, dompetId: Long?) {
        val lebar = 595
        val tinggi = 842
        val margin = 40f
        val kanan = lebar - margin

        val doc = PdfDocument()
        var nomor = 1
        var halaman = doc.startPage(PdfDocument.PageInfo.Builder(lebar, tinggi, nomor).create())
        var c = halaman.canvas
        var y = margin

        val biasa = Paint().apply { textSize = 9.5f; isAntiAlias = true }
        val tebal = Paint(biasa).apply { typeface = Typeface.DEFAULT_BOLD }
        val judul = Paint(tebal).apply { textSize = 16f }
        val garis = Paint().apply { strokeWidth = 0.7f }

        fun pastikanRuang(t: Float) {
            if (y + t > tinggi - margin) {
                doc.finishPage(halaman)
                nomor++
                halaman = doc.startPage(PdfDocument.PageInfo.Builder(lebar, tinggi, nomor).create())
                c = halaman.canvas
                y = margin
            }
        }

        fun potong(t: String, maks: Float, p: Paint): String {
            if (p.measureText(t) <= maks) return t
            var s = t
            while (s.isNotEmpty() && p.measureText("$s…") > maks) s = s.dropLast(1)
            return "$s…"
        }

        fun teks(t: String, x: Float, p: Paint, rataKanan: Boolean = false) {
            c.drawText(t, if (rataKanan) x - p.measureText(t) else x, y, p)
        }

        fun barisNilai(label: String, nilai: Long, p: Paint = biasa) {
            pastikanRuang(15f)
            teks(label, margin, p)
            teks(formatRupiah(nilai), 300f, p, rataKanan = true)
            y += 15f
        }

        // Judul
        y += 10f
        teks("Laporan KasRapi", margin, judul)
        y += 20f
        teks("Periode: ${lap.periode}", margin, biasa)
        y += 14f
        teks("Dompet: ${lap.namaDompet}", margin, biasa)
        y += 22f

        barisNilai("Saldo awal", lap.saldoAwal)
        barisNilai("Total pemasukan", lap.masuk)
        barisNilai("Total pengeluaran", lap.keluar)
        barisNilai("Saldo akhir", lap.saldoAkhir, tebal)
        y += 12f

        // Tabel transaksi
        val xTanggal = margin
        val xKet = margin + 62f
        val xKat = margin + 235f
        val xMasuk = 420f
        val xKeluar = 490f

        fun kepalaTabel() {
            pastikanRuang(30f)
            teks("Tanggal", xTanggal, tebal)
            teks("Keterangan", xKet, tebal)
            teks("Kategori", xKat, tebal)
            teks("Masuk", xMasuk, tebal, rataKanan = true)
            teks("Keluar", xKeluar, tebal, rataKanan = true)
            teks("Saldo", kanan, tebal, rataKanan = true)
            y += 5f
            c.drawLine(margin, y, kanan, y, garis)
            y += 13f
        }

        kepalaTabel()
        var saldo = lap.saldoAwal
        if (lap.transaksi.isEmpty()) {
            teks("Tidak ada transaksi pada periode ini.", margin, biasa)
            y += 14f
        }
        lap.transaksi.forEach { t ->
            if (y + 14f > tinggi - margin) {
                pastikanRuang(tinggi.toFloat())
                kepalaTabel()
            }
            val e = t.efek(dompetId)
            saldo += e
            teks(formatTanggalPendek(t.tanggal), xTanggal, biasa)
            teks(potong(t.keterangan, xKat - xKet - 6f, biasa), xKet, biasa)
            teks(potong(t.labelKategori(dompetId), 100f, biasa), xKat, biasa)
            if (e > 0) teks(formatAngka(e), xMasuk, biasa, rataKanan = true)
            if (e < 0) teks(formatAngka(-e), xKeluar, biasa, rataKanan = true)
            teks(formatAngka(saldo), kanan, biasa, rataKanan = true)
            y += 14f
        }
        c.drawLine(margin, y - 9f, kanan, y - 9f, garis)
        y += 12f

        fun rekap(judulRekap: String, isi: List<Pair<String, Long>>) {
            if (isi.isEmpty()) return
            pastikanRuang(30f)
            teks(judulRekap, margin, tebal)
            y += 15f
            isi.forEach { (k, v) -> barisNilai("   $k", v) }
            y += 8f
        }
        rekap("Rekap Pemasukan", lap.rekapMasuk)
        rekap("Rekap Pengeluaran", lap.rekapKeluar)

        // Kolom tanda tangan
        pastikanRuang(90f)
        y += 20f
        teks("Dicetak: ${formatTanggal(System.currentTimeMillis())}", margin, biasa)
        teks("Bendahara,", 430f, biasa)
        y += 60f
        teks("(____________________)", 410f, biasa)

        doc.finishPage(halaman)
        doc.writeTo(out)
        doc.close()
    }

    private fun formatAngka(n: Long): String =
        java.text.NumberFormat.getNumberInstance(localeID).format(n)
}
