package com.example.machapp

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController

class StartFragment : Fragment(R.layout.fragment_empty) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sessionManager = (requireActivity().application as MachApp).sessionManager
        val nav = findNavController()

        if (sessionManager.getUserId() != 0L) {
            nav.navigate(R.id.mainMenuFragment) // Usuario ya logueado
        } else {
            nav.navigate(R.id.logInFragment)    // No hay sesión
        }
    }
}