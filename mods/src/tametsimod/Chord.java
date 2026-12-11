package tametsimod;

import game.Game;
import game.GameLogic;
import game.State;
import graph.Node;
import puzzle.Puzzle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

/**
 * Java adaptation of Board.Chord / Board.CanChord in TF0119/minesweeper.
 * Copyright (c) 2026 Takeru Fukuda. MIT License; see vendor/tf0119-minesweeper/LICENSE.
 * Upstream commit: d94bddadddf587e05017262ba1ab6e1924a69f83.
 * Neighbors use Tametsi's graph instead of a rectangular grid; reveals use its engine.
 */
public final class Chord {
    private Chord() {}

    enum Action { NONE, REVEAL, FLAG }

    private static boolean numberClue(Node clue) {
        return clue != null && clue.revealed && !clue.flagged && !clue.secret
                && !clue.hasMine && clue.numMineNeighbors > 0;
    }

    static Action numberAction(Node clue) {
        return numberClue(clue) ? action(clue.getNeighbors(), clue.numMineNeighbors, null) : Action.NONE;
    }

    public static List<Node> targets(Node clue) {
        return targets(clue, false);
    }

    /** Complementary local deduction: every remaining covered neighbor is a mine. */
    public static List<Node> flagTargets(Node clue) {
        return targets(clue, true);
    }

    private static List<Node> targets(Node clue, boolean flagAll) {
        if (!numberClue(clue)) return Collections.emptyList();
        return targets(clue.getNeighbors(), clue.numMineNeighbors, flagAll);
    }

    static List<Node> targets(Iterable<Node> neighbors, int number, boolean flagAll) {
        List<Node> hidden = new ArrayList<Node>();
        return sortedTargets(hidden, action(neighbors, number, hidden), flagAll ? Action.FLAG : Action.REVEAL);
    }

    private static Action action(Iterable<Node> neighbors, int number, List<Node> targets) {
        int flags = 0, covered = 0;
        for (Node neighbor : neighbors) {
            if (neighbor.flagged) flags++;
            else if (!neighbor.revealed) {
                covered++;
                if (targets != null) targets.add(neighbor);
            }
        }
        return action(number - flags, covered);
    }

    private static Action action(int remaining, int covered) {
        if (covered == 0) return Action.NONE;
        if (remaining == 0) return Action.REVEAL;
        return remaining == covered ? Action.FLAG : Action.NONE;
    }

    private static List<Node> sortedTargets(List<Node> hidden, Action actual, Action requested) {
        if (actual == Action.NONE || actual != requested) return Collections.emptyList();
        // Upstream follows coordinate order. Stable node order is the graph equivalent.
        Collections.sort(hidden, (left, right) -> Integer.compare(left.id, right.id));
        return hidden;
    }

    static Action actionByIds(Puzzle puzzle, Iterable<Integer> ids, int number, List<Node> targets) {
        if (puzzle == null || puzzle.G == null || ids == null || number < 0)
            return Action.NONE;
        int flags = 0, covered = 0;
        for (Integer id : ids) {
            Node node = id == null ? null : puzzle.G.get(id);
            if (node == null) return Action.NONE;
            if (node.flagged) flags++;
            else if (!node.revealed) {
                covered++;
                if (targets != null) targets.add(node);
            }
        }
        return action(number - flags, covered);
    }

    static List<Node> targetsByIds(Puzzle puzzle, Iterable<Integer> ids, int number, Action requested) {
        List<Node> hidden = new ArrayList<Node>();
        return sortedTargets(hidden, actionByIds(puzzle, ids, number, hidden), requested);
    }

    /** Normal reveal rules, including zero expansion and losing on incorrect flags. */
    public static Result reveal(Node clue, Game game) {
        return reveal(targets(clue), game);
    }

    static Result reveal(List<Node> targets, Game game) {
        Result result = new Result();
        if (State.LOST_GAME || State.WON_GAME) return result;
        for (Node target : targets) {
            if (target.revealed || target.flagged) continue;
            HashSet<Integer> revealed = GameLogic.playerClick(target, game);
            if (State.LOST_GAME) {
                result.lost = true;
                break;
            }
            if (revealed != null) result.safeReveals.addAll(revealed);
        }
        return result;
    }

    public static final class Result {
        public final HashSet<Integer> safeReveals = new HashSet<Integer>();
        public boolean lost;
        public boolean changed() { return lost || !safeReveals.isEmpty(); }
    }
}
