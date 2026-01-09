package com.example.machapp.profile

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.machapp.R
import com.example.machapp.databinding.FragmentNotificationSettingsBinding
import com.example.machapp.calendar.ReminderScheduler
import com.example.machapp.calendar.MorningTrainingReminderWorker
import com.example.machapp.calendar.EveningTrainingReminderWorker
import com.example.machapp.calendar.NotificationPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

class NotificationSettingsFragment :
    Fragment(R.layout.fragment_notification_settings) {

    private var _binding: FragmentNotificationSettingsBinding? = null
    private val binding get() = _binding!!

    private lateinit var preferences: NotificationPreferences

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentNotificationSettingsBinding.bind(view)

        preferences = NotificationPreferences(requireContext())

        observePreferences()
        setupClicks()
    }

    private fun observePreferences() {
        viewLifecycleOwner.lifecycleScope.launch {
            val (hour, minute) = preferences.morningTime.first()
            binding.tvMorningTime.text = formatTime(hour, minute)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val (hour, minute) = preferences.eveningTime.first()
            binding.tvEveningTime.text = formatTime(hour, minute)
        }
    }

    private fun setupClicks() {
        binding.morningNotificationCard.setOnClickListener {
            openTimePicker(
                isMorning = true
            )
        }

        binding.eveningNotificationCard.setOnClickListener {
            openTimePicker(
                isMorning = false
            )
        }
    }

    private fun openTimePicker(isMorning: Boolean) {
        viewLifecycleOwner.lifecycleScope.launch {
            val (hour, minute) =
                if (isMorning) {
                    preferences.morningTime.first()
                } else {
                    preferences.eveningTime.first()
                }

            TimePickerDialog(
                requireContext(),
                { _, newHour, newMinute ->
                    onTimeSelected(isMorning, newHour, newMinute)
                },
                hour,
                minute,
                true
            ).show()
        }
    }

    private fun onTimeSelected(isMorning: Boolean, hour: Int, minute: Int) {
        viewLifecycleOwner.lifecycleScope.launch {
            if (isMorning) {
                preferences.setMorningTime(hour, minute)
                binding.tvMorningTime.text = formatTime(hour, minute)

                ReminderScheduler.schedule(
                    requireContext(),
                    "morning_training_reminder",
                    MorningTrainingReminderWorker::class.java,
                    hour,
                    minute
                )
            } else {
                preferences.setEveningTime(hour, minute)
                binding.tvEveningTime.text = formatTime(hour, minute)

                ReminderScheduler.schedule(
                    requireContext(),
                    "evening_training_reminder",
                    EveningTrainingReminderWorker::class.java,
                    hour,
                    minute
                )
            }
        }
    }

    private fun formatTime(hour: Int, minute: Int): String {
        return String.format(
            Locale.getDefault(),
            "%02d:%02d",
            hour,
            minute
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
