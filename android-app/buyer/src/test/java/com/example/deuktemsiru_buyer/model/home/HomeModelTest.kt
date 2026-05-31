package com.example.deuktemsiru_buyer.model.home

import com.example.deuktemsiru_buyer.presentation.viewmodel.*

import com.example.deuktemsiru_buyer.data.remote.ApiService
import com.example.deuktemsiru_buyer.data.repository.toStore
import com.example.deuktemsiru_buyer.data.repository.RemoteStoreRepository
import com.example.deuktemsiru_buyer.domain.model.ApiResponse
import com.example.deuktemsiru_buyer.domain.model.StoreListItemResponse
import com.example.deuktemsiru_buyer.domain.model.StoreListResponse
import java.lang.reflect.Proxy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class HomeViewModelTest {
    @Test fun `closing sort keeps sold out closed and unknown times last`() {
        val store = StoreListItemResponse(1, "빵집", null, 100, "BAKERY", 0.0, 0, 1).toStore()
        val stores = listOf(store, store.copy(id = 2, minutesUntilClose = 30),
            store.copy(id = 3, minutesUntilClose = 1, remainingItems = 0),
            store.copy(id = 4, minutesUntilClose = 0), store.copy(id = 5, minutesUntilClose = 10))
        assertEquals(listOf(5L, 2L, 1L, 3L, 4L), HomeState(stores, closingFirst = true).filteredStores.map { it.id })
    }

    private fun api(call: (String) -> Any?): ApiService = Proxy.newProxyInstance(
        ApiService::class.java.classLoader, arrayOf(ApiService::class.java),
    ) { _, method, _ -> call(method.name) } as ApiService

    @Test fun `search state filters stores and failed wishlist updates roll back`() = runBlocking {
        val response = ApiResponse(200, "", StoreListResponse(listOf(
            StoreListItemResponse(1, "빵집", null, 100, "BAKERY", 0.0, 0, 1),
        ), false))
        val model = HomeViewModel(RemoteStoreRepository(api { method ->
            if (method == "getStores") response else throw IllegalStateException("offline")
        }))
        model.loadStores()
        model.selectCategory("베이커리")
        model.updateSearch("빵")
        assertEquals(1, model.uiState.value.filteredStores.size)
        model.toggleWishlist(model.uiState.value.stores.single())
        assertFalse(model.uiState.value.stores.single().isWishlisted)
        assertNotNull(model.uiState.value.error)
        model.errorShown()
        assertNull(model.uiState.value.error)
        model.updateSearch("없는 가게")
        assertTrue(model.uiState.value.filteredStores.isEmpty())
    }

    @Test fun `destroyed controller work propagates cancellation`() = runBlocking {
        val model = HomeViewModel(RemoteStoreRepository(api { throw CancellationException("view destroyed") }))
        try {
            model.loadStores()
            fail("Cancellation must propagate")
        } catch (_: CancellationException) {
            assertNull(model.uiState.value.error)
        }
    }
}
