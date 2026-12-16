package hapsari.ayudyadiah.sdnpojok2app.network

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.Response
import com.android.volley.VolleyError
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import hapsari.ayudyadiah.sdnpojok2app.AppConfig
import hapsari.ayudyadiah.sdnpojok2app.LoginActivity
import hapsari.ayudyadiah.sdnpojok2app.MainActivity
import hapsari.ayudyadiah.sdnpojok2app.databinding.LayoutTopBarBinding
import org.json.JSONObject

object Api {
    private var queue: RequestQueue? = null

    fun url(path: String): String = AppConfig.BASE_URL + path

    fun webUrl(path: String): String = AppConfig.BASE_URL.removeSuffix("/api") + path

    fun get(
        context: Context,
        url: String,
        tag: Any,
        onOk: (JSONObject) -> Unit,
        onErr: (String) -> Unit
    ) {
        val req = StringRequest(
            Request.Method.GET, url,
            Response.Listener { body ->
                val json = try { JSONObject(body) } catch (e: Exception) { null }
                if (json != null) onOk(json) else onErr("Format data tidak valid")
            },
            Response.ErrorListener { onErr(pesanError(it)) }
        )
        req.tag = tag
        add(context, req)
    }

    fun postJson(
        context: Context,
        url: String,
        tag: Any,
        body: JSONObject,
        onOk: (JSONObject) -> Unit,
        onErr: (String) -> Unit
    ) {
        val req = object : StringRequest(
            Request.Method.POST,
            url,
            Response.Listener { response ->
                val json = try { JSONObject(response) } catch (e: Exception) { null }
                if (json != null) onOk(json) else onErr("Format data tidak valid")
            },
            Response.ErrorListener { onErr(pesanError(it)) }
        ) {
            override fun getBody(): ByteArray = body.toString().toByteArray(Charsets.UTF_8)

            override fun getBodyContentType(): String = "application/json; charset=utf-8"

            override fun getHeaders(): Map<String, String> = mapOf("Accept" to "application/json")
        }
        req.tag = tag
        add(context, req)
    }

    fun <T> add(context: Context, req: Request<T>) {
        val q = queue ?: Volley.newRequestQueue(context.applicationContext).also { queue = it }
        q.add(req)
    }

    fun cancel(tag: Any) {
        queue?.cancelAll(tag)
    }

    fun pesanError(e: VolleyError): String {
        val response = e.networkResponse
        val code = response?.statusCode
        val body = response?.data?.toString(Charsets.UTF_8)
        val json = try {
            body?.let { JSONObject(it) }
        } catch (ignored: Exception) {
            null
        }
        val validationMessage = json?.optJSONObject("errors")?.let { errors ->
            val keys = errors.keys()
            while (keys.hasNext()) {
                val firstMessage = errors.optJSONArray(keys.next())?.optString(0)
                if (!firstMessage.isNullOrBlank()) {
                    return@let firstMessage
                }
            }
            null
        }
        val serverMessage = json?.optString("message")?.takeIf { it.isNotBlank() && it != "null" }

        return when {
            code == 429 -> "Terlalu banyak percobaan, coba beberapa saat lagi"
            code == 422 -> validationMessage ?: serverMessage ?: "Data registrasi ditolak (HTTP 422)"
            code != null -> serverMessage ?: "Server menolak permintaan (HTTP $code)"
            else -> "Tidak dapat terhubung ke server"
        }
    }
}

fun Fragment.toast(pesan: String) {
    context?.let { Toast.makeText(it, pesan, Toast.LENGTH_SHORT).show() }
}

fun Fragment.mainActivity(): MainActivity = requireActivity() as MainActivity

/** Top bar publik. Ikon akun membuka LoginActivity, yaitu jalur masuk admin. */
fun LayoutTopBarBinding.isiPublik(context: Context, judul: String, subjudul: String) {
    tvTopTitle.text = judul
    tvTopSubtitle.text = subjudul
    btnNotif.visibility = View.GONE
    btnAccount.setOnClickListener {
        context.startActivity(Intent(context, LoginActivity::class.java))
    }
}

/** Mengisi dropdown AutoCompleteTextView biasa, pengganti setSimpleItems() dari Material. */
fun AutoCompleteTextView.setItems(items: Array<String>) {
    setAdapter(ArrayAdapter(context, android.R.layout.simple_dropdown_item_1line, items))
}
