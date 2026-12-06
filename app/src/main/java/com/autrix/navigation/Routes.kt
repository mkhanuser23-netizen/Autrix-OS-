package com.autrix.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object AppsRoute

/** A module screen; [module] is an [com.autrix.core.model.AutrixModule] name. */
@Serializable
data class ModuleRoute(val module: String)
