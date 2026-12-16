package hapsari.ayudyadiah.sdnpojok2app.admin

import android.content.Context
import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import hapsari.ayudyadiah.sdnpojok2app.databinding.DialogFormPpdbBinding
import hapsari.ayudyadiah.sdnpojok2app.network.setItems

/** Dialog tambah dan ubah PPDB; nomor pendaftaran dan tahun ajaran dikelola Laravel. */
object DialogFormPpdb {

    private val JK = arrayOf("Laki-laki", "Perempuan")

    fun tampilkan(
        context: Context,
        inflater: LayoutInflater,
        existing: PpdbItem?,
        onSimpan: (Map<String, String>) -> Unit
    ) {
        val b = DialogFormPpdbBinding.inflate(inflater)
        b.tvJudulDialog.text = if (existing == null) "Tambah Siswa PPDB" else "Ubah Data Siswa"
        b.actvJkPpdb.setItems(JK)

        existing?.let {
            b.etNikPpdb.setText(it.nik)
            b.etNisnPpdb.setText(it.nisn)
            b.etNamaPpdb.setText(it.nama)
            b.actvJkPpdb.setText(it.jk, false)
        }

        val dialog = MaterialAlertDialogBuilder(context)
            .setView(b.root)
            .setPositiveButton("Simpan", null)
            .setNegativeButton("Batal", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val nik = b.etNikPpdb.text.toString().trim()
                val nisn = b.etNisnPpdb.text.toString().trim()
                val nama = b.etNamaPpdb.text.toString().trim()
                val jk = b.actvJkPpdb.text.toString()

                b.tilNikPpdb.error = if (!Regex("\\d{16}").matches(nik)) "NIK harus 16 digit" else null
                b.tilNisnPpdb.error = if (!Regex("\\d{10}").matches(nisn)) "NISN harus 10 digit" else null
                b.tilNamaPpdb.error = if (nama.isEmpty()) "Wajib diisi" else null
                b.tilJkPpdb.error = if (jk !in JK) "Pilih jenis kelamin" else null

                val valid = listOf(b.tilNikPpdb, b.tilNisnPpdb, b.tilNamaPpdb, b.tilJkPpdb)
                    .all { it.error == null }
                if (!valid) return@setOnClickListener

                dialog.dismiss()
                onSimpan(mapOf("nik" to nik, "nisn" to nisn, "nama" to nama, "jenis_kelamin" to jk))
            }
        }
        dialog.show()
    }
}
