package com.example.z_factures.ui.Resultat


import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.z_factures.MainActivity
import com.example.z_factures.databinding.FragmentResultatBinding
import okhttp3.*
import java.io.IOException
import java.util.concurrent.TimeUnit
import com.example.z_factures.model.parseComptaJson
import com.example.z_factures.model.parseFactureType2Json
import org.json.JSONObject
import androidx.core.view.GravityCompat
import org.json.JSONArray


class ResultatFragment : Fragment() {

    private var _binding: FragmentResultatBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapterType1: SchemaComptableAdapter
    private lateinit var adapterType2: FactureType2Adapter

    // mapping modèles OpenRouter
    private val MODEL_MISTRAL = "qwen/qwen3-30b-a3b"            // défaut (nom de variable conservé)
    private val MODEL_CLAUDE  = "anthropic/claude-3.5-sonnet"
    private val MODEL_DEEPSEEK = "google/gemini-2.5-flash"

    // modèle sélectionné (par défaut : "Mistral" → pointe en réalité sur Qwen3-30B-A3B)
    private var selectedModelId: String = MODEL_MISTRAL

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResultatBinding.inflate(inflater, container, false)

        // --- Settings Icon: ouvre le drawer ---
        binding.settingsIcon.setOnClickListener {
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }

        // --- RadioGroup: choix du modèle + label + referme le drawer ---
        // pré-sélection
        binding.radioMistral.isChecked = true
        binding.currentModelLabel.text = "Modèle actuel : Mistral Large 2"

        binding.llmRadioGroup.setOnCheckedChangeListener { _, checkedId ->
            selectedModelId = when (checkedId) {
                binding.radioClaude.id   -> MODEL_CLAUDE
                binding.radioDeepseek.id -> MODEL_DEEPSEEK
                else                     -> MODEL_MISTRAL
            }
            binding.currentModelLabel.text = "Modèle actuel : " + when (checkedId) {
                binding.radioClaude.id   -> "Claude 3.5 Sonnet"
                binding.radioDeepseek.id -> "DeepSeek V3 (free)"
                else                     -> "Mistral Large 2"
            }
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        }

        // --- RecyclerView + adapters ---
        adapterType1 = SchemaComptableAdapter(emptyList())
        adapterType2 = FactureType2Adapter(emptyList())
        binding.resultRecyclerView.layoutManager = LinearLayoutManager(requireContext())

        // --- en-tête + data selon type sélectionné ---
        if (MainActivity.selectedType == 0) {
            binding.tableHeader.text =
                "Date        Compte    Description        Libellé         Débit       Crédit"
            binding.resultRecyclerView.adapter = adapterType1
            MainActivity.lastParsedData?.let { adapterType1.updateData(it) }

        } else if (MainActivity.selectedType == 1) {
            binding.tableHeader.text =
                "Réf      Date       Agence      Conso      HT       TVA       TTC       Libellé"
            binding.resultRecyclerView.adapter = adapterType2
            MainActivity.lastParsedDataType2?.let { adapterType2.updateData(it) }
        }

        // --- Bouton Schéma comptable ---
        binding.sendPdfButton.setOnClickListener {
            val fusedText = MainActivity.lastFusedText
            if (!fusedText.isNullOrBlank()) {
                sendFusedTextToServer(fusedText, selectedModelId)
            } else {
                Toast.makeText(requireContext(), "Aucun texte fusionné trouvé", Toast.LENGTH_SHORT).show()
            }
        }

        return binding.root
    }

    /**
     * Envoie fused_text + or_model (OpenRouter) vers le serveur type1/type2
     */
    private fun sendFusedTextToServer(fusedText: String, orModelId: String) {
        binding.loadingProgressBar.visibility = View.VISIBLE
        binding.sendPdfButton.isEnabled = false

        val client = OkHttpClient.Builder()
            .connectTimeout(2, TimeUnit.MINUTES)
            .readTimeout(10, TimeUnit.MINUTES)
            .writeTimeout(2, TimeUnit.MINUTES)
            .build()

        val requestBuilder = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("fused_text", fusedText)
            .addFormDataPart("or_model", orModelId) // <<< modèle choisi

        val url = if (MainActivity.selectedType == 0) {
            requestBuilder
                .addFormDataPart("tva_rec", MainActivity.selectedTVA.toString())
                .addFormDataPart("datelibelle", MainActivity.selectedDateLibelle)
            "http://192.168.1.14:8000/api/type1/"
        } else {
            requestBuilder
                .addFormDataPart("rav", MainActivity.selectedRAV)
                .addFormDataPart("tva_rev", MainActivity.selectedTVARev.toString())
                .addFormDataPart("datelibelle", MainActivity.selectedDateLibelle)
            "http://192.168.1.14:8000/api/type2/"
        }

        val request = Request.Builder()
            .url(url)
            .post(requestBuilder.build())
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post {
                    binding.loadingProgressBar.visibility = View.GONE
                    binding.sendPdfButton.isEnabled = true
                    Toast.makeText(requireContext(), "Erreur : ${e.message}", Toast.LENGTH_LONG).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string()

                Handler(Looper.getMainLooper()).post {
                    binding.loadingProgressBar.visibility = View.GONE
                    binding.sendPdfButton.isEnabled = true

                    if (response.isSuccessful && !body.isNullOrBlank()) {
                        try {
                            // --- Compat "code2": le serveur renvoie un TABLEAU JSON direct `[...]`
                            // Fallback: si un jour il renvoie { "result": [...] }, on gère aussi.
                            val resultArray = try {
                                JSONArray(body) // format: [...]
                            } catch (_: Throwable) {
                                JSONObject(body).getJSONArray("result") // fallback
                            }

                            if (MainActivity.selectedType == 0) {
                                handleJsonResponseType1(resultArray.toString())
                            } else {
                                handleJsonResponseType2(resultArray.toString())
                            }

                            Toast.makeText(
                                requireContext(),
                                "Modèle utilisé : $orModelId",
                                Toast.LENGTH_SHORT
                            ).show()

                        } catch (e: Exception) {
                            Toast.makeText(
                                requireContext(),
                                "Erreur JSON : ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    } else {
                        Toast.makeText(
                            requireContext(),
                            "Erreur serveur : ${response.code}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        })
    }

    private fun handleJsonResponseType1(responseText: String) {
        val data = parseComptaJson(responseText)
        if (data.isEmpty()) {
            Toast.makeText(requireContext(), "Aucune écriture trouvée", Toast.LENGTH_LONG).show()
        } else {
            MainActivity.lastParsedData = data
            binding.resultRecyclerView.adapter = adapterType1
            adapterType1.updateData(data)
        }
    }

    private fun handleJsonResponseType2(responseText: String) {
        val data = parseFactureType2Json(responseText)
        if (data.isEmpty()) {
            Toast.makeText(requireContext(), "Aucune facture trouvée", Toast.LENGTH_LONG).show()
        } else {
            MainActivity.lastParsedDataType2 = data
            binding.resultRecyclerView.adapter = adapterType2
            adapterType2.updateData(data)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
