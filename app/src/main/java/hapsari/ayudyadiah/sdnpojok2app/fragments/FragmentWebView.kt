package hapsari.ayudyadiah.sdnpojok2app.fragments

import android.graphics.Bitmap
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import hapsari.ayudyadiah.sdnpojok2app.R
import hapsari.ayudyadiah.sdnpojok2app.databinding.FragmentWebviewBinding
import hapsari.ayudyadiah.sdnpojok2app.network.Api

class FragmentWebView : androidx.fragment.app.Fragment() {

    private var _b: FragmentWebviewBinding? = null
    private val b get() = _b!!

    private val alamat by lazy { requireArguments().getString(ARG_URL, "") }

    companion object {
        private const val ARG_JUDUL = "judul"
        private const val ARG_URL = "url"

        /** path contohnya "/berita". Domain diambil dari BASE_URL. */
        fun newInstance(judul: String, path: String) = FragmentWebView().apply {
            arguments = bundleOf(ARG_JUDUL to judul, ARG_URL to Api.webUrl(path))
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentWebviewBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        b.toolbarWeb.title = requireArguments().getString(ARG_JUDUL, "")
        b.toolbarWeb.setNavigationIcon(R.drawable.ic_arrow_back)
        b.toolbarWeb.setNavigationOnClickListener { tutup() }

        b.webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
        }
        b.webView.webViewClient = object : android.webkit.WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                _b?.progressWeb?.visibility = View.VISIBLE
                _b?.tvErrorWeb?.visibility = View.GONE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                _b?.progressWeb?.visibility = View.GONE
            }

            override fun onReceivedError(
                view: WebView?, request: WebResourceRequest?, error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    _b?.progressWeb?.visibility = View.GONE
                    _b?.tvErrorWeb?.visibility = View.VISIBLE
                }
            }
        }

        // Tombol back Android: kembali ke halaman web sebelumnya dulu, baru keluar dari layar
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val web = _b?.webView
                    if (web != null && web.canGoBack()) {
                        web.goBack()
                    } else {
                        isEnabled = false
                        requireActivity().onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        )

        b.webView.loadUrl(alamat)
    }

    private fun tutup() {
        parentFragmentManager.popBackStack()
    }

    override fun onDestroyView() {
        _b?.webView?.apply {
            stopLoading()
            destroy()
        }
        _b = null
        super.onDestroyView()
    }
}