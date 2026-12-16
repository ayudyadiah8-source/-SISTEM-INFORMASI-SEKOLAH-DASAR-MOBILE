package hapsari.ayudyadiah.sdnpojok2app.admin

import android.content.Context
import android.view.LayoutInflater
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import hapsari.ayudyadiah.sdnpojok2app.databinding.DialogFormGuruBinding

object DialogFormGuru {
    fun tampilkan(
        context: Context,
        inflater: LayoutInflater,
        guru: GuruAdminItem?,
        onPilihFoto: (TextView) -> Unit,
        onSimpan: (Map<String, String>) -> Unit
    ) {
        val binding = DialogFormGuruBinding.inflate(inflater)
        binding.tvJudulGuru.text = if (guru == null) "Tambah Guru" else "Ubah Data Guru"
        guru?.let {
            binding.etNamaGuru.setText(it.nama)
            binding.etNipGuru.setText(it.nip)
            binding.etBagianGuru.setText(it.bagian)
            binding.etLulusanGuru.setText(it.lulusan)
            binding.etKompetensiGuru.setText(it.kompetensi)
        }
        binding.btnPilihFotoGuru.setOnClickListener { onPilihFoto(binding.btnPilihFotoGuru) }

        val dialog = MaterialAlertDialogBuilder(context)
            .setView(binding.root)
            .setPositiveButton("Simpan", null)
            .setNegativeButton("Batal", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val nama = binding.etNamaGuru.text?.toString()?.trim().orEmpty()
                val nip = binding.etNipGuru.text?.toString()?.trim().orEmpty()
                val bagian = binding.etBagianGuru.text?.toString()?.trim().orEmpty()
                val lulusan = binding.etLulusanGuru.text?.toString()?.trim().orEmpty()
                val kompetensi = binding.etKompetensiGuru.text?.toString()?.trim().orEmpty()
                val pendidikanItems = lulusan.lines().map { it.trim() }.filter { it.isNotEmpty() }
                val kompetensiItems = kompetensi.lines().map { it.trim() }.filter { it.isNotEmpty() }

                binding.tilNamaGuru.error = when {
                    nama.isBlank() -> "Nama wajib diisi"
                    nama.length > 100 -> "Maksimal 100 karakter"
                    else -> null
                }
                binding.tilNipGuru.error = when {
                    nip.isBlank() && guru != null -> null
                    Regex("\\d{18}").matches(nip) -> null
                    else -> "NIP harus tepat 18 digit"
                }
                binding.tilBagianGuru.error = when {
                    bagian.isBlank() -> "Bagian / tugas wajib diisi"
                    bagian.length > 100 -> "Maksimal 100 karakter"
                    else -> null
                }
                binding.tilLulusanGuru.error = when {
                    pendidikanItems.size > 10 -> "Maksimal 10 baris"
                    pendidikanItems.any { it.length > 200 } -> "Setiap baris maksimal 200 karakter"
                    else -> null
                }
                binding.tilKompetensiGuru.error = when {
                    kompetensiItems.size > 20 -> "Maksimal 20 baris"
                    kompetensiItems.any { it.length > 100 } -> "Setiap baris maksimal 100 karakter"
                    else -> null
                }

                val valid = listOf(
                    binding.tilNamaGuru, binding.tilNipGuru, binding.tilBagianGuru,
                    binding.tilLulusanGuru, binding.tilKompetensiGuru
                ).all { it.error == null }
                if (!valid) return@setOnClickListener

                dialog.dismiss()
                onSimpan(
                    mapOf(
                        "nama" to nama,
                        "nip" to nip,
                        "bagian" to bagian,
                        "lulusan" to pendidikanItems.joinToString("\n"),
                        "kompetensi" to kompetensiItems.joinToString("\n")
                    )
                )
            }
        }
        dialog.show()
    }
}
