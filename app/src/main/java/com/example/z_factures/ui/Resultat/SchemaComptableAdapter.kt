package com.example.z_factures.ui.Resultat
/**
 * Adapter pour afficher un tableau d'écritures comptables dans un RecyclerView.
 *
 * Ce composant est utilisé dans le `ResultatFragment` pour représenter, sous forme de lignes,
 * les résultats comptables extraits automatiquement depuis une facture de type 1.
 *
 * Fonctionnalités principales :
 * - Utilise une classe de données `EcritureComptable` (modèle) contenant : date, compte, description, libellé, débit et crédit.
 * - Formate les valeurs numériques (débit/crédit) avec 3 chiffres après la virgule et les aligne pour un rendu lisible.
 * - Met à jour dynamiquement les données via `updateData()`.
 * - Repose sur un layout XML `item_ecriture.xml` représentant une ligne de tableau (vue individuelle d’une écriture).
 *
 *
 * Exemple d’utilisation :
 * ```
 * val adapter = SchemaComptableAdapter(listOf())
 * recyclerView.adapter = adapter
 * adapter.updateData(nouvellesEcritures)
 * ```
 */



import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.z_factures.R
import com.example.z_factures.model.EcritureComptable

class SchemaComptableAdapter(private var data: List<EcritureComptable>) :
    RecyclerView.Adapter<SchemaComptableAdapter.ViewHolder>() {

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val dateText: TextView = itemView.findViewById(R.id.cell_date)
        val compteText: TextView = itemView.findViewById(R.id.cell_compte)
        val descriptionText: TextView = itemView.findViewById(R.id.cell_description)
        val libelleText: TextView = itemView.findViewById(R.id.cell_libelle)
        val debitText: TextView = itemView.findViewById(R.id.cell_debit)
        val creditText: TextView = itemView.findViewById(R.id.cell_credit)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_ecriture, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = data.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val ecriture = data[position]

        //  Remplissage avec gestion de largeur équivalente (type monospace recommandé dans XML)
        holder.dateText.text = ecriture.date
        holder.compteText.text = ecriture.compte
        holder.descriptionText.text = ecriture.description
        holder.libelleText.text = ecriture.libelle

        // Format numérique avec 3 chiffres après la virgule et alignement
        holder.debitText.text = String.format("%10.3f", ecriture.debit)
        holder.creditText.text = String.format("%10.3f", ecriture.credit)
    }

        fun updateData(newData: List<EcritureComptable>) {
        data = newData
        notifyDataSetChanged()
    }
}
