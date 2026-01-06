package com.example.machapp.profile

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.machapp.databinding.FragmentEditProfileBinding
import com.example.machapp.R

class EditProfileFragment : Fragment() {

    private var _binding: FragmentEditProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEditProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.currentUser.observe(viewLifecycleOwner) { user ->
            if (user != null) {
                binding.nameEditText.setText(user.fullName)
                binding.nicknameEditText.setText(user.username)
            }
        }

        viewModel.updateResult.observe(viewLifecycleOwner) { result ->
            if (result == UpdateResult.SUCCESS) {
                Toast.makeText(context, R.string.edit_profile_success, Toast.LENGTH_SHORT).show()
                viewModel.clearUpdateResult()
                findNavController().popBackStack()
            } else if (result != null) {
                binding.nameInputLayout.error = getString(R.string.edit_profile_error)
                viewModel.clearUpdateResult()
            }
        }


        binding.saveChangesButton.setOnClickListener {
            clearErrors()

            val fullName = binding.nameEditText.text.toString().trim()
            val username = binding.nicknameEditText.text.toString().trim()

            if (!validateFields(fullName, username)) {
                return@setOnClickListener
            }

            viewModel.updateUserProfile(fullName, username)
        }
    }

    private fun clearErrors() {
        binding.nameInputLayout.error = null
        binding.nicknameInputLayout.error = null
    }

    private fun validateFields(fullName: String, username: String): Boolean {
        var isValid = true

        if (fullName.isEmpty()) {
            binding.nameInputLayout.error = getString(R.string.add_workout_error_required)
            isValid = false
        }

        if (username.isEmpty()) {
            binding.nicknameInputLayout.error = getString(R.string.add_workout_error_required)
            isValid = false
        }

        return isValid
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}