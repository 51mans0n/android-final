package com.example.weatherapp.presentation

import android.app.SearchManager
import android.content.Context
import android.database.MatrixCursor
import android.os.Bundle
import android.provider.BaseColumns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SearchView
import android.widget.SimpleCursorAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.weatherapp.databinding.FragmentWeatherListBinding
import javax.inject.Inject

class WeatherListFragment : Fragment() {

    private var _binding: FragmentWeatherListBinding? = null
    private val binding
        get() = _binding ?: throw RuntimeException("FragmentWeatherListBinding is null")

    private lateinit var adapter: MyListAdapter
    private lateinit var searchAdapter: SimpleCursorAdapter

    @Inject
    lateinit var viewModelFactory: WeatherViewModelFactory

    private val viewModel by lazy {
        ViewModelProvider(this, viewModelFactory)[WeatherViewModel::class.java]
    }

    private val component by lazy {
        (requireActivity().application as MyApplication).component
    }

    override fun onAttach(context: Context) {
        component.inject(this)
        super.onAttach(context)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWeatherListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.refreshList()

        setupRecyclerView()
        setupSearchView()
        setupSwipeRefresh()
        observeViewModel()

        binding.button.setOnClickListener {
            viewModel.refreshList()
        }

        binding.btnSwitchUnit.setOnClickListener {
            viewModel.toggleUnit()
            val currentState = viewModel.isCelsius.value ?: true
            val msg = if (!currentState) "Switched to Fahrenheit" else "Switched to Celsius"
            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupRecyclerView() {
        val initialUnit = viewModel.isCelsius.value ?: true
        adapter = MyListAdapter(requireContext(), initialUnit) { weather ->
            launchDetailFragment(weather.location?.name ?: "")
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter
        setupSwipeListener(binding.recyclerView)
    }

    private fun setupSearchView() {
        searchAdapter = SimpleCursorAdapter(
            requireContext(),
            android.R.layout.simple_list_item_1,
            null,
            arrayOf("suggestion"),
            intArrayOf(android.R.id.text1),
            0
        )
        val searchManager =
            requireContext().getSystemService(Context.SEARCH_SERVICE) as SearchManager

        binding.searchView.apply {
            setSearchableInfo(searchManager.getSearchableInfo(requireActivity().componentName))
            suggestionsAdapter = searchAdapter

            setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                override fun onQueryTextSubmit(query: String?): Boolean {
                    launchDetailFragment(query.orEmpty())
                    return true
                }

                override fun onQueryTextChange(newText: String?): Boolean {
                    viewModel.clearSuggestions()
                    newText?.let { viewModel.getCurrentWeather(it) }
                    return true
                }
            })

            setOnSuggestionListener(object : SearchView.OnSuggestionListener {
                override fun onSuggestionSelect(position: Int) = false

                override fun onSuggestionClick(position: Int): Boolean {
                    val cursor = searchAdapter.cursor
                    cursor.moveToPosition(position)
                    val columnIndex = cursor.getColumnIndex("suggestion")
                    if (columnIndex >= 0) {
                        val suggestion = cursor.getString(columnIndex)
                        binding.searchView.setQuery(suggestion, true)
                    }
                    return true
                }
            })
        }
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefreshLayout.setOnRefreshListener {
            viewModel.refreshList()
        }
    }

    private fun observeViewModel() {
        // 1. Следим за списком погоды
        viewModel.listOfWeather.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)

            if (list.isNotEmpty()) {
                binding.constraintLayout.visibility = View.VISIBLE
                binding.button.visibility = View.GONE
            }
        }

        viewModel.isCelsius.observe(viewLifecycleOwner) { isCelsius ->
            adapter.updateUnit(isCelsius)
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.swipeRefreshLayout.isRefreshing = isLoading
        }

        viewModel.errorMessages.observe(viewLifecycleOwner) { errorMessage ->
            if (!errorMessage.isNullOrEmpty()) {
                Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_SHORT).show()
                viewModel.clearErrorMessage()
            }
        }

        viewModel.suggestions.observe(viewLifecycleOwner) { suggestions ->
            val cursor = MatrixCursor(arrayOf(BaseColumns._ID, "suggestion"))
            suggestions.forEachIndexed { index, suggestion ->
                cursor.addRow(arrayOf(index, suggestion))
            }
            searchAdapter.changeCursor(cursor)
        }

        viewModel.internetConnection.observe(viewLifecycleOwner) { isConnected ->
            if (!isConnected) {

                if (adapter.currentList.isEmpty()) {
                    binding.constraintLayout.visibility = View.GONE
                    binding.button.visibility = View.VISIBLE
                } else {
                    Toast.makeText(
                        requireContext(),
                        "No Internet. Showing cached data.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } else {
                binding.constraintLayout.visibility = View.VISIBLE
                binding.button.visibility = View.GONE
            }
        }
    }

    private fun setupSwipeListener(recyclerView: RecyclerView) {
        val callback = object :
            ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(
                rv: RecyclerView,
                vh: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ) = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val item = adapter.currentList[viewHolder.adapterPosition]
                viewModel.deleteFromList(item.location?.name.orEmpty()).invokeOnCompletion {
                    viewModel.refreshList()
                }
            }
        }
        ItemTouchHelper(callback).attachToRecyclerView(recyclerView)
    }

    private fun launchDetailFragment(name: String) {
        if (name.isNotEmpty()) {
            findNavController().navigate(
                WeatherListFragmentDirections.actionWeatherListFragmentToWeatherDetailFragment(name)
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}