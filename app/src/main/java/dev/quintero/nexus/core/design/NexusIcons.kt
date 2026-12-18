package dev.quintero.nexus.core.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom minimalist geometric iconography (1.6dp uniform stroke) inspired by
 * Stark HUD / precision monochrome design systems.
 */
object NexusIcons {

    private fun minimalIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(
        strokeWidth: Float = 1.65f,
        pathBuilder: PathBuilder.() -> Unit
    ) {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = pathBuilder
        )
    }

    /** Mi horario — minimalist grid timetable with subtle header rule. */
    val Schedule: ImageVector by lazy {
        minimalIcon("NexusSchedule") {
            strokePath {
                // Outer rounded frame
                moveTo(4f, 6.5f)
                curveTo(4f, 5.12f, 5.12f, 4f, 6.5f, 4f)
                horizontalLineTo(17.5f)
                curveTo(18.88f, 4f, 20f, 5.12f, 20f, 6.5f)
                verticalLineTo(17.5f)
                curveTo(20f, 18.88f, 18.88f, 20f, 17.5f, 20f)
                horizontalLineTo(6.5f)
                curveTo(5.12f, 20f, 4f, 18.88f, 4f, 17.5f)
                close()
                // Header divider
                moveTo(4f, 9.2f)
                horizontalLineTo(20f)
                // Clean vertical time column & schedule bars
                moveTo(9.5f, 9.2f)
                verticalLineTo(20f)
                moveTo(12.5f, 13f)
                horizontalLineTo(17f)
                moveTo(12.5f, 16.5f)
                horizontalLineTo(15.5f)
            }
        }
    }

    /** Fechas — minimalist countdown calendar with crisp target dot. */
    val Exams: ImageVector by lazy {
        minimalIcon("NexusExams") {
            strokePath {
                // Top binding pins
                moveTo(8f, 3f)
                verticalLineTo(6f)
                moveTo(16f, 3f)
                verticalLineTo(6f)
                // Rounded body
                moveTo(4f, 7.5f)
                curveTo(4f, 6.12f, 5.12f, 5f, 6.5f, 5f)
                horizontalLineTo(17.5f)
                curveTo(18.88f, 5f, 20f, 6.12f, 20f, 7.5f)
                verticalLineTo(17.5f)
                curveTo(20f, 18.88f, 18.88f, 20f, 17.5f, 20f)
                horizontalLineTo(6.5f)
                curveTo(5.12f, 20f, 4f, 18.88f, 4f, 17.5f)
                close()
                // Header line
                moveTo(4f, 10f)
                horizontalLineTo(20f)
                // Precision diamond target for key date
                moveTo(12f, 12.6f)
                lineTo(14.4f, 15f)
                lineTo(12f, 17.4f)
                lineTo(9.6f, 15f)
                close()
            }
        }
    }

    /** Night Planner — crisp minimalist check-orbit. */
    val Planner: ImageVector by lazy {
        minimalIcon("NexusPlanner") {
            strokePath {
                // Open precision ring
                moveTo(20f, 12f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 16.2f, 5.2f)
                // Minimal checkmark extending cleanly
                moveTo(8.8f, 12.3f)
                lineTo(11.1f, 14.6f)
                lineTo(19.2f, 6.5f)
            }
        }
    }

    /** Enfoque — minimalist Arc-inspired focus reticle. */
    val Focus: ImageVector by lazy {
        minimalIcon("NexusFocus") {
            strokePath {
                // Outer ring
                moveTo(12f, 4f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 20f, 12f)
                // Inner core circle
                moveTo(12f, 9.2f)
                arcTo(2.8f, 2.8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 11.99f, 9.2f)
                // Precision HUD ticks
                moveTo(12f, 2.5f)
                verticalLineTo(5.5f)
                moveTo(21.5f, 12f)
                horizontalLineTo(18.5f)
                moveTo(16.5f, 7.5f)
                lineTo(18.8f, 5.2f)
            }
        }
    }

    /** Cardio y rutas — clean route pulse & waypoint line. */
    val Cardio: ImageVector by lazy {
        minimalIcon("NexusCardio") {
            strokePath {
                // Kinetic pulse / pace waveform
                moveTo(3f, 13f)
                horizontalLineTo(6.8f)
                lineTo(9.4f, 6.5f)
                lineTo(13.2f, 17.5f)
                lineTo(16f, 11.5f)
                lineTo(17.8f, 13f)
                horizontalLineTo(21f)
            }
        }
    }

    /** Entreno — sleek geometric barbell/dumbbell silhouette. */
    val Workout: ImageVector by lazy {
        minimalIcon("NexusWorkout") {
            strokePath {
                // Center bar
                moveTo(7.5f, 12f)
                horizontalLineTo(16.5f)
                // Inner plates
                moveTo(6.8f, 7f)
                verticalLineTo(17f)
                moveTo(17.2f, 7f)
                verticalLineTo(17f)
                // Outer plates
                moveTo(4f, 9f)
                verticalLineTo(15f)
                moveTo(20f, 9f)
                verticalLineTo(15f)
                // Bar ends
                moveTo(2.4f, 12f)
                horizontalLineTo(4f)
                moveTo(20f, 12f)
                horizontalLineTo(21.6f)
            }
        }
    }

    /** Nutrición — minimalist macro bowl & leaf/spark. */
    val Nutrition: ImageVector by lazy {
        minimalIcon("NexusNutrition") {
            strokePath {
                // Clean bowl rim & curve
                moveTo(4f, 12.2f)
                horizontalLineTo(20f)
                moveTo(4.6f, 12.2f)
                curveTo(4.6f, 16.8f, 7.9f, 19.6f, 12f, 19.6f)
                curveTo(16.1f, 19.6f, 19.4f, 16.8f, 19.4f, 12.2f)
                // Minimal botanical arc above bowl
                moveTo(12f, 12.2f)
                curveTo(12f, 8.6f, 14.3f, 5.8f, 17.8f, 5.4f)
                curveTo(17.4f, 8.8f, 15.2f, 10.9f, 12f, 11.4f)
                moveTo(11.4f, 9.6f)
                curveTo(10.2f, 7.6f, 8.4f, 6.7f, 6.6f, 6.8f)
            }
        }
    }

    /** Progreso físico — clean biometric trend curve. */
    val BodyProgress: ImageVector by lazy {
        minimalIcon("NexusBodyProgress") {
            strokePath {
                // Axis baseline
                moveTo(4f, 19f)
                horizontalLineTo(20f)
                // Rising precision telemetry curve
                moveTo(4.5f, 15.2f)
                lineTo(9.2f, 11.4f)
                lineTo(13.2f, 13.4f)
                lineTo(19.2f, 6.4f)
                // Minimal arrow tip
                moveTo(15.6f, 6.4f)
                horizontalLineTo(19.2f)
                verticalLineTo(10f)
            }
        }
    }

    /** Gastos y suscripciones — sleek monochrome card / ledger. */
    val Finance: ImageVector by lazy {
        minimalIcon("NexusFinance") {
            strokePath {
                // Minimal card frame
                moveTo(3.5f, 7.8f)
                curveTo(3.5f, 6.53f, 4.53f, 5.5f, 5.8f, 5.5f)
                horizontalLineTo(18.2f)
                curveTo(19.47f, 5.5f, 20.5f, 6.53f, 20.5f, 7.8f)
                verticalLineTo(16.2f)
                curveTo(20.5f, 17.47f, 19.47f, 18.5f, 18.2f, 18.5f)
                horizontalLineTo(5.8f)
                curveTo(4.53f, 18.5f, 3.5f, 17.47f, 3.5f, 16.2f)
                close()
                // Magnetic stripe & chip detail
                moveTo(3.5f, 10f)
                horizontalLineTo(20.5f)
                moveTo(7f, 14.5f)
                horizontalLineTo(10.5f)
                moveTo(15.5f, 14.5f)
                horizontalLineTo(17f)
            }
        }
    }

    /** Bóveda rápida — geometric hexagonal shield (subtle Stark/S.H.I.E.L.D. nod). */
    val Vault: ImageVector by lazy {
        minimalIcon("NexusVault") {
            strokePath {
                // Crisp angular shield
                moveTo(12f, 3.2f)
                lineTo(19f, 6.2f)
                verticalLineTo(11.6f)
                curveTo(19f, 16.1f, 16.1f, 19.3f, 12f, 20.8f)
                curveTo(7.9f, 19.3f, 5f, 16.1f, 5f, 11.6f)
                verticalLineTo(6.2f)
                close()
                // Minimal keyhole core
                moveTo(12f, 10.6f)
                arcTo(1.4f, 1.4f, 0f, isMoreThanHalf = true, isPositiveArc = true, 11.99f, 10.6f)
                moveTo(12f, 12.2f)
                verticalLineTo(14.8f)
            }
        }
    }

    /** Tiempo de uso — minimalist telemetry dial / hourglass arc. */
    val Usage: ImageVector by lazy {
        minimalIcon("NexusUsage") {
            strokePath {
                // Clean dial ring
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 11.99f, 3.5f)
                // Precision clock hands
                moveTo(12f, 7.5f)
                verticalLineTo(12f)
                lineTo(15.4f, 14f)
            }
        }
    }

    /** Snippets y comandos — minimalist terminal prompt frame (>_). */
    val Snippets: ImageVector by lazy {
        minimalIcon("NexusSnippets") {
            strokePath {
                // Clean terminal frame
                moveTo(3.5f, 7f)
                curveTo(3.5f, 5.62f, 4.62f, 4.5f, 6f, 4.5f)
                horizontalLineTo(18f)
                curveTo(19.38f, 4.5f, 20.5f, 5.62f, 20.5f, 7f)
                verticalLineTo(17f)
                curveTo(20.5f, 18.38f, 19.38f, 19.5f, 18f, 19.5f)
                horizontalLineTo(6f)
                curveTo(4.62f, 19.5f, 3.5f, 18.38f, 3.5f, 17f)
                close()
                // Chevron '>'
                moveTo(7.5f, 9.5f)
                lineTo(10.5f, 12f)
                lineTo(7.5f, 14.5f)
                // Underscore '_'
                moveTo(12.5f, 14.5f)
                horizontalLineTo(16.5f)
            }
        }
    }

    /** Accesos, red y webhooks — minimalist lightning bolt with peripheral network nodes. */
    val Webhooks: ImageVector by lazy {
        minimalIcon("NexusWebhooks") {
            strokePath {
                // Central webhook lightning bolt
                moveTo(13.2f, 4.2f)
                lineTo(7.8f, 12.6f)
                horizontalLineTo(12.2f)
                lineTo(10.8f, 19.8f)
                lineTo(16.2f, 11.4f)
                horizontalLineTo(11.8f)
                close()
                // Subtle peripheral LAN node pulses
                moveTo(5.2f, 5.5f)
                arcTo(1.2f, 1.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 5.19f, 5.5f)
                moveTo(18.8f, 18.5f)
                arcTo(1.2f, 1.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 18.79f, 18.5f)
            }
        }
    }
}
