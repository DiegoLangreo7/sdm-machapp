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

    private var editingWorkOutId: Long? = null
    private var ownerId: Long? = null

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

        // Recoge los datos del diálogo, ahora también con "day"
        childFragmentManager.setFragmentResultListener(AddExerciseDialogFragment.REQUEST_KEY, viewLifecycleOwner) { _, bundle ->
            tempExercises.add(
                TempExerciseItem(
                    name = bundle.getString("name").orEmpty(),
                    reps = bundle.getString("reps").orEmpty(),
                    restSeconds = bundle.getInt("rest"),
                    photoUri = bundle.getString("photoUri"),
                    day = bundle.getString("day").orEmpty()
                )
            )
            adapter.notifyItemInserted(tempExercises.lastIndex)
        }

        // Detecta modo edición
        editingWorkOutId = arguments?.getLong("workoutId")?.takeIf { it > 0L }
        if (editingWorkOutId != null) {
            activity?.title = "Editar rutina"
            btnSave.text = "Guardar cambios"
            loadForEdit(editingWorkOutId!!)
        } else {
            activity?.title = "Añadir rutina"
        }

        btnSave.setOnClickListener {
            if (validateForm()) save()
        }
    }

    private fun Spinner.setSelectionByText(text: String) {
        val a = adapter ?: return
        for (i in 0 until a.count) {
            if (a.getItem(i)?.toString().equals(text, ignoreCase = true)) {
                setSelection(i)
                return
            }
        }
    }

    private fun loadForEdit(id: Long) {
        val app = requireActivity().application as MachApp
        lifecycleScope.launch {
            val dto = withContext(Dispatchers.IO) {
                val w = app.database.workOutDao().findById(id)
                val ex = if (w != null) app.database.exerciseDao().findExercisesByWorkOutId(id) else emptyList()
                w to ex
            }
            val w = dto.first
            val ex = dto.second
            if (w == null) {
                findNavController().popBackStack()
                return@launch
            }
            ownerId = w.userId
            val me = app.sessionManager.getUserId()
            if (ownerId != me) {
                Toast.makeText(requireContext(), "No tienes permisos para editar", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
                return@launch
            }

            // Rellena UI
            etName.setText(w.workOutName)
            etTime.setText(w.timeInMinutes.toString())
            etImageUrl.setText(w.imagenUrl)
            if (w.imagenUrl.isNotEmpty()) ivRoutinePreview.load(w.imagenUrl) else ivRoutinePreview.setImageDrawable(null)
            spLevel.setSelectionByText(w.hardnessLevel)
            spType.setSelectionByText(w.workOutType)

            // Carga ejercicios temp
            tempExercises.clear()
            val rgx = Regex("^\\s*(.+)\\s*•\\s*descanso\\s*(\\d+)s\\s*$", RegexOption.IGNORE_CASE)
            ex.forEach { e ->
                val m = rgx.matchEntire(e.description)
                val reps = m?.groupValues?.getOrNull(1)?.trim().orEmpty().ifEmpty { e.description }
                val rest = m?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
                tempExercises.add(
                    TempExerciseItem(
                        name = e.title,
                        reps = reps,
                        restSeconds = rest,
                        photoUri = e.imagenUrl,
                        day = e.day // <-- usa el campo day del Exercise
                    )
                )
            }
            adapter.notifyDataSetChanged()
        }
    }

    private fun validateForm(): Boolean {
        val name = etName.text.toString().trim()
        val minutes = etTime.text.toString().trim().toDoubleOrNull()
        tilName.error = if (name.isEmpty()) "Obligatorio" else null
        tilTime.error = if (minutes == null) "Solo números" else null
        return name.isNotEmpty() && minutes != null
    }

    private fun save() {
        if (editingWorkOutId == null) {
            saveNew()
        } else {
            updateExisting(editingWorkOutId!!)
        }
    }

    private fun saveNew() {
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
                            day = tmp.day,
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

    private fun updateExisting(id: Long) {
        val app = requireActivity().application as MachApp
        val me = app.sessionManager.getUserId()
        val updated = WorkOut(
            id = id,
            workOutName = etName.text.toString().trim(),
            timeInMinutes = etTime.text.toString().trim().toDouble(),
            hardnessLevel = spLevel.selectedItem?.toString().orEmpty(),
            workOutType = spType.selectedItem?.toString().orEmpty(),
            imagenUrl = etImageUrl.text.toString().trim(),
            userId = me
        )
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                val daoW = app.database.workOutDao()
                val current = daoW.findById(id) ?: return@withContext
                if (current.userId != me) return@withContext
                daoW.update(updated)
                val exDao = app.database.exerciseDao()
                exDao.deleteByWorkoutId(id)
                tempExercises.forEach { tmp ->
                    val desc = "${tmp.reps.lowercase()} • descanso ${tmp.restSeconds}s"
                    exDao.insert(
                        Exercise(
                            title = tmp.name,
                            description = desc,
                            day = tmp.day,
                            imagenUrl = tmp.photoUri.orEmpty(),
                            workoutId = id
                        )
                    )
                }
            }
            Toast.makeText(requireContext(), "Cambios guardados", Toast.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }
    }
}
