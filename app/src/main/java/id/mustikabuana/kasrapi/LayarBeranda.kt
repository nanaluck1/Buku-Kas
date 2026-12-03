@file:OptIn(ExperimentalMaterial3Api::class)

package id.mustikabuana.kasrapi

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun LayarBeranda(
    data: DataKas,
    onTambah: () -> Unit,
    onEdit: (TransaksiKas) -> Unit,
    onBuka: (Layar) -> Unit
) {
    var filterSimpan by rememberSaveable { mutableStateOf<Long?>(null) }
    val filter = filterSimpan?.takeIf { id -> data.dompet.any { it.id == id } }
    var menu by remember { mutableStateOf(false) }
    val daftar = remember(data, filter) {
        data.transaksi.filter { it.terkait(filter) }.sortedByDescending { it.tanggal }
    }
    val bulanIni = remember(data, filter) { data.buatLaporan(Periode.bulanIni(), filter) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("KasRapi", fontWeight = FontWeight.Bold) },
                actions = {
                    TextButton(onClick = { onBuka(Layar.LAPORAN) }) { Text("Laporan") }
                    Box {
                        IconButton(onClick = { menu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Menu")
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text("Kelola Dompet") },
                                onClick = { menu = false; onBuka(Layar.DOMPET) }
                            )
                            DropdownMenuItem(
                                text = { Text("Kelola Kategori") },
                                onClick = { menu = false; onBuka(Layar.KATEGORI) }
                            )
                            DropdownMenuItem(
                                text = { Text("Backup & Pulihkan") },
                                onClick = { menu = false; onBuka(Layar.BACKUP) }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onTambah,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Transaksi") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { FilterDompet(data, filter) { filterSimpan = it } }

            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val saldo = data.saldo(filter)
                        Text(
                            if (filter == null) "Total Saldo" else "Saldo ${data.namaDompet(filter)}",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            formatRupiah(saldo),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (saldo < 0) warnaKeluar else MaterialTheme.colorScheme.onSurface
                        )
                        if (filter == null && data.dompet.size > 1) {
                            data.dompet.forEach { d ->
                                BarisNilai(d.nama, formatRupiah(data.saldo(d.id)))
                            }
                        }
                        HorizontalDivider()
                        Text("Bulan ini", style = MaterialTheme.typography.labelMedium)
                        BarisNilai("Masuk", formatRupiah(bulanIni.masuk), warnaMasuk)
                        BarisNilai("Keluar", formatRupiah(bulanIni.keluar), warnaKeluar)
                    }
                }
            }

            item {
                Text("Riwayat Transaksi (${daftar.size})", fontWeight = FontWeight.SemiBold)
            }

            if (daftar.isEmpty()) {
                item {
                    Text(
                        "Belum ada transaksi.\nTekan tombol \"Transaksi\" untuk mulai mencatat.",
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    )
                }
            }

            items(daftar, key = { it.id }) { t ->
                ItemTransaksi(data, t, filter) { onEdit(t) }
            }
        }
    }
}

@Composable
fun ItemTransaksi(data: DataKas, t: TransaksiKas, filter: Long?, onClick: () -> Unit) {
    val e = t.efek(filter)
    val (teksNominal, warna) = when {
        t.jenis == JenisKas.TRANSFER && e == 0L -> "⇄ ${formatRupiah(t.nominal)}" to warnaTransfer
        e >= 0 -> "+ ${formatRupiah(e)}" to warnaMasuk
        else -> "- ${formatRupiah(-e)}" to warnaKeluar
    }
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(t.keterangan, fontWeight = FontWeight.Medium)
                Text(
                    "${formatTanggal(t.tanggal)} · ${t.labelKategori(filter)}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(data.labelDompet(t), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.width(8.dp))
            Text(teksNominal, fontWeight = FontWeight.Bold, color = warna)
        }
    }
}
