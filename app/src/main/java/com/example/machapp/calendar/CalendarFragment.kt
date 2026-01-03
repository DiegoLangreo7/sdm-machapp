package com.example.machapp.calendar

import android.os.Bundle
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

    private var selectedDayMillis: Long = System.currentTimeMillis()
    private var userId: String? = null
    private var currentExercises: List<Exercise> = emptyList()

    private var activeWorkout: WorkOut? = null

    private var downX = 0f
    private var downY = 0f
    private val swipeThresholdPx = 120

    private val viewModel: CalendarViewModel by viewModels()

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

        val app = requireActivity().application as MachApp
        userId = app.sessionManager.getUserId()

        updateSelectedDateLabel()

        svExercises.setOnTouchListener { _, event ->
            handleSwipe(event)
            false
        }

        userId?.let { viewModel.loadForUser(it) }

        viewModel.activeWorkout.observe(viewLifecycleOwner) {workout ->
            activeWorkout = workout
            tvHeader.text =
                workout?.workOutName ?: getString(R.string.calendar_header_inactive)
        }
        tvHeader.setOnClickListener {
            val workout = activeWorkout ?: return@setOnClickListener

            val args = Bundle().apply {
                putParcelable("arg_workout", workout)
            }

            findNavController().navigate(
                R.id.workOutDetailsFragment,
                args
            )
        }

        viewModel.exercises.observe(viewLifecycleOwner) {
            currentExercises = it
            refreshDay()
        }

        viewModel.doneMap.observe(viewLifecycleOwner) {
            renderExercises()
        }
    }

    private fun refreshDay() {
        val dateKey = dateKey(selectedDayMillis)
        userId?.let { viewModel.loadDoneStatus(it, dateKey) }
        renderExercises()
    }

    private fun renderExercises() {
        llExercisesContainer.removeAllViews()

        val cal = Calendar.getInstance().apply { timeInMillis = selectedDayMillis }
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

        val dateKey = dateKey(selectedDayMillis)
        val inflater = LayoutInflater.from(requireContext())

        currentExercises
            .filter { it.dayCode.equals(dayCode, true) }
            .forEach { ex ->
                val item = inflater.inflate(
                    R.layout.item_exercise_calendar,
                    llExercisesContainer,
                    false
                )

                val tvName = item.findViewById<TextView>(R.id.tvExerciseName)
                val tvDesc = item.findViewById<TextView>(R.id.tvExerciseDescription)
                val ivPhoto = item.findViewById<ImageView>(R.id.ivExercisePhoto)
                val cbDone = item.findViewById<CheckBox>(R.id.cbDone)

                tvName.text = ex.title
                tvDesc.text = buildExerciseDescription(ex)

                ivPhoto.load(ex.imagenUrl)

                val key = "${dateKey}_${ex.id}"
                cbDone.setOnCheckedChangeListener(null)
                cbDone.isChecked = viewModel.doneMap.value?.get(key) == true
                cbDone.setOnCheckedChangeListener { _, checked ->
                    userId?.let {
                        viewModel.saveDoneStatus(it, dateKey, ex.id, checked)
                    }
                }

                llExercisesContainer.addView(item)
            }
    }

    private fun buildExerciseDescription(exercise: Exercise): String {
        return if (exercise.exerciseType == "TIME") {
            "${exercise.durationMinutes} min"
        } else {
            val seriesPart = "${exercise.sets}x${exercise.repsPerSet}"
            val restPart =
                if (exercise.restSeconds > 0) " · descanso ${exercise.restSeconds} s" else ""
            seriesPart + restPart
        }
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
                if (abs(diffX) > abs(diffY) && abs(diffX) > swipeThresholdPx) {
                    if (diffX < 0) goToNextDay() else goToPreviousDay()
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
        refreshDay()
    }

    private fun goToNextDay() {
        selectedDayMillis = Calendar.getInstance().apply {
            timeInMillis = selectedDayMillis
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        updateSelectedDateLabel()
        refreshDay()
    }

    private fun updateSelectedDateLabel() {
        val sdf = SimpleDateFormat("EEEE, dd/MM/yyyy", Locale.getDefault())
        tvSelectedDate.text = sdf.format(selectedDayMillis)
    }

    private fun dateKey(millis: Long): String =
        SimpleDateFormat("yyyyMMdd", Locale.US).format(millis)
}
