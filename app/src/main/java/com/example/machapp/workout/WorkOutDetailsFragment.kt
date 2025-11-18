package com.example.machapp.workout

import android.content.res.ColorStateList
import android.graphics.Color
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
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WorkOutDetailsFragment : Fragment(R.layout.fragment_work_out_details) {

    private lateinit var workOut: WorkOut
    private var isOwner: Boolean = false

    private lateinit var groupedAdapter: DayGroupedExerciseAdapter
    private lateinit var efabSelectRoutine: ExtendedFloatingActionButton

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
        val currentUserId = app.sessionManager.getUserId()
        isOwner = workOut.userId == currentUserId

        activity?.title = workOut.workOutName

        val rv = view.findViewById<RecyclerView>(R.id.rvExercises)
        efabSelectRoutine = view.findViewById(R.id.efabSelectRoutine)

        groupedAdapter = DayGroupedExerciseAdapter()
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = groupedAdapter

        viewModel.grouped.observe(viewLifecycleOwner) { groupedAdapter.submit(it) }

        val daysOfWeek = resources.getStringArray(R.array.days_of_week)
        viewModel.loadForWorkout(workOut.id, daysOfWeek)

        lifecycleScope.launch {
            val isActive = withContext(Dispatchers.IO) {
                val user = app.database.userDao().findById(currentUserId)
                user?.activeWorkOutId == workOut.id
            }
            updateFabState(isActive)
        }

        efabSelectRoutine.setOnClickListener {
            selectRoutine()
        }

        attachMenu()
    }

    private fun attachMenu() {
        val host: MenuHost = requireActivity()
        host.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menu.clear()
                if (isOwner) {
                    menuInflater.inflate(R.menu.menu_workout_detail, menu)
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
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_edit_routine -> { onEdit(); true }
                R.id.action_delete_routine -> { confirmDelete(); true }
                R.id.action_select_routine -> { selectRoutine(); true }
                else -> false
            }
        }
        popup.show()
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
        val app = requireActivity().application as MachApp
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                app.database.workOutDao().delete(workOut)
            }
            Toast.makeText(requireContext(), getString(R.string.workout_msg_deleted), Toast.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }
    }

    private fun selectRoutine() {
        val app = requireActivity().application as MachApp
        val userId = app.sessionManager.getUserId()

        if (userId <= 0L) {
            Toast.makeText(requireContext(), getString(R.string.workout_msg_login_required), Toast.LENGTH_SHORT).show()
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
                ColorStateList.valueOf(Color.parseColor("#4CAF50")) // Verde
            efabSelectRoutine.setTextColor(Color.WHITE)
        } else {
            efabSelectRoutine.text = getString(R.string.workout_fab_select)
            efabSelectRoutine.backgroundTintList =
                ColorStateList.valueOf(Color.parseColor("#F44336")) // Rojo
            efabSelectRoutine.setTextColor(Color.WHITE)
        }
    }
}