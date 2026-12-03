@file:OptIn(ExperimentalMaterial3Api::class)

package id.mustikabuana.kasrapi

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun LayarDompet(data: DataKas, ubah: (DataKas) -> Unit, onKembali: () -> Unit) {
    val context = LocalContext.current
    var namaBaru by remember { mutableStateOf("") }
    var diubah by remember { mutableStateOf<Dompet?>(null) }
    var dihapus by remember { mutableStateOf<Dompet?>(null) }

    diubah?.let { d ->
        DialogTeks(
            judul = "Ubah nama dompet",
            nilaiAwal = d.nama,
            onSimpan = { nama ->
                ubah(data.copy(dompet = data.dompet.map { if (it.id == d.id) it.copy(nama = nama) else it }))
                diubah = null
            },
            onBatal = { diubah = null }
        )
    }

    dihapus?.let { d ->
        DialogKonfirmasi(
            judul = "Hapus dompet?",
            pesan = "Dompet \"${d.nama}\" akan dihapus.",
            labelYa = "Hapus",
            onYa = {
                ubah(data.copy(dompet = data.dompet.filter { it.id != d.id }))
                dihapus = null
            },
            onBatal = { dihapus = null }
        )
    }

    LayarSub("Kelola Dompet", onKembali) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "Contoh: Kas Tunai, Rekening Bank, Kas Kegiatan.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = namaBaru,
                        onValueChange = { namaBaru = it },
                        label = { Text("Nama dompet baru") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        val nama = namaBaru.trim()
                        when {
                            nama.isEmpty() -> context.toast("Isi nama dompet")
                            data.dompet.any { it.nama.equals(nama, ignoreCase = true) } ->
                                context.toast("Nama dompet sudah ada")
                            else -> {
                                val id = (data.dompet.maxOfOrNull { it.id } ?: 0L) + 1
                                ubah(data.copy(dompet = data.dompet + Dompet(id, nama)))
                                namaBaru = ""
                            }
                        }
                    }) { Text("Tambah") }
                }
            }
            items(data.dompet, key = { it.id }) { d ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(d.nama, fontWeight = FontWeight.SemiBold)
                            Text(formatRupiah(data.saldo(d.id)), style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { diubah = d }) { Text("Ubah") }
                        TextButton(onClick = {
                            val dipakai = data.transaksi.count { it.terkait(d.id) }
                            when {
                                data.dompet.size <= 1 -> context.toast("Minimal harus ada satu dompet")
                                dipakai > 0 -> context.toast("Tidak bisa dihapus: dipakai $dipakai transaksi")
                                else -> dihapus = d
                            }
                        }) { Text("Hapus", color = warnaKeluar) }
                    }
                }
            }
        }
    }
}

@Composable
fun LayarKategori(data: DataKas, ubah: (DataKas) -> Unit, onKembali: () -> Unit) {
    val context = LocalContext.current
    var namaBaru by remember { mutableStateOf("") }
    var dihapus by remember { mutableStateOf<String?>(null) }

    dihapus?.let { k ->
        DialogKonfirmasi(
            judul = "Hapus kategori?",
            pesan = "Kategori \"$k\" dihapus dari pilihan. Transaksi lama tetap memakai nama kategori ini.",
            labelYa = "Hapus",
            onYa = {
                ubah(data.copy(kategori = data.kategori.filter { it != k }))
                dihapus = null
            },
            onBatal = { dihapus = null }
        )
    }

    LayarSub("Kelola Kategori", onKembali) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = namaBaru,
                        onValueChange = { namaBaru = it },
                        label = { Text("Kategori baru") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        val nama = namaBaru.trim()
                        when {
                            nama.isEmpty() -> context.toast("Isi nama kategori")
                            data.kategori.any { it.equals(nama, ignoreCase = true) } ->
                                context.toast("Kategori sudah ada")
                            else -> {
                                ubah(data.copy(kategori = data.kategori + nama))
                                namaBaru = ""
                            }
                        }
                    }) { Text("Tambah") }
                }
            }
            items(data.kategori, key = { it }) { k ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(k, modifier = Modifier.weight(1f))
                        TextButton(onClick = { dihapus = k }) { Text("Hapus", color = warnaKeluar) }
                    }
                }
            }
        }
    }
}
