package com.example.deuktemsiru_buyer.presentation.view.wishlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.deuktemsiru.common.ui.SiruCategoryChipRow
import com.deuktemsiru.common.ui.SiruEmptyState
import com.deuktemsiru.common.ui.SiruSearchBar
import com.deuktemsiru.common.ui.SiruTheme
import com.example.deuktemsiru_buyer.R
import com.example.deuktemsiru_buyer.data.repository.appSession
import com.example.deuktemsiru_buyer.domain.model.Result
import com.example.deuktemsiru_buyer.domain.model.Store
import com.example.deuktemsiru_buyer.domain.model.filterStores
import com.example.deuktemsiru_buyer.domain.model.storeCategoryFilters
import com.example.deuktemsiru_buyer.data.repository.RemoteStoreRepository
import com.example.deuktemsiru_buyer.presentation.widget.StoreListCard
import com.example.deuktemsiru_buyer.util.toast
import kotlinx.coroutines.launch

@Composable
fun WishlistScreen(
    storeRepository: RemoteStoreRepository,
    onStoreClick: (Long) -> Unit,
    onBrowseStores: () -> Unit,
    onRequireLogin: () -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()

    var allStores by remember { mutableStateOf<List<Store>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadFailed by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("전체") }
    var searchQuery by remember { mutableStateOf("") }

    fun loadWishlist() {
        loading = true
        loadFailed = false
        scope.launch {
            when (val result = storeRepository.getWishlist()) {
                is Result.Success -> {
                    allStores = result.data
                    loadFailed = false
                }
                is Result.Error -> {
                    loadFailed = true
                }
            }
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        if (!session.isLoggedIn()) {
            onRequireLogin()
            return@LaunchedEffect
        }
        loadWishlist()
    }

    val filteredStores = remember(allStores, selectedCategory, searchQuery) {
        allStores.filterStores(selectedCategory, searchQuery.trim())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        Text(
            text = stringResource(R.string.wishlist_title),
            style = MaterialTheme.typography.headlineSmall,
            color = palette.text,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        )

        SiruSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = "찜한 가게 검색",
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        SiruCategoryChipRow(
            categories = storeCategoryFilters,
            selectedCategory = selectedCategory,
            onSelect = { selectedCategory = it },
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))

        when {
            loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.primary)
                }
            }
            loadFailed -> {
                SiruEmptyState(
                    emoji = "⚠️",
                    title = stringResource(R.string.wishlist_error_title),
                    body = stringResource(R.string.load_error_body),
                    actionLabel = stringResource(R.string.retry_action),
                    onAction = { loadWishlist() },
                )
            }
            filteredStores.isEmpty() -> {
                val filtered = selectedCategory != "전체" || searchQuery.isNotBlank()
                SiruEmptyState(
                    emoji = if (filtered) "🔍" else "🤍",
                    title = stringResource(if (filtered) R.string.search_empty_title else R.string.wishlist_empty_title),
                    body = stringResource(if (filtered) R.string.search_empty_body else R.string.wishlist_empty_body),
                    actionLabel = stringResource(if (filtered) R.string.reset_filters else R.string.browse_stores),
                    onAction = {
                        if (filtered) {
                            selectedCategory = "전체"
                            searchQuery = ""
                        } else {
                            onBrowseStores()
                        }
                    },
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(filteredStores, key = { it.id }) { store ->
                        StoreListCard(
                            store = store,
                            onClick = { onStoreClick(store.id) },
                            onWishlistClick = {
                                scope.launch {
                                    when (storeRepository.toggleWishlist(store.id)) {
                                        is Result.Success -> {
                                            allStores = allStores.filterNot { it.id == store.id }
                                            context.toast("찜 목록에서 제거했어요")
                                        }
                                        is Result.Error -> context.toast("찜 처리 중 오류가 발생했어요.")
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
