package com.example.bukukas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.util.Locale

enum class JenisKas { MASUK, KELUAR }

data class TransaksiKas(
    val id: Long,
    val keterangan: String,
    val nominal: Long,
    val jenis: JenisKas
)

fun formatRupiah(angka: Long): String {
    val localeID = Locale("id", "ID")
    val formatter = NumberFormat.getCurrencyInstance(localeID)
    formatter.maximumFractionDigits = 0
    return formatter.format(angka)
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

@Composable
fun BukuKasScreen() {
    var daftarTransaksi by remember { mutableStateOf(listOf<TransaksiKas>()) }
    var keterangan by remember { mutableStateOf("") }
    var nominalText by remember { mutableStateOf("") }

    val totalMasuk = daftarTransaksi
        .filter { it.jenis == JenisKas.MASUK }
        .sumOf { it.nominal }

    val totalKeluar = daftarTransaksi
        .filter { it.jenis == JenisKas.KELUAR }
        .sumOf { it.nominal }

    val saldo = totalMasuk - totalKeluar

    fun tambahTransaksi(jenis: JenisKas) {
        val nominal = nominalText.filter { it.isDigit() }.toLongOrNull() ?: return
        if (nominal <= 0L) return
        val label = keterangan.trim().ifEmpty {
            if (jenis == JenisKas.MASUK) "Pemasukan Kas" else "Pengeluaran Kas"
        }
        val itemBaru = TransaksiKas(
            id = System.currentTimeMillis(),
            keterangan = label,
            nominal = nominal,
            jenis = jenis
        )
        daftarTransaksi = listOf(itemBaru) + daftarTransaksi
        keterangan = ""
        nominalText = ""
    }

    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(title = { Text("Buku Kas", fontWeight = FontWeight.Bold) })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Saldo Saat Ini", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = formatRupiah(saldo),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Masuk: ${formatRupiah(totalMasuk)}")
                        Text("Keluar: ${formatRupiah(totalKeluar)}")
                    }
                }
            }

            OutlinedTextField(
                value = keterangan,
                onValueChange = { keterangan = it },
                label = { Text("Keterangan transaksi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = nominalText,
                onValueChange = { nominalText = it },
                label = { Text("Nominal (Rp)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { tambahTransaksi(JenisKas.MASUK) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+ Pemasukan")
                }
                OutlinedButton(
                    onClick = { tambahTransaksi(JenisKas.KELUAR) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("- Pengeluaran")
                }
            }

            HorizontalDivider()

            Text("Riwayat Transaksi", fontWeight = FontWeight.SemiBold)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(daftarTransaksi, key = { it.id }) { item ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.keterangan, fontWeight = FontWeight.Medium)
                                Text(
                                    text = if (item.jenis == JenisKas.MASUK) "Pemasukan" else "Pengeluaran",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(
                                text = (if (item.jenis == JenisKas.MASUK) "+ " else "- ") + formatRupiah(item.nominal),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
