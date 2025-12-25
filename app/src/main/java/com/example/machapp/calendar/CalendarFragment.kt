package com.example.machapp.calendar

import android.os.Bundle
import android.os.Parcelable
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import coil.load
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.workout.Exercise
import com.example.machapp.workout.WorkOut
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

class CalendarFragment : Fragment() {

    private lateinit var tvHeader: TextView
    private lateinit var tvSelectedDate: TextView
    private lateinit var svExercises: ScrollView
    private lateinit var llExercisesContainer: LinearLayout

    private var allExercises: List<Exercise> = emptyList()
    private var activeRoutine: WorkOut? = null

    private var selectedDayMillis: Long = System.currentTimeMillis()

    // Estado "realizado" por día + ejercicio (memoria)
    private val doneMap: MutableMap<String, Boolean> = mutableMapOf()

    // Swipe manual
    private var downX = 0f
    private var downY = 0f
    private val swipeThresholdPx = 120

    private val viewModel: CalendarViewModel by viewModels {
        CalendarViewModelFactory()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_calendar, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvHeader = view.findViewById(R.id.tvHeader)
        tvSelectedDate = view.findViewById(R.id.tvSelectedDate)
        svExercises = view.findViewById(R.id.svExercises)
        llExercisesContainer = view.findViewById(R.id.llExercisesContainer)

        tvHeader.setOnClickListener { onHeaderClick() }

        // Swipe sobre el ScrollView (devolvemos false para permitir scroll vertical)
        svExercises.setOnTouchListener { _, event ->
            handleSwipe(event)
            false
        }

        val app = requireActivity().application as MachApp
        val userId = app.sessionManager.getUserId()

        if (userId.isNullOrEmpty()) {
            tvHeader.text = getString(R.string.calendar_login_prompt)
            renderExercises(emptyList())
            return
        }

        updateSelectedDateLabel()
        showExercisesForMillis(selectedDayMillis)

        viewModel.exercises.observe(viewLifecycleOwner) { list ->
            allExercises = list
            showExercisesForMillis(selectedDayMillis)
        }

        viewModel.activeRoutine.observe(viewLifecycleOwner) { routine ->
            activeRoutine = routine
            updateHeader()
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { msg ->
            if (msg != null) {
                tvHeader.text = msg
                renderExercises(emptyList())
            }
        }

        viewModel.loadForUser(userId)
    }

    private fun handleSwipe(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
            }
            MotionEvent.ACTION_UP -> {
                val diffX = event.x - downX
                val diffY = event.y - downY

                // Detectar swipe horizontal claro (no confundir con scroll vertical)
                if (abs(diffX) > abs(diffY) && abs(diffX) > swipeThresholdPx) {
                    if (diffX < 0) {
                        goToNextDay()
                    } else {
                        goToPreviousDay()
                    }
                }
            }
        }
    }

    private fun goToPreviousDay() {
        selectedDayMillis = Calendar.getInstance().apply {
            timeInMillis = selectedDayMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }.timeInMillis

        updateSelectedDateLabel()
        showExercisesForMillis(selectedDayMillis)
    }

    private fun goToNextDay() {
        selectedDayMillis = Calendar.getInstance().apply {
            timeInMillis = selectedDayMillis
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis

        updateSelectedDateLabel()
        showExercisesForMillis(selectedDayMillis)
    }

    private fun updateSelectedDateLabel() {
        // Localizado según idioma del dispositivo
        val sdf = SimpleDateFormat("EEEE, dd/MM/yyyy", Locale.getDefault())
        tvSelectedDate.text = sdf.format(selectedDayMillis)
    }

    private fun showExercisesForMillis(millis: Long) {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val dayCode = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "MON"
            Calendar.TUESDAY -> "TUE"
            Calendar.WEDNESDAY -> "WED"
            Calendar.THURSDAY -> "THU"
            Calendar.FRIDAY -> "FRI"
            Calendar.SATURDAY -> "SAT"
            Calendar.SUNDAY -> "SUN"
            else -> ""
        }

        val exercisesForDay = allExercises.filter { it.dayCode.equals(dayCode, true) }
        updateHeader()
        renderExercises(exercisesForDay)
    }

    private fun renderExercises(exercises: List<Exercise>) {
        llExercisesContainer.removeAllViews()

        val inflater = LayoutInflater.from(requireContext())

        for (ex in exercises) {
            val item = inflater.inflate(R.layout.item_exercise_calendar, llExercisesContainer, false)

            val ivPhoto = item.findViewById<ImageView>(R.id.ivExercisePhoto)
            val tvName = item.findViewById<TextView>(R.id.tvExerciseName)
            val cbDone = item.findViewById<CheckBox>(R.id.cbDone)

            tvName.text = ex.title

            ivPhoto.load(ex.imagenUrl) {
                crossfade(true)
                placeholder(R.drawable.baseline_home_24)
                error(R.drawable.baseline_home_24)
            }

            // Estado "done" por día + ejercicio
            val key = doneKeyFor(ex, selectedDayMillis)
            cbDone.setOnCheckedChangeListener(null)
            cbDone.isChecked = doneMap[key] == true

            cbDone.setOnCheckedChangeListener { _, checked ->
                doneMap[key] = checked
                // Aquí podréis persistir (Firestore/DataStore) si lo necesitáis
            }

            item.setOnClickListener {
                cbDone.isChecked = !cbDone.isChecked
            }

            llExercisesContainer.addView(item)
        }
    }

    private fun updateHeader() {
        tvHeader.text = activeRoutine?.workOutName ?: getString(R.string.calendar_header_inactive)
    }

    private fun onHeaderClick() {
        val nav = findNavController()
        activeRoutine?.let {
            nav.navigate(
                R.id.workOutDetailsFragment,
                Bundle().apply { putParcelable("arg_workout", it as Parcelable) }
            )
        } ?: nav.navigate(R.id.workOutFragment)
    }

    private fun doneKeyFor(ex: Exercise, millis: Long): String {
        val dayKey = SimpleDateFormat("yyyyMMdd", Locale.US).format(millis)
        return "$dayKey:${ex.id}"
    }
}
