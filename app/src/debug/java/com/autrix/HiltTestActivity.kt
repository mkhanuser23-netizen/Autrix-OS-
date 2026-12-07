package com.autrix

import androidx.activity.ComponentActivity
import dagger.hilt.android.AndroidEntryPoint

/** Debug-only empty Hilt activity so UI tests can render screens that use hiltViewModel(). */
@AndroidEntryPoint
class HiltTestActivity : ComponentActivity()
