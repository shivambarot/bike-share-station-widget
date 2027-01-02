package io.github.shivambarot.bikewidget;

/** Works out the layout and text sizes, in dp, that fit a widget. Has no Android classes, so it is unit tested. */
final class WidgetSize {
    /** Height of a line of text compared with its size. */
    private static final float LINE = 1.35f;
    /** Below this, text is too small to read, so some stations are hidden instead. */
    private static final float SMALLEST = 9;
    /** Below this width, a name and two columns of numbers do not fit side by side. */
    private static final int NARROW = 210;

    boolean narrow;
    /** How many stations fit. */
    int rows;
    float sidePadding;
    float topPadding;
    float header;
    float name;
    float number;
    /** The words "bikes" and "docks" beside the numbers, in the narrow layout only. */
    float word;

    private WidgetSize() {}

    /** Width and height are 0 when the home screen does not report them. */
    static WidgetSize of(int width, int height, int stations, float fontScale) {
        if (width == 0) width = 250;
        if (height == 0) height = 30 + 30 * stations;
        WidgetSize s = new WidgetSize();
        s.narrow = width < NARROW;
        boolean flat = height < 80;
        s.sidePadding = width < 250 ? 12 : 16;
        s.topPadding = flat ? 5 : 10;
        s.header = flat ? 10 : Math.min(12 * fontScale, 16);
        float space = height - 2 * s.topPadding - s.header * LINE;
        // A narrow row has two lines: the name, and the numbers.
        float smallestRow = SMALLEST * LINE * (s.narrow ? 2 : 1);
        s.rows = Math.max(1, Math.min(stations, (int) (space / smallestRow)));
        float line = space / s.rows / LINE;
        if (s.narrow) {
            // Share the row between the two lines, 9 parts to 11.
            s.name = Math.min(Math.min(15 * fontScale, 20), line * 0.45f);
            s.number = Math.min(Math.min(18 * fontScale, 20), line * 0.55f);
            s.word = Math.min(s.number, 12);
        } else {
            s.name = Math.min(15 * fontScale, line);
            s.number = Math.min(Math.min(20 * fontScale, 26), line);
        }
        return s;
    }
}
