package fr.leboncoin.feature.detail

import kotlinx.serialization.Serializable

/** Holds only the id, so Android can restore the screen after process death. */
@Serializable
internal data class TrackDetailDestination(val id: Int)
