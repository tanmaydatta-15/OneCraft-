/*
 * OneCraft — Minimal Navigation Shim
 * OneCraft uses state-driven navigation with BackHandler (navigation-compose is commented out).
 * This shim lets OpenTune's CoverMorph.kt compile verbatim.
 */
package androidx.navigation

import android.os.Bundle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

open class NavDestination(val route: String? = null)

class NavBackStackEntry(
    val id: String,
    val destination: NavDestination = NavDestination(),
    val arguments: Bundle? = null,
)

open class NavController {
    fun interface OnDestinationChangedListener {
        fun onDestinationChanged(
            controller: NavController,
            destination: NavDestination,
            arguments: Bundle?,
        )
    }

    var currentBackStackEntry: NavBackStackEntry? = null
    var previousBackStackEntry: NavBackStackEntry? = null

    private val _currentBackStack = MutableStateFlow<List<NavBackStackEntry>>(emptyList())
    val currentBackStack: StateFlow<List<NavBackStackEntry>> = _currentBackStack.asStateFlow()

    private val listeners = mutableListOf<OnDestinationChangedListener>()

    fun addOnDestinationChangedListener(listener: OnDestinationChangedListener) {
        listeners += listener
    }

    fun removeOnDestinationChangedListener(listener: OnDestinationChangedListener) {
        listeners -= listener
    }
}

class NavHostController : NavController()
