package dev.walkingloom;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;
import java.util.Objects;
import java.util.ArrayList;
import java.util.Optional;

public final class Route {
    public static final int MIN_MOVES = 4;
    public static final int MAX_MOVES = 64;

    public record Cell(int x, int y, int z) {
        public static final Cell ORIGIN = new Cell(0, 0, 0);

        private static final Codec<Cell> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(-16, 16).fieldOf("x").forGetter(Cell::x),
                Codec.intRange(-8, 8).fieldOf("y").forGetter(Cell::y),
                Codec.intRange(-16, 16).fieldOf("z").forGetter(Cell::z)
        ).apply(instance, Cell::new));

        public Cell minus(Cell previous) {
            return new Cell(x - previous.x, y - previous.y, z - previous.z);
        }

        public boolean withinBounds() {
            return x >= -16 && x <= 16 && z >= -16 && z <= 16 && y >= -8 && y <= 8;
        }

        public boolean isWalkingMove() {
            boolean cardinal = ((x == -1 || x == 1) && z == 0) || ((z == -1 || z == 1) && x == 0);
            return cardinal && y >= -1 && y <= 1;
        }

        public Cell rotate(int clockwiseTurns) {
            return switch (Math.floorMod(clockwiseTurns, 4)) {
                case 1 -> new Cell(-z, y, x);
                case 2 -> new Cell(-x, y, -z);
                case 3 -> new Cell(z, y, -x);
                default -> this;
            };
        }
    }

    public static final Codec<Route> CODEC = Cell.CODEC.sizeLimitedListOf(MAX_MOVES).comapFlatMap(cells -> {
        String error = validationError(cells);
        return error == null ? DataResult.success(new Route(cells)) : DataResult.error(() -> error);
    }, Route::positions);

    private final List<Cell> positions;

    private Route(List<Cell> positions) {
        this.positions = List.copyOf(positions);
    }

    public static Route of(List<Cell> positions) {
        String error = validationError(positions);
        if (error != null) {
            throw new IllegalArgumentException(error);
        }
        return new Route(positions);
    }

    private static String validationError(List<Cell> positions) {
        if (positions.size() < MIN_MOVES || positions.size() > MAX_MOVES) {
            return "Route must have 4–64 moves";
        }
        Cell previous = Cell.ORIGIN;
        for (Cell next : positions) {
            if (!next.withinBounds() || !next.minus(previous).isWalkingMove()) {
                return "Route has an invalid position or move";
            }
            previous = next;
        }
        return null;
    }

    public List<Cell> positions() {
        return positions;
    }

    public int size() {
        return positions.size();
    }

    public Optional<Route> reversed() {
        Cell end = positions.getLast();
        var reversed = new ArrayList<Cell>(size());
        for (int i = size() - 2; i >= 0; i--) {
            reversed.add(positions.get(i).minus(end));
        }
        reversed.add(Cell.ORIGIN.minus(end));
        return validationError(reversed) == null ? Optional.of(of(reversed)) : Optional.empty();
    }

    public Cell move(int index) {
        Cell previous = index == 0 ? Cell.ORIGIN : positions.get(index - 1);
        return positions.get(index).minus(previous);
    }

    public boolean matchesMove(int index, int clockwiseTurns, Cell actualMove) {
        return index >= 0 && index < size() && move(index).rotate(clockwiseTurns).equals(actualMove);
    }

    boolean matchesAtLeastEightyPercent(Route other) {
        return matchingMoves(other) * 5 >= Math.max(size(), other.size()) * 4;
    }

    int matchingMoves(Route other) {
        // Insertions, deletions and substitutions each count as one incorrect move.
        int longerRoute = Math.max(size(), other.size());
        if (equals(other)) {
            return longerRoute;
        }

        Cell[] otherMoves = new Cell[other.size()];
        int[] previous = new int[other.size() + 1];
        int[] current = new int[previous.length];
        for (int i = 0; i < otherMoves.length; i++) {
            otherMoves[i] = other.move(i);
            previous[i + 1] = i + 1;
        }
        for (int i = 1; i <= size(); i++) {
            Cell step = move(i - 1);
            current[0] = i;
            for (int j = 1; j <= otherMoves.length; j++) {
                int substitution = step.equals(otherMoves[j - 1]) ? 0 : 1;
                current[j] = Math.min(previous[j - 1] + substitution, Math.min(previous[j], current[j - 1]) + 1);
            }
            int[] next = previous;
            previous = current;
            current = next;
        }
        return longerRoute - previous[otherMoves.length];
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Route route && positions.equals(route.positions);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(positions);
    }
}
