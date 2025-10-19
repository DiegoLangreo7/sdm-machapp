package com.example.machapp

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.View
import android.widget.Toast
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class WorkOutFragment : Fragment(R.layout.fragment_work_out) {

    private lateinit var recyclerVertical: RecyclerView
    private lateinit var groupAdapter: WorkOutGroupAdapter

    private val viewModel: WorkOutViewModel by activityViewModels {
        val app = requireActivity().application as MachApp
        WorkOutModelFactory(app.database.workOutDao())
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerVertical = view.findViewById(R.id.recyclerTypeWorkOut)
        recyclerVertical.layoutManager = LinearLayoutManager(requireContext())

        groupAdapter = WorkOutGroupAdapter(
            onItemClick = { item ->
                Toast.makeText(requireContext(), "Seleccionado: ${item.workOutName}", Toast.LENGTH_SHORT).show()
            }
        )
        recyclerVertical.adapter = groupAdapter

        viewModel.groups.observe(viewLifecycleOwner) { grouped ->
            groupAdapter.submitGroups(grouped)
        }
    }
}