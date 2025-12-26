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
    private lateinit var tilExerciseType: TextInputLayout
    private lateinit var tilDuration: TextInputLayout

    private lateinit var etName: EditText
    private lateinit var etSets: EditText
    private lateinit var etReps: EditText
    private lateinit var etRest: EditText
    private lateinit var etImageUrl: EditText
    private lateinit var etDuration: EditText
    private lateinit var actvDay: AutoCompleteTextView
    private lateinit var actvExerciseType: AutoCompleteTextView

    private lateinit var ivPreview: ImageView
    private lateinit var btnCancel: MaterialButton
    private lateinit var btnSave: MaterialButton
    private lateinit var llRepsFields: ViewGroup

    private var selectedExerciseType = "REPS" // Por defecto REPS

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
        tilExerciseType = view.findViewById(R.id.tilExerciseType)
        tilDuration = view.findViewById(R.id.tilDuration)

        etName = view.findViewById(R.id.etName)
        etSets = view.findViewById(R.id.etSets)
        etReps = view.findViewById(R.id.etReps)
        etRest = view.findViewById(R.id.etRest)
        etImageUrl = view.findViewById(R.id.etImageUrl)
        etDuration = view.findViewById(R.id.etDuration)
        actvDay = view.findViewById(R.id.actvDay)
        actvExerciseType = view.findViewById(R.id.actvExerciseType)

        ivPreview = view.findViewById(R.id.ivPreview)
        btnCancel = view.findViewById(R.id.btnCancel)
        btnSave = view.findViewById(R.id.btnSave)
        llRepsFields = view.findViewById(R.id.llRepsFields)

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

        // Configurar tipo de ejercicio
        val exerciseTypes = arrayOf(
            getString(R.string.exercise_type_reps),
            getString(R.string.exercise_type_time)
        )
        val typeAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, exerciseTypes)
        actvExerciseType.setAdapter(typeAdapter)
        actvExerciseType.setText(exerciseTypes[0], false) // Por defecto "Sets and Reps"

        actvExerciseType.setOnItemClickListener { _, _, position, _ ->
            selectedExerciseType = if (position == 0) "REPS" else "TIME"
            updateFieldsVisibility()
        }

        btnCancel.setOnClickListener { dismiss() }

        btnSave.setOnClickListener {
            if (validate()) {
                val dayLabel = actvDay.text.toString().trim()
                val dayCode = I18nMaps.dayCodeFromLabel(requireContext(), dayLabel)

                val bundle = bundleOf(
                    "name" to etName.text.toString().trim(),
                    "exerciseType" to selectedExerciseType,
                    "photoUri" to etImageUrl.text.toString().trim(),
                    "dayCode" to dayCode
                )

                if (selectedExerciseType == "REPS") {
                    bundle.putInt("sets", etSets.text.toString().trim().toInt())
                    bundle.putInt("repsPerSet", etReps.text.toString().trim().toInt())
                    bundle.putInt("restSeconds", etRest.text.toString().trim().toInt())
                    bundle.putInt("durationMinutes", 0)
                } else {
                    bundle.putInt("sets", 0)
                    bundle.putInt("repsPerSet", 0)
                    bundle.putInt("restSeconds", 0)
                    bundle.putInt("durationMinutes", etDuration.text.toString().trim().toInt())
                }

                setFragmentResult(REQUEST_KEY, bundle)
                dismiss()
            }
        }
    }

    private fun updateFieldsVisibility() {
        if (selectedExerciseType == "TIME") {
            llRepsFields.visibility = View.GONE
            tilDuration.visibility = View.VISIBLE
        } else {
            llRepsFields.visibility = View.VISIBLE
            tilDuration.visibility = View.GONE
        }
    }

    private fun validate(): Boolean {
        val name = etName.text.toString().trim()
        val day = actvDay.text.toString().trim()

        tilName.error = if (name.isEmpty()) getString(R.string.add_exercise_error_name) else null
        tilDay.error = if (day.isEmpty()) getString(R.string.add_exercise_error_day) else null

        var isValid = name.isNotEmpty() && day.isNotEmpty()

        if (selectedExerciseType == "REPS") {
            val sets = etSets.text.toString().trim().toIntOrNull()
            val reps = etReps.text.toString().trim().toIntOrNull()
            val rest = etRest.text.toString().trim().toIntOrNull()

            tilSets.error = if (sets == null || sets <= 0) getString(R.string.add_exercise_error_sets) else null
            tilReps.error = if (reps == null || reps <= 0) getString(R.string.add_exercise_error_reps) else null
            tilRest.error = if (rest == null || rest < 0) getString(R.string.add_exercise_error_rest) else null

            isValid = isValid && sets != null && sets > 0 &&
                    reps != null && reps > 0 &&
                    rest != null && rest >= 0
        } else {
            val duration = etDuration.text.toString().trim().toIntOrNull()
            tilDuration.error = if (duration == null || duration <= 0) getString(R.string.add_exercise_error_duration) else null
            isValid = isValid && duration != null && duration > 0
        }

        return isValid
    }
}