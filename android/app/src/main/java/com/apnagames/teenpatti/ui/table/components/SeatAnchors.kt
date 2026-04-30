package com.apnagames.teenpatti.ui.table.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Avatar positions with respect to the table (matches table reference image):
 *
 * | Anchor             | Position on table          | Role / seat index   |
 * |--------------------|----------------------------|---------------------|
 * | DealerAnchor       | Top of the Table           | Dealer (no seat)    |
 * | FiveSeatAnchors[0] | Bottom of the Table        | Me (You)            |
 * | FiveSeatAnchors[1] | Bottom left of the Table   | Bottom-left player  |
 * | FiveSeatAnchors[2] | Top left of the Table      | Top-left player     |
 * | FiveSeatAnchors[3] | Top Right of the Table     | Top-right player    |
 * | FiveSeatAnchors[4] | Bottom right of the Table  | Bottom-right player |
 *
 * Anchors are defined in TABLE-RELATIVE coordinates (0–1): x=0 left edge, x=1 right edge, y=0 top, y=1 bottom.
 * Layout converts these to scene coordinates using the table's fitted rect (ContentScale.Fit).
 */
data class SeatAnchor(
    val x: Float,
    val y: Float,
    val cardTilt: Float
)

/** Width/height of the table drawable (R.drawable.table); used to compute fitted rect (ContentScale.Fit). */
const val TABLE_ASPECT_RATIO = 1.65f

/** Avatar position relative to the table (for labels, debugging, accessibility). */
enum class TablePosition {
    TOP_OF_TABLE,         // Dealer
    BOTTOM_OF_TABLE,      // Me (index 0)
    BOTTOM_LEFT_OF_TABLE,
    TOP_LEFT_OF_TABLE,
    TOP_RIGHT_OF_TABLE,
    BOTTOM_RIGHT_OF_TABLE
}

/** Position on table for each seat index (0..4); dealer is separate (TOP_OF_TABLE). */
val SeatIndexToTablePosition = listOf(
    TablePosition.BOTTOM_OF_TABLE,      // 0
    TablePosition.BOTTOM_LEFT_OF_TABLE, // 1
    TablePosition.TOP_LEFT_OF_TABLE,    // 2
    TablePosition.TOP_RIGHT_OF_TABLE,   // 3
    TablePosition.BOTTOM_RIGHT_OF_TABLE // 4
)

/**
 * Dealer position: Top of table, moved upward (negative y = above table top).
 */
val DealerAnchor = SeatAnchor(x = 0.5f, y = 0.15f, cardTilt = 0f)

/**
 * 5 player seats: table-relative (x,y). 0=Me, 1=BottomLeft, 2=TopLeft, 3=TopRight, 4=BottomRight.
 * Top seats (2,3) moved upward (smaller y) so avatars sit higher on screen.
 */
val FiveSeatAnchors = listOf(
    SeatAnchor(x = 0.50f, y = 0.80f, cardTilt = 0f),       // 0: Bottom of the Table
    SeatAnchor(x = 0.11f, y = 0.60f, cardTilt = 12f),  // 1: Bottom left of the Table
    SeatAnchor(x = 0.11f, y = 0.40f, cardTilt = -168f),// 2: Top left – moved up
    SeatAnchor(x = 0.89f, y = 0.40f, cardTilt = 168f), // 3: Top right – moved up
    SeatAnchor(x = 0.89f, y = 0.60f, cardTilt = -12f), // 4: Bottom right of the Table
)

/**
 * 6 player visual slots for PvP portrait table (relative UI slots, not backend seats):
 * 0=bottom-center (You), 1=bottom-left, 2=top-left, 3=top-center, 4=top-right, 5=bottom-right.
 */
val SixSeatAnchors = listOf(
    SeatAnchor(x = 0.50f, y = 1.00f, cardTilt = 0f),      // 0 bottom-center (You)
    SeatAnchor(x = 0.18f, y = 0.82f, cardTilt = 12f),      // 1 bottom-left
    SeatAnchor(x = 0.18f, y = 0.06f, cardTilt = -168f),    // 2 top-left
    SeatAnchor(x = 0.50f, y = 0.10f, cardTilt = 180f),     // 3 top-center
    SeatAnchor(x = 0.82f, y = 0.06f, cardTilt = 168f),     // 4 top-right
    SeatAnchor(x = 0.82f, y = 0.82f, cardTilt = -12f),     // 5 bottom-right
)

