package hapsari.ayudyadiah.sdnpojok2app.fragments

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import hapsari.ayudyadiah.sdnpojok2app.databinding.FragmentCameraCaptureBinding
import hapsari.ayudyadiah.sdnpojok2app.network.toast
import java.io.File

class FragmentCameraCapture : DialogFragment() {

    private var _b: FragmentCameraCaptureBinding? = null
    private val b get() = _b!!

    private var imageCapture: ImageCapture? = null
    private var lensKamera: CameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
    private val jenis by lazy { requireArguments().getString(ARG_JENIS, "akta") }

    private val izinKamera = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            mulaiKamera()
        } else {
            toast("Izin kamera diperlukan")
            tutup()
        }
    }

    companion object {
        private const val ARG_JENIS = "jenis"

        fun newInstance(jenis: String) = FragmentCameraCapture().apply {
            arguments = bundleOf(ARG_JENIS to jenis)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentCameraCaptureBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(
                (resources.displayMetrics.widthPixels * 0.96f).toInt(),
                (resources.displayMetrics.heightPixels * 0.75f).toInt()
            )
        }
        dialog?.setCanceledOnTouchOutside(false)
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        b.tvPetunjukKamera.text = if (jenis == "akta") {
            "Posisikan Akta Kelahiran di dalam bingkai"
        } else {
            "Posisikan Kartu Keluarga di dalam bingkai"
        }
        b.btnTutupKamera.setOnClickListener { tutup() }
        b.btnShutter.setOnClickListener { ambilFoto() }
        b.btnGantiKamera.setOnClickListener {
            lensKamera = if (lensKamera == CameraSelector.DEFAULT_BACK_CAMERA) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }
            mulaiKamera()
        }

        if (izinAda()) mulaiKamera() else izinKamera.launch(Manifest.permission.CAMERA)
    }

    private fun izinAda(): Boolean =
        ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED

    private fun mulaiKamera() {
        val future = ProcessCameraProvider.getInstance(requireContext())
        future.addListener({
            val bb = _b ?: return@addListener
            try {
                val provider = future.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = bb.previewView.surfaceProvider
                }
                val capture = ImageCapture.Builder().build()
                provider.unbindAll()
                provider.bindToLifecycle(viewLifecycleOwner, lensKamera, preview, capture)
                imageCapture = capture
            } catch (e: Exception) {
                toast("Kamera tidak tersedia")
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    private fun ambilFoto() {
        val capture = imageCapture ?: return
        val file = File(requireContext().cacheDir, "kamera_${jenis}_${System.currentTimeMillis()}.jpg")
        val opsi = ImageCapture.OutputFileOptions.Builder(file).build()
        b.btnShutter.isEnabled = false

        capture.takePicture(
            opsi,
            ContextCompat.getMainExecutor(requireContext()),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    // Kirim path ke FragmentDaftarUlang, lalu kembali
                    parentFragmentManager.setFragmentResult(
                        "foto_$jenis",
                        bundleOf("path" to file.absolutePath)
                    )
                    tutup()
                }

                override fun onError(exc: ImageCaptureException) {
                    _b?.btnShutter?.isEnabled = true
                    toast("Gagal mengambil foto: ${exc.message}")
                }
            }
        )
    }

    private fun tutup() {
        dismiss()
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }
}