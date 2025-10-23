package com.example.machapp.workout

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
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

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // Rellena datos básicos (ajusta a tu UI real)
        view.findViewById<TextView>(R.id.tvTitle)?.text = workOut.workOutName
        view.findViewById<TextView>(R.id.tvSubtitle)?.text =
            "${workOut.timeInMinutes.toInt()} min – ${workOut.hardnessLevel} - ${workOut.workOutType}"
    }
}