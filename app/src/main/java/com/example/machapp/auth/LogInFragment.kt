package com.example.machapp.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.databinding.FragmentLogInBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class LogInFragment : Fragment() {

    private var _binding: FragmentLogInBinding? = null
    private val binding get() = _binding!!

    // Guardamos las credenciales para poder reenviar el email si es necesario
    private var lastEmail: String = ""
    private var lastPassword: String = ""

    // Inyectar el ViewModel
    private val viewModel: AuthViewModel by viewModels {
        val app = (requireActivity().application as MachApp)
        AuthViewModelFactory(app.sessionManager)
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

        // Observar el resultado del login usando Flow
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.authResult.collect { result ->
                when (result) {
                    AuthResult.SUCCESS -> {
                        Toast.makeText(context, R.string.login_success, Toast.LENGTH_SHORT).show()
                        findNavController().navigate(R.id.action_logInFragment_to_mainMenuFragment)
                    }
                    AuthResult.FAIL_INVALID_CREDENTIALS -> {
                        binding.emailInputLayout.error = getString(R.string.login_invalid_credentials)
                        binding.passwordInputLayout.error = " "
                    }
                    AuthResult.FAIL_EMAIL_NOT_VERIFIED -> {
                        showEmailNotVerifiedDialog()
                    }
                    AuthResult.SUCCESS_VERIFICATION_SENT -> {
                        Toast.makeText(context, R.string.login_verification_resent, Toast.LENGTH_LONG).show()
                    }
                    AuthResult.FAIL_UNKNOWN -> {
                        binding.emailInputLayout.error = getString(R.string.login_error_unknown)
                    }
                    else -> { }
                }
            }
        }

        binding.loginButton.setOnClickListener {
            clearErrors()

            val email = binding.emailEditText.text.toString().trim()
            val password = binding.passwordEditText.text.toString().trim()

            if (!validateFields(email, password)) {
                return@setOnClickListener
            }

            // Guardar credenciales por si necesitamos reenviar verificación
            lastEmail = email
            lastPassword = password

            // --- Lógica de LOGIN REAL ---
            viewModel.login(email, password)
        }

        binding.signUpPrompt.setOnClickListener {
            findNavController().navigate(R.id.action_logInFragment_to_signUpFragment)
        }
    }

    private fun clearErrors() {
        binding.emailInputLayout.error = null
        binding.passwordInputLayout.error = null
    }

    private fun validateFields(email: String, password: String): Boolean {
        var isValid = true

        if (email.isEmpty()) {
            binding.emailInputLayout.error = getString(R.string.add_workout_error_required)
            isValid = false
        }

        if (password.isEmpty()) {
            binding.passwordInputLayout.error = getString(R.string.add_workout_error_required)
            isValid = false
        }

        return isValid
    }

    private fun showEmailNotVerifiedDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.login_verification_required_title)
            .setMessage(R.string.login_verification_required_message)
            .setPositiveButton(R.string.login_verification_resend) { dialog, _ ->
                dialog.dismiss()
                // Reenviar email de verificación
                if (lastEmail.isNotEmpty() && lastPassword.isNotEmpty()) {
                    viewModel.resendVerificationEmail(lastEmail, lastPassword)
                }
            }
            .setNegativeButton(R.string.login_verification_cancel) { dialog, _ ->
                dialog.dismiss()
            }
            .setCancelable(true)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}