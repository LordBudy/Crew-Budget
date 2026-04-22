package com.ucepro.crewbudget.core.navigation


sealed class Route(val value: String) {

    data object Main : Route("main")
    data object Archive : Route("archive")

}
