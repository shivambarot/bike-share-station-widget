package io.github.shivambarot.bikewidget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WidgetSizeTest {
    @Test
    public void usualSizeKeepsFullText() {
        WidgetSize s = WidgetSize.of(330, 190, 3, 1);
        assertFalse(s.narrow);
        assertEquals(3, s.rows);
        assertEquals(20, s.number, 0);
        assertEquals(15, s.name, 0);
    }

    @Test
    public void everythingAlwaysFitsTheHeight() {
        for (int width = 110; width <= 400; width += 10) {
            for (int height = 40; height <= 400; height += 5) {
                for (int stations = 1; stations <= WidgetConfig.MAX_STATIONS; stations++) {
                    for (float scale : new float[]{0.85f, 1, 1.5f, 2}) {
                        WidgetSize s = WidgetSize.of(width, height, stations, scale);
                        float row = (s.narrow ? s.name + s.number : Math.max(s.name, s.number)) * 1.35f;
                        float used = 2 * s.topPadding + s.header * 1.35f + s.rows * row;
                        String at = width + "x" + height + ", " + stations + " stations, text " + scale;
                        assertTrue(at, used <= height + 0.1);
                        assertTrue(at, s.rows >= 1 && s.rows <= stations);
                    }
                }
            }
        }
    }

    @Test
    public void smallWidgetShowsOneStationAndHidesTheRest() {
        assertEquals(1, WidgetSize.of(330, 50, 1, 1).rows);
        assertTrue(WidgetSize.of(330, 50, 6, 1).rows < 6);
    }
}
