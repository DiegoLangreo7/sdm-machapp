package com.example.machapp.workout

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.machapp.R

class WorkOutDetailsFragment : Fragment(R.layout.fragment_work_out_details) {

    companion object {
        private const val ARG_WORKOUT = "arg_workout"

        fun newInstance(item: WorkOut) = WorkOutDetailsFragment().apply {
            arguments = bundleOf(ARG_WORKOUT to item)
        }
    }

    private val workOut: WorkOut by lazy {
        requireArguments().getParcelable(ARG_WORKOUT)!!
    }
    private lateinit var rvExercises: RecyclerView
    private lateinit var exerciseAdapter: ExerciseAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<TextView>(R.id.tvTitle)?.text = workOut.workOutName
        view.findViewById<TextView>(R.id.tvSubtitle)?.text =
            "${workOut.timeInMinutes.toInt()} min – ${workOut.hardnessLevel} - ${workOut.workOutType}"

        rvExercises = view.findViewById(R.id.rvExercises)
        rvExercises.layoutManager = LinearLayoutManager(requireContext())
        exerciseAdapter = ExerciseAdapter()
        rvExercises.adapter = exerciseAdapter

        val example = buildExercisesFor(workOut)
        exerciseAdapter.submit(example)
    }
    private fun buildExercisesFor(w: WorkOut): List<Exercise> {
        // Aquí puedes personalizar en función de w.workOutType o w.id
        return when (w.workOutType.lowercase()) {
            "perder peso" -> listOf(
                Exercise("Jumping Jacks", "3x45 s – 15 s descanso", "https://cdn-icons-png.flaticon.com/512/1055/1055646.png"),
                Exercise("Burpees", "3x12 rep – 45 s descanso", "https://cdn-icons-png.flaticon.com/512/4072/4072721.png"),
                Exercise("Mountain Climbers", "3x40 s – 20 s descanso", "https://cdn-icons-png.flaticon.com/512/4046/4046894.png")
            )

            "ganar músculo", "ganar musculo" -> listOf(
                Exercise("Sentadillas", "4x10 rep – 90 s descanso", "https://cdn-icons-png.flaticon.com/512/3039/3039444.png"),
                Exercise("Press banca", "4x8 rep – 120 s descanso", "https://cdn-icons-png.flaticon.com/512/4046/4046895.png"),
                Exercise("Remo con mancuernas", "4x10 rep – 90 s descanso", "https://cdn-icons-png.flaticon.com/512/4046/4046893.png")
            )

            "bienestar" -> listOf(
                Exercise("Saludo al sol", "3x30 s – Respiración controlada", "https://cdn-icons-png.flaticon.com/512/1863/1863390.png"),
                Exercise("Estiramiento isquiotibiales", "3x30 s – Lado a lado", "https://cdn-icons-png.flaticon.com/512/4046/4046875.png"),
                Exercise("Puente de glúteo", "3x12 rep – 45 s descanso", "https://cdn-icons-png.flaticon.com/512/4046/4046901.png")
            )

            else -> listOf(
                Exercise("Ejercicio 1", "3x12 rep – 60 s descanso", "https://cdn-icons-png.flaticon.com/512/1055/1055646.png"),
                Exercise("Ejercicio 2", "3x10 rep – 60 s descanso", "https://cdn-icons-png.flaticon.com/512/3039/3039444.png"),
                Exercise("Ejercicio 3", "3x15 rep – 60 s descanso", "https://cdn-icons-png.flaticon.com/512/1863/1863390.png")
            )
        }
    }

}