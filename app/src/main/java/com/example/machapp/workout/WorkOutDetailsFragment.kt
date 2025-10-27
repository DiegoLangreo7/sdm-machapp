package com.example.machapp.workout

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.machapp.MachApp
import com.example.machapp.R

class WorkOutDetailsFragment : Fragment(R.layout.fragment_work_out_details) {

    companion object {
        private const val ARG_WORKOUT = "arg_workout"
        fun newInstance(item: WorkOut) = WorkOutDetailsFragment().apply {
            arguments = bundleOf(ARG_WORKOUT to item)
        }
    }

    private val workOut: WorkOut by lazy { requireArguments().getParcelable(ARG_WORKOUT)!! }

    private lateinit var rvExercises: RecyclerView
    private lateinit var exerciseAdapter: ExerciseAdapter

    private val viewModel: WorkOutDetailsViewModel by viewModels {
        val app = (requireActivity().application as MachApp)
        WorkOutDetailsModelFactory(app.database.exerciseDao())
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<TextView>(R.id.tvTitle)?.text = workOut.workOutName
        view.findViewById<TextView>(R.id.tvSubtitle)?.text =
            "${workOut.timeInMinutes.toInt()} min – ${workOut.hardnessLevel} - ${workOut.workOutType}"

        rvExercises = view.findViewById(R.id.rvExercises)
        rvExercises.layoutManager = LinearLayoutManager(requireContext())
        exerciseAdapter = ExerciseAdapter()
        rvExercises.adapter = exerciseAdapter

        viewModel.exercises.observe(viewLifecycleOwner) { list ->
            exerciseAdapter.submit(list)
        }
        viewModel.loadForWorkout(workOut.id)
    }
}
