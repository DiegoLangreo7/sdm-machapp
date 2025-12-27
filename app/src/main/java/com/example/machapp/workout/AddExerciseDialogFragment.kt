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
import android.widget.LinearLayout // <--- IMPORTANTE: Importar LinearLayout
import android.widget.TextView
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
import com.google.android.material.chip.Chip
// import com.google.android.material.chip.ChipGroup <--- YA NO SE NECESITA COMO CONTENEDOR
import com.google.android.material.textfield.TextInputLayout

class AddExerciseDialogFragment : BottomSheetDialogFragment() {

    companion object {
        const val REQUEST_KEY = "add_exercise_request"
        private const val ARG_EXERCISE_NAME = "exercise_name"
        private const val ARG_EXERCISE_TYPE = "exercise_type"
        private const val ARG_SETS = "sets"
        private const val ARG_REPS = "reps"
        private const val ARG_REST = "rest"
        private const val ARG_DURATION = "duration"
        private const val ARG_PHOTO_URI = "photo_uri"
        private const val ARG_DAY_CODES = "day_codes"
        private const val ARG_POSITION = "position"

        fun newInstance(
            exerciseItem: TempExerciseItem? = null,
            position: Int = -1
        ): AddExerciseDialogFragment {
            val fragment = AddExerciseDialogFragment()
            if (exerciseItem != null) {
                fragment.arguments = Bundle().apply {
                    putString(ARG_EXERCISE_NAME, exerciseItem.name)
                    putString(ARG_EXERCISE_TYPE, exerciseItem.exerciseType)
                    putInt(ARG_SETS, exerciseItem.sets)
                    putInt(ARG_REPS, exerciseItem.repsPerSet)
                    putInt(ARG_REST, exerciseItem.restSeconds)
                    putInt(ARG_DURATION, exerciseItem.durationMinutes)
                    putString(ARG_PHOTO_URI, exerciseItem.photoUri)
                    putStringArrayList(ARG_DAY_CODES, ArrayList(exerciseItem.dayCodes))
                    putInt(ARG_POSITION, position)
                }
            }
            return fragment
        }
    }

    private lateinit var tilName: TextInputLayout
    private lateinit var tilSets: TextInputLayout
    private lateinit var tilReps: TextInputLayout
    private lateinit var tilRest: TextInputLayout
    private lateinit var tilImageUrl: TextInputLayout
    private lateinit var tilExerciseType: TextInputLayout
    private lateinit var tilDuration: TextInputLayout

    private lateinit var etName: EditText
    private lateinit var etSets: EditText
    private lateinit var etReps: EditText
    private lateinit var etRest: EditText
    private lateinit var etImageUrl: EditText
    private lateinit var etDuration: EditText
    private lateinit var actvExerciseType: AutoCompleteTextView

    private lateinit var ivPreview: ImageView
    private lateinit var btnCancel: MaterialButton
    private lateinit var btnSave: MaterialButton
    private lateinit var llRepsFields: ViewGroup
    private lateinit var tvTitle: TextView

    // CAMBIO AQUI: Ahora es LinearLayout porque así lo pusimos en el XML para usar weights
    private lateinit var chipGroupDays: LinearLayout

    private lateinit var chipMon: Chip
    private lateinit var chipTue: Chip
    private lateinit var chipWed: Chip
    private lateinit var chipThu: Chip
    private lateinit var chipFri: Chip
    private lateinit var chipSat: Chip
    private lateinit var chipSun: Chip

    private var selectedExerciseType = "REPS" // Por defecto REPS
    private var editingPosition = -1
    private var isEditMode = false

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
        tilExerciseType = view.findViewById(R.id.tilExerciseType)
        tilDuration = view.findViewById(R.id.tilDuration)

        etName = view.findViewById(R.id.etName)
        etSets = view.findViewById(R.id.etSets)
        etReps = view.findViewById(R.id.etReps)
        etRest = view.findViewById(R.id.etRest)
        etImageUrl = view.findViewById(R.id.etImageUrl)
        etDuration = view.findViewById(R.id.etDuration)
        actvExerciseType = view.findViewById(R.id.actvExerciseType)

        ivPreview = view.findViewById(R.id.ivPreview)
        btnCancel = view.findViewById(R.id.btnCancel)
        btnSave = view.findViewById(R.id.btnSave)
        llRepsFields = view.findViewById(R.id.llRepsFields)
        tvTitle = view.findViewById(R.id.tvTitle)

        // Inicialización correcta como LinearLayout
        chipGroupDays = view.findViewById(R.id.chipGroupDays)

        chipMon = view.findViewById(R.id.chipMon)
        chipTue = view.findViewById(R.id.chipTue)
        chipWed = view.findViewById(R.id.chipWed)
        chipThu = view.findViewById(R.id.chipThu)
        chipFri = view.findViewById(R.id.chipFri)
        chipSat = view.findViewById(R.id.chipSat)
        chipSun = view.findViewById(R.id.chipSun)

