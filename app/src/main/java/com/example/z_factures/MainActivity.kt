package com.example.z_factures

import android.os.Bundle
import com.google.android.material.bottomnavigation.BottomNavigationView
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.findNavController
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.example.z_factures.databinding.ActivityMainBinding
import java.io.File
import com.example.z_factures.model.EcritureComptable
import com.example.z_factures.model.FactureType2






class MainActivity : AppCompatActivity() {

    companion object {
        // ---------- OCR / Fusion ----------
                 
        var lastFusedText: String? = null         // texte fusionné (fused_text)
        var lastOcrDocling: String? = null    // OCR via DocLing
        var lastOcrDoctr: String? = null      // OCR via Doctr
        var selectedLLM: String? = null


        var selectedType: Int = 0
        var selectedTVA: Double = 0.0              // Type 1
        var selectedRAV: String = ""               // Type 2
        var selectedTVARev: Double = 0.0           // (si jamais tu en as besoin plus tard)
        var selectedDateLibelle: String = ""


        // ---------- Fichiers choisis (Import) ----------
        var latestImageFile: File? = null          // image (caméra/galerie)
        var latestPdfFile: File? = null            // pdf importé
        var selectedPdfFile: File? = null          // compat: si utilisé ailleurs

        // ---------- Données analysées (Résultat) ----------
        var lastParsedData: List<EcritureComptable>? = null
        var lastParsedDataType2: List<FactureType2>? = null

        // ---------- Flux navigation ----------
        var openPickerAfterNavigate: Boolean = false
    }

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navView: BottomNavigationView = binding.navView
        val navController = findNavController(R.id.nav_host_fragment_activity_main)

        // Top-level destinations = onglets de la BottomNav
        val appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.navigation_importer,   // ImporterFragment
                R.id.navigation_resultat,   // ResultatFragment
                R.id.navigation_dashboard   // DashboardFragment
            )
        )

        setupActionBarWithNavController(navController, appBarConfiguration)
        navView.setupWithNavController(navController)
        
        // Hide app bar for dashboard fragment
        navController.addOnDestinationChangedListener { _, destination, _ ->
            when (destination.id) {
                R.id.navigation_dashboard -> {
                    supportActionBar?.hide()
                }
                else -> {
                    supportActionBar?.show()
                }
            }
        }
    }

    // Optionnel: pour gérer le bouton "Up" dans la toolbar
    override fun onSupportNavigateUp(): Boolean {
        val navController = findNavController(R.id.nav_host_fragment_activity_main)
        return navController.navigateUp() || super.onSupportNavigateUp()
    }
}
