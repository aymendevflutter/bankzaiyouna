package com.example.z_factures.model
/**
 * Fonction de parsing JSON → Liste d'écritures comptables (`EcritureComptable`).
 *
 * Cette fonction prend en entrée une chaîne JSON représentant un tableau d’écritures comptables
 * (retourné par le serveur après traitement OCR + LLM), et la transforme en une liste d’objets `EcritureComptable`.
 *
 *  Fonctionnalités :
 * - Parcourt un `JSONArray` et extrait pour chaque objet les champs suivants :
 *   - "Date" : date de l’écriture
 *   - "Compte" : numéro de compte comptable
 *   - "Description" : description courte
 *   - "libelle ecriture" : libellé détaillé
 *   - "Débit" : montant au débit
 *   - "Crédit" : montant au crédit
 * - Utilise `optString` et `optDouble` pour éviter les erreurs si une clé est absente.
 * - En cas d’erreur (mauvais format JSON), log l’erreur dans Logcat (`Log.e`).
 *
 *  Retour :
 * - Une `List<EcritureComptable>` prête à être utilisée dans un `RecyclerView` ou traitement local.
 *
 * Exemple d'entrée JSON attendue :
 * ```json
 * [
 *   {
 *     "Date": "2025-07-01",
 *     "Compte": "601000",
 *     "Description": "Achats matières",
 *     "libelle ecriture": "Achat papier",
 *     "Débit": 1200.5,
 *     "Crédit": 0.0
 *   }
 * ]
 * ```
 */

import com.example.z_factures.model.EcritureComptable
import org.json.JSONArray
import org.json.JSONObject
import android.util.Log



fun parseComptaJson(jsonText: String): List<EcritureComptable> {
    val list = mutableListOf<EcritureComptable>()

    try {
        val jsonArray = JSONArray(jsonText)

        for (i in 0 until jsonArray.length()) {
            val obj: JSONObject = jsonArray.getJSONObject(i)
            val ecriture = EcritureComptable(
                date = obj.optString("Date", ""),
                compte = obj.optString("Compte", ""),
                description = obj.optString("Description", ""),
                libelle = obj.optString("libelle ecriture", ""),
                debit = obj.optDouble("Débit", 0.0),
                credit = obj.optDouble("Crédit", 0.0)
            )
            list.add(ecriture)
        }

    } catch (e: Exception) {
        Log.e("PARSE_JSON", "Erreur lors du parsing du JSON : ${e.message}")
    }

    return list
}
