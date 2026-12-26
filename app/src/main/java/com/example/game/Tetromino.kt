package com.example.game

import com.example.ui.theme.JewelBlue
import com.example.ui.theme.JewelCyan
import com.example.ui.theme.JewelGreen
import com.example.ui.theme.JewelOrange
import com.example.ui.theme.JewelPalette
import com.example.ui.theme.JewelPink
import com.example.ui.theme.JewelPurple
import com.example.ui.theme.JewelRed
import com.example.ui.theme.JewelYellow

data class GridPoint(val x: Int, val y: Int)

/**
 * Classic 7 tetrominoes mapped to the exact glossy jewel colors seen in the user's reference image.
 * The falling 2x2 O-piece is Vivid Red just like the screenshot.
 */
enum class Tetromino(
    val palette: JewelPalette,
    val colorId: Int,
    val spawnX: Int,
    val spawnY: Int,
    private val rotations: List<List<GridPoint>>,
) {
    O(
        palette = JewelRed,
        colorId = 1,
        spawnX = 4,
        spawnY = 0,
        rotations = listOf(
            listOf(GridPoint(0, 0), GridPoint(1, 0), GridPoint(0, 1), GridPoint(1, 1)),
            listOf(GridPoint(0, 0), GridPoint(1, 0), GridPoint(0, 1), GridPoint(1, 1)),
            listOf(GridPoint(0, 0), GridPoint(1, 0), GridPoint(0, 1), GridPoint(1, 1)),
            listOf(GridPoint(0, 0), GridPoint(1, 0), GridPoint(0, 1), GridPoint(1, 1)),
        ),
    ),
    I(
        palette = JewelCyan,
        colorId = 2,
        spawnX = 3,
        spawnY = 0,
        rotations = listOf(
            listOf(GridPoint(0, 1), GridPoint(1, 1), GridPoint(2, 1), GridPoint(3, 1)),
            listOf(GridPoint(2, 0), GridPoint(2, 1), GridPoint(2, 2), GridPoint(2, 3)),
            listOf(GridPoint(0, 2), GridPoint(1, 2), GridPoint(2, 2), GridPoint(3, 2)),
            listOf(GridPoint(1, 0), GridPoint(1, 1), GridPoint(1, 2), GridPoint(1, 3)),
        ),
    ),
    S(
        palette = JewelGreen,
        colorId = 3,
        spawnX = 3,
        spawnY = 0,
        rotations = listOf(
            listOf(GridPoint(1, 0), GridPoint(2, 0), GridPoint(0, 1), GridPoint(1, 1)),
            listOf(GridPoint(1, 0), GridPoint(1, 1), GridPoint(2, 1), GridPoint(2, 2)),
            listOf(GridPoint(1, 1), GridPoint(2, 1), GridPoint(0, 2), GridPoint(1, 2)),
            listOf(GridPoint(0, 0), GridPoint(0, 1), GridPoint(1, 1), GridPoint(1, 2)),
        ),
    ),
    Z(
        palette = JewelPink,
        colorId = 4,
        spawnX = 3,
        spawnY = 0,
        rotations = listOf(
            listOf(GridPoint(0, 0), GridPoint(1, 0), GridPoint(1, 1), GridPoint(2, 1)),
            listOf(GridPoint(2, 0), GridPoint(1, 1), GridPoint(2, 1), GridPoint(1, 2)),
            listOf(GridPoint(0, 1), GridPoint(1, 1), GridPoint(1, 2), GridPoint(2, 2)),
            listOf(GridPoint(1, 0), GridPoint(0, 1), GridPoint(1, 1), GridPoint(0, 2)),
        ),
    ),
    L(
        palette = JewelYellow,
        colorId = 5,
        spawnX = 3,
        spawnY = 0,
        rotations = listOf(
            listOf(GridPoint(2, 0), GridPoint(0, 1), GridPoint(1, 1), GridPoint(2, 1)),
            listOf(GridPoint(1, 0), GridPoint(1, 1), GridPoint(1, 2), GridPoint(2, 2)),
            listOf(GridPoint(0, 1), GridPoint(1, 1), GridPoint(2, 1), GridPoint(0, 2)),
            listOf(GridPoint(0, 0), GridPoint(1, 0), GridPoint(1, 1), GridPoint(1, 2)),
        ),
    ),
    T(
        palette = JewelOrange,
        colorId = 6,
        spawnX = 3,
        spawnY = 0,
        rotations = listOf(
            listOf(GridPoint(1, 0), GridPoint(0, 1), GridPoint(1, 1), GridPoint(2, 1)),
            listOf(GridPoint(1, 0), GridPoint(1, 1), GridPoint(2, 1), GridPoint(1, 2)),
            listOf(GridPoint(0, 1), GridPoint(1, 1), GridPoint(2, 1), GridPoint(1, 2)),
            listOf(GridPoint(1, 0), GridPoint(0, 1), GridPoint(1, 1), GridPoint(1, 2)),
        ),
    ),
    J(
        palette = JewelPurple,
        colorId = 7,
        spawnX = 3,
        spawnY = 0,
        rotations = listOf(
            listOf(GridPoint(0, 0), GridPoint(0, 1), GridPoint(1, 1), GridPoint(2, 1)),
            listOf(GridPoint(1, 0), GridPoint(2, 0), GridPoint(1, 1), GridPoint(1, 2)),
            listOf(GridPoint(0, 1), GridPoint(1, 1), GridPoint(2, 1), GridPoint(2, 2)),
            listOf(GridPoint(1, 0), GridPoint(1, 1), GridPoint(0, 2), GridPoint(1, 2)),
        ),
    );

    fun cells(rotation: Int): List<GridPoint> = rotations[rotation.mod(4)]

    companion object {
        fun paletteForColorId(colorId: Int): JewelPalette = when (colorId) {
            1 -> JewelRed
            2 -> JewelCyan
            3 -> JewelGreen
            4 -> JewelPink
            5 -> JewelYellow
            6 -> JewelOrange
            7 -> JewelPurple
            8 -> JewelBlue
            else -> JewelCyan
        }
    }
}

