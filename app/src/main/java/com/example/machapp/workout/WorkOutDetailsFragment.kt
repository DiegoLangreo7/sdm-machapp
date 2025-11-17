package com.example.machapp.workout

import android.os.Bundle
import android.view.Gravity
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.widget.FrameLayout
import android.widget.PopupMenu
import android.widget.Toast
import android.view.ViewGroup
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

class  WorkOutDetailsFragment : Fragment(R.layout.fragment_work_out_details) {

    private lateinit var workOut: WorkOut
    private var isOwner: Boolean = false
    private lateinit var exerciseAdapter: ExerciseAdapter

    // Vista ancla para el popup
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
        rv.layoutManager = LinearLayoutManager(requireContext())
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
                    // Intenta capturar el botón como ancla cuando el menú ya está inflado
                    view?.post {
                        overflowAnchor = requireActivity().findViewById(R.id.action_more)
                    }
                }
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_more -> {
                        showActionsPopup(resolveOverflowAnchor())
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    // Resuelve un ancla fiable: 1) botón del menú, 2) ancla invisible en la esquina superior derecha
    private fun resolveOverflowAnchor(): View {
        overflowAnchor?.let { return it }

        // 1) Intentar el propio item de acción
        requireActivity().findViewById<View>(R.id.action_more)?.let {
            overflowAnchor = it
            return it
        }

        // 2) Crear ancla invisible en la raíz de contenido (FrameLayout)
        val contentRoot = requireActivity().findViewById<View>(android.R.id.content) as? ViewGroup
        if (contentRoot != null) {
            val fake = View(requireContext())
            val lp = FrameLayout.LayoutParams(1, 1, Gravity.TOP or Gravity.END)
            val dp = resources.displayMetrics.density
            lp.topMargin = (8 * dp).toInt()      // separa del borde superior
            lp.marginEnd = (8 * dp).toInt()      // separa del borde derecho
            contentRoot.addView(fake, lp)
            overflowAnchor = fake
            return fake
        }

        // Último recurso (evita que salga abajo en la mayoría de casos)
        return requireView()
    }

    private fun showActionsPopup(anchor: View) {
        val popup = PopupMenu(requireContext(), anchor, Gravity.END)
        popup.menuInflater.inflate(R.menu.menu_workout_actions, popup.menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_edit_routine -> { onEdit(); true }
                R.id.action_delete_routine -> { confirmDelete(); true }
                R.id.action_select_routine -> { selectRoutine();true }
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
    private fun selectRoutine(){
        val app = requireActivity().application as MachApp
        val userId = app.sessionManager.getUserId()

        if (userId <= 0L) {
            Toast.makeText(requireContext(), "Debes iniciar sesión para seleccionar una rutina.", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                val userDao = app.database.userDao()
                val user = userDao.findById(userId) ?: return@withContext false
                val updated = user.copy(activeWorkOutId = workOut.id)
                userDao.update(updated) > 0
            }
            if (ok) {
                Toast.makeText(requireContext(), "Rutina seleccionada", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "No se pudo seleccionar la rutina", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
