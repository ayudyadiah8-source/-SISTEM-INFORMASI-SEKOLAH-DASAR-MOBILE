package hapsari.ayudyadiah.sdnpojok2app

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.FirebaseTooManyRequestsException
import hapsari.ayudyadiah.sdnpojok2app.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var b: ActivityLoginBinding
    private val auth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.btnLogin.setOnClickListener { loginAdmin() }
    }

    override fun onStart() {
        super.onStart()
        // Admin yang sudah login langsung masuk. Sesi publik (anonim) tetap di layar ini.
        if (auth.currentUser?.isAnonymous == false) bukaMain()
    }

    private fun loginAdmin() {
        val email = b.edEmail.text?.toString()?.trim().orEmpty()
        val password = b.edPassword.text?.toString()?.trim().orEmpty()

        if (email.isEmpty() || password.isEmpty()) {
            tampilError("Email dan kata sandi wajib diisi")
            return
        }

        setLoading(true)
        tampilError(null)

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                setLoading(false)
                if (task.isSuccessful) bukaMain()
                else tampilError(pesanGagal(task.exception))
            }
    }

    private fun pesanGagal(e: Exception?): String = when (e) {
        is FirebaseAuthInvalidCredentialsException,
        is FirebaseAuthInvalidUserException -> "Email atau kata sandi salah"
        is FirebaseNetworkException -> "Tidak ada koneksi internet"
        is FirebaseTooManyRequestsException -> "Terlalu banyak percobaan, coba lagi nanti"
        else -> "Login gagal: ${e?.localizedMessage ?: "kesalahan tidak diketahui"}"
    }

    private fun tampilError(pesan: String?) {
        b.tvError.text = pesan.orEmpty()
        b.tvError.visibility = if (pesan == null) View.GONE else View.VISIBLE
    }

    private fun setLoading(loading: Boolean) {
        b.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        b.btnLogin.isEnabled = !loading
    }

    private fun bukaMain() {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startActivity(intent)
        finish()
    }
}