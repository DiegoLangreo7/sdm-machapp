package com.example.machapp.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.databinding.FragmentProfileBinding
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by activityViewModels {
        val app = (requireActivity().application as MachApp)
        ProfileViewModelFactory(app.sessionManager, app.applicationContext)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Observar usando Flow
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.currentUser.collect { user ->
                if (user != null) {
                    binding.userName.text = user.fullName
                    binding.userNickname.text = "@${user.username}"
                } else {
                    if (isAdded) {
                        try {
                            findNavController().navigate(R.id.action_profileFragment_to_logInFragment)
                        } catch (_: Exception) { }
                    }
                }
            }
        }

        viewModel.loadCurrentUser()

        binding.logoutButton.setOnClickListener {
            viewModel.logout()
        }

        binding.editProfileCard.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_editProfileFragment)
        }
        binding.changeEmailCard.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_changeEmailFragment)
        }
        binding.changePasswordCard.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_changePasswordFragment)
        }

        binding.changeNotification.setOnClickListener {
            findNavController().navigate(
                R.id.action_profileFragment_to_notificationSettingsFragment
            )
        }


    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}