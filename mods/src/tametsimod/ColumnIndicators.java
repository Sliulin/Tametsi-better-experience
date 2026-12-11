package tametsimod;

import puzzle.ColumnHint;
import puzzle.Puzzle;
import java.awt.Graphics2D;

/** Draw around the original text using its font, baseline, scale and rotation. */
public final class ColumnIndicators {
    private ColumnIndicators() {}

    public static void drawText(Graphics2D graphics, String text, float x, float y,
            Puzzle puzzle, ColumnHint hint) {
        graphics.drawString(text, x, y);
        if ((!RuntimeOptions.enabled(Feature.COLUMNS) && !RuntimeOptions.enabled(Feature.HINT_FLAG))
                || !ModRuntime.playing() || ColumnChord.action(hint, puzzle) == Chord.Action.NONE) return;
        HintRings.draw(graphics, HintRings.ring(graphics, text, x, y));
    }
}
