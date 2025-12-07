package com.example.machapp.workout

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.AutoCompleteTextView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import androidx.core.os.bundleOf
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.setFragmentResult
import coil.load
import com.example.machapp.R
import com.example.machapp.i18n.I18nMaps
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputLayout

class AddExerciseDialogFragment : BottomSheetDialogFragment() {

    companion object {
        const val REQUEST_KEY = "add_exercise_request"
    }

    private lateinit var tilName: TextInputLayout
    private lateinit var tilSets: TextInputLayout
    private lateinit var tilReps: TextInputLayout
    private lateinit var tilRest: TextInputLayout
    private lateinit var tilImageUrl: TextInputLayout
    private lateinit var tilDay: TextInputLayout

    private lateinit var etName: EditText
    private lateinit var etSets: EditText
    private lateinit var etReps: EditText
    private lateinit var etRest: EditText
    private lateinit var etImageUrl: EditText
    private lateinit var actvDay: AutoCompleteTextView

    private lateinit var ivPreview: ImageView
    private lateinit var btnCancel: MaterialButton
    private lateinit var btnSave: MaterialButton

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog

        dialog.setOnShowListener {
            val bottomSheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            bottomSheet?.let { sheet ->
                val behavior = BottomSheetBehavior.from(sheet)
                behavior.state = BottomSheetBehavior.STATE_EXPANDED
                behavior.skipCollapsed = true
            }
        }

        // Esto hace que el diálogo suba cuando sale el teclado
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        return dialog
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.dialog_add_exercise, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        tilName = view.findViewById(R.id.tilName)
        tilSets = view.findViewById(R.id.tilSets)
        tilReps = view.findViewById(R.id.tilReps)
        tilRest = view.findViewById(R.id.tilRest)
        tilImageUrl = view.findViewById(R.id.tilImageUrl)
        tilDay = view.findViewById(R.id.tilDay)

        etName = view.findViewById(R.id.etName)
        etSets = view.findViewById(R.id.etSets)
        etReps = view.findViewById(R.id.etReps)
        etRest = view.findViewById(R.id.etRest)
        etImageUrl = view.findViewById(R.id.etImageUrl)
        actvDay = view.findViewById(R.id.actvDay)

        ivPreview = view.findViewById(R.id.ivPreview)
        btnCancel = view.findViewById(R.id.btnCancel)
        btnSave = view.findViewById(R.id.btnSave)

        etImageUrl.addTextChangedListener { text ->
            val url = text?.toString()?.trim().orEmpty()
            // Coil cargará la imagen. Si falla, el XML ya tiene un background gris por defecto
            if (url.isNotEmpty()) ivPreview.load(url){
                crossfade(true)
            } else ivPreview.setImageDrawable(null)
        }

        val dayLabels = resources.getStringArray(R.array.day_labels)
        val dayAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, dayLabels)
        actvDay.setAdapter(dayAdapter)

        btnCancel.setOnClickListener { dismiss() }

        btnSave.setOnClickListener {
            if (validate()) {
                val sets = etSets.text.toString().trim().toInt()
                val reps = etReps.text.toString().trim().toInt()
                val rest = etRest.text.toString().trim().toInt()
                val dayLabel = actvDay.text.toString().trim()
                val dayCode = I18nMaps.dayCodeFromLabel(requireContext(), dayLabel)
                setFragmentResult(
                    REQUEST_KEY,
                    bundleOf(
                        "name" to etName.text.toString().trim(),
                        "sets" to sets,
                        "repsPerSet" to reps,
                        "restSeconds" to rest,
                        "photoUri" to etImageUrl.text.toString().trim(),
                        "dayCode" to dayCode
                    )
                )
                dismiss()
            }
        }
    }

    private fun validate(): Boolean {
        val name = etName.text.toString().trim()
        val sets = etSets.text.toString().trim().toIntOrNull()
        val reps = etReps.text.toString().trim().toIntOrNull()
        val rest = etRest.text.toString().trim().toIntOrNull()
        val day = actvDay.text.toString().trim()

        tilName.error = if (name.isEmpty()) getString(R.string.add_exercise_error_name) else null
        tilSets.error = if (sets == null || sets <= 0) getString(R.string.add_exercise_error_sets) else null
        tilReps.error = if (reps == null || reps <= 0) getString(R.string.add_exercise_error_reps) else null
        tilRest.error = if (rest == null || rest < 0) getString(R.string.add_exercise_error_rest) else null
        tilDay.error = if (day.isEmpty()) getString(R.string.add_exercise_error_day) else null

        return name.isNotEmpty() && sets != null && sets > 0 &&
                reps != null && reps > 0 &&
                rest != null && rest >= 0 &&
                day.isNotEmpty()
    }
}