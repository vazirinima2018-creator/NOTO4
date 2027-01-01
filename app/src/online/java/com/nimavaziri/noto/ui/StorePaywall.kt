package com.nimavaziri.noto.ui

import androidx.compose.runtime.Composable

@Composable
fun StorePaywall(
    viewModel: NotoViewModel,
    isPersian: Boolean = true,
    onBack: () -> Unit
) {
    PremiumProScreen(
        viewModel = viewModel,
        isPersian = isPersian,
        onBack = onBack
    )
}
