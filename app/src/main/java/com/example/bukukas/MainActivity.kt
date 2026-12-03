package com.example.bukukas

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class JenisKas { MASUK, KELUAR }

data class TransaksiKas(
    val id: Long,
    val tanggal: Long,
    val keterangan: String,
    val nominal: Long,
    val jenis: JenisKas
)

private val localeID = Locale("id", "ID")
private val warnaMasuk = Color(0xFF2E7D32)
private val warnaKeluar = Color(0xFFC62828)

fun formatRupiah(angka: Long): String {
    val formatter = NumberFormat.getCurrencyInstance(localeID)
    formatter.maximumFractionDigits = 0
    return formatter.format(angka)
}

fun formatTanggal(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy, HH:mm", localeID).format(Date(millis))

/** Menyimpan transaksi di penyimpanan HP agar tidak hilang saat aplikasi ditutup. */
object PenyimpananKas {
    private const val NAMA_FILE = "buku_kas"
    private const val KUNCI = "daftar_transaksi"

    fun muat(context: Context): List<TransaksiKas> {
        val json = context.getSharedPreferences(NAMA_FILE, Context.MODE_PRIVATE)
            .getString(KUNCI, null) ?: return emptyList()
        return try {
            val array = JSONArray(json)
            List(array.length()) { i ->
                val o = array.getJSONObject(i)
                TransaksiKas(
                    id = o.getLong("id"),
                    tanggal = o.optLong("tanggal", o.getLong("id")),
                    keterangan = o.getString("keterangan"),
                    nominal = o.getLong("nominal"),
                    jenis = JenisKas.valueOf(o.getString("jenis"))
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun simpan(context: Context, daftar: List<TransaksiKas>) {
        val array = JSONArray()
        daftar.forEach { t ->
            array.put(
                JSONObject()
                    .put("id", t.id)
                    .put("tanggal", t.tanggal)
                    .put("keterangan", t.keterangan)
                    .put("nominal", t.nominal)
                    .put("jenis", t.jenis.name)
            )
        }
        context.getSharedPreferences(NAMA_FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KUNCI, array.toString())
            .apply()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                BukuKasScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BukuKasScreen() {
    val context = LocalContext.current
    var daftarTransaksi by remember { mutableStateOf(PenyimpananKas.muat(context)) }
    var keterangan by rememberSaveable { mutableStateOf("") }
    var nominalText by rememberSaveable { mutableStateOf("") }
    var pesanError by rememberSaveable { mutableStateOf<String?>(null) }
    var transaksiDihapus by remember { mutableStateOf<TransaksiKas?>(null) }

    fun perbarui(daftarBaru: List<TransaksiKas>) {
        daftarTransaksi = daftarBaru
        PenyimpananKas.simpan(context, daftarBaru)
    }

    val totalMasuk = daftarTransaksi.filter { it.jenis == JenisKas.MASUK }.sumOf { it.nominal }
    val totalKeluar = daftarTransaksi.filter { it.jenis == JenisKas.KELUAR }.sumOf { it.nominal }
    val saldo = totalMasuk - totalKeluar

    fun tambahTransaksi(jenis: JenisKas) {
        val nominal = nominalText.toLongOrNull()
        if (nominal == null || nominal <= 0L) {
            pesanError = "Isi nominal terlebih dahulu"
            return
        }
        val label = keterangan.trim().ifEmpty {
            if (jenis == JenisKas.MASUK) "Pemasukan Kas" else "Pengeluaran Kas"
        }
        val itemBaru = TransaksiKas(
            // id dijamin unik walau tombol ditekan sangat cepat
            id = (daftarTransaksi.maxOfOrNull { it.id } ?: 0L) + 1,
            tanggal = System.currentTimeMillis(),
            keterangan = label,
            nominal = nominal,
            jenis = jenis
        )
        perbarui(listOf(itemBaru) + daftarTransaksi)
        keterangan = ""
        nominalText = ""
        pesanError = null
    }

    transaksiDihapus?.let { item ->
        AlertDialog(
            onDismissRequest = { transaksiDihapus = null },
            title = { Text("Hapus transaksi?") },
            text = { Text("${item.keterangan}\n${formatRupiah(item.nominal)}") },
            confirmButton = {
                TextButton(onClick = {
                    perbarui(daftarTransaksi.filter { it.id != item.id })
                    transaksiDihapus = null
                }) { Text("Hapus", color = warnaKeluar) }
            },
            dismissButton = {
                TextButton(onClick = { transaksiDihapus = null }) { Text("Batal") }
            }
        )
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Buku Kas", fontWeight = FontWeight.Bold) }) }
    ) { padding ->
        // Seluruh layar bisa di-scroll, jadi tetap nyaman di HP layar kecil saat keyboard muncul
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Saldo Saat Ini", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = formatRupiah(saldo),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (saldo < 0) warnaKeluar else Color.Unspecified
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Masuk: ${formatRupiah(totalMasuk)}", color = warnaMasuk)
                            Text("Keluar: ${formatRupiah(totalKeluar)}", color = warnaKeluar)
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = keterangan,
                    onValueChange = { keterangan = it },
                    label = { Text("Keterangan transaksi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                OutlinedTextField(
                    value = nominalText,
                    onValueChange = { input ->
                        // hanya angka, maksimal 13 digit agar tidak overflow
                        nominalText = input.filter { it.isDigit() }.trimStart('0').take(13)
                        pesanError = null
                    },
                    label = { Text("Nominal (Rp)") },
                    singleLine = true,
                    isError = pesanError != null,
                    supportingText = {
                        val n = nominalText.toLongOrNull()
                        when {
                            pesanError != null -> Text(pesanError!!)
                            n != null -> Text(formatRupiah(n))
                            else -> {}
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { tambahTransaksi(JenisKas.MASUK) },
                        colors = ButtonDefaults.buttonColors(containerColor = warnaMasuk),
                        modifier = Modifier.weight(1f)
                    ) { Text("+ Pemasukan") }
                    Button(
                        onClick = { tambahTransaksi(JenisKas.KELUAR) },
                        colors = ButtonDefaults.buttonColors(containerColor = warnaKeluar),
                        modifier = Modifier.weight(1f)
                    ) { Text("- Pengeluaran") }
                }
            }

            item {
                Column {
                    HorizontalDivider()
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Riwayat Transaksi (${daftarTransaksi.size})",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (daftarTransaksi.isEmpty()) {
                item {
                    Text(
                        "Belum ada transaksi.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    )
                }
            }

            items(daftarTransaksi, key = { it.id }) { item ->
                val masuk = item.jenis == JenisKas.MASUK
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.keterangan, fontWeight = FontWeight.Medium)
                            Text(
                                text = formatTanggal(item.tanggal),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            text = (if (masuk) "+ " else "- ") + formatRupiah(item.nominal),
                            fontWeight = FontWeight.Bold,
                            color = if (masuk) warnaMasuk else warnaKeluar
                        )
                        TextButton(onClick = { transaksiDihapus = item }) {
                            Text("Hapus", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
