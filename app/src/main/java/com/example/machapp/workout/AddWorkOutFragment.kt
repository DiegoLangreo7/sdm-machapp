package com.example.machapp.workout

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.machapp.MachApp
import com.example.machapp.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AddWorkOutFragment : Fragment(R.layout.fragment_add_workout) {

    private lateinit var tilName: com.google.android.material.textfield.TextInputLayout
    private lateinit var tilTime: com.google.android.material.textfield.TextInputLayout
    private lateinit var tilImageUrl: com.google.android.material.textfield.TextInputLayout
    private lateinit var etName: EditText
    private lateinit var etTime: EditText
    private lateinit var etImageUrl: EditText
    private lateinit var ivRoutinePreview: ImageView
    private lateinit var spLevel: Spinner
    private lateinit var spType: Spinner
    private lateinit var rvExercises: RecyclerView
    private lateinit var btnAddExercise: Button
    private lateinit var btnSave: Button

    private val tempExercises = mutableListOf<TempExerciseItem>()
    private lateinit var adapter: TempExerciseAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        tilName = view.findViewById(R.id.tilName)
        tilTime = view.findViewById(R.id.tilTime)
        tilImageUrl = view.findViewById(R.id.tilImageUrl)
        etName = view.findViewById(R.id.etName)
        etTime = view.findViewById(R.id.etTime)
        etImageUrl = view.findViewById(R.id.etImageUrl)
        ivRoutinePreview = view.findViewById(R.id.ivRoutinePreview)
        spLevel = view.findViewById(R.id.spLevel)
        spType = view.findViewById(R.id.spType)
        rvExercises = view.findViewById(R.id.rvExercises)
        btnAddExercise = view.findViewById(R.id.btnAddExercise)
        btnSave = view.findViewById(R.id.btnSave)

        spLevel.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            resources.getStringArray(R.array.levels_array)
        )
        spType.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            resources.getStringArray(R.array.types_array)
        )

        adapter = TempExerciseAdapter(tempExercises) { pos ->
            tempExercises.removeAt(pos)
            adapter.notifyItemRemoved(pos)
        }
        rvExercises.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(requireContext())
        rvExercises.adapter = adapter

        etImageUrl.addTextChangedListener { text ->
            val url = text?.toString()?.trim().orEmpty()
            if (url.isNotEmpty()) ivRoutinePreview.load(url) else ivRoutinePreview.setImageDrawable(null)
        }

        btnAddExercise.setOnClickListener {
            AddExerciseDialogFragment().show(childFragmentManager, "add_exercise_dialog")
        }

        childFragmentManager.setFragmentResultListener(AddExerciseDialogFragment.REQUEST_KEY, viewLifecycleOwner) { _, bundle ->
            tempExercises.add(
                TempExerciseItem(
                    name = bundle.getString("name").orEmpty(),
                    reps = bundle.getString("reps").orEmpty(),
                    restSeconds = bundle.getInt("rest"),
                    photoUri = bundle.getString("photoUri") // ahora URL
                )
            )
            adapter.notifyItemInserted(tempExercises.lastIndex)
        }

        btnSave.setOnClickListener {
            if (validateForm()) saveToDb()
        }
    }

    private fun validateForm(): Boolean {
        val name = etName.text.toString().trim()
        val minutes = etTime.text.toString().trim().toDoubleOrNull()
        tilName.error = if (name.isEmpty()) "Obligatorio" else null
        tilTime.error = if (minutes == null) "Solo números" else null
        return name.isNotEmpty() && minutes != null
    }

    private fun saveToDb() {
        val app = requireActivity().application as MachApp
        val workOut = WorkOut(
            workOutName = etName.text.toString().trim(),
            timeInMinutes = etTime.text.toString().trim().toDouble(),
            hardnessLevel = spLevel.selectedItem?.toString().orEmpty(),
            workOutType = spType.selectedItem?.toString().orEmpty(),
            imagenUrl = etImageUrl.text.toString().trim(),
            userId = app.sessionManager.getUserId()
        )
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                val wId = app.database.workOutDao().insert(workOut)
                val exDao = app.database.exerciseDao()
                tempExercises.forEach { tmp ->
                    val desc = "${tmp.reps.lowercase()} • descanso ${tmp.restSeconds}s"
                    exDao.insert(
                        Exercise(
                            title = tmp.name,
                            description = desc,
                            imagenUrl = tmp.photoUri.orEmpty(),
                            workoutId = wId
                        )
                    )
                }
            }
            Toast.makeText(requireContext(), "Rutina guardada", Toast.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }
    }
}
