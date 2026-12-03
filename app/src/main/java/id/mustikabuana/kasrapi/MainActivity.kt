package id.mustikabuana.kasrapi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class Layar { BERANDA, FORM, DOMPET, KATEGORI, BACKUP, LAPORAN }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF1565C0))) {
                Surface {
                    AplikasiBukuKas()
                }
            }
        }
    }
}

@Composable
fun AplikasiBukuKas() {
    val context = LocalContext.current
    var data by remember { mutableStateOf(Penyimpanan.muat(context)) }
    val ubah: (DataKas) -> Unit = { baru ->
        data = baru
        Penyimpanan.simpan(context, baru)
    }
    var layar by rememberSaveable { mutableStateOf(Layar.BERANDA) }
    var editId by rememberSaveable { mutableStateOf<Long?>(null) }
    val kembali: () -> Unit = { layar = Layar.BERANDA }

    BackHandler(enabled = layar != Layar.BERANDA) { kembali() }

    when (layar) {
        Layar.BERANDA -> LayarBeranda(
            data = data,
            onTambah = { editId = null; layar = Layar.FORM },
            onEdit = { editId = it.id; layar = Layar.FORM },
            onBuka = { layar = it }
        )
        Layar.FORM -> FormTransaksi(
            data = data,
            awal = data.transaksi.firstOrNull { it.id == editId },
            onSimpan = { t -> ubah(data.simpanTransaksi(t)); kembali() },
            onHapus = { t ->
                ubah(data.copy(transaksi = data.transaksi.filter { it.id != t.id }))
                kembali()
            },
            onKembali = kembali
        )
        Layar.DOMPET -> LayarDompet(data, ubah, kembali)
        Layar.KATEGORI -> LayarKategori(data, ubah, kembali)
        Layar.BACKUP -> LayarBackup(data, ubah, kembali)
        Layar.LAPORAN -> LayarLaporan(data, kembali)
    }
}
