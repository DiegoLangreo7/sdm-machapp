package com.example.machapp

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.machapp.auth.AuthViewModel
import com.example.machapp.data.SessionManager
import com.google.firebase.auth.FirebaseAuth

class StartFragment : Fragment(R.layout.fragment_empty) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sessionManager = (requireActivity().application as MachApp).sessionManager
        val nav = findNavController()

        val auth = FirebaseAuth.getInstance()
        val currentUser = auth.currentUser

        if (currentUser != null) {
            if (sessionManager.getUserId().isNullOrEmpty()) {
                sessionManager.saveUserId(currentUser.uid)
            }

            try {
                nav.navigate(R.id.mainMenuFragment)
            } catch (e: Exception) {
                nav.navigate(R.id.logInFragment)
            }

        } else {
            sessionManager.clear()
            nav.navigate(R.id.logInFragment)
        }
    }
}