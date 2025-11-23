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
import androidx.appcompat.app.AppCompatActivity
import com.example.machapp.i18n.I18nMaps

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

        // Recoge datos estructurados del diálogo
        childFragmentManager.setFragmentResultListener(AddExerciseDialogFragment.REQUEST_KEY, viewLifecycleOwner) { _, bundle ->
            tempExercises.add(
                TempExerciseItem(
                    name = bundle.getString("name").orEmpty(),
                    sets = bundle.getInt("sets"),
                    repsPerSet = bundle.getInt("repsPerSet"),
                    restSeconds = bundle.getInt("restSeconds"),
                    photoUri = bundle.getString("photoUri"),
                    dayCode = bundle.getString("dayCode").orEmpty()
                )
            )
            adapter.notifyItemInserted(tempExercises.lastIndex)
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
        editingWorkOutId = arguments?.getLong("workoutId")?.takeIf { it > 0L }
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

    private fun loadForEdit(id: Long) {
        val app = requireActivity().application as MachApp
        lifecycleScope.launch {
            val (w, ex) = withContext(Dispatchers.IO) {
                val wLocal = app.database.workOutDao().findById(id)
                val exLocal = if (wLocal != null) app.database.exerciseDao().findExercisesByWorkOutId(id) else emptyList()
                wLocal to exLocal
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
            spLevel.setSelectionByText(I18nMaps.hardnessLabel(requireContext(), w.hardnessLevelCode))
            spType.setSelectionByText(I18nMaps.typeLabel(requireContext(), w.workoutTypeCode))

            tempExercises.clear()
            ex.forEach { e ->
                tempExercises.add(
                    TempExerciseItem(
                        name = e.title,
                        sets = e.sets,
                        repsPerSet = e.repsPerSet,
                        restSeconds = e.restSeconds,
                        photoUri = e.imagenUrl,
                        dayCode = e.dayCode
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
        return name.isNotEmpty() && minutes != null
    }

    private fun save() { if (editingWorkOutId == null) saveNew() else updateExisting(editingWorkOutId!!) }

    private fun selectedHardnessCode(): String = I18nMaps.hardnessCodeFromLabel(requireContext(), spLevel.selectedItem?.toString().orEmpty())
    private fun selectedTypeCode(): String = I18nMaps.typeCodeFromLabel(requireContext(), spType.selectedItem?.toString().orEmpty())

    private fun saveNew() {
        val app = requireActivity().application as MachApp
        val workOut = WorkOut(
            workOutName = etName.text.toString().trim(),
            timeInMinutes = etTime.text.toString().trim().toDouble(),
            hardnessLevelCode = selectedHardnessCode(),
            workoutTypeCode = selectedTypeCode(),
            imagenUrl = etImageUrl.text.toString().trim(),
            userId = app.sessionManager.getUserId()
        )
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                val wId = app.database.workOutDao().insert(workOut)
                val exDao = app.database.exerciseDao()
                tempExercises.forEach { tmp ->
                    exDao.insert(
                        Exercise(
                            title = tmp.name,
                            sets = tmp.sets,
                            repsPerSet = tmp.repsPerSet,
                            restSeconds = tmp.restSeconds,
                            imagenUrl = tmp.photoUri.orEmpty(),
                            workoutId = wId,
                            dayCode = tmp.dayCode
                        )
                    )
                }
            }
            Toast.makeText(requireContext(), getString(R.string.add_workout_toast_saved), Toast.LENGTH_SHORT).show()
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
            hardnessLevelCode = selectedHardnessCode(),
            workoutTypeCode = selectedTypeCode(),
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
                    exDao.insert(
                        Exercise(
                            title = tmp.name,
                            sets = tmp.sets,
                            repsPerSet = tmp.repsPerSet,
                            restSeconds = tmp.restSeconds,
                            imagenUrl = tmp.photoUri.orEmpty(),
                            workoutId = id,
                            dayCode = tmp.dayCode
                        )
                    )
                }
            }
            Toast.makeText(requireContext(), getString(R.string.add_workout_toast_changes_saved), Toast.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }
    }
}
