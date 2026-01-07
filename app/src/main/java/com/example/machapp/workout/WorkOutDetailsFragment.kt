package com.example.machapp.workout

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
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
import androidx.core.graphics.toColorInt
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
import com.example.machapp.auth.User
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import com.google.android.material.floatingactionbutton.FloatingActionButton

class WorkOutDetailsFragment : Fragment(R.layout.fragment_work_out_details) {

    private lateinit var workOut: WorkOut
    private var isOwner: Boolean = false

    private lateinit var groupedAdapter: DayGroupedExerciseAdapter
    private lateinit var efabSelectRoutine: ExtendedFloatingActionButton
    private lateinit var tvOwnerInfo: android.widget.TextView

    private var overflowAnchor: View? = null

    private val db = FirebaseFirestore.getInstance()

    private val viewModel: WorkOutDetailsViewModel by viewModels {
        WorkOutDetailsModelFactory()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        workOut = arguments?.let { bundle ->
            if (Build.VERSION.SDK_INT >= 33) {
                bundle.getParcelable("arg_workout", WorkOut::class.java)
            } else {
                @Suppress("DEPRECATION") bundle.getParcelable<WorkOut>("arg_workout")
            }
        } ?: run { findNavController().popBackStack(); return }

        val app = requireActivity().application as MachApp
        val currentUserId = app.sessionManager.getUserId()

        isOwner = (currentUserId != null && workOut.userId == currentUserId)

        activity?.title = workOut.workOutName

        val rv = view.findViewById<RecyclerView>(R.id.rvExercises)
        efabSelectRoutine = view.findViewById(R.id.efabSelectRoutine)
        tvOwnerInfo = view.findViewById(R.id.tvOwnerInfo)

        groupedAdapter = DayGroupedExerciseAdapter()
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = groupedAdapter

        // Observar usando Flow
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.grouped.collect {
                groupedAdapter.submit(it)
                groupedAdapter.ensureNewestToLeft()
            }
        }

        // Orden de días por código
        val orderedDayCodes = resources.getStringArray(R.array.day_codes)
        viewModel.loadForWorkout(workOut.id, orderedDayCodes)

        // Cargar y mostrar información del propietario si no es tuya
        if (!isOwner && workOut.userId.isNotEmpty()) {
            loadOwnerInfo(workOut.userId)
        }

        lifecycleScope.launch {
            if (currentUserId != null) {
                val isActive = withContext(Dispatchers.IO) {
                    try {
                        val doc = db.collection("users").document(currentUserId).get().await()
                        val user = doc.toObject(User::class.java)
                        user?.activeWorkOutId == workOut.id
                    } catch (e: Exception) { false }
                }
                updateFabState(isActive)
            } else {
                updateFabState(false)
            }
        }

        efabSelectRoutine.setOnClickListener {
            selectRoutine()
        }

        view.findViewById<FloatingActionButton>(R.id.fabShareQr).setOnClickListener {
            showQrDialog()
        }

