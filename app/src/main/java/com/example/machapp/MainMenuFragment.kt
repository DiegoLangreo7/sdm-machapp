package com.example.machapp

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.View
import androidx.cardview.widget.CardView
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController

// TODO: Rename parameter arguments, choose names that match
// the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
private const val ARG_PARAM1 = "param1"
private const val ARG_PARAM2 = "param2"

/**
 * A simple [Fragment] subclass.
 * Use the [MainMenuFragment.newInstance] factory method to
 * create an instance of this fragment.
 */
class MainMenuFragment : Fragment(R.layout.fragment_main_menu) {
    private val viewModel by activityViewModels<MainViewModel>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val cardWorkOut = view.findViewById<CardView>(R.id.cardWorkOut)
        val cardCalendar = view.findViewById<CardView>(R.id.cardCalendar)
        val cardProgess = view.findViewById<CardView>(R.id.cardProgress)
        val cardProfile = view.findViewById<CardView>(R.id.cardProfile)

        cardWorkOut.setOnClickListener {
            navegarA(1)
        }

        cardCalendar.setOnClickListener {
            navegarA(2)
        }

        cardProgess.setOnClickListener {
            navegarA(3)
        }

        cardProfile.setOnClickListener {
            navegarA(4)
        }

    }

    private fun navegarA(cardId: Int){
        when (cardId){
            1 -> {val action = MainMenuFragmentDirections.actionMainMenuFragmentToWorkOutFragment()
                findNavController().navigate(action)}
            2 -> {val action = MainMenuFragmentDirections.actionMainMenuFragmentToCalendarFragment()
                findNavController().navigate(action)}
            3 -> {val action = MainMenuFragmentDirections.actionMainMenuFragmentToProgressFragment()
                findNavController().navigate(action)}
            4 -> {val action = MainMenuFragmentDirections.actionMainMenuFragmentToProfileFragment()
                findNavController().navigate(action)}
        }
    }
}