package com.example.z_factures.ui.Resultat

/**
 * Adapter pour afficher une liste de factures de type 2 (ex. : bordereaux STEG) dans un RecyclerView.
 *
 * Utilisé dans le `ResultatFragment`, cet adapter permet de représenter chaque ligne de facture
 * issue de l’analyse OCR + LLM sous forme de tableau, avec les champs suivants :
 * - Référence de facture
 * - Date de facture
 * - Nom de l'agence
 * - Consommation (kWh, m³, etc.)
 * - Montant HT
 * - TVA
 * - Montant TTC
 * - Libellé (description du poste de consommation ou remarque)
 *
 * Fonctionnalités principales :
 * - L’adapter utilise une classe de données `FactureType2`.
 * - Les montants numériques (HT, TVA, TTC, consommation) sont formatés avec 3 chiffres après la virgule.
 * - La méthode `updateData()` permet de mettre à jour dynamiquement les données affichées.
 * - Chaque ligne est définie dans le layout XML `item_facture_type2.xml`.
 *
 *  Bonnes pratiques :
 * - L'utilisation de `monospace` dans les TextViews du XML est recommandée pour un meilleur alignement.
 * - Prévoir un affichage alternatif (ex. : "N/A") si certains champs sont null (ex : nom d'agence).
 *
 * Exemple d’utilisation :
 * ```
 * val adapter = FactureType2Adapter(listOf())
 * recyclerView.adapter = adapter
 * adapter.updateData(facturesType2)
 * ```
 */



import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.z_factures.R
import com.example.z_factures.model.FactureType2

class FactureType2Adapter(private var data: List<FactureType2>) :
    RecyclerView.Adapter<FactureType2Adapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val textRef: TextView = itemView.findViewById(R.id.textRef)
        val textDate: TextView = itemView.findViewById(R.id.textDate)
        val textAgence: TextView = itemView.findViewById(R.id.textAgence)
        val textConso: TextView = itemView.findViewById(R.id.textConso)
        val textHT: TextView = itemView.findViewById(R.id.textHT)
        val textTVA: TextView = itemView.findViewById(R.id.textTVA)
        val textTTC: TextView = itemView.findViewById(R.id.textTTC)
        val textLibelle: TextView = itemView.findViewById(R.id.textLibelle)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_facture_type2, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = data[position]
        holder.textRef.text = item.ref_num
        holder.textDate.text = item.date_facture
        holder.textAgence.text = item.agence_name ?: "N/A"
        holder.textConso.text = "%.3f".format(item.consommation)
        holder.textHT.text = "%.3f".format(item.montant_conso)
        holder.textTVA.text = "%.3f".format(item.tva)
        holder.textTTC.text = "%.3f".format(item.solde_final)
        holder.textLibelle.text = item.libelle
    }

    override fun getItemCount(): Int = data.size

    fun updateData(newData: List<FactureType2>) {
        data = newData
        notifyDataSetChanged()
    }
}
