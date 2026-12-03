package id.mustikabuana.kasrapi

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Data disimpan sebagai satu file JSON; format yang sama dipakai untuk file backup. */
object Penyimpanan {
    private const val NAMA_FILE = "buku_kas.json"

    fun keJson(d: DataKas): String {
        val o = JSONObject()
        o.put("aplikasi", "KasRapi")
        o.put("versi", 2)
        o.put("dibuat", System.currentTimeMillis())
        val dompet = JSONArray()
        d.dompet.forEach { dompet.put(JSONObject().put("id", it.id).put("nama", it.nama)) }
        o.put("dompet", dompet)
        o.put("kategori", JSONArray(d.kategori))
        val transaksi = JSONArray()
        d.transaksi.forEach { t ->
            transaksi.put(
                JSONObject()
                    .put("id", t.id)
                    .put("tanggal", t.tanggal)
                    .put("keterangan", t.keterangan)
                    .put("nominal", t.nominal)
                    .put("jenis", t.jenis.name)
                    .put("dompetId", t.dompetId)
                    .put("dompetTujuanId", t.dompetTujuanId ?: JSONObject.NULL)
                    .put("kategori", t.kategori)
            )
        }
        o.put("transaksi", transaksi)
        return o.toString(2)
    }

    /** Melempar exception bila isi bukan data Buku Kas yang valid. */
    fun dariJson(teks: String): DataKas {
        val o = JSONObject(teks)
        val ta = o.getJSONArray("transaksi")
        val dompet = o.optJSONArray("dompet")?.let { a ->
            List(a.length()) { i ->
                val d = a.getJSONObject(i)
                Dompet(d.getLong("id"), d.getString("nama"))
            }
        }.orEmpty().ifEmpty { listOf(Dompet(1, "Kas Utama")) }
        val kategori = o.optJSONArray("kategori")?.let { a ->
            List(a.length()) { i -> a.getString(i) }
        } ?: KATEGORI_BAWAAN
        val transaksi = List(ta.length()) { i ->
            val t = ta.getJSONObject(i)
            TransaksiKas(
                id = t.getLong("id"),
                tanggal = t.optLong("tanggal", t.getLong("id")),
                keterangan = t.optString("keterangan", ""),
                nominal = t.getLong("nominal"),
                jenis = JenisKas.valueOf(t.getString("jenis")),
                dompetId = t.optLong("dompetId", dompet.first().id),
                dompetTujuanId = if (t.isNull("dompetTujuanId")) null else t.getLong("dompetTujuanId"),
                kategori = t.optString("kategori", "")
            )
        }
        return DataKas(dompet, kategori, transaksi)
    }

    fun muat(context: Context): DataKas {
        val file = File(context.filesDir, NAMA_FILE)
        if (file.exists()) {
            return try {
                dariJson(file.readText())
            } catch (e: Exception) {
                // simpan salinan file rusak agar tidak tertimpa
                file.renameTo(File(context.filesDir, "buku_kas_rusak_${System.currentTimeMillis()}.json"))
                dataKosong()
            }
        }
        // Migrasi dari versi 1.1 (SharedPreferences)
        val lama = context.getSharedPreferences("buku_kas", Context.MODE_PRIVATE)
            .getString("daftar_transaksi", null)
        val data = if (lama != null) {
            try {
                val bungkus = JSONObject().put("transaksi", JSONArray(lama))
                dataKosong().copy(transaksi = dariJson(bungkus.toString()).transaksi)
            } catch (e: Exception) {
                dataKosong()
            }
        } else {
            dataKosong()
        }
        simpan(context, data)
        return data
    }

    fun simpan(context: Context, data: DataKas) {
        val tmp = File(context.filesDir, "$NAMA_FILE.tmp")
        tmp.writeText(keJson(data))
        tmp.renameTo(File(context.filesDir, NAMA_FILE))
    }
}
