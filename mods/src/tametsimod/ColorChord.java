package tametsimod;

import graph.Graph;
import graph.Node;
import puzzle.Hint;
import puzzle.Puzzle;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Capture the original visible counter bounds; never infer colors from RGB or geometry. */
public final class ColorChord {
    private static Puzzle paintedPuzzle;
    private static Graph paintedGraph;
    private static int paintedWidth, paintedHeight;
    private static final List<Counter> counters = new ArrayList<Counter>();
    private ColorChord() {}

    public static synchronized void begin(Puzzle puzzle) {
        begin(puzzle, game.Game.w, game.Game.h);
    }

    public static synchronized void begin(Puzzle puzzle, int width, int height) {
        paintedPuzzle = puzzle;
        paintedGraph = puzzle == null ? null : puzzle.G;
        paintedWidth = width; paintedHeight = height;
        counters.clear();
    }

    public static void drawText(Graphics2D graphics, String text, float x, float y,
            Puzzle puzzle, Hint hint) {
        graphics.drawString(text, x, y);
        if ((!RuntimeOptions.enabled(Feature.COLORS) && !RuntimeOptions.enabled(Feature.HINT_FLAG))
                || !ModRuntime.playing()) return;
        Chord.Action action = action(hint, puzzle);
        if (action == Chord.Action.NONE) return;
        Ellipse2D ring = HintRings.ring(graphics, text, x, y);
        HintRings.draw(graphics, ring);
        Area area = new Area(ring);
        Shape clip = graphics.getClip();
        if (clip != null) area.intersect(new Area(clip));
        Shape screenArea = graphics.getTransform().createTransformedShape(area);
        synchronized (ColorChord.class) {
            if (paintedPuzzle == puzzle && paintedGraph == puzzle.G)
                counters.add(new Counter(hint, screenArea, action));
        }
    }

    static synchronized Hint hit(Puzzle puzzle, int x, int y) {
        if (!ModRuntime.playing() || paintedPuzzle != puzzle
                || puzzle == null || paintedGraph != puzzle.G
                || paintedWidth != game.Game.w || paintedHeight != game.Game.h) return null;
        for (Counter counter : counters) {
            Hint hint = counter.hint;
            if (puzzle.hints.contains(hint) && counter.area.contains(x, y)
                    && action(hint, puzzle) == counter.action)
                return hint;
        }
        return null;
    }

    static List<Node> targets(Hint hint, Puzzle puzzle) {
        return targets(hint, puzzle, Chord.Action.REVEAL);
    }

    static List<Node> targets(Hint hint, Puzzle puzzle, Chord.Action action) {
        if (hint == null || puzzle == null || !puzzle.hints.contains(hint))
            return Collections.emptyList();
        return Chord.targetsByIds(puzzle, hint.ids, hint.numMines, action);
    }

    static Chord.Action action(Hint hint, Puzzle puzzle) {
        return HintRings.enabled(Chord.actionByIds(puzzle, hint.ids, hint.numMines, null), Feature.COLORS);
    }

    private static final class Counter {
        final Hint hint;
        final Shape area;
        final Chord.Action action;
        Counter(Hint hint, Shape area, Chord.Action action) { this.hint = hint; this.area = area; this.action = action; }
    }
}