        // Detectar modo edición
        editingPosition = arguments?.getInt(ARG_POSITION, -1) ?: -1
        isEditMode = editingPosition != -1

        // Configurar título y botón según el modo
        if (isEditMode) {
            tvTitle.text = getString(R.string.add_exercise_title_edit)
            btnSave.text = getString(R.string.add_exercise_button_edit)
        } else {
            tvTitle.text = getString(R.string.add_exercise_title_add)
            btnSave.text = getString(R.string.add_exercise_button_save)
        }

        etImageUrl.addTextChangedListener { text ->
            val url = text?.toString()?.trim().orEmpty()
            if (url.isNotEmpty()) ivPreview.load(url){
                crossfade(true)
            } else ivPreview.setImageDrawable(null)
        }

        // Configurar tipo de ejercicio
        val exerciseTypes = arrayOf(
            getString(R.string.exercise_type_reps),
            getString(R.string.exercise_type_time)
        )
        val typeAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, exerciseTypes)
        actvExerciseType.setAdapter(typeAdapter)
        actvExerciseType.setText(exerciseTypes[0], false)

        actvExerciseType.setOnItemClickListener { _, _, position, _ ->
            selectedExerciseType = if (position == 0) "REPS" else "TIME"
            updateFieldsVisibility()
        }

        // Cargar datos si estamos en modo edición
        loadExerciseData()

        btnCancel.setOnClickListener { dismiss() }

        btnSave.setOnClickListener {
            if (validate()) {
                val selectedDays = getSelectedDays()

                val bundle = bundleOf(
                    "name" to etName.text.toString().trim(),
                    "exerciseType" to selectedExerciseType,
                    "photoUri" to etImageUrl.text.toString().trim(),
                    "dayCodes" to ArrayList(selectedDays),
                    "position" to editingPosition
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

    private fun getSelectedDays(): List<String> {
        val selected = mutableListOf<String>()
        // Funciona igual aunque el padre sea LinearLayout, ya que accedemos al Chip directamente
        if (chipMon.isChecked) selected.add("MON")
        if (chipTue.isChecked) selected.add("TUE")
        if (chipWed.isChecked) selected.add("WED")
        if (chipThu.isChecked) selected.add("THU")
        if (chipFri.isChecked) selected.add("FRI")
        if (chipSat.isChecked) selected.add("SAT")
        if (chipSun.isChecked) selected.add("SUN")
        return selected
    }

    private fun setSelectedDays(dayCodes: List<String>) {
        chipMon.isChecked = dayCodes.contains("MON")
        chipTue.isChecked = dayCodes.contains("TUE")
        chipWed.isChecked = dayCodes.contains("WED")
        chipThu.isChecked = dayCodes.contains("THU")
        chipFri.isChecked = dayCodes.contains("FRI")
        chipSat.isChecked = dayCodes.contains("SAT")
        chipSun.isChecked = dayCodes.contains("SUN")
    }

    private fun loadExerciseData() {
        arguments?.let { args ->
            val name = args.getString(ARG_EXERCISE_NAME)
            val exerciseType = args.getString(ARG_EXERCISE_TYPE, "REPS")
            val sets = args.getInt(ARG_SETS, 0)
            val reps = args.getInt(ARG_REPS, 0)
            val rest = args.getInt(ARG_REST, 0)
            val duration = args.getInt(ARG_DURATION, 0)
            val photoUri = args.getString(ARG_PHOTO_URI)
            val dayCodes = args.getStringArrayList(ARG_DAY_CODES) ?: emptyList()

            name?.let { etName.setText(it) }
            photoUri?.let {
                etImageUrl.setText(it)
                if (it.isNotEmpty()) ivPreview.load(it) { crossfade(true) }
            }

            selectedExerciseType = exerciseType

            val exerciseTypes = arrayOf(
                getString(R.string.exercise_type_reps),
                getString(R.string.exercise_type_time)
            )
            val typeIndex = if (exerciseType == "TIME") 1 else 0
            actvExerciseType.setText(exerciseTypes[typeIndex], false)

            if (exerciseType == "REPS") {
                etSets.setText(sets.toString())
                etReps.setText(reps.toString())
                etRest.setText(rest.toString())
            } else {
                etDuration.setText(duration.toString())
            }

            setSelectedDays(dayCodes)

            updateFieldsVisibility()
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
        val selectedDays = getSelectedDays()

        tilName.error = if (name.isEmpty()) getString(R.string.add_exercise_error_name) else null

        var isValid = name.isNotEmpty() && selectedDays.isNotEmpty()

        if (selectedDays.isEmpty()) {
            // Validación manual de días
            isValid = false
        }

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