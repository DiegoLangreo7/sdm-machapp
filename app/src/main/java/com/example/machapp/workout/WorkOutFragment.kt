package com.example.machapp.workout

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.navigation.fragment.findNavController
import com.example.machapp.MachApp
import com.example.machapp.R

class WorkOutFragment : Fragment() {

    private lateinit var recyclerVertical: RecyclerView
    private lateinit var groupAdapter: WorkOutGroupAdapter

    private val viewModel: WorkOutViewModel by viewModels {
        val app = (requireActivity().application as MachApp)
        WorkOutModelFactory(app.database.workOutDao(), app.sessionManager)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_work_out, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerVertical = view.findViewById(R.id.recyclerTypeWorkOut)
        recyclerVertical.layoutManager = LinearLayoutManager(requireContext())

        groupAdapter = WorkOutGroupAdapter(
            userGroupKey = WorkOutViewModel.USER_GROUP_KEY,
            onItemClick = { workOut -> openDetails(workOut) },
            onAddClick = { findNavController().navigate(R.id.action_workOutFragment_to_addWorkOutFragment)
            }
        )
        recyclerVertical.adapter = groupAdapter

        viewModel.groups.observe(viewLifecycleOwner) { grouped ->
            groupAdapter.submitGroups(grouped)
        }

        viewModel.loadFromDb()
    }

    private fun openDetails(item: WorkOut) {
        val action = WorkOutFragmentDirections.actionWorkOutFragmentToWorkOutDetailsFragment(item)
        findNavController().navigate(action)
    }
}
