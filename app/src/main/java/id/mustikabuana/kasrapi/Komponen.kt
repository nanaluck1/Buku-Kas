@file:OptIn(ExperimentalMaterial3Api::class)

package id.mustikabuana.kasrapi

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

val warnaMasuk = Color(0xFF2E7D32)
val warnaKeluar = Color(0xFFC62828)
val warnaTransfer = Color(0xFF6D6D6D)

@Composable
fun LayarSub(
    judul: String,
    onKembali: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    isi: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(judul, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = actions
            )
        }
    ) { padding -> isi(padding) }
}

@Composable
fun <T> PilihanDropdown(
    label: String,
    opsi: List<Pair<T, String>>,
    terpilih: T?,
    onPilih: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var buka by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(onClick = { buka = true }, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "$label: " + (opsi.firstOrNull { it.first == terpilih }?.second ?: "-"),
                modifier = Modifier.weight(1f)
            )
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = buka, onDismissRequest = { buka = false }) {
            opsi.forEach { (nilai, nama) ->
                DropdownMenuItem(
                    text = { Text(nama) },
                    onClick = { onPilih(nilai); buka = false }
                )
            }
        }
    }
}

/** Baris chip "Semua" + daftar dompet. */
@Composable
fun FilterDompet(data: DataKas, terpilih: Long?, onPilih: (Long?) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            FilterChip(
                selected = terpilih == null,
                onClick = { onPilih(null) },
                label = { Text("Semua") }
            )
        }
        items(data.dompet, key = { it.id }) { d ->
            FilterChip(
                selected = terpilih == d.id,
                onClick = { onPilih(d.id) },
                label = { Text(d.nama) }
            )
        }
    }
}

@Composable
fun BarisNilai(
    label: String,
    nilai: String,
    warna: Color = Color.Unspecified,
    tebal: Boolean = false
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontWeight = if (tebal) FontWeight.Bold else FontWeight.Normal)
        Text(nilai, color = warna, fontWeight = if (tebal) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
fun DialogTeks(
    judul: String,
    nilaiAwal: String,
    labelSimpan: String = "Simpan",
    onSimpan: (String) -> Unit,
    onBatal: () -> Unit
) {
    var teks by remember { mutableStateOf(nilaiAwal) }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(judul) },
        text = {
            OutlinedTextField(value = teks, onValueChange = { teks = it }, singleLine = true)
        },
        confirmButton = {
            TextButton(
                onClick = { if (teks.isNotBlank()) onSimpan(teks.trim()) }
            ) { Text(labelSimpan) }
        },
        dismissButton = { TextButton(onClick = onBatal) { Text("Batal") } }
    )
}

@Composable
fun DialogKonfirmasi(
    judul: String,
    pesan: String,
    labelYa: String,
    onYa: () -> Unit,
    onBatal: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(judul) },
        text = { Text(pesan) },
        confirmButton = { TextButton(onClick = onYa) { Text(labelYa, color = warnaKeluar) } },
        dismissButton = { TextButton(onClick = onBatal) { Text("Batal") } }
    )
}
