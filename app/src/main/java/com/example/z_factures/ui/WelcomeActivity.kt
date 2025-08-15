package com.example.z_factures.ui

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.z_factures.MainActivity
import com.example.z_factures.R
import java.text.SimpleDateFormat
import java.util.*

class WelcomeActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        enableEdgeToEdge()
        setContentView(R.layout.activity_welcome)

        // Gérer les marges système (barre de statut, navigation...)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // 🔒 Vérifier la date d'expiration
        if (isAppExpired()) {
            showExpirationMessage()
            return
        }

        // 🚀 Auto-navigation après 2 secondes
        Handler(Looper.getMainLooper()).postDelayed({
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish() // Ferme l'écran d'accueil
        }, 2000) // 2000ms = 2 secondes
    }

    /**
     * Vérifie si l'application a expiré
     * @return true si l'app a expiré, false sinon
     */
    private fun isAppExpired(): Boolean {
        val expirationDate = "2045-11-17" // Date d'expiration (format: YYYY-MM-DD)
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        
        try {
            val expiration = dateFormat.parse(expirationDate)
            val currentDate = Calendar.getInstance().time
            
            return currentDate.after(expiration)
        } catch (e: Exception) {
            // En cas d'erreur de parsing, on considère que l'app n'a pas expiré
            return false
        }
    }

    /**
     * Affiche le message d'expiration et ferme l'application
     */
    private fun showExpirationMessage() {
        Toast.makeText(this, "Application expirée. Veuillez contacter le développeur.", Toast.LENGTH_LONG).show()
        
        // Fermer l'application après 3 secondes
        Handler(Looper.getMainLooper()).postDelayed({
            finish()
        }, 3000)
    }
}

