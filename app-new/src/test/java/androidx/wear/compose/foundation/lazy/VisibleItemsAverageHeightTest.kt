package androidx.wear.compose.foundation.lazy

import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * issue #19 回归：TransformingLazyColumnMeasureResult.visibleItemsAverageHeight 在
 * visibleItems 为空时曾抛 ArithmeticException: divide by zero（AppCenter 栈 t99.g SourceFile:38）。
 */
class VisibleItemsAverageHeightTest {

    private val fakeMeasureResult = object : MeasureResult {
        override val width: Int = 200
        override val height: Int = 200
        override val alignmentLines: Map<androidx.compose.ui.layout.AlignmentLine, Int> =
            emptyMap()
        override fun placeChildren() = Unit
    }

    private val fakeDensity = object : Density {
        override val density: Float = 1f
        override val fontScale: Float = 1f
    }

    private fun measureResultWith(visibleItems: List<TransformingLazyColumnVisibleItemInfo>) =
        TransformingLazyColumnMeasureResult(
            measureResult = fakeMeasureResult,
            anchorItemKey = "anchor",
            anchorItemIndex = 0,
            anchorItemScrollOffset = 0,
            lastMeasuredItemHeight = 0,
            coroutineScope = CoroutineScope(Dispatchers.Unconfined),
            visibleItems = visibleItems,
            totalItemsCount = visibleItems.size,
            itemSpacing = 0,
            childConstraints = Constraints(),
            density = fakeDensity,
            beforeContentPadding = 0,
            afterContentPadding = 0,
            canScrollForward = false,
            canScrollBackward = false,
            reverseLayout = false,
            consumedScroll = 0f,
        )

    @Test
    fun emptyVisibleItemsReturnsZeroInsteadOfThrowing() {
        // 修复前：visibleItems.size == 0 → / by zero 抛 ArithmeticException
        assertEquals(0, measureResultWith(emptyList()).visibleItemsAverageHeight)
    }

    @Test
    fun nonEmptyVisibleItemsStillDividesByCount() {
        val items =
            listOf(
                // placeable = null → measuredHeight = 0；(0+0)/2 = 0，且不走守卫分支
                measuredItem(index = 0),
                measuredItem(index = 1),
            )
        val result = measureResultWith(items).visibleItemsAverageHeight
        assertEquals(items.sumOf { it.measuredHeight } / items.size, result)
    }

    private fun measuredItem(index: Int) =
        TransformingLazyColumnMeasuredItem(
            index = index,
            placeable = null,
            containerConstraints = Constraints(),
            offset = index * 40,
            spacing = 0,
            leftPadding = 0,
            rightPadding = 0,
            measureScrollProgress =
                TransformingLazyColumnItemScrollProgress(
                    topOffsetFraction = 0f,
                    bottomOffsetFraction = 1f,
                ),
            measurementDirection = MeasurementDirection.DOWNWARD,
            horizontalAlignment = Alignment.Start,
            layoutDirection = LayoutDirection.Ltr,
            reverseLayout = false,
            key = "item-$index",
            contentType = null,
        )
}
