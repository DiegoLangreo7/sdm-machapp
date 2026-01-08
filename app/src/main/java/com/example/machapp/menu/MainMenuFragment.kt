package com.example.machapp.menu

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.profile.ProfileViewModel
import com.example.machapp.profile.ProfileViewModelFactory
import kotlinx.coroutines.launch

class MainMenuFragment : Fragment(R.layout.fragment_main_menu) {

    private val profileViewModel: ProfileViewModel by activityViewModels {
        val app = (requireActivity().application as MachApp)
        ProfileViewModelFactory(app.sessionManager, app.applicationContext)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Referencias a las vistas
        val cardWorkOut = view.findViewById<CardView>(R.id.cardWorkOut)
        val cardCalendar = view.findViewById<CardView>(R.id.cardCalendar)
        val cardProgress = view.findViewById<CardView>(R.id.cardProgress) // Corregido typo: cardProgess -> cardProgress (si aplica)
        val cardProfile = view.findViewById<CardView>(R.id.cardProfile)
        val tvWelcome = view.findViewById<TextView>(R.id.textViewWelcome)

        // Observar datos del usuario
        viewLifecycleOwner.lifecycleScope.launch {
            profileViewModel.currentUser.collect { user ->
                if (user != null) {
                    tvWelcome.text = getString(R.string.main_menu_greeting, user.fullName)
                } else {
                    tvWelcome.text = getString(R.string.main_menu_welcome_preview)
                }
            }
        }

        // Cargar usuario
        profileViewModel.loadCurrentUser()

        // Listeners de navegación
        cardWorkOut.setOnClickListener {
            navegarA(1)
        }

        cardCalendar.setOnClickListener {
            navegarA(2)
        }

        cardProgress.setOnClickListener {
            navegarA(3)
        }

        cardProfile.setOnClickListener {
            navegarA(4)
        }
    }

    private fun navegarA(cardId: Int) {
        when (cardId) {
            1 -> {
                val action = MainMenuFragmentDirections.actionMainMenuFragmentToWorkOutFragment()
                findNavController().navigate(action)
            }
            2 -> {
                val action = MainMenuFragmentDirections.actionMainMenuFragmentToCalendarFragment()
                findNavController().navigate(action)
            }
            3 -> {
                val action = MainMenuFragmentDirections.actionMainMenuFragmentToProgressFragment()
                findNavController().navigate(action)
            }
            4 -> {
                val action = MainMenuFragmentDirections.actionMainMenuFragmentToProfileFragment()
                findNavController().navigate(action)
            }
        }
    }
}