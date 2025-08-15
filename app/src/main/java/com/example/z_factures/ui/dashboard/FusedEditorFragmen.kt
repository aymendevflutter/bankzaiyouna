package com.example.z_factures.ui.dashboard



import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import com.example.z_factures.MainActivity
import com.example.z_factures.R
import com.example.z_factures.databinding.FragmentFusedEditorBinding
import com.google.android.material.appbar.MaterialToolbar

class FusedEditorFragment : Fragment() {

    private var _binding: FragmentFusedEditorBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFusedEditorBinding.inflate(inflater, container, false)

        // Pré-remplissage
        val initial = arguments?.getString(ARG_FUSED) ?: MainActivity.lastFusedText.orEmpty()
        binding.editFusedFull.setText(initial)
        configureScroll()

        // Barre (fermer / enregistrer)
        setupToolbar(binding.editorToolbar)

        // Focus + clavier
        binding.editFusedFull.requestFocus()
        binding.editFusedFull.setSelection(binding.editFusedFull.text?.length ?: 0)
        showKeyboard(binding.editFusedFull)

        return binding.root
    }

    private fun setupToolbar(toolbar: MaterialToolbar) {
        // Fermer sans enregistrer
        toolbar.setNavigationOnClickListener {
            hideKeyboard(binding.editFusedFull)
            parentFragmentManager.popBackStack()
        }
        // Enregistrer puis revenir
        toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_save) {
                val edited = binding.editFusedFull.text?.toString()?.trim().orEmpty()
                if (!minimalSanityCheck(edited)) {
                    Toast.makeText(requireContext(), "Texte trop court ou non valide", Toast.LENGTH_LONG).show()
                    return@setOnMenuItemClickListener true
                }
                MainActivity.lastFusedText = edited
                hideKeyboard(binding.editFusedFull)
                Toast.makeText(requireContext(), "Modifications enregistrées", Toast.LENGTH_SHORT).show()
                parentFragmentManager.popBackStack() // retour au Dashboard
                true
            } else false
        }
    }

    private fun configureScroll() {
        binding.editFusedFull.apply {
            setHorizontallyScrolling(true)            // pas de retour auto à la ligne
            isHorizontalScrollBarEnabled = true
            isVerticalScrollBarEnabled = true
            overScrollMode = View.OVER_SCROLL_ALWAYS
            setOnTouchListener { v, _ ->
                v.parent?.requestDisallowInterceptTouchEvent(true)
                false
            }
        }
    }

    private fun minimalSanityCheck(text: String): Boolean {
        if (text.length < 20) return false
        val onlyNoise = Regex("""^(?:[\s\-\|\#\=]|<!--.*?-->)+$""", RegexOption.DOT_MATCHES_ALL)
        return !onlyNoise.matches(text)
    }

    private fun showKeyboard(view: View) {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        view.post { imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT) }
    }

    private fun hideKeyboard(view: View) {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(view.windowToken, 0)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_FUSED = "arg_fused"
        fun newInstance(initial: String?) =
            FusedEditorFragment().apply { arguments = bundleOf(ARG_FUSED to initial) }
    }
}
