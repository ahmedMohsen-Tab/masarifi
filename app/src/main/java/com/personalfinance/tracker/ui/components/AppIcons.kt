package com.personalfinance.tracker.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight 24dp Material vector icons so the app does not bundle the 15 MB
 * material-icons-extended artifact.
 */
object AppIcons {

    val Dashboard: ImageVector by lazy {
        icon24("Dashboard") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 13f); horizontalLineTo(11f); verticalLineTo(3f); horizontalLineTo(3f); close()
                moveTo(3f, 21f); horizontalLineTo(11f); verticalLineTo(15f); horizontalLineTo(3f); close()
                moveTo(13f, 21f); horizontalLineTo(21f); verticalLineTo(11f); horizontalLineTo(13f); close()
                moveTo(13f, 3f); verticalLineTo(9f); horizontalLineTo(21f); verticalLineTo(3f); close()
            }
        }
    }

    val Receipt: ImageVector by lazy {
        icon24("Receipt") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.5f, 3.5f)
                lineTo(18f, 2f); lineTo(16.5f, 3.5f); lineTo(15f, 2f); lineTo(13.5f, 3.5f)
                lineTo(12f, 2f); lineTo(10.5f, 3.5f); lineTo(9f, 2f); lineTo(7.5f, 3.5f)
                lineTo(6f, 2f); verticalLineTo(22f)
                lineTo(7.5f, 20.5f); lineTo(9f, 22f); lineTo(10.5f, 20.5f); lineTo(12f, 22f)
                lineTo(13.5f, 20.5f); lineTo(15f, 22f); lineTo(16.5f, 20.5f); lineTo(18f, 22f)
                lineTo(19.5f, 20.5f); lineTo(21f, 22f); verticalLineTo(2f); close()
                moveTo(17f, 17f); horizontalLineTo(9f); verticalLineTo(15f); horizontalLineTo(17f); close()
                moveTo(17f, 13f); horizontalLineTo(9f); verticalLineTo(11f); horizontalLineTo(17f); close()
                moveTo(17f, 9f); horizontalLineTo(9f); verticalLineTo(7f); horizontalLineTo(17f); close()
            }
        }
    }

    val Wallet: ImageVector by lazy {
        icon24("Wallet") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(21f, 7.28f)
                verticalLineTo(5f)
                curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
                horizontalLineTo(5f)
                curveTo(3.89f, 3f, 3f, 3.9f, 3f, 5f)
                verticalLineTo(19f)
                curveTo(3f, 20.1f, 3.89f, 21f, 5f, 21f)
                horizontalLineTo(19f)
                curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
                verticalLineTo(16.72f)
                curveTo(21.59f, 16.37f, 22f, 15.74f, 22f, 15f)
                verticalLineTo(9f)
                curveTo(22f, 8.26f, 21.59f, 7.63f, 21f, 7.28f)
                close()
                moveTo(20f, 9f); verticalLineTo(15f); horizontalLineTo(13f); verticalLineTo(9f); close()
                moveTo(5f, 19f); verticalLineTo(5f); horizontalLineTo(19f); verticalLineTo(7f)
                horizontalLineTo(13f)
                curveTo(11.9f, 7f, 11f, 7.9f, 11f, 9f)
                verticalLineTo(15f)
                curveTo(11f, 16.1f, 11.9f, 17f, 13f, 17f)
                horizontalLineTo(19f); verticalLineTo(19f); close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(16f, 10.5f)
                arcTo(1.5f, 1.5f, 0f, true, true, 16f, 13.5f)
                arcTo(1.5f, 1.5f, 0f, true, true, 16f, 10.5f)
                close()
            }
        }
    }

    val Download: ImageVector by lazy {
        icon24("Download") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19f, 9f); horizontalLineTo(15f); verticalLineTo(3f); horizontalLineTo(9f)
                verticalLineTo(9f); horizontalLineTo(5f); lineTo(12f, 16f); close()
                moveTo(5f, 18f); verticalLineTo(20f); horizontalLineTo(19f); verticalLineTo(18f); close()
            }
        }
    }

    val ArrowDownward: ImageVector by lazy {
        icon24("ArrowDownward") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20f, 12f); lineTo(18.59f, 10.59f); lineTo(13f, 16.17f); verticalLineTo(4f)
                horizontalLineTo(11f); verticalLineTo(16.17f); lineTo(5.42f, 10.58f); lineTo(4f, 12f)
                lineTo(12f, 20f); close()
            }
        }
    }

    val ArrowUpward: ImageVector by lazy {
        icon24("ArrowUpward") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 12f); lineTo(5.41f, 13.41f); lineTo(11f, 7.83f); verticalLineTo(20f)
                horizontalLineTo(13f); verticalLineTo(7.83f); lineTo(18.58f, 13.42f); lineTo(20f, 12f)
                lineTo(12f, 4f); close()
            }
        }
    }

    val Restaurant: ImageVector by lazy {
        icon24("Restaurant") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11f, 9f); horizontalLineTo(9f); verticalLineTo(2f); horizontalLineTo(7f)
                verticalLineTo(9f); horizontalLineTo(5f); verticalLineTo(2f); horizontalLineTo(3f)
                verticalLineTo(9f)
                curveTo(3f, 11.12f, 4.66f, 12.84f, 6.75f, 12.97f)
                verticalLineTo(22f); horizontalLineTo(9.25f); verticalLineTo(12.97f)
                curveTo(11.34f, 12.84f, 13f, 11.12f, 13f, 9f)
                verticalLineTo(2f); horizontalLineTo(11f); close()
                moveTo(16f, 6f); verticalLineTo(14f); horizontalLineTo(18.5f); verticalLineTo(22f)
                horizontalLineTo(21f); verticalLineTo(2f)
                curveTo(18.24f, 2f, 16f, 4.24f, 16f, 6f)
                close()
            }
        }
    }

    val DirectionsCar: ImageVector by lazy {
        icon24("DirectionsCar") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(18.92f, 6.01f)
                curveTo(18.72f, 5.42f, 18.16f, 5f, 17.5f, 5f)
                horizontalLineTo(6.5f)
                curveTo(5.84f, 5f, 5.29f, 5.42f, 5.08f, 6.01f)
                lineTo(3f, 12f); verticalLineTo(20f)
                curveTo(3f, 20.55f, 3.45f, 21f, 4f, 21f)
                horizontalLineTo(5f)
                curveTo(5.55f, 21f, 6f, 20.55f, 6f, 20f)
                verticalLineTo(19f); horizontalLineTo(18f); verticalLineTo(20f)
                curveTo(18f, 20.55f, 18.45f, 21f, 19f, 21f)
                horizontalLineTo(20f)
                curveTo(20.55f, 21f, 21f, 20.55f, 21f, 20f)
                verticalLineTo(12f); close()
                moveTo(6.5f, 16f)
                curveTo(5.67f, 16f, 5f, 15.33f, 5f, 14.5f)
                curveTo(5f, 13.67f, 5.67f, 13f, 6.5f, 13f)
                curveTo(7.33f, 13f, 8f, 13.67f, 8f, 14.5f)
                curveTo(8f, 15.33f, 7.33f, 16f, 6.5f, 16f)
                close()
                moveTo(17.5f, 16f)
                curveTo(16.67f, 16f, 16f, 15.33f, 16f, 14.5f)
                curveTo(16f, 13.67f, 16.67f, 13f, 17.5f, 13f)
                curveTo(18.33f, 13f, 19f, 13.67f, 19f, 14.5f)
                curveTo(19f, 15.33f, 18.33f, 16f, 17.5f, 16f)
                close()
                moveTo(5f, 11f); lineTo(6.5f, 6.5f); horizontalLineTo(17.5f); lineTo(19f, 11f); close()
            }
        }
    }

    val ShoppingBag: ImageVector by lazy {
        icon24("ShoppingBag") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(18f, 6f); horizontalLineTo(16f)
                curveTo(16f, 3.79f, 14.21f, 2f, 12f, 2f)
                curveTo(9.79f, 2f, 8f, 3.79f, 8f, 6f)
                horizontalLineTo(6f)
                curveTo(4.9f, 6f, 4f, 6.9f, 4f, 8f)
                verticalLineTo(20f)
                curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
                horizontalLineTo(18f)
                curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
                verticalLineTo(8f)
                curveTo(20f, 6.9f, 19.1f, 6f, 18f, 6f)
                close()
                moveTo(12f, 4f)
                curveTo(13.1f, 4f, 14f, 4.9f, 14f, 6f)
                horizontalLineTo(10f)
                curveTo(10f, 4.9f, 10.9f, 4f, 12f, 4f)
                close()
                moveTo(18f, 20f); horizontalLineTo(6f); verticalLineTo(8f); horizontalLineTo(8f)
                verticalLineTo(10f); horizontalLineTo(10f); verticalLineTo(8f); horizontalLineTo(14f)
                verticalLineTo(10f); horizontalLineTo(16f); verticalLineTo(8f); horizontalLineTo(18f); close()
            }
        }
    }

    val MedicalServices: ImageVector by lazy {
        icon24("MedicalServices") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20f, 6f); horizontalLineTo(16f); verticalLineTo(4f)
                curveTo(16f, 2.9f, 15.1f, 2f, 14f, 2f)
                horizontalLineTo(10f)
                curveTo(8.9f, 2f, 8f, 2.9f, 8f, 4f)
                verticalLineTo(6f); horizontalLineTo(4f)
                curveTo(2.9f, 6f, 2f, 6.9f, 2f, 8f)
                verticalLineTo(20f)
                curveTo(2f, 21.1f, 2.9f, 22f, 4f, 22f)
                horizontalLineTo(20f)
                curveTo(21.1f, 22f, 22f, 21.1f, 22f, 20f)
                verticalLineTo(8f)
                curveTo(22f, 6.9f, 21.1f, 6f, 20f, 6f)
                close()
                moveTo(10f, 4f); horizontalLineTo(14f); verticalLineTo(6f); horizontalLineTo(10f); close()
                moveTo(16f, 15f); horizontalLineTo(13f); verticalLineTo(18f); horizontalLineTo(11f)
                verticalLineTo(15f); horizontalLineTo(8f); verticalLineTo(13f); horizontalLineTo(11f)
                verticalLineTo(10f); horizontalLineTo(13f); verticalLineTo(13f); horizontalLineTo(16f); close()
            }
        }
    }

    val Category: ImageVector by lazy {
        icon24("Category") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f); lineTo(6.5f, 11f); horizontalLineTo(17.5f); close()
                moveTo(17.5f, 13f)
                curveTo(15.01f, 13f, 13f, 15.01f, 13f, 17.5f)
                curveTo(13f, 19.99f, 15.01f, 22f, 17.5f, 22f)
                curveTo(19.99f, 22f, 22f, 19.99f, 22f, 17.5f)
                curveTo(22f, 15.01f, 19.99f, 13f, 17.5f, 13f)
                close()
                moveTo(3f, 13.5f); verticalLineTo(21.5f); horizontalLineTo(11f); verticalLineTo(13.5f); close()
            }
        }
    }

    val Copy: ImageVector by lazy {
        icon24("Copy") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(16f, 1f); horizontalLineTo(4f)
                curveTo(2.9f, 1f, 2f, 1.9f, 2f, 3f)
                verticalLineTo(17f); horizontalLineTo(4f); verticalLineTo(3f)
                horizontalLineTo(16f); close()
                moveTo(19f, 5f); horizontalLineTo(8f)
                curveTo(6.9f, 5f, 6f, 5.9f, 6f, 7f)
                verticalLineTo(21f)
                curveTo(6f, 22.1f, 6.9f, 23f, 8f, 23f)
                horizontalLineTo(19f)
                curveTo(20.1f, 23f, 21f, 22.1f, 21f, 21f)
                verticalLineTo(7f)
                curveTo(21f, 5.9f, 20.1f, 5f, 19f, 5f)
                close()
                moveTo(19f, 21f); horizontalLineTo(8f); verticalLineTo(7f)
                horizontalLineTo(19f); close()
            }
        }
    }

    val SwapHoriz: ImageVector by lazy {
        icon24("SwapHoriz") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6.99f, 11f); lineTo(3f, 15f); lineTo(6.99f, 19f); verticalLineTo(16f)
                horizontalLineTo(14f); verticalLineTo(14f); horizontalLineTo(6.99f); close()
                moveTo(21f, 9f); lineTo(17.01f, 5f); verticalLineTo(8f); horizontalLineTo(10f)
                verticalLineTo(10f); horizontalLineTo(17.01f); verticalLineTo(13f); close()
            }
        }
    }

    val CreditCard: ImageVector by lazy {
        icon24("CreditCard") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20f, 4f); horizontalLineTo(4f)
                curveTo(2.89f, 4f, 2f, 4.89f, 2f, 6f)
                verticalLineTo(18f)
                curveTo(2f, 19.11f, 2.89f, 20f, 4f, 20f)
                horizontalLineTo(20f)
                curveTo(21.11f, 20f, 22f, 19.11f, 22f, 18f)
                verticalLineTo(6f)
                curveTo(22f, 4.89f, 21.11f, 4f, 20f, 4f)
                close()
                moveTo(20f, 18f); horizontalLineTo(4f); verticalLineTo(12f); horizontalLineTo(20f); close()
                moveTo(20f, 8f); horizontalLineTo(4f); verticalLineTo(6f); horizontalLineTo(20f); close()
            }
        }
    }

    val Smartphone: ImageVector by lazy {
        icon24("Smartphone") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17f, 1.01f); lineTo(7f, 1f)
                curveTo(5.9f, 1f, 5f, 1.9f, 5f, 3f)
                verticalLineTo(21f)
                curveTo(5f, 22.1f, 5.9f, 23f, 7f, 23f)
                horizontalLineTo(17f)
                curveTo(18.1f, 23f, 19f, 22.1f, 19f, 21f)
                verticalLineTo(3f)
                curveTo(19f, 1.9f, 18.1f, 1.01f, 17f, 1.01f)
                close()
                moveTo(17f, 19f); horizontalLineTo(7f); verticalLineTo(5f); horizontalLineTo(17f); close()
            }
        }
    }

    val AccountBalance: ImageVector by lazy {
        icon24("AccountBalance") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 10f); verticalLineTo(17f); horizontalLineTo(7f); verticalLineTo(10f); close()
                moveTo(10.5f, 10f); verticalLineTo(17f); horizontalLineTo(13.5f); verticalLineTo(10f); close()
                moveTo(2f, 22f); horizontalLineTo(22f); verticalLineTo(19f); horizontalLineTo(2f); close()
                moveTo(17f, 10f); verticalLineTo(17f); horizontalLineTo(20f); verticalLineTo(10f); close()
                moveTo(12f, 1f); lineTo(2f, 6f); verticalLineTo(8f); horizontalLineTo(22f); verticalLineTo(6f); close()
            }
        }
    }

    val Repeat: ImageVector by lazy {
        icon24("Repeat") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7f, 7f); horizontalLineTo(17f); verticalLineTo(10f); lineTo(21f, 6f)
                lineTo(17f, 2f); verticalLineTo(5f); horizontalLineTo(5f); verticalLineTo(11f)
                horizontalLineTo(7f); close()
                moveTo(17f, 17f); horizontalLineTo(7f); verticalLineTo(14f); lineTo(3f, 18f)
                lineTo(7f, 22f); verticalLineTo(19f); horizontalLineTo(19f); verticalLineTo(13f)
                horizontalLineTo(17f); close()
            }
        }
    }

    val Label: ImageVector by lazy {
        icon24("Label") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17.63f, 5.84f)
                curveTo(17.27f, 5.33f, 16.67f, 5f, 16f, 5f)
                lineTo(5f, 5.01f)
                curveTo(3.9f, 5.01f, 3f, 5.9f, 3f, 7f)
                verticalLineTo(17f)
                curveTo(3f, 18.1f, 3.9f, 18.99f, 5f, 18.99f)
                lineTo(16f, 19f)
                curveTo(16.67f, 19f, 17.27f, 18.67f, 17.63f, 18.16f)
                lineTo(22f, 12f)
                close()
            }
        }
    }

    val Settings: ImageVector by lazy {
        icon24("Settings") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.14f, 12.94f)
                curveTo(19.18f, 12.64f, 19.2f, 12.33f, 19.2f, 12f)
                curveTo(19.2f, 11.68f, 19.18f, 11.36f, 19.13f, 11.06f)
                lineTo(21.16f, 9.48f)
                curveTo(21.34f, 9.34f, 21.39f, 9.07f, 21.28f, 8.87f)
                lineTo(19.36f, 5.55f)
                curveTo(19.24f, 5.33f, 18.99f, 5.26f, 18.77f, 5.33f)
                lineTo(16.38f, 6.29f)
                curveTo(15.88f, 5.91f, 15.35f, 5.59f, 14.76f, 5.35f)
                lineTo(14.4f, 2.81f)
                curveTo(14.36f, 2.57f, 14.16f, 2.4f, 13.92f, 2.4f)
                horizontalLineTo(10.08f)
                curveTo(9.84f, 2.4f, 9.65f, 2.57f, 9.61f, 2.81f)
                lineTo(9.25f, 5.35f)
                curveTo(8.66f, 5.59f, 8.12f, 5.92f, 7.63f, 6.29f)
                lineTo(5.24f, 5.33f)
                curveTo(5.02f, 5.25f, 4.77f, 5.33f, 4.65f, 5.55f)
                lineTo(2.74f, 8.87f)
                curveTo(2.62f, 9.08f, 2.66f, 9.34f, 2.86f, 9.48f)
                lineTo(4.89f, 11.06f)
                curveTo(4.84f, 11.36f, 4.8f, 11.69f, 4.8f, 12f)
                curveTo(4.8f, 12.31f, 4.82f, 12.64f, 4.87f, 12.94f)
                lineTo(2.84f, 14.52f)
                curveTo(2.66f, 14.66f, 2.61f, 14.93f, 2.72f, 15.13f)
                lineTo(4.64f, 18.45f)
                curveTo(4.76f, 18.67f, 5.01f, 18.74f, 5.23f, 18.67f)
                lineTo(7.62f, 17.71f)
                curveTo(8.12f, 18.09f, 8.65f, 18.41f, 9.24f, 18.65f)
                lineTo(9.6f, 21.19f)
                curveTo(9.65f, 21.43f, 9.84f, 21.6f, 10.08f, 21.6f)
                horizontalLineTo(13.92f)
                curveTo(14.16f, 21.6f, 14.36f, 21.43f, 14.39f, 21.19f)
                lineTo(14.75f, 18.65f)
                curveTo(15.34f, 18.41f, 15.88f, 18.09f, 16.37f, 17.71f)
                lineTo(18.76f, 18.67f)
                curveTo(18.98f, 18.75f, 19.23f, 18.67f, 19.35f, 18.45f)
                lineTo(21.27f, 15.13f)
                curveTo(21.39f, 14.91f, 21.34f, 14.66f, 21.15f, 14.52f)
                close()
                moveTo(12f, 15.6f)
                curveTo(10.02f, 15.6f, 8.4f, 13.98f, 8.4f, 12f)
                curveTo(8.4f, 10.02f, 10.02f, 8.4f, 12f, 8.4f)
                curveTo(13.98f, 8.4f, 15.6f, 10.02f, 15.6f, 12f)
                curveTo(15.6f, 13.98f, 13.98f, 15.6f, 12f, 15.6f)
                close()
            }
        }
    }

    val Lock: ImageVector by lazy {
        icon24("Lock") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(18f, 8f); horizontalLineTo(17f); verticalLineTo(6f)
                curveTo(17f, 3.24f, 14.76f, 1f, 12f, 1f)
                curveTo(9.24f, 1f, 7f, 3.24f, 7f, 6f)
                verticalLineTo(8f); horizontalLineTo(6f)
                curveTo(4.9f, 8f, 4f, 8.9f, 4f, 10f)
                verticalLineTo(20f)
                curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
                horizontalLineTo(18f)
                curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
                verticalLineTo(10f)
                curveTo(20f, 8.9f, 19.1f, 8f, 18f, 8f)
                close()
                moveTo(12f, 17f)
                curveTo(10.9f, 17f, 10f, 16.1f, 10f, 15f)
                curveTo(10f, 13.9f, 10.9f, 13f, 12f, 13f)
                curveTo(13.1f, 13f, 14f, 13.9f, 14f, 15f)
                curveTo(14f, 16.1f, 13.1f, 17f, 12f, 17f)
                close()
                moveTo(15.1f, 8f); horizontalLineTo(8.9f); verticalLineTo(6f)
                curveTo(8.9f, 4.29f, 10.29f, 2.9f, 12f, 2.9f)
                curveTo(13.71f, 2.9f, 15.1f, 4.29f, 15.1f, 6f)
                verticalLineTo(8f); close()
            }
        }
    }

    val Flag: ImageVector by lazy {
        icon24("Flag") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(14.4f, 6f); lineTo(14f, 4f); horizontalLineTo(5f); verticalLineTo(21f)
                horizontalLineTo(7f); verticalLineTo(14f); horizontalLineTo(12.6f); lineTo(13f, 16f)
                horizontalLineTo(20f); verticalLineTo(6f); close()
            }
        }
    }

    val People: ImageVector by lazy {
        icon24("People") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(16f, 11f)
                curveTo(17.66f, 11f, 18.99f, 9.66f, 18.99f, 8f)
                curveTo(18.99f, 6.34f, 17.66f, 5f, 16f, 5f)
                curveTo(14.34f, 5f, 13f, 6.34f, 13f, 8f)
                curveTo(13f, 9.66f, 14.34f, 11f, 16f, 11f)
                close()
                moveTo(8f, 11f)
                curveTo(9.66f, 11f, 10.99f, 9.66f, 10.99f, 8f)
                curveTo(10.99f, 6.34f, 9.66f, 5f, 8f, 5f)
                curveTo(6.34f, 5f, 5f, 6.34f, 5f, 8f)
                curveTo(5f, 9.66f, 6.34f, 11f, 8f, 11f)
                close()
                moveTo(8f, 13f)
                curveTo(5.67f, 13f, 1f, 14.17f, 1f, 16.5f)
                verticalLineTo(19f); horizontalLineTo(15f); verticalLineTo(16.5f)
                curveTo(15f, 14.17f, 10.33f, 13f, 8f, 13f)
                close()
                moveTo(16f, 13f)
                curveTo(15.71f, 13f, 15.38f, 13.02f, 15.03f, 13.05f)
                curveTo(16.19f, 13.89f, 17f, 15.02f, 17f, 16.5f)
                verticalLineTo(19f); horizontalLineTo(23f); verticalLineTo(16.5f)
                curveTo(23f, 14.17f, 18.33f, 13f, 16f, 13f)
                close()
            }
        }
    }

    val Visibility: ImageVector by lazy {
        icon24("Visibility") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 4.5f)
                curveTo(7f, 4.5f, 2.73f, 7.61f, 1f, 12f)
                curveTo(2.73f, 16.39f, 7f, 19.5f, 12f, 19.5f)
                curveTo(17f, 19.5f, 21.27f, 16.39f, 23f, 12f)
                curveTo(21.27f, 7.61f, 17f, 4.5f, 12f, 4.5f)
                close()
                moveTo(12f, 17f)
                curveTo(9.24f, 17f, 7f, 14.76f, 7f, 12f)
                curveTo(7f, 9.24f, 9.24f, 7f, 12f, 7f)
                curveTo(14.76f, 7f, 17f, 9.24f, 17f, 12f)
                curveTo(17f, 14.76f, 14.76f, 17f, 12f, 17f)
                close()
                moveTo(12f, 9f)
                curveTo(10.34f, 9f, 9f, 10.34f, 9f, 12f)
                curveTo(9f, 13.66f, 10.34f, 15f, 12f, 15f)
                curveTo(13.66f, 15f, 15f, 13.66f, 15f, 12f)
                curveTo(15f, 10.34f, 13.66f, 9f, 12f, 9f)
                close()
            }
        }
    }

    val VisibilityOff: ImageVector by lazy {
        icon24("VisibilityOff") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 7f)
                curveTo(14.76f, 7f, 17f, 9.24f, 17f, 12f)
                curveTo(17f, 12.65f, 16.87f, 13.26f, 16.64f, 13.83f)
                lineTo(19.56f, 16.75f)
                curveTo(21.07f, 15.49f, 22.26f, 13.86f, 23f, 12f)
                curveTo(21.27f, 7.61f, 17f, 4.5f, 12f, 4.5f)
                curveTo(10.6f, 4.5f, 9.26f, 4.75f, 8.04f, 5.2f)
                lineTo(10.2f, 7.36f)
                curveTo(10.74f, 7.13f, 11.35f, 7f, 12f, 7f)
                close()
                moveTo(2f, 4.27f); lineTo(4.28f, 6.55f); lineTo(4.74f, 7.01f)
                curveTo(3.08f, 8.3f, 1.78f, 10.02f, 1f, 12f)
                curveTo(2.73f, 16.39f, 7f, 19.5f, 12f, 19.5f)
                curveTo(13.55f, 19.5f, 15.03f, 19.2f, 16.38f, 18.66f)
                lineTo(16.8f, 19.08f); lineTo(19.73f, 22f); lineTo(21f, 20.73f)
                lineTo(3.27f, 3f); close()
                moveTo(7.53f, 9.8f); lineTo(9.08f, 11.35f)
                curveTo(9.03f, 11.56f, 9f, 11.78f, 9f, 12f)
                curveTo(9f, 13.66f, 10.34f, 15f, 12f, 15f)
                curveTo(12.22f, 15f, 12.44f, 14.97f, 12.65f, 14.92f)
                lineTo(14.2f, 16.47f)
                curveTo(13.53f, 16.8f, 12.79f, 17f, 12f, 17f)
                curveTo(9.24f, 17f, 7f, 14.76f, 7f, 12f)
                curveTo(7f, 11.21f, 7.2f, 10.47f, 7.53f, 9.8f)
                close()
            }
        }
    }

    val Camera: ImageVector by lazy {
        icon24("Camera") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(9f, 2f); lineTo(7.17f, 4f); horizontalLineTo(4f)
                curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f)
                verticalLineTo(18f)
                curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
                horizontalLineTo(20f)
                curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
                verticalLineTo(6f)
                curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f)
                horizontalLineTo(16.83f); lineTo(15f, 2f); close()
                moveTo(12f, 17f)
                curveTo(9.24f, 17f, 7f, 14.76f, 7f, 12f)
                curveTo(7f, 9.24f, 9.24f, 7f, 12f, 7f)
                curveTo(14.76f, 7f, 17f, 9.24f, 17f, 12f)
                curveTo(17f, 14.76f, 14.76f, 17f, 12f, 17f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 9f)
                arcTo(3f, 3f, 0f, true, true, 12f, 15f)
                arcTo(3f, 3f, 0f, true, true, 12f, 9f)
                close()
            }
        }
    }

    val Photo: ImageVector by lazy {
        icon24("Photo") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(21f, 19f); verticalLineTo(5f)
                curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
                horizontalLineTo(5f)
                curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
                verticalLineTo(19f)
                curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
                horizontalLineTo(19f)
                curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
                close()
                moveTo(8.5f, 13.5f); lineTo(11f, 16.51f); lineTo(14.5f, 12f); lineTo(19f, 18f)
                horizontalLineTo(5f); close()
            }
        }
    }

    val Insights: ImageVector by lazy {
        icon24("Insights") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(5f, 9.2f); horizontalLineTo(8f); verticalLineTo(19f); horizontalLineTo(5f); close()
                moveTo(10.6f, 5f); horizontalLineTo(13.4f); verticalLineTo(19f); horizontalLineTo(10.6f); close()
                moveTo(16.2f, 13f); horizontalLineTo(19f); verticalLineTo(19f); horizontalLineTo(16.2f); close()
            }
        }
    }

    private inline fun icon24(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()
}
