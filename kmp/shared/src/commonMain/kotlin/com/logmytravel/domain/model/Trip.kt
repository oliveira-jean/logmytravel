
package com.logmytravel.domain.model

/**
 * Represents a vehicle trip throughout its lifecycle.
 *
 * The entity is framework-independent and shared between
 * Android and iOS through Kotlin Multiplatform.
 */
data class Trip(
    val id: String,
    val tenantId: String,
    val driverId: String,
    val vehicleId: String,

    // Planned route
    val origin: Location,
    val destination: Location,

    // Scheduling
    val plannedStartAt: Long? = null,

    // Actual trip start
    val startedAt: Long? = null,
    val startOdometer: Long? = null,

    // Normal completion
    val endedAt: Long? = null,
    val endOdometer: Long? = null,

    // Cancellation information
    val cancellationReason: String? = null,
    val cancelledAt: Long? = null,
    val cancellationOdometer: Long? = null,

    // Current lifecycle state
    val status: TripStatus,

    // Audit timestamps
    val createdAt: Long,
    val updatedAt: Long
)
