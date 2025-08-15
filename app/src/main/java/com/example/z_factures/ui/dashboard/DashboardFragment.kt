package com.example.z_factures.ui.dashboard

import com.example.z_factures.databinding.FragmentDashboardBinding
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import okhttp3.OkHttpClient
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.Response
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import com.example.z_factures.MainActivity
import android.widget.RadioButton
import android.widget.TextView
import androidx.core.view.GravityCompat
import android.widget.RadioGroup
import androidx.core.os.bundleOf
import androidx.navigation.fragment.findNavController




import com.example.z_factures.R


class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    // Modèle LLM choisi (persisté dans MainActivity) -> défaut = "claude"
    private var selectedLlmModel: String = MainActivity.selectedLLM ?: "claude"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)

        // === Icône de la toolbar -> ouvre le drawer ===
        binding.toolbar.setNavigationOnClickListener {
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }

        // === Pré-sélection des radios + label du modèle ===
        val radioClaude: RadioButton = binding.radioClaude
        val radioQwen: RadioButton = binding.radioQwen
        val currentModelLabel: TextView = binding.currentModelLabel

        if (selectedLlmModel.equals("qwen", ignoreCase = true)) {
            radioQwen.isChecked = true
            currentModelLabel.text = "Modèle actuel : Qwen"
        } else {
            radioClaude.isChecked = true
            currentModelLabel.text = "Modèle actuel : Claude"
        }

        val llmRadioGroup: RadioGroup = binding.llmRadioGroup
        llmRadioGroup.setOnCheckedChangeListener { _, checkedId ->
            selectedLlmModel = if (checkedId == binding.radioQwen.id) "qwen" else "claude"
            MainActivity.selectedLLM = selectedLlmModel
            currentModelLabel.text =
                "Modèle actuel : ${if (selectedLlmModel == "qwen") "Qwen" else "Claude"}"
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            Toast.makeText(
                requireContext(),
                "Modèle: ${selectedLlmModel.uppercase()}",
                Toast.LENGTH_SHORT
            ).show()
        }

        // === Action du drawer : "Correction du texte fusionné" -> ouvre la page éditeur ===
        binding.drawerBtnCorrection.setOnClickListener {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            val current = MainActivity.lastFusedText.orEmpty()
            val args = bundleOf("initialText" to current)
            findNavController().navigate(R.id.fusedEditorFragment, args)
        }

        // === Bouton : envoyer le fichier (PDF ou Image) pour OCR + fusion côté serveur ===
        binding.btnSendPdf.setOnClickListener {
            // On prend ce qui est dispo : PDF prioritaire sinon Image
            val fileToSend: File? = MainActivity.latestPdfFile ?: MainActivity.latestImageFile
            if (fileToSend != null) {
                envoyerFichierVersServeur(fileToSend, selectedLlmModel)
            } else {
                Toast.makeText(
                    requireContext(),
                    "Aucun fichier sélectionné (PDF ou image).",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // --- Premier affichage ---
        refreshFromCache()

        return binding.root
    }

    override fun onResume() {
        super.onResume()
        refreshFromCache()
    }

    // --------------------------------------------------------------------------------------------
    // UI helpers
    // --------------------------------------------------------------------------------------------
    private fun refreshFromCache() {
        MainActivity.lastOcrDocling?.let {
            if (it.isNotBlank()) {
                binding.txtOcrDocling.text =
                    "===  OCR DocLing ===\n$it\n\n-------------------------"
            }
        }
        MainActivity.lastOcrDoctr?.let {
            if (it.isNotBlank()) {
                binding.txtOcrDoctr.text =
                    "===  OCR Doctr ===\n$it\n\n-------------------------"
            }
        }
        MainActivity.lastFusedText?.let {
            if (it.isNotBlank()) {
                binding.txtFusedText.text = "=== Texte Fusionné ===\n$it"
            }
        }
    }

    // --------------------------------------------------------------------------------------------
    // Réseau : envoi générique PDF **ou** Image (PNG/JPG)
    // --------------------------------------------------------------------------------------------
    private fun envoyerFichierVersServeur(file: File, llmModel: String) {
        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.MINUTES)
            .writeTimeout(10, TimeUnit.MINUTES)
            .callTimeout(10, TimeUnit.MINUTES)
            .build()

        // Détection du Content-Type en fonction de l’extension
        val ext = file.extension.lowercase()
        val mediaType = when (ext) {
            "pdf" -> "application/pdf".toMediaType()
            "png" -> "image/png".toMediaType()
            "jpg", "jpeg" -> "image/jpeg".toMediaType()
            else -> "application/octet-stream".toMediaType() // fallback
        }

        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "file",
                file.name,
                file.asRequestBody(mediaType)
            )
            // Envoie "claude" ou "qwen" (ton backend mappe vers l’ID si besoin)
            .addFormDataPart("llm_model", llmModel)
            .build()

        val request = Request.Builder()
            .url("http://192.168.1.14:8000/api/process_pdf/") // même endpoint : doit accepter pdf OU image
            .post(requestBody)
            .build()

        requireActivity().runOnUiThread {
            binding.btnSendPdf.isEnabled = false
            binding.loadingProgress.visibility = View.VISIBLE
        }

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                requireActivity().runOnUiThread {
                    binding.loadingProgress.visibility = View.GONE
                    binding.btnSendPdf.isEnabled = true
                    Toast.makeText(
                        requireContext(),
                        "Erreur réseau : ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string()

                requireActivity().runOnUiThread {
                    binding.loadingProgress.visibility = View.GONE
                    binding.btnSendPdf.isEnabled = true

                    if (!response.isSuccessful || body.isNullOrEmpty()) {
                        Toast.makeText(
                            requireContext(),
                            "Erreur serveur : ${response.code}",
                            Toast.LENGTH_LONG
                        ).show()
                        return@runOnUiThread
                    }

                    try {
                        val json = JSONObject(body)
                        val ocrDocling = json.optString("ocr_docling", "")
                        val ocrDoctr = json.optString("ocr_doctr", "")
                        val fusedText = json.optString("fused_text", "")

                        // Sauvegarde globale
                        MainActivity.lastOcrDocling = ocrDocling
                        MainActivity.lastOcrDoctr = ocrDoctr
                        MainActivity.lastFusedText = fusedText

                        // Affichage
                        binding.txtOcrDocling.text =
                            "===  OCR DocLing ===\n$ocrDocling\n\n-------------------------"
                        binding.txtOcrDoctr.text =
                            "===  OCR Doctr ===\n$ocrDoctr\n\n-------------------------"
                        binding.txtFusedText.text =
                            "=== Texte Fusionné ===\n$fusedText"

                        Toast.makeText(
                            requireContext(),
                            "Extraction (${llmModel.uppercase()}) terminée",
                            Toast.LENGTH_SHORT
                        ).show()
                    } catch (e: Exception) {
                        Toast.makeText(
                            requireContext(),
                            "Erreur parsing JSON : ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}