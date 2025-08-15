package com.example.z_factures.ui.home



import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.example.z_factures.MainActivity
import com.example.z_factures.R
import com.example.z_factures.databinding.FragmentImporterBinding
import java.io.File
import java.io.FileOutputStream

class ImporterFragment : Fragment() {

    private var _binding: FragmentImporterBinding? = null
    private val binding get() = _binding!!
    private val previewContainer get() = binding.previewContainer

    private lateinit var photoUri: Uri
    private var selectedPdfFile: File? = null

    // ---------- Permissions & launchers ----------
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) openCamera()
        else Toast.makeText(requireContext(), "Permission caméra refusée", Toast.LENGTH_SHORT).show()
    }

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) showImagePreview(photoUri)
        else Toast.makeText(requireContext(), "Capture annulée", Toast.LENGTH_SHORT).show()
    }

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { showImagePreview(it) }
        }
    }

    private val pdfLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                copyPdfToLocalCache(uri)
                renderPdfPages(uri)
            }
        }
    }

    // ---------- Lifecycle ----------
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentImporterBinding.inflate(inflater, container, false)

        // Par défaut : masquer Importer tant que les paramètres ne sont pas validés
        binding.importButton.visibility = View.GONE

        // Ouvre le panneau Paramètres
        binding.chooseTypeButton.setOnClickListener {
            showParamsBottomSheet()
        }

        // Ouvre le sélecteur (Caméra / Galerie / PDF)
        binding.importButton.setOnClickListener {
            showBottomSheetOptions()
        }

        // Si un PDF a déjà été choisi, réafficher l’aperçu
        MainActivity.latestPdfFile?.let { file ->
            renderPdfPages(file.toUri())
        }

        // Ouvrir automatiquement le panneau si aucun paramètre encore saisi
        val noParams =
            (MainActivity.selectedType !in 0..1) ||
                    (MainActivity.selectedType == 0 && MainActivity.selectedTVA == 0.0 && MainActivity.selectedDateLibelle.isBlank()) ||
                    (MainActivity.selectedType == 1 && MainActivity.selectedRAV.isBlank() && MainActivity.selectedDateLibelle.isBlank())

        if (noParams) {
            binding.root.post { showParamsBottomSheet() }
        } else {
            binding.importButton.visibility = View.VISIBLE
        }

        return binding.root
    }

    // Si on vient d’un autre écran en demandant d’ouvrir le picker directement
    override fun onResume() {
        super.onResume()
        if (MainActivity.openPickerAfterNavigate) {
            MainActivity.openPickerAfterNavigate = false
            binding.importButton.visibility = View.VISIBLE
            showBottomSheetOptions()
        }
    }

    // ---------- Panneau des paramètres ----------
    private fun showParamsBottomSheet() {
        val dialog = BottomSheetDialog(requireContext())
        val view = layoutInflater.inflate(R.layout.bottom_sheet_params, null)

        val spinnerType = view.findViewById<Spinner>(R.id.spinnerTypeFacture)
        val editTVARec = view.findViewById<EditText>(R.id.editTextTVARec)
        val editRAV = view.findViewById<EditText>(R.id.editTextRAV)
        val spinnerDateType1 = view.findViewById<Spinner>(R.id.spinnerDateLibelleParam)
        val spinnerDateType2 = view.findViewById<Spinner>(R.id.spinnerDateLibelleParamType2)
        val blockType1 = view.findViewById<View>(R.id.blockType1)
        val blockType2 = view.findViewById<View>(R.id.blockType2)
        val btnOk = view.findViewById<Button>(R.id.btnOkParams)

        // Type facture
        val typeOptions = listOf("Type 1", "Type 2")
        spinnerType.adapter = ArrayAdapter(requireContext(),
            android.R.layout.simple_spinner_dropdown_item, typeOptions)
        spinnerType.setSelection(MainActivity.selectedType.coerceIn(0, 1))

        // Mois (Date Libellé)
        val moisOptions = listOf(
            "Jan 2025","Fév 2025","Mars 2025","Avril 2025","Mai 2025","Juin 2025",
            "Juil 2025","Août 2025","Sept 2025","Oct 2025","Nov 2025","Déc 2025"
        )
        val moisAdapter = ArrayAdapter(requireContext(),
            android.R.layout.simple_spinner_dropdown_item, moisOptions)
        spinnerDateType1.adapter = moisAdapter
        spinnerDateType2.adapter = moisAdapter

        // Restaure la date si connue
        MainActivity.selectedDateLibelle.takeIf { it.isNotBlank() }?.let { saved ->
            val idx = moisOptions.indexOf(saved)
            if (idx >= 0) {
                spinnerDateType1.setSelection(idx)
                spinnerDateType2.setSelection(idx)
            }
        }

        // Préremplissage
        editTVARec.setText(
            if (MainActivity.selectedType == 0 && MainActivity.selectedTVA != 0.0)
                MainActivity.selectedTVA.toString() else ""
        )
        editRAV.setText(if (MainActivity.selectedType == 1) MainActivity.selectedRAV else "")

        fun toggleFields(pos: Int) {
            if (pos == 0) { blockType1.visibility = View.VISIBLE; blockType2.visibility = View.GONE }
            else { blockType1.visibility = View.GONE; blockType2.visibility = View.VISIBLE }
        }
        toggleFields(spinnerType.selectedItemPosition)
        spinnerType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, v: View?, position: Int, id: Long) =
                toggleFields(position)
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        btnOk.setOnClickListener {
            val selectedType = spinnerType.selectedItemPosition
            if (selectedType == 0) {
                val tva = editTVARec.text.toString().trim()
                if (tva.isBlank()) {
                    Toast.makeText(requireContext(), "Veuillez saisir la TVA récupérable", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                MainActivity.selectedType = 0
                MainActivity.selectedTVA = tva.toDoubleOrNull() ?: 0.0
                MainActivity.selectedRAV = ""
                MainActivity.selectedDateLibelle = spinnerDateType1.selectedItem?.toString() ?: ""
            } else {
                val rav = editRAV.text.toString().trim()
                if (rav.isBlank()) {
                    Toast.makeText(requireContext(), "Veuillez saisir le RAV", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                MainActivity.selectedType = 1
                MainActivity.selectedRAV = rav
                MainActivity.selectedTVA = 0.0
                MainActivity.selectedDateLibelle = spinnerDateType2.selectedItem?.toString() ?: ""
            }

            // paramètres ok → montrer Importer
            binding.importButton.visibility = View.VISIBLE
            dialog.dismiss()
            Toast.makeText(requireContext(), "Paramètres enregistrés", Toast.LENGTH_SHORT).show()
        }

        dialog.setContentView(view)
        dialog.show()
    }

    // ---------- BottomSheet Import (caméra/galerie/pdf) ----------
    private fun showBottomSheetOptions() {
        val dialog = BottomSheetDialog(requireContext())
        val view = layoutInflater.inflate(R.layout.bottom_sheet_options, null)

        view.findViewById<View>(R.id.option_camera).setOnClickListener {
            permissionLauncher.launch(android.Manifest.permission.CAMERA)
            dialog.dismiss()
        }
        view.findViewById<View>(R.id.option_gallery).setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            galleryLauncher.launch(intent)
            dialog.dismiss()
        }
        view.findViewById<View>(R.id.option_pdf).setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "application/pdf" }
            pdfLauncher.launch(Intent.createChooser(intent, "Choisir un PDF"))
            dialog.dismiss()
        }

        dialog.setContentView(view)
        dialog.show()
    }

    // ---------- Caméra ----------
    private fun openCamera() {
        val photoFile = File.createTempFile("photo_", ".jpg", requireContext().cacheDir)
        photoUri = FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.provider",
            photoFile
        )
        cameraLauncher.launch(photoUri)
    }

    // ---------- Rendu / Prévisualisation ----------
    private fun renderPdfPages(uri: Uri) {
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        try {
            pfd = requireContext().contentResolver.openFileDescriptor(uri, "r") ?: return
            renderer = PdfRenderer(pfd)

            previewContainer.removeAllViews()

            for (i in 0 until renderer.pageCount) {
                val page = renderer.openPage(i)
                val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()

                val imageView = ImageView(requireContext()).apply {
                    setImageBitmap(bitmap)
                    adjustViewBounds = true
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
                previewContainer.addView(imageView)
            }
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Erreur PDF : ${e.message}", Toast.LENGTH_SHORT).show()
        } finally {
            renderer?.close()
            pfd?.close()
        }
    }

    private fun saveImageToLocalCache(uri: Uri): File? {
        return try {
            val inputStream = requireContext().contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            val file = File(requireContext().cacheDir, "image_facture.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }

            MainActivity.latestImageFile = file
            Toast.makeText(requireContext(), "Image enregistrée : ${file.name}", Toast.LENGTH_SHORT).show()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(requireContext(), "Erreur sauvegarde image", Toast.LENGTH_SHORT).show()
            null
        }
    }

    private fun copyPdfToLocalCache(uri: Uri): File? {
        return try {
            val inputStream = requireContext().contentResolver.openInputStream(uri)
            val file = File(requireContext().cacheDir, "copied_document.pdf")
            FileOutputStream(file).use { out ->
                inputStream?.copyTo(out)
            }
            selectedPdfFile = file
            MainActivity.latestPdfFile = file
            Toast.makeText(requireContext(), "PDF enregistré : ${file.name}", Toast.LENGTH_SHORT).show()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(requireContext(), "Erreur copie PDF", Toast.LENGTH_SHORT).show()
            null
        }
    }

    // ---------- Aperçu image ----------
    private fun showImagePreview(image: Bitmap) {
        val imageView = ImageView(requireContext()).apply {
            setImageBitmap(image)
            adjustViewBounds = true
        }
        previewContainer.removeAllViews()
        previewContainer.addView(imageView)
    }

    private fun showImagePreview(uri: Uri) {
        val imageFile = saveImageToLocalCache(uri)
        val imageView = ImageView(requireContext()).apply {
            setImageURI(uri)
            adjustViewBounds = true
        }
        previewContainer.removeAllViews()
        previewContainer.addView(imageView)
        if (imageFile != null) {
            // Optionnel: log/Toast
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
