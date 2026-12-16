package dev.pyrlyn.macos.spatial

import kotlinx.cinterop.*
import kotlin.math.abs

@OptIn(ExperimentalForeignApi::class)
fun angleRoundTrip(): Boolean = abs(SPAngleGetDegrees(SPAngleMakeWithDegrees(90.0)) - 90.0) < 1e-9

@OptIn(ExperimentalForeignApi::class)
fun floatAngleRoundTrip(): Boolean =
    abs(SPAngleFloatGetDegrees(SPAngleFloatMakeWithDegrees(-45.0f)) + 45.0f) < 1e-4f

@OptIn(ExperimentalForeignApi::class)
fun syntheticSphericalFloatMatches(): Boolean {
    val point = cValue<SPPoint3DFloat> { x = 0.0f; y = 0.0f; z = 2.0f }
    return SPSphericalCoordinates3DFloatMakeWithCartesianPoint(point).useContents {
        abs(radius - 2.0f) < 1e-4f && abs(inclination.radians) < 1e-4f &&
            abs(azimuth.radians) < 1e-4f
    }
}
