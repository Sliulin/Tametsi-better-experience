package tametsimod;

import game.Game;
import game.GameLogic;
import game.State;
import graph.Node;
import puzzle.ColumnHint;
import puzzle.Hint;
import java.util.List;
import io.Binding;
import io.MouseHandler;
import io.SoundHandler;
import java.awt.event.MouseEvent;
import util.Util;

/** Adds shortcuts for number cells and hints to the normal mouse reveal action. */
public final class ChordMouseHandler extends MouseHandler {
    public ChordMouseHandler(MouseHandler original) {
        super(original.game, original.G);
    }

    private static boolean matches(Binding binding, MouseEvent event) {
        return binding != null && binding.matches(event);
    }

    boolean eligible(MouseEvent event) {
        if (!ModRuntime.playing() || G == null) return false;
        // Respect the original action priority and the existing reveal binding.
        if (matches(State.showCanvasBinding1, event) || matches(State.showCanvasBinding2, event)
                || matches(State.showNeighborsBinding1, event) || matches(State.showNeighborsBinding2, event)
                || matches(State.flagBinding1, event) || matches(State.flagBinding2, event)) return false;
        if (!matches(State.revealBinding1, event) && !matches(State.revealBinding2, event)) return false;
        if (event.getButton() == MouseEvent.BUTTON1) {
            int x = event.getX(), y = event.getY();
            if (x + y < 60 || Util.inSoundButton(x, y) || Util.inResetButton(x, y)
                    || (State.OPTION_ALLOW_DRAWING && Util.inDrawingButton(x, y))) return false;
        }
        return true;
    }

    @Override public void mousePressed(MouseEvent event) {
        if (eligible(event)) {
            Hint color = ColorChord.hit(game.puzzle, event.getX(), event.getY());
            if (color != null) {
                Chord.Action action = ColorChord.action(color, game.puzzle);
                apply(action, ColorChord.targets(color, game.puzzle, action));
                return; // Counter UI takes priority over a tile underneath it.
            }
            Node clue = G.pointInNode(event.getX(), event.getY());
            if (clue == null && (RuntimeOptions.enabled(Feature.COLUMNS) || RuntimeOptions.enabled(Feature.HINT_FLAG))) {
                ColumnHint hint = ColumnChord.hit(game.puzzle, event.getX(), event.getY());
                Chord.Action action = ColumnChord.action(hint, game.puzzle);
                if (action != Chord.Action.NONE && apply(action, ColumnChord.targets(hint, game.puzzle, action))) return;
            }
            if (RuntimeOptions.enabled(Feature.REVEAL) && apply(Chord.Action.REVEAL, Chord.targets(clue))) return;
            if (RuntimeOptions.enabled(Feature.FLAG) && apply(Chord.Action.FLAG, Chord.flagTargets(clue))) return;
        }
        super.mousePressed(event);
    }

    private boolean apply(Chord.Action action, List<Node> targets) {
        if (targets.isEmpty()) return false;
        if (action == Chord.Action.REVEAL) return finishReveal(Chord.reveal(targets, game));
        if (action != Chord.Action.FLAG) return false;
        for (Node target : targets) {
            target.flagged = true;
            G.numFlags++;
            game.handleFlag(target.id);
        }
        if (GameLogic.checkWon(G)) {
            game.handleWin();
            SoundHandler.playWin();
        } else SoundHandler.playClick();
        game.repaint();
        return true;
    }

    private boolean finishReveal(Chord.Result result) {
        if (!result.changed()) return false;
        if (!result.safeReveals.isEmpty()) game.handleReveal(result.safeReveals);
        if (result.lost) { SoundHandler.playLose(); game.handleLoss(); }
        else if (GameLogic.checkWon(G)) { SoundHandler.playWin(); game.handleWin(); }
        else SoundHandler.playClick();
        game.repaint();
        return true;
    }
}
