package com.example.z_factures.model

/**
 * Fonction de parsing JSON → Liste de factures Type 2 (`FactureType2`).
 *
 * Cette fonction utilise la bibliothèque Gson pour transformer une chaîne JSON
 * représentant un tableau de factures (Type 2, ex. STEG) en une liste d’objets Kotlin `FactureType2`.
 *
 *  Fonctionnalités :
 * - Utilise `Gson().fromJson(...)` avec `TypeToken` pour parser dynamiquement une `List<FactureType2>`.
 * - Nécessite que la classe `FactureType2` corresponde exactement à la structure du JSON reçu.
 * - Retourne directement une liste exploitable dans un `RecyclerView`, une base de données locale, etc.
 *
 * Exemple d’entrée JSON attendue :
 * ```json
 * [
 *   {
 *     "ref_num": "123456",
 *     "date_facture": "2025-08-01",
 *     "agence_name": "STEG Tunis",
 *     "consommation": 345.678,
 *     "montant_conso": 123.45,
 *     "tva": 24.69,
 *     "solde_final": 148.14,
 *     "libelle": "Facture juillet 2025"
 *   }
 * ]
 * ```
 *
 * @param jsonString Chaîne JSON représentant une liste de factures
 * @return Liste d’objets `FactureType2` parsés à partir du JSON
 */


import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

fun parseFactureType2Json(jsonString: String): List<FactureType2> {
    val gson = Gson()
    val listType = object : TypeToken<List<FactureType2>>() {}.type
    return gson.fromJson(jsonString, listType)
}
