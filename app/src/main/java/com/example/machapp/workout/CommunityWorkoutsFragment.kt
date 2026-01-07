package com.example.machapp.workout

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.util.toHardnessLabel
import com.example.machapp.util.toTypeLabel
import kotlinx.coroutines.launch

class CommunityWorkoutsFragment : Fragment() {

    private lateinit var rvWorkouts: RecyclerView
    private lateinit var spinnerType: Spinner
    private lateinit var spinnerDifficulty: Spinner
    private lateinit var adapter: CommunityWorkoutGridAdapter

    private val viewModel: CommunityWorkoutsViewModel by viewModels {
        val app = (requireActivity().application as MachApp)
        CommunityWorkoutsViewModelFactory(app.sessionManager)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_community_workouts, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        activity?.title = getString(R.string.workout_community_title)

        rvWorkouts = view.findViewById(R.id.rvCommunityWorkouts)
        spinnerType = view.findViewById(R.id.spinnerType)
        spinnerDifficulty = view.findViewById(R.id.spinnerDifficulty)

        adapter = CommunityWorkoutGridAdapter { workout ->
            val action = CommunityWorkoutsFragmentDirections.actionCommunityWorkoutsFragmentToWorkOutDetailsFragment(workout)
            findNavController().navigate(action)
        }

        rvWorkouts.layoutManager = GridLayoutManager(requireContext(), 2)
        rvWorkouts.adapter = adapter

        setupFilters()

        // Observar usando Flow
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.filteredWorkouts.collect { workouts ->
                adapter.submitList(workouts)
            }
        }

        viewModel.loadCommunityWorkouts()
    }

    private fun setupFilters() {
        // Configurar filtro de tipo
        val typeCodes = resources.getStringArray(R.array.workout_type_codes)
        val typeLabels = mutableListOf(getString(R.string.workout_filter_all))
        typeLabels.addAll(typeCodes.map { it.toTypeLabel(requireContext()) })

        val typeAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, typeLabels)
        spinnerType.adapter = typeAdapter

        spinnerType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedType = if (position == 0) null else typeCodes[position - 1]
                viewModel.setTypeFilter(selectedType)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Configurar filtro de dificultad
        val difficultyCodes = resources.getStringArray(R.array.hardness_level_codes)
        val difficultyLabels = mutableListOf(getString(R.string.workout_filter_all))
        difficultyLabels.addAll(difficultyCodes.map { it.toHardnessLabel(requireContext()) })

        val difficultyAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, difficultyLabels)
        spinnerDifficulty.adapter = difficultyAdapter

        spinnerDifficulty.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedDifficulty = if (position == 0) null else difficultyCodes[position - 1]
                viewModel.setDifficultyFilter(selectedDifficulty)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }
}
