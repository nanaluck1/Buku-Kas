@file:OptIn(ExperimentalMaterial3Api::class)

package id.mustikabuana.kasrapi

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun FormTransaksi(
    data: DataKas,
    awal: TransaksiKas?,
    onSimpan: (TransaksiKas) -> Unit,
    onHapus: (TransaksiKas) -> Unit,
    onKembali: () -> Unit
) {
    val dompetPertama = data.dompet.first().id
    var jenis by rememberSaveable { mutableStateOf(awal?.jenis ?: JenisKas.MASUK) }
    var nominalText by rememberSaveable { mutableStateOf(awal?.nominal?.toString() ?: "") }
    var keterangan by rememberSaveable { mutableStateOf(awal?.keterangan ?: "") }
    var kategori by rememberSaveable { mutableStateOf(awal?.kategori ?: "") }
    var dompetId by rememberSaveable { mutableStateOf(awal?.dompetId ?: dompetPertama) }
    var tujuanId by rememberSaveable {
        mutableStateOf(
            awal?.dompetTujuanId ?: data.dompet.firstOrNull { it.id != (awal?.dompetId ?: dompetPertama) }?.id
        )
    }
    var tanggal by rememberSaveable { mutableStateOf(awal?.tanggal ?: System.currentTimeMillis()) }
    var pesan by rememberSaveable { mutableStateOf<String?>(null) }
    var pilihTanggal by remember { mutableStateOf(false) }
    var konfirmasiHapus by remember { mutableStateOf(false) }

    fun simpan() {
        val n = nominalText.toLongOrNull()
        if (n == null || n <= 0L) {
            pesan = "Isi nominal terlebih dahulu"
            return
        }
        if (jenis == JenisKas.TRANSFER && (tujuanId == null || tujuanId == dompetId)) {
            pesan = "Pilih dompet tujuan yang berbeda"
            return
        }
        val ket = keterangan.trim().ifEmpty { jenis.label }
        onSimpan(
            TransaksiKas(
                id = awal?.id ?: 0L,
                tanggal = tanggal,
                keterangan = ket,
                nominal = n,
                jenis = jenis,
                dompetId = dompetId,
                dompetTujuanId = if (jenis == JenisKas.TRANSFER) tujuanId else null,
                kategori = if (jenis == JenisKas.TRANSFER) "" else kategori
            )
        )
    }

    if (pilihTanggal) {
        val state = rememberDatePickerState(initialSelectedDateMillis = keUtcTengahMalam(tanggal))
        DatePickerDialog(
            onDismissRequest = { pilihTanggal = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { tanggal = gabungTanggal(it, tanggal) }
                    pilihTanggal = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pilihTanggal = false }) { Text("Batal") } }
        ) {
            DatePicker(state = state)
        }
    }

    if (konfirmasiHapus && awal != null) {
        DialogKonfirmasi(
            judul = "Hapus transaksi?",
            pesan = "${awal.keterangan}\n${formatRupiah(awal.nominal)}",
            labelYa = "Hapus",
            onYa = { konfirmasiHapus = false; onHapus(awal) },
            onBatal = { konfirmasiHapus = false }
        )
    }

    LayarSub(
        judul = if (awal == null) "Transaksi Baru" else "Ubah Transaksi",
        onKembali = onKembali,
        actions = {
            if (awal != null) {
                TextButton(onClick = { konfirmasiHapus = true }) {
                    Text("Hapus", color = warnaKeluar)
                }
            }
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                JenisKas.values().forEach { j ->
                    FilterChip(
                        selected = jenis == j,
                        onClick = { jenis = j; pesan = null },
                        label = { Text(j.label) }
                    )
                }
            }

            OutlinedTextField(
                value = nominalText,
                onValueChange = { input ->
                    nominalText = input.filter { it.isDigit() }.trimStart('0').take(13)
                    pesan = null
                },
                label = { Text("Nominal (Rp)") },
                singleLine = true,
                isError = pesan != null,
                supportingText = {
                    val n = nominalText.toLongOrNull()
                    val p = pesan
                    when {
                        p != null -> Text(p)
                        n != null -> Text(formatRupiah(n))
                        else -> {}
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = keterangan,
                onValueChange = { keterangan = it },
                label = { Text("Keterangan") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            val opsiDompet = data.dompet.map { it.id to it.nama }
            PilihanDropdown(
                label = if (jenis == JenisKas.TRANSFER) "Dari dompet" else "Dompet",
                opsi = opsiDompet,
                terpilih = dompetId,
                onPilih = { dompetId = it; pesan = null },
                modifier = Modifier.fillMaxWidth()
            )

            if (jenis == JenisKas.TRANSFER) {
                if (data.dompet.size < 2) {
                    Text(
                        "Tambahkan dompet kedua dulu lewat menu Kelola Dompet.",
                        color = warnaKeluar
                    )
                } else {
                    PilihanDropdown(
                        label = "Ke dompet",
                        opsi = opsiDompet,
                        terpilih = tujuanId,
                        onPilih = { tujuanId = it; pesan = null },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                val opsiKategori = (listOf("") + data.kategori +
                        listOf(kategori).filter { it.isNotBlank() && it !in data.kategori })
                    .map { it to it.ifBlank { "Tanpa kategori" } }
                PilihanDropdown(
                    label = "Kategori",
                    opsi = opsiKategori,
                    terpilih = kategori,
                    onPilih = { kategori = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedButton(onClick = { pilihTanggal = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Tanggal: ${formatTanggalPanjang(tanggal)}")
            }

            Spacer(Modifier.height(4.dp))
            Button(onClick = { simpan() }, modifier = Modifier.fillMaxWidth()) {
                Text("Simpan")
            }
        }
    }
}
