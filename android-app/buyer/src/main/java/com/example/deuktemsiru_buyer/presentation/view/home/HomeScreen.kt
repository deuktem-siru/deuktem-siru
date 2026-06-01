package com.example.deuktemsiru_buyer.presentation.view.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deuktemsiru.common.ui.SiruCategoryChipRow
import com.deuktemsiru.common.ui.SiruEmptyState
import com.deuktemsiru.common.ui.SiruSearchBar
import com.deuktemsiru.common.ui.SiruTheme
import com.example.deuktemsiru_buyer.R
import com.example.deuktemsiru_buyer.data.repository.appSession
import com.example.deuktemsiru_buyer.domain.model.CartManager
import com.example.deuktemsiru_buyer.domain.model.storeCategoryFilters
import com.example.deuktemsiru_buyer.presentation.viewmodel.HomeViewModel
import com.example.deuktemsiru_buyer.presentation.widget.StoreListCard

@Composable
fun HomeScreen(
    model: HomeViewModel,
    onStoreClick: (Long) -> Unit,
    onCartClick: () -> Unit,
    onAuthExpired: () -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val state by model.uiState.collectAsStateWithLifecycle()
    val palette = SiruTheme.palette
    val snackbarHostState = remember { SnackbarHostState() }
    var cartCount by remember { mutableIntStateOf(CartManager.totalCount) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        model.refresh()
        cartCount = CartManager.totalCount
    }

    LaunchedEffect(model) {
        while (true) {
            kotlinx.coroutines.delay(60_000)
            model.minuteElapsed()
        }
    }

    LaunchedEffect(state.authError) {
        if (state.authError) {
            session.clear()
            model.authErrorHandled()
            onAuthExpired()
        }
    }

    val stores = state.filteredStores
    val retryLabel = stringResource(R.string.retry_action)
    LaunchedEffect(state.error, stores.isEmpty(), retryLabel) {
        val msg = state.error ?: return@LaunchedEffect
        if (stores.isNotEmpty()) {
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = retryLabel,
            )
            if (result == SnackbarResult.ActionPerformed) {
                model.refresh()
            }
            model.errorShown()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "득템시루",
                        style = MaterialTheme.typography.displaySmall,
                        color = palette.primary,
                    )
                    Text(
                        text = stringResource(R.string.home_section_nearby),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                    )
                }
                Box {
                    IconButton(onClick = onCartClick, modifier = Modifier.background(palette.primaryLight, CircleShape)) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = "장바구니",
                            tint = palette.primaryDark,
                        )
                    }
                    if (cartCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .background(palette.primaryFixed, CircleShape)
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (cartCount > 9) "9+" else cartCount.toString(),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            SiruSearchBar(
                query = state.searchQuery,
                onQueryChange = model::updateSearch,
                placeholder = stringResource(R.string.home_search_hint),
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            SiruCategoryChipRow(
                categories = storeCategoryFilters,
                selectedCategory = state.selectedCategory,
                onSelect = model::selectCategory,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            SiruCategoryChipRow(
                categories = listOf("기본순", "마감 임박순"),
                selectedCategory = if (state.closingFirst) "마감 임박순" else "기본순",
                onSelect = { model.sortByClosing(it == "마감 임박순") },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))

            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = palette.primary)
                    }
                }
                stores.isEmpty() -> {
                    val filtered = state.selectedCategory != "전체" || state.searchQuery.isNotBlank()
                    val title = state.error ?: stringResource(
                        if (filtered) R.string.search_empty_title else R.string.home_empty,
                    )
                    val body = when {
                        state.error != null -> stringResource(R.string.load_error_body)
                        filtered -> stringResource(R.string.search_empty_body)
                        else -> stringResource(R.string.home_empty_sub)
                    }
                    val actionLabel = stringResource(
                        if (filtered && state.error == null) R.string.reset_filters else R.string.retry_action,
                    )
                    SiruEmptyState(
                        title = title,
                        body = body,
                        actionLabel = actionLabel,
                        onAction = {
                            if (filtered && state.error == null) {
                                model.updateSearch("")
                                model.selectCategory("전체")
                            } else {
                                model.refresh()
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
                        items(stores, key = { it.id }) { store ->
                            StoreListCard(
                                store = store,
                                onClick = { onStoreClick(store.id) },
                                onWishlistClick = {
                                    if (session.isLoggedIn()) model.toggle(store)
                                },
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 104.dp),
        )
    }
}