        attachMenu()
    }

    private fun showQrDialog() {
        QrDisplayDialogFragment.newInstance(
            workoutId = workOut.id,
            workoutName = workOut.workOutName
        ).show(parentFragmentManager, "qr_dialog")
    }

    private fun attachMenu() {
        val host: MenuHost = requireActivity()
        host.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menu.clear()
                // Solo mostramos el botón de overflow si somos el propietario o si es otra rutina
                menuInflater.inflate(R.menu.menu_workout_detail, menu)
                view?.post {
                    overflowAnchor = requireActivity().findViewById(R.id.action_more)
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

    private fun resolveOverflowAnchor(): View {
        overflowAnchor?.let { return it }
        requireActivity().findViewById<View>(R.id.action_more)?.let {
            overflowAnchor = it
            return it
        }
        val contentRoot = requireActivity().findViewById<View>(android.R.id.content) as? ViewGroup
        if (contentRoot != null) {
            val fake = View(requireContext())
            val lp = FrameLayout.LayoutParams(1, 1, Gravity.TOP or Gravity.END)
            val dp = resources.displayMetrics.density
            lp.topMargin = (8 * dp).toInt()
            lp.marginEnd = (8 * dp).toInt()
            contentRoot.addView(fake, lp)
            overflowAnchor = fake
            return fake
        }
        return requireView()
    }

    private fun showActionsPopup(anchor: View) {
        val popup = PopupMenu(requireContext(), anchor, Gravity.END)
        popup.menuInflater.inflate(R.menu.menu_workout_actions, popup.menu)
        val menu = popup.menu

        val itemPublish = menu.findItem(R.id.action_publish_routine)
        val itemSave = menu.findItem(R.id.action_save_routine)
        val itemEdit = menu.findItem(R.id.action_edit_routine)
        val itemDelete = menu.findItem(R.id.action_delete_routine)

        if (isOwner) {
            // Acciones para el dueño
            itemSave.isVisible = false
            itemEdit.isVisible = true
            itemDelete.isVisible = true
            itemPublish.isVisible = true

            val publishTitle = if (workOut.isPublic) getString(R.string.menu_action_unpublish_routine) else getString(R.string.menu_action_publish_routine)
            itemPublish.title = publishTitle
        } else {
            // Acciones para visitante
            itemSave.isVisible = true
            itemEdit.isVisible = false
            itemDelete.isVisible = false
            itemPublish.isVisible = false
        }

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_publish_routine -> { togglePublishStatus(); true }
                R.id.action_edit_routine -> { onEdit(); true }
                R.id.action_delete_routine -> { confirmDelete(); true }
                R.id.action_save_routine -> { saveRoutineCopy(); true }
                else -> false
            }
        }
        popup.show()
    }

    private fun togglePublishStatus() {
        val newStatus = !workOut.isPublic
        db.collection("workOuts").document(workOut.id)
            .update("isPublic", newStatus)
            .addOnSuccessListener {
                workOut = workOut.copy(isPublic = newStatus)
                val msgId = if (newStatus) R.string.workout_msg_published else R.string.workout_msg_unpublished
                Toast.makeText(requireContext(), getString(msgId), Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Error updating status", Toast.LENGTH_SHORT).show()
            }
    }

    private fun onEdit() {
        if (!isOwner) {
            Toast.makeText(requireContext(), getString(R.string.workout_msg_no_permission), Toast.LENGTH_SHORT).show()
            return
        }
        val bundle = bundleOf("workoutId" to workOut.id)
        findNavController().navigate(R.id.addWorkOutFragment, bundle)
    }

    private fun confirmDelete() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.workout_delete_title))
            .setMessage(getString(R.string.workout_delete_msg))
            .setPositiveButton(getString(R.string.workout_delete_confirm)) { _, _ -> deleteRoutine() }
            .setNegativeButton(getString(R.string.workout_delete_cancel), null)
            .show()
    }

    private fun deleteRoutine() {
        if (!isOwner) {
            Toast.makeText(requireContext(), getString(R.string.workout_msg_no_permission), Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    // 1. Borrar ejercicios asociados
                    val exercisesSnap = db.collection("exercises")
                        .whereEqualTo("workoutId", workOut.id)
                        .get()
                        .await()

                    val batch = db.batch()
                    for (doc in exercisesSnap.documents) {
                        batch.delete(doc.reference)
                    }
                    // 2. Borrar la rutina
                    batch.delete(db.collection("workOuts").document(workOut.id))

                    // Ejecutar batch
                    batch.commit().await()
                }
                // Esto se ejecuta DESPUÉS de que la eliminación termine exitosamente
                Toast.makeText(requireContext(), getString(R.string.workout_msg_deleted), Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(requireContext(), getString(R.string.workout_msg_error_delete), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveRoutineCopy() {
        val app = requireActivity().application as MachApp
        val currentUserId = app.sessionManager.getUserId()
        if (currentUserId == null) {
            Toast.makeText(requireContext(), getString(R.string.workout_msg_login_required), Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            val resultOk = withContext(Dispatchers.IO) {
                try {
                    // 1. Clonar Workout
                    val newWorkout = workOut.copy(id = "", userId = currentUserId)
                    val newWorkoutRef = db.collection("workOuts").add(newWorkout).await()
                    val newWorkoutId = newWorkoutRef.id

                    // 2. Leer ejercicios originales
                    val exercisesSnap = db.collection("exercises")
                        .whereEqualTo("workoutId", workOut.id)
                        .get()
                        .await()

                    // 3. Clonar ejercicios con el nuevo ID
                    val batch = db.batch()
                    for (doc in exercisesSnap.documents) {
                        val ex = doc.toObject(Exercise::class.java)
                        if (ex != null) {
                            val newEx = ex.copy(id = "", workoutId = newWorkoutId)
                            val newExRef = db.collection("exercises").document()
                            batch.set(newExRef, newEx)
                        }
                    }
                    batch.commit().await()
                    true
                } catch (e: Exception) {
                    e.printStackTrace()
                    false
                }
            }

            if (resultOk) {
                Toast.makeText(requireContext(), getString(R.string.add_workout_toast_saved), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), getString(R.string.workout_msg_activation_error), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun selectRoutine() {
        val app = requireActivity().application as MachApp
        val userId = app.sessionManager.getUserId()

        if (userId == null) {
            Toast.makeText(requireContext(), getString(R.string.workout_msg_login_required), Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    db.collection("users").document(userId)
                        .update("activeWorkOutId", workOut.id)
                        .await()
                    true
                } catch (e: Exception) {
                    e.printStackTrace()
                    false
                }
            }

            if (ok) {
                Toast.makeText(requireContext(), getString(R.string.workout_msg_activated), Toast.LENGTH_SHORT).show()
                updateFabState(true)
                findNavController().navigate(R.id.calendarFragment)
            } else {
                Toast.makeText(requireContext(), getString(R.string.workout_msg_activation_error), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateFabState(isActive: Boolean) {
        if (!this::efabSelectRoutine.isInitialized) return

        if (isActive) {
            efabSelectRoutine.text = getString(R.string.workout_fab_active)
            efabSelectRoutine.backgroundTintList =
                ColorStateList.valueOf("#4CAF50".toColorInt()) // Verde
            efabSelectRoutine.setTextColor(Color.WHITE)
        } else {
            efabSelectRoutine.text = getString(R.string.workout_fab_select)
            efabSelectRoutine.backgroundTintList =
                ColorStateList.valueOf("#F44336".toColorInt()) // Rojo
            efabSelectRoutine.setTextColor(Color.WHITE)
        }
    }

    private fun loadOwnerInfo(userId: String) {
        lifecycleScope.launch {
            val user = withContext(Dispatchers.IO) {
                try {
                    val doc = db.collection("users").document(userId).get().await()
                    doc.toObject(User::class.java)
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
            }

            user?.let {
                tvOwnerInfo.text = getString(R.string.workout_owner_label, "@${it.username}")
                tvOwnerInfo.visibility = View.VISIBLE
            } ?: run {
                tvOwnerInfo.visibility = View.GONE
            }
        }
    }
}