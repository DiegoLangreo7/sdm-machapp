package com.example.machapp.profile

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.machapp.R
import com.example.machapp.databinding.FragmentChangePasswordBinding
import com.example.machapp.util.ValidationUtils

class ChangePasswordFragment : Fragment() {

    private var _binding: FragmentChangePasswordBinding? = null
    private val binding get() = _binding!!

    // Compartir ViewModel
    private val viewModel: ProfileViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChangePasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Observar estado de carga
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.saveNewPasswordButton.isEnabled = !isLoading
            binding.saveNewPasswordButton.text = if (isLoading) {
                getString(R.string.change_password_processing)
            } else {
                getString(R.string.change_password_button_save)
            }

            binding.currentPasswordInputLayout.isEnabled = !isLoading
            binding.newPasswordInputLayout.isEnabled = !isLoading
            binding.confirmPasswordInputLayout.isEnabled = !isLoading
        }

        // Observar el resultado
        viewModel.updateResult.observe(viewLifecycleOwner) { result ->
            when (result) {
                UpdateResult.SUCCESS -> {
                    Toast.makeText(context, R.string.change_password_success, Toast.LENGTH_SHORT).show()
                    viewModel.clearUpdateResult()
                    findNavController().popBackStack()
                }
                UpdateResult.FAIL_WRONG_PASSWORD -> {
                    binding.currentPasswordInputLayout.error = getString(R.string.change_email_wrong_password)
                    viewModel.clearUpdateResult()
                }
                UpdateResult.FAIL_PASSWORD_IS_SAME -> {
                    binding.newPasswordInputLayout.error = getString(R.string.change_password_same_password)
                    viewModel.clearUpdateResult()
                }
                UpdateResult.FAIL_UNKNOWN -> {
                    binding.newPasswordInputLayout.error = getString(R.string.change_email_error_unknown)
                    viewModel.clearUpdateResult()
                }
                else -> { /* No hacer nada si es null */ }
            }
        }

        binding.saveNewPasswordButton.setOnClickListener {
            clearErrors()

            val currentPass = binding.currentPasswordEditText.text.toString().trim()
            val newPass = binding.newPasswordEditText.text.toString().trim()
            val confirmPass = binding.confirmPasswordEditText.text.toString().trim()

            if (!validateFields(currentPass, newPass, confirmPass)) {
                return@setOnClickListener
            }

            viewModel.updatePassword(currentPass, newPass)
        }
    }

    private fun clearErrors() {
        binding.currentPasswordInputLayout.error = null
        binding.newPasswordInputLayout.error = null
        binding.confirmPasswordInputLayout.error = null
    }

    private fun validateFields(currentPass: String, newPass: String, confirmPass: String): Boolean {
        var isValid = true

        if (currentPass.isEmpty()) {
            binding.currentPasswordInputLayout.error = getString(R.string.add_workout_error_required)
            isValid = false
        }

        if (newPass.isEmpty()) {
            binding.newPasswordInputLayout.error = getString(R.string.add_workout_error_required)
            isValid = false
        } else {
            val passwordErrors = ValidationUtils.getPasswordErrors(newPass)
            if (passwordErrors.isNotEmpty()) {
                binding.newPasswordInputLayout.error = passwordErrors.first()
                isValid = false
            }
        }

        if (confirmPass.isEmpty()) {
            binding.confirmPasswordInputLayout.error = getString(R.string.add_workout_error_required)
            isValid = false
        } else if (newPass != confirmPass) {
            binding.confirmPasswordInputLayout.error = getString(R.string.change_password_mismatch)
            isValid = false
        }

        return isValid
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        // Reseteamos el LiveData si el usuario sale sin guardar
        viewModel.clearUpdateResult()
    }
}