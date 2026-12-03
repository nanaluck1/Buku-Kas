package id.mustikabuana.kasrapi

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun LayarBackup(data: DataKas, ubah: (DataKas) -> Unit, onKembali: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("pengaturan", Context.MODE_PRIVATE) }
    var terakhir by remember { mutableStateOf(prefs.getLong("backup_terakhir", 0L)) }
    var dataPulih by remember { mutableStateOf<DataKas?>(null) }

    val launcherBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(Penyimpanan.keJson(data).toByteArray(Charsets.UTF_8))
                } ?: throw IllegalStateException("Tidak bisa menulis file")
                val sekarang = System.currentTimeMillis()
                prefs.edit().putLong("backup_terakhir", sekarang).apply()
                terakhir = sekarang
                context.toast("Backup berhasil disimpan")
            } catch (e: Exception) {
                context.toast("Backup gagal: ${e.message}")
            }
        }
    }

    val launcherPulih = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val teks = context.contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                } ?: throw IllegalStateException("File kosong")
                dataPulih = Penyimpanan.dariJson(teks)
            } catch (e: Exception) {
                context.toast("File ini bukan backup KasRapi yang valid")
            }
        }
    }

    dataPulih?.let { d ->
        DialogKonfirmasi(
            judul = "Pulihkan data?",
            pesan = "Data di HP ini (${data.transaksi.size} transaksi) akan DIGANTI dengan isi backup:\n" +
                    "• ${d.transaksi.size} transaksi\n• ${d.dompet.size} dompet\n\n" +
                    "Sebaiknya buat backup data sekarang dulu bila masih diperlukan.",
            labelYa = "Ganti & Pulihkan",
            onYa = {
                ubah(d)
                dataPulih = null
                context.toast("Data berhasil dipulihkan")
            },
            onBatal = { dataPulih = null }
        )
    }

    LayarSub("Backup & Pulihkan", onKembali) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Backup terakhir", style = MaterialTheme.typography.labelMedium)
                    Text(
                        if (terakhir == 0L) "Belum pernah" else formatTanggal(terakhir),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${data.transaksi.size} transaksi · ${data.dompet.size} dompet",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Button(
                onClick = {
                    launcherBackup.launch("KasRapi-backup-${formatUntukFile(System.currentTimeMillis())}.json")
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Buat Backup") }

            OutlinedButton(
                onClick = { launcherPulih.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Pulihkan dari Backup") }

            HorizontalDivider()
            Text("Cara backup ke Google Drive", fontWeight = FontWeight.SemiBold)
            Text(
                "1. Tekan \"Buat Backup\".\n" +
                        "2. Di layar simpan, buka menu (☰) lalu pilih \"Drive\".\n" +
                        "3. Pilih folder, lalu tekan Simpan.\n\n" +
                        "Untuk backup lokal, pilih folder di memori HP (misalnya Download).\n\n" +
                        "Untuk memulihkan, tekan \"Pulihkan dari Backup\" lalu pilih file " +
                        "KasRapi-backup-....json dari HP atau Drive.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
