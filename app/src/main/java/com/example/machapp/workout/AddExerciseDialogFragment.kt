package com.example.machapp.workout

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AutoCompleteTextView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import androidx.core.os.bundleOf
import coil.load
import com.example.machapp.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputLayout

class AddExerciseDialogFragment : DialogFragment() {

    companion object {
        const val REQUEST_KEY = "add_exercise_request"
    }

    private lateinit var tilName: TextInputLayout
    private lateinit var tilReps: TextInputLayout
    private lateinit var tilRest: TextInputLayout
    private lateinit var tilImageUrl: TextInputLayout
    private lateinit var tilDay: TextInputLayout

    private lateinit var etName: EditText
    private lateinit var etReps: EditText
    private lateinit var etRest: EditText
    private lateinit var etImageUrl: EditText
    private lateinit var actvDay: AutoCompleteTextView

    private lateinit var ivPreview: ImageView
    private lateinit var btnCancel: MaterialButton
    private lateinit var btnSave: MaterialButton

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.dialog_add_exercise, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        tilName = view.findViewById(R.id.tilName)
        tilReps = view.findViewById(R.id.tilReps)
        tilRest = view.findViewById(R.id.tilRest)
        tilImageUrl = view.findViewById(R.id.tilImageUrl)
        tilDay = view.findViewById(R.id.tilDay)

        etName = view.findViewById(R.id.etName)
        etReps = view.findViewById(R.id.etReps)
        etRest = view.findViewById(R.id.etRest)
        etImageUrl = view.findViewById(R.id.etImageUrl)
        actvDay = view.findViewById(R.id.actvDay)

        ivPreview = view.findViewById(R.id.ivPreview)
        btnCancel = view.findViewById(R.id.btnCancel)
        btnSave = view.findViewById(R.id.btnSave)

        // Previsualización de la imagen
        etImageUrl.addTextChangedListener { text ->
            val url = text?.toString()?.trim().orEmpty()
            if (url.isNotEmpty()) ivPreview.load(url) else ivPreview.setImageDrawable(null)
        }

        // Desplegable de días de la semana
        val daysOfWeek = listOf(
            "Lunes",
            "Martes",
            "Miércoles",
            "Jueves",
            "Viernes",
            "Sábado",
            "Domingo"
        )
        val dayAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_list_item_1,
            daysOfWeek
        )
        actvDay.setAdapter(dayAdapter)

        btnCancel.setOnClickListener { dismiss() }
        btnSave.setOnClickListener {
            if (validate()) {
                setFragmentResult(
                    REQUEST_KEY,
                    bundleOf(
                        "name" to etName.text.toString().trim(),
                        "reps" to etReps.text.toString().trim(),
                        "rest" to etRest.text.toString().trim().toInt(),
                        "photoUri" to etImageUrl.text.toString().trim(), // URL
                        "day" to actvDay.text.toString().trim()
                    )
                )
                dismiss()
            }
        }
    }

    private fun validate(): Boolean {
        val name = etName.text.toString().trim()
        val reps = etReps.text.toString().trim()
        val rest = etRest.text.toString().trim().toIntOrNull()
        val day = actvDay.text.toString().trim()

        tilName.error = if (name.isEmpty()) "Obligatorio" else null

        val rgx = Regex("^\\s*(\\d+)\\s*[xX]\\s*(\\d+)\\s*$")
        tilReps.error = if (!rgx.matches(reps)) "Formato AxB, p.ej. 4x12" else null

        tilRest.error = if (rest == null) "Solo números" else null

        tilDay.error = if (day.isEmpty()) "Selecciona un día" else null

        return name.isNotEmpty() && rgx.matches(reps) && rest != null && day.isNotEmpty()
    }
}
