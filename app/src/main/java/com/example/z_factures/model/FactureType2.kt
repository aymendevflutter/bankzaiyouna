package com.example.z_factures.model
/**
 * Modèle de données représentant une ligne de facture de type 2 (ex. : bordereaux STEG).
 *
 * Cette classe est utilisée pour mapper automatiquement les lignes JSON retournées
 * par le serveur après traitement OCR + LLM des factures de type 2.
 * Elle sert de structure centrale pour l’affichage dans un `RecyclerView` (via `FactureType2Adapter`)
 * et pour d’éventuels traitements comptables ou exports.
 *
 * ✅ Champs :
 * - `reference` : référence comptable ou interne de la facture
 * - `date_facture` : date de la facture
 * - `consommation` : consommation enregistrée (kWh, m³, etc.)
 * - `montant_conso` : montant HT de la consommation
 * - `credit` : montant crédité
 * - `tva` : montant de la TVA
 * - `solde_final` : montant TTC (total à payer)
 * - `ref_type` : type de référence (utile pour distinction interne)
 * - `ref_num` : numéro de référence de la facture
 * - `agence_name` : nom de l’agence émettrice (nullable)
 * - `libelle` : libellé explicatif ou description de la facture
 *
 *  Cette classe est utilisée notamment par :
 * - `parseFactureType2Json(...)`
 * - `FactureType2Adapter(...)`
 * - `ResultatFragment` pour afficher les résultats
 */

data class FactureType2(
    val reference: String,
    val date_facture: String,
    val consommation: Double,
    val montant_conso: Double,
    val credit: Double,
    val tva: Double,
    val solde_final: Double,
    val ref_type: String,
    val ref_num: String,
    val agence_name: String?,
    val libelle: String
)


