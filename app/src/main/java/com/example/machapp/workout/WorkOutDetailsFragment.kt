package com.example.machapp.workout

import android.os.Bundle
import android.view.Gravity
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.widget.PopupMenu
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.machapp.MachApp
import com.example.machapp.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WorkOutDetailsFragment : Fragment(R.layout.fragment_work_out_details) {

    private lateinit var workOut: WorkOut
    private var isOwner: Boolean = false
    private lateinit var exerciseAdapter: ExerciseAdapter

    // Vista \“ancla\” para el popup en el icono del menú (3 puntos)
    private var overflowAnchor: View? = null

    private val viewModel: WorkOutDetailsViewModel by viewModels {
        val app = requireActivity().application as MachApp
        WorkOutDetailsModelFactory(app.database.exerciseDao())
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        workOut = (arguments?.getParcelable("arg_workout") as? WorkOut)
            ?: run { findNavController().popBackStack(); return }

        val app = requireActivity().application as MachApp
        isOwner = workOut.userId == app.sessionManager.getUserId()

        activity?.title = workOut.workOutName

        val rv = view.findViewById<RecyclerView>(R.id.rvExercises)
        exerciseAdapter = ExerciseAdapter()
        rv.layoutManager = LinearLayoutManager(requireContext()) // FIX: sin esto no se pinta nada
        rv.adapter = exerciseAdapter

        viewModel.exercises.observe(viewLifecycleOwner) { exerciseAdapter.submit(it) }
        viewModel.loadForWorkout(workOut.id)

        attachMenu()
    }

    private fun attachMenu() {
        val host: MenuHost = requireActivity()
        host.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menu.clear()
                if (isOwner) {
                    menuInflater.inflate(R.menu.menu_workout_detail, menu)
                    // Intentar obtener la vista del ítem del ActionBar para anclar el Popup
                    overflowAnchor = requireActivity().findViewById(R.id.action_more)
                }
            }
            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_more -> {
                        // Ancla bajo el icono; si no se encuentra, usar la raíz del fragmento como respaldo
                        val anchor = overflowAnchor ?: view ?: requireView()
                        showActionsPopup(anchor)
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    private fun showActionsPopup(anchor: View) {
        val popup = PopupMenu(requireContext(), anchor, Gravity.END)
        popup.menuInflater.inflate(R.menu.menu_workout_actions, popup.menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_edit_routine -> { onEdit(); true }
                R.id.action_delete_routine -> { confirmDelete(); true }
                else -> false
            }
        }
        popup.show()
    }

    private fun onEdit() {
        if (!isOwner) {
            Toast.makeText(requireContext(), "No tienes permisos", Toast.LENGTH_SHORT).show()
            return
        }
        val bundle = bundleOf("workoutId" to workOut.id)
        findNavController().navigate(R.id.addWorkOutFragment, bundle)
    }

    private fun confirmDelete() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Eliminar rutina")
            .setMessage("¿Seguro que deseas eliminar esta rutina?")
            .setPositiveButton("Eliminar") { _, _ -> deleteRoutine() }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun deleteRoutine() {
        if (!isOwner) {
            Toast.makeText(requireContext(), "No tienes permisos", Toast.LENGTH_SHORT).show()
            return
        }
        val app = requireActivity().application as MachApp
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                app.database.workOutDao().delete(workOut)
            }
            Toast.makeText(requireContext(), "Rutina eliminada", Toast.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }
    }
}
