package com.example.weatherapp.presentation

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.weatherapp.databinding.ItemWeatherBinding
import com.example.weatherapp.domain.model.CurrentWeather

class MyListAdapter(
    private val context: Context,
    private var isCelsius: Boolean,
    private val onClickListener: (CurrentWeather) -> Unit
) : ListAdapter<CurrentWeather, MyListAdapter.WeatherViewHolder>(MyListDiffCallback) {

    class WeatherViewHolder(
        val binding: ItemWeatherBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WeatherViewHolder {
        val binding = ItemWeatherBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return WeatherViewHolder(binding)
    }

    fun updateUnit(newIsCelsius: Boolean) {
        this.isCelsius = newIsCelsius
        notifyDataSetChanged()
    }

    override fun onBindViewHolder(holder: WeatherViewHolder, position: Int) {
        val currentWeather = getItem(position)
        with(holder.binding) {
            with(currentWeather) {
                tvName.text = location?.name
                tvTime.text = current?.lastUpdated
                tvCondition.text = current?.condition?.text
                if (isCelsius) {
                    tvTemperature.text = "${current?.tempC}°C"
                    tvFeelsLike.text = "Feels like: ${current?.feelsLikeC}°"
                } else {
                    tvTemperature.text = "${current?.tempF}°F"
                    tvFeelsLike.text = "Feels like: ${current?.feelsLikeF}°"
                }

                Glide.with(context)
                    .load(current?.condition?.icon)
                    .into(imageView)

                root.setOnClickListener {
                    onClickListener(currentWeather)
                }
            }
        }
    }

    object MyListDiffCallback : DiffUtil.ItemCallback<CurrentWeather>() {
        override fun areItemsTheSame(oldItem: CurrentWeather, newItem: CurrentWeather): Boolean {
            return oldItem.location?.name == newItem.location?.name
        }

        override fun areContentsTheSame(oldItem: CurrentWeather, newItem: CurrentWeather): Boolean {
            return oldItem == newItem
        }
    }
}