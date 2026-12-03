@file:OptIn(ExperimentalMaterial3Api::class)

package id.mustikabuana.kasrapi

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun LayarLaporan(data: DataKas, onKembali: () -> Unit) {
    val context = LocalContext.current
    val awal = remember { Periode.bulanIni() }
    var tahun by rememberSaveable { mutableStateOf(awal.tahun) }
    var bulan by rememberSaveable { mutableStateOf(awal.bulan) }
    var filterSimpan by rememberSaveable { mutableStateOf<Long?>(null) }
    val filter = filterSimpan?.takeIf { id -> data.dompet.any { it.id == id } }
    val periode = Periode(tahun, bulan)
    val lap = remember(data, periode, filter) { data.buatLaporan(periode, filter) }

    fun setPeriode(p: Periode) {
        tahun = p.tahun
        bulan = p.bulan
    }

    val namaFile = "Laporan-Kas-${periode.namaFile()}"

    val launcherPdf = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { Ekspor.pdf(it, data, lap, filter) }
                context.toast("Laporan PDF tersimpan")
            } catch (e: Exception) {
                context.toast("Gagal membuat PDF: ${e.message}")
            }
        }
    }

    val launcherCsv = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(Ekspor.csv(data, lap, filter).toByteArray(Charsets.UTF_8))
                }
                context.toast("Laporan Excel (CSV) tersimpan")
            } catch (e: Exception) {
                context.toast("Gagal membuat file: ${e.message}")
            }
        }
    }

    LayarSub("Laporan", onKembali) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = bulan >= 0,
                        onClick = { if (bulan < 0) bulan = Periode.bulanIni().bulan },
                        label = { Text("Bulanan") }
                    )
                    FilterChip(
                        selected = bulan < 0,
                        onClick = { bulan = -1 },
                        label = { Text("Tahunan") }
                    )
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { setPeriode(periode.sebelumnya()) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Sebelumnya")
                    }
                    Text(
                        periode.nama(),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { setPeriode(periode.berikutnya()) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Berikutnya")
                    }
                }
            }

            item { FilterDompet(data, filter) { filterSimpan = it } }

            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BarisNilai("Saldo awal", formatRupiah(lap.saldoAwal))
                        BarisNilai("Pemasukan", formatRupiah(lap.masuk), warnaMasuk)
                        BarisNilai("Pengeluaran", formatRupiah(lap.keluar), warnaKeluar)
                        HorizontalDivider()
                        BarisNilai("Saldo akhir", formatRupiah(lap.saldoAkhir), tebal = true)
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { launcherPdf.launch("$namaFile.pdf") },
                        modifier = Modifier.weight(1f)
                    ) { Text("Ekspor PDF") }
                    OutlinedButton(
                        onClick = { launcherCsv.launch("$namaFile.csv") },
                        modifier = Modifier.weight(1f)
                    ) { Text("Ekspor Excel") }
                }
            }

            if (lap.rekapMasuk.isNotEmpty()) {
                item { Text("Rekap Pemasukan", fontWeight = FontWeight.SemiBold) }
                items(lap.rekapMasuk) { (k, v) -> BarisNilai(k, formatRupiah(v), warnaMasuk) }
            }
            if (lap.rekapKeluar.isNotEmpty()) {
                item { Text("Rekap Pengeluaran", fontWeight = FontWeight.SemiBold) }
                items(lap.rekapKeluar) { (k, v) -> BarisNilai(k, formatRupiah(v), warnaKeluar) }
            }

            item { Text("Transaksi (${lap.transaksi.size})", fontWeight = FontWeight.SemiBold) }
            if (lap.transaksi.isEmpty()) {
                item {
                    Text(
                        "Tidak ada transaksi pada periode ini.",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
            items(lap.transaksi, key = { it.id }) { t ->
                ItemTransaksi(data, t, filter) {}
            }
        }
    }
}
