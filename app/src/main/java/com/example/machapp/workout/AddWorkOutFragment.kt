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
import com.example.machapp.util.toHardnessCode
import com.example.machapp.util.toHardnessLabel
import com.example.machapp.util.toTypeCode
import com.example.machapp.util.toTypeLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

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
    private lateinit var tvExercisesError: TextView
    private lateinit var btnAddExercise: Button
    private lateinit var btnSave: Button

    private val tempExercises = mutableListOf<TempExerciseItem>()
    private lateinit var adapter: TempExerciseAdapter

    private var editingWorkOutId: String? = null
    private var ownerId: String? = null

    private val db = FirebaseFirestore.getInstance()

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
        tvExercisesError = view.findViewById(R.id.tvExercisesError)
        btnAddExercise = view.findViewById(R.id.btnAddExercise)
        btnSave = view.findViewById(R.id.btnSave)

        // Usamos los arrays de labels internacionalizados
        spLevel.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            resources.getStringArray(R.array.hardness_level_labels)
        )
        spType.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            resources.getStringArray(R.array.workout_type_labels)
        )

        adapter = TempExerciseAdapter(tempExercises,
            onRemove = { pos ->
                tempExercises.removeAt(pos)
                adapter.notifyItemRemoved(pos)
            },
            onEdit = { pos ->
                // Abrir el diálogo en modo edición
                val exerciseToEdit = tempExercises[pos]
                AddExerciseDialogFragment.newInstance(exerciseToEdit, pos)
                    .show(childFragmentManager, "edit_exercise_dialog")
            }
        )
        rvExercises.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(requireContext())
        rvExercises.adapter = adapter

        etImageUrl.addTextChangedListener { text ->
            val url = text?.toString()?.trim().orEmpty()
            if (url.isNotEmpty()) ivRoutinePreview.load(url) else ivRoutinePreview.setImageDrawable(null)
        }

        btnAddExercise.setOnClickListener {
            AddExerciseDialogFragment.newInstance().show(childFragmentManager, "add_exercise_dialog")
        }

        // Recoge datos estructurados del diálogo
        childFragmentManager.setFragmentResultListener(AddExerciseDialogFragment.REQUEST_KEY, viewLifecycleOwner) { _, bundle ->
            val position = bundle.getInt("position", -1)
            val dayCodes = bundle.getStringArrayList("dayCodes") ?: emptyList()

            val exerciseItem = TempExerciseItem(
                name = bundle.getString("name").orEmpty(),
                exerciseType = bundle.getString("exerciseType") ?: "REPS",
                sets = bundle.getInt("sets"),
                repsPerSet = bundle.getInt("repsPerSet"),
                restSeconds = bundle.getInt("restSeconds"),
                durationMinutes = bundle.getInt("durationMinutes"),
                photoUri = bundle.getString("photoUri"),
                dayCodes = dayCodes
            )

            if (position >= 0) {
                // Modo edición: actualizar ejercicio existente
                tempExercises[position] = exerciseItem
                adapter.notifyItemChanged(position)
            } else {
                // Modo creación: agregar nuevo ejercicio
                tempExercises.add(exerciseItem)
                adapter.notifyItemInserted(tempExercises.lastIndex)
            }
        }

        detectEditMode()

        btnSave.setOnClickListener {
            if (validateForm()) save()
        }
    }

    override fun onResume() {
        super.onResume()
        applyTitle()
    }

    private fun applyTitle() {
        val act = activity as? AppCompatActivity
        val title = if (editingWorkOutId != null) getString(R.string.add_workout_title_edit) else getString(R.string.add_workout_title_add)
        act?.supportActionBar?.title = title
    }

    private fun detectEditMode() {
        editingWorkOutId = arguments?.getString("workoutId")
        btnSave.text = if (editingWorkOutId != null) getString(R.string.add_workout_button_save_changes) else getString(R.string.add_workout_button_save_new)
        applyTitle()
        if (editingWorkOutId != null) loadForEdit(editingWorkOutId!!)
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

    private fun loadForEdit(id: String) {
        val app = requireActivity().application as MachApp
        lifecycleScope.launch {
            val (w, ex) = withContext(Dispatchers.IO) {
                try {
                    // Cargar Rutina
                    val wDoc = db.collection("workOuts").document(id).get().await()
                    val wLocal = wDoc.toObject(WorkOut::class.java)
                    wLocal?.id = wDoc.id

                    // Cargar Ejercicios
                    val exSnapshot = db.collection("exercises").whereEqualTo("workoutId", id).get().await()
                    val exLocal = exSnapshot.documents.mapNotNull { it.toObject(Exercise::class.java) }

                    wLocal to exLocal
                } catch (e: Exception) {
                    null to emptyList()
                }
            }
            if (w == null) {
                findNavController().popBackStack(); return@launch
            }
            ownerId = w.userId
            val me = app.sessionManager.getUserId()
            if (ownerId != me) {
                Toast.makeText(requireContext(), getString(R.string.add_workout_error_no_permission), Toast.LENGTH_SHORT).show()
                findNavController().popBackStack(); return@launch
            }

            etName.setText(w.workOutName)
            etTime.setText(w.timeInMinutes.toString())
            etImageUrl.setText(w.imagenUrl)
            if (w.imagenUrl.isNotEmpty()) ivRoutinePreview.load(w.imagenUrl) else ivRoutinePreview.setImageDrawable(null)
            // Seleccionamos por LABEL usando los códigos
            spLevel.setSelectionByText(w.hardnessLevelCode.toHardnessLabel(requireContext()))
            spType.setSelectionByText(w.workoutTypeCode.toTypeLabel(requireContext()))

            tempExercises.clear()
            // Agrupar ejercicios por nombre y características (mismo ejercicio, diferentes días)
            val groupedExercises = ex.groupBy {
                "${it.title}|${it.exerciseType}|${it.sets}|${it.repsPerSet}|${it.restSeconds}|${it.durationMinutes}|${it.imagenUrl}"
            }

            groupedExercises.forEach { (_, exercises) ->
                val firstExercise = exercises.first()
                tempExercises.add(
                    TempExerciseItem(
                        name = firstExercise.title,
                        exerciseType = firstExercise.exerciseType,
                        sets = firstExercise.sets,
                        repsPerSet = firstExercise.repsPerSet,
                        restSeconds = firstExercise.restSeconds,
                        durationMinutes = firstExercise.durationMinutes,
                        photoUri = firstExercise.imagenUrl,
                        dayCodes = exercises.map { it.dayCode }.filter { it.isNotEmpty() }
                    )
                )
            }
            adapter.notifyDataSetChanged()
            applyTitle()
        }
    }

    private fun validateForm(): Boolean {
        val name = etName.text.toString().trim()
        val minutes = etTime.text.toString().trim().toDoubleOrNull()

        tilName.error = if (name.isEmpty()) getString(R.string.add_workout_error_required) else null
        tilTime.error = if (minutes == null) getString(R.string.add_workout_error_numbers_only) else null

        var isValid = name.isNotEmpty() && minutes != null

        // Validar que haya al menos un ejercicio - mostrar error en el TextView específico
        if (tempExercises.isEmpty()) {
            tvExercisesError.text = getString(R.string.add_workout_error_no_exercises)
            tvExercisesError.visibility = View.VISIBLE
            isValid = false
        } else {
            tvExercisesError.visibility = View.GONE
        }

        return isValid
    }

    private fun save() { if (editingWorkOutId == null) saveNew() else updateExisting(editingWorkOutId!!) }

    private fun selectedHardnessCode(): String =
        spLevel.selectedItem?.toString().orEmpty().toHardnessCode(requireContext())

    private fun selectedTypeCode(): String =
        spType.selectedItem?.toString().orEmpty().toTypeCode(requireContext())

    private fun saveNew() {
        val app = requireActivity().application as MachApp
        val userId = app.sessionManager.getUserId() ?: return

        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                // USAMOS EL SNIPPET REFACTORIZADO
                insertWorkoutFirebase(
                    db = db,
                    userId = userId,
                    tempExercises = tempExercises,
                    name = etName.text.toString(),
                    minutes = etTime.text.toString().toDouble(),
                    hardnessCode = selectedHardnessCode(),
                    typeCode = selectedTypeCode(),
                    imageUrl = etImageUrl.text.toString(),
                    workoutIdToUpdate = null // null = crear nuevo
                )
            }
            Toast.makeText(requireContext(), getString(R.string.add_workout_toast_saved), Toast.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }
    }

    private fun updateExisting(id: String) {
        val app = requireActivity().application as MachApp
        val me = app.sessionManager.getUserId() ?: return

        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    // Verificar propiedad
                    val currentDoc = db.collection("workOuts").document(id).get().await()
                    val current = currentDoc.toObject(WorkOut::class.java)
                    if (current?.userId != me) return@withContext

                    // Borrar ejercicios antiguos antes de re-insertar
                    val oldEx = db.collection("exercises").whereEqualTo("workoutId", id).get().await()
                    val batch = db.batch()
                    for (doc in oldEx.documents) {
                        batch.delete(doc.reference)
                    }
                    batch.commit().await()

                    // USAMOS EL SNIPPET REFACTORIZADO PARA ACTUALIZAR
                    insertWorkoutFirebase(
                        db = db,
                        userId = me,
                        tempExercises = tempExercises,
                        name = etName.text.toString(),
                        minutes = etTime.text.toString().toDouble(),
                        hardnessCode = selectedHardnessCode(),
                        typeCode = selectedTypeCode(),
                        imageUrl = etImageUrl.text.toString(),
                        workoutIdToUpdate = id // Pasar ID para actualizar
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            Toast.makeText(requireContext(), getString(R.string.add_workout_toast_changes_saved), Toast.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }
    }
}
