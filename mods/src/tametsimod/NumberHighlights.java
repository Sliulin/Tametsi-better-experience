package tametsimod;

import game.Game;
import graph.Graph;
import graph.Node;
import puzzle.Puzzle;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.event.KeyEvent;
import java.util.concurrent.TimeUnit;
import javax.swing.Timer;

/** A short-lived overlay on the output frame, independent of the cached board and P/Ctrl. */
public final class NumberHighlights {
    private static final int DURATION_MS = 3000;
    private static final long DURATION_NS = TimeUnit.MILLISECONDS.toNanos(DURATION_MS);
    static final Color REVEAL_COLOR = new Color(64, 247, 255);
    static final Color FLAG_COLOR = new Color(255, 165, 66);
    private static boolean down;
    private static Puzzle puzzle;
    private static Graph graph;
    private static long started;
    private static Timer expiry;
    private NumberHighlights() {}

    static boolean pressed(Game game, KeyEvent event) {
        if (event.getKeyCode() != KeyEvent.VK_H || !RuntimeOptions.enabled(Feature.NUMBER_HIGHLIGHTS)) return false;
        if (down) return true;
        if (event.getModifiersEx() != 0 || !ModRuntime.playing() || game.puzzle == null || game.puzzle.G == null) return false;
        down = true;
        puzzle = game.puzzle;
        graph = puzzle.G;
        started = System.nanoTime();
        if (expiry != null) expiry.stop();
        expiry = new Timer(DURATION_MS, e -> game.repaint());
        expiry.setRepeats(false);
        expiry.start();
        game.repaint();
        return true;
    }

    static boolean released(KeyEvent event) {
        if (event.getKeyCode() != KeyEvent.VK_H) return false;
        boolean consumed = down;
        down = false;
        return consumed;
    }

    static void focusLost() { down = false; }

    public static void draw(Graphics2D graphics, Puzzle current) {
        if (puzzle == null) return;
        if (current != puzzle || current.G != graph || System.nanoTime() - started >= DURATION_NS) {
            puzzle = null;
            graph = null;
            return;
        }
        if (!RuntimeOptions.enabled(Feature.NUMBER_HIGHLIGHTS) || !ModRuntime.playing()) return;
        boolean reveal = RuntimeOptions.enabled(Feature.REVEAL), flag = RuntimeOptions.enabled(Feature.FLAG);
        if (!reveal && !flag) return;
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            Shape clip = copy.getClip();
            for (Node node : current.G.V.values()) {
                Chord.Action action = Chord.numberAction(node);
                if (action == Chord.Action.NONE || (action == Chord.Action.REVEAL ? !reveal : !flag)
                        || node.poly == null) continue;
                Shape tile = node.poly.toPath2D(node.pos.x, node.pos.y);
                float width = (float) Math.max(1.5, Math.min(4, Math.min(node.poly.getWidth(), node.poly.getHeight()) * 0.08));
                copy.setClip(clip);
                copy.clip(tile);
                copy.setStroke(new BasicStroke(width * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                copy.setColor(action == Chord.Action.REVEAL ? REVEAL_COLOR : FLAG_COLOR);
                copy.draw(tile);
            }
        } finally { copy.dispose(); }
    }
}
