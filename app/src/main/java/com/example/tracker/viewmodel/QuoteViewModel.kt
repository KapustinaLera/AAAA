package com.example.tracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tracker.R
import com.example.tracker.network.QuoteResponse
import com.example.tracker.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class QuoteState {
    object Loading : QuoteState()
    data class Success(val quote: QuoteResponse) : QuoteState()
    data class Error(val message: String) : QuoteState()
}

class QuoteViewModel(application: Application) : AndroidViewModel(application) {
    private val _quoteState = MutableStateFlow<QuoteState>(QuoteState.Loading)
    val quoteState: StateFlow<QuoteState> = _quoteState

    init {
        fetchQuote()
    }

    fun fetchQuote() {
        viewModelScope.launch {
            _quoteState.value = QuoteState.Loading
            try {
                val quotes = RetrofitClient.api.getRandomQuote()
                val quote = quotes.first()
                _quoteState.value = QuoteState.Success(quote)
            } catch (_: Exception) {
                _quoteState.value = QuoteState.Error(
                    getApplication<Application>().getString(R.string.error_network_message)
                )
            }
        }
    }
}