/**
 * Card group placement relative to avatar center (reference: OCTRO-style table).
 * Origin = avatar center; positive X = right, positive Y = down.
 */
data class SeatCardPlacement(
    val offsetX: Dp,
    val offsetY: Dp,
    val fanRotationDeg: Float,
    val avatarDrawsOnTopOfCards: Boolean
)

private val CardFanRightOffset = 22.dp
private val MeCardFanOverlayOffset = 48.dp
private val OpponentCardFanUpOffset = (-54).dp

/** Placement for me/you (index 0): cards centered on avatar (0 dp up, 0 dp left from center). */
val MeSeatCardPlacement = SeatCardPlacement(
    offsetX = 0.dp,
    offsetY = MeCardFanOverlayOffset,
    fanRotationDeg = 0f,
    avatarDrawsOnTopOfCards = false
)

/** Per-seat card placement for other seats (1–4). Index 0 uses [MeSeatCardPlacement].
 *  Top two avatars (2,3): cards above. Left side (1,2): cards on left. Right side (3,4): cards on right.
 */
val FiveSeatCardPlacements = listOf(
    MeSeatCardPlacement,                                                                                               // 0: Me – use same ref, overridden by me-specific logic in scene
    // Seats 1..4: always ABOVE avatar; left seats place cards LEFT, right seats place cards RIGHT.
    SeatCardPlacement(offsetX = 0.dp, offsetY = OpponentCardFanUpOffset, fanRotationDeg = -14f, avatarDrawsOnTopOfCards = false), // 1: Bottom-left
    SeatCardPlacement(offsetX = 0.dp, offsetY = OpponentCardFanUpOffset, fanRotationDeg = -14f, avatarDrawsOnTopOfCards = false), // 2: Top-left
    SeatCardPlacement(offsetX = 0.dp, offsetY = OpponentCardFanUpOffset, fanRotationDeg = 14f, avatarDrawsOnTopOfCards = false),     // 3: Top-right
    SeatCardPlacement(offsetX = 0.dp, offsetY = OpponentCardFanUpOffset, fanRotationDeg = 14f, avatarDrawsOnTopOfCards = false),     // 4: Bottom-right
)

/** Card placements by visual slot for 6-seat portrait layout. */
val SixSeatCardPlacements = listOf(
    MeSeatCardPlacement,                                                                                                  // 0 you
    SeatCardPlacement(offsetX = (-18).dp, offsetY = OpponentCardFanUpOffset, fanRotationDeg = -14f, avatarDrawsOnTopOfCards = false), // 1 bottom-left
    SeatCardPlacement(offsetX = (-20).dp, offsetY = OpponentCardFanUpOffset, fanRotationDeg = -14f, avatarDrawsOnTopOfCards = false), // 2 top-left
    SeatCardPlacement(offsetX = 0.dp, offsetY = (-58).dp, fanRotationDeg = 0f, avatarDrawsOnTopOfCards = false),                      // 3 top-center
    SeatCardPlacement(offsetX = 20.dp, offsetY = OpponentCardFanUpOffset, fanRotationDeg = 14f, avatarDrawsOnTopOfCards = false),     // 4 top-right
    SeatCardPlacement(offsetX = 18.dp, offsetY = OpponentCardFanUpOffset, fanRotationDeg = 14f, avatarDrawsOnTopOfCards = false),     // 5 bottom-right
)

/** Packed (face-down) card size for me/you. */
val MePackedCardSizeDp = 65.dp
/** Packed card size for other seats. */
val OtherPackedCardSizeDp = 65.dp
/** Card size for me/you (index 0). */
val MeCardSizeDp = MePackedCardSizeDp
/** Card size for other seats. */
val OtherCardSizeDp = OtherPackedCardSizeDp
