package com.example.machapp.profile

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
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
    ): View? {
        _binding = FragmentChangePasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Observar el resultado
        viewModel.updateResult.observe(viewLifecycleOwner) { result ->
            when (result) {
                UpdateResult.SUCCESS -> {
                    Toast.makeText(context, "Contraseña actualizada", Toast.LENGTH_SHORT).show()
                    viewModel.clearUpdateResult()
                    findNavController().popBackStack()
                }
                UpdateResult.FAIL_WRONG_PASSWORD -> {
                    Toast.makeText(context, "La contraseña actual es incorrecta", Toast.LENGTH_SHORT).show()
                    viewModel.clearUpdateResult()
                }
                UpdateResult.FAIL_PASSWORD_IS_SAME -> {
                    Toast.makeText(context, "La nueva contraseña no puede ser igual a la anterior.", Toast.LENGTH_SHORT).show()
                    viewModel.clearUpdateResult()
                }
                UpdateResult.FAIL_UNKNOWN -> {
                    Toast.makeText(context, "Error al actualizar", Toast.LENGTH_SHORT).show()
                    viewModel.clearUpdateResult()
                }
                else -> { /* No hacer nada si es null */ }
            }
        }

        binding.saveNewPasswordButton.setOnClickListener {
            val currentPass = binding.currentPasswordEditText.text.toString().trim()
            val newPass = binding.newPasswordEditText.text.toString().trim()
            val confirmPass = binding.confirmPasswordEditText.text.toString().trim()

            if (currentPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
                Toast.makeText(context, "Rellena todos los campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (newPass != confirmPass) {
                Toast.makeText(context, "Las nuevas contraseñas no coinciden", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val passwordErrors = ValidationUtils.getPasswordErrors(newPass)
            if (passwordErrors.isNotEmpty()) {
                // Muestra el primer error de la lista
                Toast.makeText(context, passwordErrors.first(), Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            viewModel.updatePassword(currentPass, newPass)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        // Reseteamos el LiveData si el usuario sale sin guardar
        viewModel.clearUpdateResult()
    }
}