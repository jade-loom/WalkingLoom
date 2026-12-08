package dev.walkingloom;

import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static dev.walkingloom.Route.Cell;

public final class RouteTest {
    private static final Cell east = new Cell(1, 0, 0);
    private static final Cell north = new Cell(0, 0, -1);
    private static final Route flat = Route.of(List.of(
            east, new Cell(2, 0, 0), new Cell(2, 0, -1), new Cell(2, 0, -2)));
    private static final Route raised = Route.of(List.of(
            east, new Cell(2, 0, 0), new Cell(2, 1, -1), new Cell(2, 0, -2)));

    @Test
    void matchesOrderedMovesAndRotatesAtAnyOrigin() {
        check(matches(flat, 0, east, east, north, north), "North-facing flat L");
        check(matches(raised, 0, east, east, new Cell(0, 1, -1), new Cell(0, -1, -1)),
                "Climb and descent");
        check(!matches(raised, 0, east, east, north, north), "Flat attempt cannot match a climb");
        check(matches(raised, 1, new Cell(0, 0, 1), new Cell(0, 0, 1),
                new Cell(1, 1, 0), new Cell(1, -1, 0)), "East-facing rotation");
        check(matches(flat, 2, new Cell(-1, 0, 0), new Cell(-1, 0, 0),
                new Cell(0, 0, 1), new Cell(0, 0, 1)), "South-facing rotation");
        check(matches(flat, 3, north, north, new Cell(-1, 0, 0), new Cell(-1, 0, 0)), "West-facing rotation");
        check(!matches(flat, 0, east, east, new Cell(0, 0, 1), new Cell(0, 0, 1)), "Reflection");
        check(!matches(flat, 0, new Cell(0, 0, 1), new Cell(0, 0, 1), new Cell(-1, 0, 0),
                new Cell(-1, 0, 0)), "Reverse traversal");
        check(!flat.matchesMove(0, 0, new Cell(2, 0, 0)), "Skipped position");
        check(!flat.matchesMove(2, 0, new Cell(1, 0, -1)), "Diagonal shortcut");
        check(!matches(flat, 0, east, east, north), "Incomplete attempt");
        Cell distant = new Cell(-23000, 67, 8712);
        check(new Cell(-22999, 67, 8712).minus(distant).equals(flat.move(0)), "World translation");
    }

    @Test
    void validatesLimitsAndRevisits() {
        List<Cell> backAndForth = new ArrayList<>();
        for (int i = 0; i < Route.MAX_MOVES; i++) {
            backAndForth.add(i % 2 == 0 ? east : Cell.ORIGIN);
        }
        check(Route.of(backAndForth).size() == 64, "Revisited positions count");
        expectInvalid(backAndForth.subList(0, 3));
        backAndForth.add(east);
        expectInvalid(backAndForth);
        expectInvalid(List.of(east, east, new Cell(2, 0, 0), new Cell(3, 0, 0)));
        expectInvalid(List.of(east, new Cell(1, 1, 0), new Cell(2, 1, 0), new Cell(3, 1, 0)));
        expectInvalid(List.of(east, new Cell(2, 2, 0), new Cell(3, 2, 0), new Cell(4, 2, 0)));
        List<Cell> horizontal = new ArrayList<>();
        for (int x = 1; x <= 17; x++) {
            horizontal.add(new Cell(x, 0, 0));
        }
        check(Route.of(horizontal.subList(0, 16)).size() == 16, "Horizontal boundary");
        expectInvalid(horizontal);
        List<Cell> vertical = new ArrayList<>();
        for (int y = 1; y <= 9; y++) {
            vertical.add(new Cell(y % 2, y, 0));
        }
        check(Route.of(vertical.subList(0, 8)).size() == 8, "Vertical boundary");
        expectInvalid(vertical);
    }

    @Test
    void roundTripsAndRejectsInvalidStoredData() {
        var saved = Route.CODEC.encodeStart(JsonOps.INSTANCE, raised).getOrThrow();
        check(Route.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow().equals(raised), "Codec round trip");
        saved.getAsJsonArray().get(0).getAsJsonObject().addProperty("x", 17);
        check(Route.CODEC.parse(JsonOps.INSTANCE, saved).error().isPresent(), "Reject out-of-bounds data");
        saved.getAsJsonArray().get(0).getAsJsonObject().addProperty("x", 2);
        check(Route.CODEC.parse(JsonOps.INSTANCE, saved).error().isPresent(), "Reject invalid stored deltas");
    }

    @Test
    void comparesOrderedMovesAgainstTheEightyPercentThreshold() {
        Route five = Route.of(List.of(east, new Cell(2, 0, 0), new Cell(2, 0, -1), new Cell(2, 0, -2),
                new Cell(1, 0, -2)));
        Route oneClimb = Route.of(List.of(east, new Cell(2, 0, 0), new Cell(2, 1, -1), new Cell(2, 1, -2),
                new Cell(1, 1, -2)));
        Route twoHeightChanges = Route.of(List.of(east, new Cell(2, 0, 0), new Cell(2, 1, -1), new Cell(2, 1, -2),
                new Cell(1, 0, -2)));
        Route twoMissingMoves = Route.of(List.of(east, new Cell(2, 0, 0), new Cell(3, 0, 0), new Cell(3, 0, -1),
                new Cell(3, 0, -2), new Cell(3, 0, -3), new Cell(2, 0, -3)));
        check(five.matchesAtLeastEightyPercent(oneClimb), "One changed height out of five meets 80%");
        check(!five.matchesAtLeastEightyPercent(twoHeightChanges), "Two changed heights out of five fail");
        check(five.matchesAtLeastEightyPercent(flat) && flat.matchesAtLeastEightyPercent(five),
                "Four matches out of a longer five-move route meet 80%");
        check(!five.matchesAtLeastEightyPercent(twoMissingMoves), "Two added moves out of seven fail");
        check(!flat.matchesAtLeastEightyPercent(raised), "A four-move recording requires every move to match");
    }

    private static boolean matches(Route route, int turns, Cell... moves) {
        if (moves.length != route.size()) {
            return false;
        }
        for (int i = 0; i < moves.length; i++) {
            if (!route.matchesMove(i, turns, moves[i])) {
                return false;
            }
        }
        return true;
    }

    private static void expectInvalid(List<Cell> positions) {
        try {
            Route.of(positions);
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Invalid route accepted: " + positions);
    }

    private static void check(boolean passed, String label) {
        if (!passed) {
            throw new AssertionError(label);
        }
    }
}
