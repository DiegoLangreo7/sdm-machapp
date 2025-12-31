package com.example.machapp.profile

import java.io.File
import java.io.FileOutputStream
import android.net.Uri
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.machapp.databinding.FragmentEditProfileBinding
import androidx.activity.result.contract.ActivityResultContracts
import coil.load
import com.example.machapp.R

class EditProfileFragment : Fragment() {

    private var _binding: FragmentEditProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by activityViewModels()

    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { sourceUri: Uri? ->
        sourceUri?.let {
            try {
                val userId = viewModel.currentUser.value?.id
                if (userId.isNullOrEmpty()) {
                    Toast.makeText(context, R.string.edit_profile_session_error, Toast.LENGTH_SHORT).show()
                    return@let
                }
                val fileName = "profile_${userId}.jpg"
                val destinationFile = File(requireContext().filesDir, fileName)
                val inputStream = requireActivity().contentResolver.openInputStream(sourceUri)
                val outputStream = FileOutputStream(destinationFile)

                inputStream?.use { input ->
                    outputStream.use { output ->
                        input.copyTo(output)
                    }
                }

                val newFileUri = Uri.fromFile(destinationFile)

                binding.profileImageEdit.load(newFileUri) {
                    placeholder(R.drawable.baseline_account_circle_24)
                    error(R.drawable.baseline_account_circle_24)
                    memoryCacheKey(newFileUri.toString() + System.currentTimeMillis())
                    diskCacheKey(newFileUri.toString() + System.currentTimeMillis())
                }

                viewModel.updateProfileImage(newFileUri.toString())

            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, R.string.edit_profile_image_error, Toast.LENGTH_SHORT).show()
            }
        }
    }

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

        viewModel.profileImageUri.observe(viewLifecycleOwner) { uriString ->
            if (uriString != null) {
                binding.profileImageEdit.load(Uri.parse(uriString)) {
                    placeholder(R.drawable.baseline_account_circle_24)
                    error(R.drawable.baseline_account_circle_24)
                }
            } else {
                binding.profileImageEdit.setImageResource(R.drawable.baseline_account_circle_24)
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

        binding.changeProfileImageButton.setOnClickListener {
            galleryLauncher.launch("image/*")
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