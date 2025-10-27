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
    private fun buildExercisesFor(w: WorkOut): List<Exercise> = when (w.workOutType.lowercase()) {
        "perder peso" -> listOf(
            Exercise("Jumping Jacks",  "3x45 s – 15 s descanso", "https://forum.wordreference.com/attachments/1599412117840-png.46528"),
            Exercise("Burpees",        "3x12 rep – 45 s descanso", "https://s3.ppllstatics.com/rc/www/multimedia/2024/07/18/burpees-kmd-U2207519490078OH-1200x840@RC.jpeg"),
            Exercise("Mountain Climbers","3x40 s – 20 s descanso","https://rejuvage.com/wp-content/uploads/2019/07/iStock-957699448.jpg")
        )
        "ganar músculo", "ganar musculo" -> listOf(
            Exercise("Sentadillas",    "4x10 rep – 90 s descanso", "https://s1.ppllstatics.com/elcorreo/www/multimedia/202211/16/media/sentadilla-624x385-1248x770.gif"),
            Exercise("Press banca",    "4x8 rep – 120 s descanso", "https://www.masmusculo.com/blog/wp-content/uploads/2016/03/pressbanca.png"),
            Exercise("Remo mancuernas","4x10 rep – 90 s descanso", "https://i.blogs.es/ff532c/remo/450_1000.jpg")
        )
        "bienestar" -> listOf(
            Exercise("Saludo al sol",  "3x30 s – Respiración controlada", "https://e01-elmundo.uecdn.es/assets/multimedia/imagenes/2024/08/01/17225361224487.jpg"),
            Exercise("Estiramiento isquios", "3x30 s – Alterno", "https://www.atmosferasport.es/img/cms/blog/estiaextenio.png"),
            Exercise("Puente de glúteo","3x12 rep – 45 s descanso","https://media.glamour.es/photos/616f6a957a09840b79f49a76/master/w_1600%2Cc_limit/755472.jpg")
        )
        else -> listOf(
            Exercise("Ejercicio 1", "3x12 rep – 60 s descanso", "https://cdn-icons-png.flaticon.com/512/1055/1055646.png"),
            Exercise("Ejercicio 2", "3x10 rep – 60 s descanso", "https://cdn-icons-png.flaticon.com/512/3039/3039444.png"),
            Exercise("Ejercicio 3", "3x15 rep – 60 s descanso", "https://cdn-icons-png.flaticon.com/512/1863/1863390.png")
        )
    }

}