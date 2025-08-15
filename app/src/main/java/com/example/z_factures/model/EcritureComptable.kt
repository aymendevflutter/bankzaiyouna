package com.example.z_factures.model
/**
 * Modèle de données représentant une écriture comptable extraite d'une facture (Type 1).
 *
 * Cette classe sert de structure de base pour représenter chaque ligne d’un schéma comptable,
 * générée après l’analyse OCR + LLM d’une facture de type 1. Les objets de cette classe sont
 * affichés dans un tableau via `SchemaComptableAdapter` dans le `ResultatFragment`.
 *
 *  Champs :
 * - `date` : date de l’opération comptable
 * - `compte` : numéro du compte comptable (ex : 601000)
 * - `description` : description de l'opération (ex : "Achat matières")
 * - `libelle` : libellé de l'écriture (détail complémentaire)
 * - `debit` : montant débité
 * - `credit` : montant crédité
 *
 *  Cette classe est utilisée notamment par :
 * - `parseComptaJson(...)` pour convertir les résultats JSON du serveur
 * - `SchemaComptableAdapter(...)` pour l'affichage sous forme de tableau
 * - `ResultatFragment` pour gérer les données du type 1
 */


data class EcritureComptable(
    val date: String,
    val compte: String,
    val description: String,
    val libelle: String,
    val debit: Double,
    val credit: Double
)
