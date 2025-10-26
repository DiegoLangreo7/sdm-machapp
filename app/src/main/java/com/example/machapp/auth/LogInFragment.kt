package com.example.machapp.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.databinding.FragmentLogInBinding

class LogInFragment : Fragment() {

    private var _binding: FragmentLogInBinding? = null
    private val binding get() = _binding!!

    // Inyectar el ViewModel
    private val viewModel: AuthViewModel by viewModels {
        val app = (requireActivity().application as MachApp)
        AuthViewModelFactory(app.database.userDao(), app.sessionManager)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLogInBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Observar el resultado del login
        viewModel.authResult.observe(viewLifecycleOwner) { result ->
            when (result) {
                AuthResult.SUCCESS -> {
                    Toast.makeText(context, "Inicio de sesión exitoso", Toast.LENGTH_SHORT).show()
                    findNavController().navigate(R.id.action_logInFragment_to_mainMenuFragment)
                }
                AuthResult.FAIL_INVALID_CREDENTIALS -> {
                    Toast.makeText(context, "Email o contraseña incorrectos.", Toast.LENGTH_SHORT).show()
                }
                else -> {
                    // Manejar otros errores si es necesario
                    Toast.makeText(context, "Error desconocido.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.loginButton.setOnClickListener {
            val email = binding.emailEditText.text.toString().trim()
            val password = binding.passwordEditText.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(context, "Por favor, rellena todos los campos.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // --- Lógica de LOGIN REAL ---
            viewModel.login(email, password)
        }

        binding.signUpPrompt.setOnClickListener {
            findNavController().navigate(R.id.action_logInFragment_to_signUpFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}