package com.example.weatherapp.presentation

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.weatherapp.databinding.FragmentWeatherDetailBinding
import com.example.weatherapp.domain.model.ForecastWeather
import javax.inject.Inject

class WeatherDetailFragment : Fragment() {

    private val args by navArgs<WeatherDetailFragmentArgs>()

    private var _binding: FragmentWeatherDetailBinding? = null
    private val binding
        get() = _binding ?: throw RuntimeException("FragmentWeatherDetailBinding is null")

    @Inject
    lateinit var viewModelFactory: WeatherViewModelFactory

    private val viewModel by lazy {
        ViewModelProvider(this, viewModelFactory)[WeatherViewModel::class.java]
    }

    private val component by lazy {
        (requireActivity().application as MyApplication).component
    }

    private var currentForecast: ForecastWeather? = null

    override fun onAttach(context: Context) {
        component.inject(this)
        super.onAttach(context)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWeatherDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel.getWeatherForecast(args.location)
        setupUI()
        observeViewModel()
    }

    private fun setupUI() {
        binding.floatingActionButton2.setOnClickListener {
            viewModel.addToList(args.location)
        }
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            if (isLoading) {
                binding.progressBar.visibility = View.VISIBLE
                binding.contentContainer.visibility = View.GONE
                binding.floatingActionButton2.visibility = View.GONE
            } else {
                binding.progressBar.visibility = View.GONE
                binding.contentContainer.visibility = View.VISIBLE
                binding.floatingActionButton2.visibility = View.VISIBLE
            }
        }
        viewModel.errorMessages.observe(viewLifecycleOwner) { errorMessage ->
            if (!errorMessage.isNullOrEmpty()) {
                Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_SHORT).show()
                viewModel.clearErrorMessage()
            }
        }
        viewModel.forecast.observe(viewLifecycleOwner) { forecast ->
            currentForecast = forecast
            updateWeatherDataUI()
        }
        viewModel.isCelsius.observe(viewLifecycleOwner) {
            updateWeatherDataUI()
        }

        viewModel.shouldCloseScreen.observe(viewLifecycleOwner) { shouldClose ->
            if (shouldClose) {
                Toast.makeText(
                    requireContext(),
                    "${args.location} добавлен в список",
                    Toast.LENGTH_SHORT
                ).show()
                findNavController().popBackStack()
                viewModel.resetCloseScreen()
            }
        }
    }

    private fun updateWeatherDataUI() {
        val forecast = currentForecast ?: return
        val isCelsius = viewModel.isCelsius.value ?: true

        with(binding) {
            location.text = forecast.location?.name
            weatherDescription.text = forecast.current?.condition?.text
            if (isCelsius) {
                temperature.text = "${forecast.current?.tempC}°C"
                highLowTemp.text = "Feels like: ${forecast.current?.feelsLikeC}°"
            } else {
                temperature.text = "${forecast.current?.tempF}°F"
                highLowTemp.text = "Feels like: ${forecast.current?.feelsLikeF}°"
            }

            Glide.with(requireContext())
                .load(forecast.current?.condition?.icon)
                .into(imageView2)
            val hourAdapter = HourWeatherListAdapter(requireContext())
            hourRecyclerView.layoutManager =
                LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            hourRecyclerView.adapter = hourAdapter
            hourAdapter.submitList(forecast.forecast?.forecastDay?.get(0)?.hour)

            val dayAdapter = DayWeatherListAdapter(requireContext())
            dayRecyclerView.layoutManager = LinearLayoutManager(requireContext())
            dayRecyclerView.adapter = dayAdapter
            dayAdapter.submitList(forecast.forecast?.forecastDay)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}