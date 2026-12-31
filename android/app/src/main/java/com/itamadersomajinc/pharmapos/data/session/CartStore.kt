package com.itamadersomajinc.pharmapos.data.session

import com.itamadersomajinc.pharmapos.domain.model.CartItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Holds the active POS cart across tab switches while the app process is alive. */
@Singleton
class CartStore @Inject constructor() {
    private val _items = MutableStateFlow<List<CartItem>>(emptyList())
    val items: StateFlow<List<CartItem>> = _items.asStateFlow()

    fun set(items: List<CartItem>) {
        _items.value = items
    }

    fun clear() {
        _items.value = emptyList()
    }
}
