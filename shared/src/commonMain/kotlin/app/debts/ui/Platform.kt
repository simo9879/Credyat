package app.debts.ui

import androidx.compose.runtime.Composable

/** The system back gesture on Android. Desktop has none. */
@Composable expect fun OnBack(enabled: Boolean, action: () -> Unit)