/**
 * Super Rotation System (SRS) clockwise wall kick offsets (y-down coordinate system).
 */
object SrsWallKicks {
    private val jlstzCw = mapOf(
        0 to listOf(GridPoint(0, 0), GridPoint(-1, 0), GridPoint(-1, -1), GridPoint(0, 2), GridPoint(-1, 2)),
        1 to listOf(GridPoint(0, 0), GridPoint(1, 0), GridPoint(1, 1), GridPoint(0, -2), GridPoint(1, -2)),
        2 to listOf(GridPoint(0, 0), GridPoint(1, 0), GridPoint(1, -1), GridPoint(0, 2), GridPoint(1, 2)),
        3 to listOf(GridPoint(0, 0), GridPoint(-1, 0), GridPoint(-1, 1), GridPoint(0, -2), GridPoint(-1, -2)),
    )

    private val iCw = mapOf(
        0 to listOf(GridPoint(0, 0), GridPoint(-2, 0), GridPoint(1, 0), GridPoint(-2, 1), GridPoint(1, -2)),
        1 to listOf(GridPoint(0, 0), GridPoint(-1, 0), GridPoint(2, 0), GridPoint(-1, -2), GridPoint(2, 1)),
        2 to listOf(GridPoint(0, 0), GridPoint(2, 0), GridPoint(-1, 0), GridPoint(2, -1), GridPoint(-1, 2)),
        3 to listOf(GridPoint(0, 0), GridPoint(1, 0), GridPoint(-2, 0), GridPoint(1, 2), GridPoint(-2, -1)),
    )

    fun kicksFor(type: Tetromino, fromRotation: Int): List<GridPoint> = when (type) {
        Tetromino.O -> listOf(GridPoint(0, 0))
        Tetromino.I -> iCw[fromRotation.mod(4)] ?: listOf(GridPoint(0, 0))
        else -> jlstzCw[fromRotation.mod(4)] ?: listOf(GridPoint(0, 0))
    }
}
