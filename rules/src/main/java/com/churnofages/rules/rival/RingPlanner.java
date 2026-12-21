package com.churnofages.rules.rival;

import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.BuildingSpec;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Works out the rival's ring of walls for chapter four: one closed rectangle of walls around the
 * buildings a raid would most want to reach (its Sabha, barracks, rope post, stable, ritual
 * ground and siege workshop). Fields and timber yards stay outside, as farms do outside a town
 * wall.
 *
 * <p>The ring is always the tile border just outside the inside buildings, so it can be found
 * again from the camp alone on every turn: no layout needs to be saved. When the camp as built
 * gives a ring that is too long for the walls the Sabha allows, or crosses other buildings or the
 * poison, {@link #plan} finds a tighter layout and the buildings that must move to make it.
 *
 * <p>Deterministic: the same camp always gives the same ring and the same plan.
 */
public final class RingPlanner {

    /** The buildings the ring goes around. */
    public static final Set<BuildingType> INSIDE = EnumSet.of(BuildingType.SABHA, BuildingType.BARRACKS,
            BuildingType.ROPE_POST, BuildingType.STABLE, BuildingType.RITUAL_GROUND, BuildingType.SIEGE_WORKSHOP);

    /** How many placements the inside packing may try before it gives up on one rectangle. */
    private static final int PACKING_BUDGET = 3_000;

    private final BuildingCatalog catalog;

    public RingPlanner(BuildingCatalog catalog) {
        this.catalog = catalog;
    }

    /**
     * The wall rectangle, given by its outer corners (both included). Walls stand on its border
     * and the inside buildings fill the space within.
     */
    public record Ring(int x0, int y0, int x1, int y1) {

        /** Every border tile, top row left to right, then the right side, bottom row, and left side. */
        public List<int[]> tiles() {
            List<int[]> tiles = new ArrayList<>();
            for (int x = x0; x <= x1; x++) {
                tiles.add(new int[] {x, y0});
            }
            for (int y = y0 + 1; y < y1; y++) {
                tiles.add(new int[] {x1, y});
            }
            for (int x = x1; x >= x0; x--) {
                tiles.add(new int[] {x, y1});
            }
            for (int y = y1 - 1; y > y0; y--) {
                tiles.add(new int[] {x0, y});
            }
            return tiles;
        }

        public int length() {
            return 2 * (x1 - x0) + 2 * (y1 - y0);
        }

        boolean onBorder(int x, int y) {
            return (x == x0 || x == x1) && y >= y0 && y <= y1 || (y == y0 || y == y1) && x >= x0 && x <= x1;
        }

        boolean touches(int x, int y, int w, int h) {
            return x <= x1 && x + w - 1 >= x0 && y <= y1 && y + h - 1 >= y0;
        }

        /**
         * The straight runs of border tiles for which {@code missing} is true, longest first: the top
         * and bottom rows (corners included) and the two sides between them.
         */
        public List<int[]> missingRuns(java.util.function.BiPredicate<Integer, Integer> missing) {
            List<int[]> runs = new ArrayList<>();
            addRuns(runs, missing, x0, y0, 1, 0, x1 - x0 + 1);
            addRuns(runs, missing, x0, y1, 1, 0, x1 - x0 + 1);
            addRuns(runs, missing, x0, y0 + 1, 0, 1, y1 - y0 - 1);
            addRuns(runs, missing, x1, y0 + 1, 0, 1, y1 - y0 - 1);
            runs.sort(Comparator.comparingInt((int[] r) -> -runLength(r)));
            return runs;
        }

        private static void addRuns(List<int[]> runs, java.util.function.BiPredicate<Integer, Integer> missing,
                                    int sx, int sy, int dx, int dy, int count) {
            int start = -1;
            for (int i = 0; i <= count; i++) {
                boolean gap = i < count && missing.test(sx + dx * i, sy + dy * i);
                if (gap && start < 0) {
                    start = i;
                } else if (!gap && start >= 0) {
                    runs.add(new int[] {sx + dx * start, sy + dy * start, sx + dx * (i - 1), sy + dy * (i - 1)});
                    start = -1;
                }
            }
        }

        public static int runLength(int[] run) {
            return Math.abs(run[2] - run[0]) + Math.abs(run[3] - run[1]) + 1;
        }
    }

    /** A ring and where buildings go to make room for it. {@code moves} maps a building's id to its new corner. */
    public record Plan(Ring ring, Map<String, int[]> moves) {
        public Plan {
            // Keep the planner's order: the moves are tried in it, so the same camp always moves the same way.
            moves = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(moves));
        }
    }

    /**
     * The ring as the camp stands: the border just outside its inside buildings. Empty when the
     * camp has none of them.
     */
    public Optional<Ring> ringOf(Camp camp) {
        int x0 = Integer.MAX_VALUE;
        int y0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int y1 = Integer.MIN_VALUE;
        for (Building b : camp.buildings()) {
            if (!INSIDE.contains(b.type())) {
                continue;
            }
            BuildingSpec spec = catalog.spec(b.type());
            x0 = Math.min(x0, b.x());
            y0 = Math.min(y0, b.y());
            x1 = Math.max(x1, b.x() + spec.width() - 1);
            y1 = Math.max(y1, b.y() + spec.height() - 1);
        }
        return x0 == Integer.MAX_VALUE ? Optional.empty() : Optional.of(new Ring(x0 - 1, y0 - 1, x1 + 1, y1 + 1));
    }

    /**
     * Whether the camp's own ring can be walled as it stands: inside the map, no longer than
     * {@code wallsAllowed}, and with every border tile either free ground or a wall already.
     */
    public boolean ready(Camp camp, int wallsAllowed) {
        Optional<Ring> ring = ringOf(camp);
        if (ring.isEmpty() || ring.get().length() > wallsAllowed) {
            return false;
        }
        Ring r = ring.get();
        if (r.x0() < 0 || r.y0() < 0 || r.x1() >= camp.mapWidth() || r.y1() >= camp.mapHeight()) {
            return false;
        }
        boolean[][] taken = occupancy(camp, b -> b.type() != BuildingType.WALL);
        boolean[][] poison = poison(camp);
        for (int[] t : r.tiles()) {
            if (taken[t[0]][t[1]] || poison[t[0]][t[1]]) {
                return false;
            }
        }
        return true;
    }

    /**
     * A layout with a ring no longer than {@code wallsAllowed}: the inside buildings packed into
     * the smallest rectangle that holds them, as near where the Sabha stands now as it can be, and
     * any other building in the way moved just outside. Empty when no layout fits on the map.
     */
    public Optional<Plan> plan(Camp camp, int wallsAllowed) {
        List<Building> inside = camp.buildings().stream()
                .filter(b -> INSIDE.contains(b.type()))
                .sorted(Comparator.comparingInt((Building b) -> -area(b)).thenComparing(Building::id))
                .toList();
        List<Building> outside = camp.buildings().stream()
                .filter(b -> !INSIDE.contains(b.type()) && b.type() != BuildingType.WALL)
                .sorted(Comparator.comparing(Building::id))
                .toList();
        if (inside.isEmpty()) {
            return Optional.empty();
        }
        int area = inside.stream().mapToInt(this::area).sum();
        int widest = inside.stream().mapToInt(b -> catalog.spec(b.type()).width()).max().orElse(1);
        int tallest = inside.stream().mapToInt(b -> catalog.spec(b.type()).height()).max().orElse(1);
        Building sabha = camp.sabha();
        BuildingSpec sabhaSpec = catalog.spec(BuildingType.SABHA);
        double cx = sabha.x() + sabhaSpec.width() / 2.0;
        double cy = sabha.y() + sabhaSpec.height() / 2.0;
        boolean[][] poison = poison(camp);

        List<int[]> sizes = new ArrayList<>();
        for (int w = widest; w <= camp.mapWidth() - 2; w++) {
            for (int h = tallest; h <= camp.mapHeight() - 2; h++) {
                if (w * h >= area && 2 * (w + h) + 4 <= wallsAllowed) {
                    sizes.add(new int[] {w, h});
                }
            }
        }
        sizes.sort(Comparator.comparingInt((int[] s) -> s[0] + s[1]).thenComparingInt(s -> Math.abs(s[0] - s[1]))
                .thenComparingInt(s -> s[0]));
        for (int[] size : sizes) {
            int w = size[0];
            int h = size[1];
            // Pack once on clear ground; only a rectangle with poison in it needs packing again.
            int[][] clear = pack(inside, new boolean[w][h]);
            if (clear == null) {
                continue;
            }
            List<int[]> corners = new ArrayList<>();
            for (int iy = 1; iy + h + 1 <= camp.mapHeight(); iy++) {
                for (int ix = 1; ix + w + 1 <= camp.mapWidth(); ix++) {
                    corners.add(new int[] {ix, iy});
                }
            }
            corners.sort(Comparator.comparingDouble((int[] c) -> Math.hypot(c[0] + w / 2.0 - cx, c[1] + h / 2.0 - cy))
                    .thenComparingInt(c -> c[1]).thenComparingInt(c -> c[0]));
            for (int[] corner : corners) {
                Optional<Plan> plan = tryLayout(camp, inside, outside, poison, corner[0], corner[1], w, h, clear);
                if (plan.isPresent()) {
                    return plan;
                }
            }
        }
        return Optional.empty();
    }

    private Optional<Plan> tryLayout(Camp camp, List<Building> inside, List<Building> outside, boolean[][] poison,
                                     int ix, int iy, int w, int h, int[][] clear) {
        Ring outer = new Ring(ix - 1, iy - 1, ix + w, iy + h);
        for (int[] t : outer.tiles()) {
            if (poison[t[0]][t[1]]) {
                return Optional.empty();
            }
        }
        boolean[][] grid = new boolean[w][h];
        boolean poisoned = false;
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                grid[x][y] = poison[ix + x][iy + y];
                poisoned |= grid[x][y];
            }
        }
        int[][] placed = poisoned ? pack(inside, grid) : clear;
        if (placed == null) {
            return Optional.empty();
        }
        Map<String, int[]> targets = new LinkedHashMap<>();
        for (int i = 0; i < inside.size(); i++) {
            targets.put(inside.get(i).id(), new int[] {ix + placed[i][0], iy + placed[i][1]});
        }
        // The ring the packed buildings will actually give, which may sit inside the rectangle.
        Ring ring = ringOfTargets(inside, targets);

        // Everything else stays where it is unless it is inside or on the ring; then it moves out.
        boolean[][] taken = new boolean[camp.mapWidth()][camp.mapHeight()];
        for (int i = 0; i < inside.size(); i++) {
            mark(taken, targets.get(inside.get(i).id()), inside.get(i));
        }
        for (int[] t : ring.tiles()) {
            taken[t[0]][t[1]] = true;
        }
        for (int x = ring.x0(); x <= ring.x1(); x++) {
            for (int y = ring.y0(); y <= ring.y1(); y++) {
                taken[x][y] = true;
            }
        }
        List<Building> toMove = new ArrayList<>();
        for (Building b : outside) {
            BuildingSpec spec = catalog.spec(b.type());
            if (ring.touches(b.x(), b.y(), spec.width(), spec.height()) || overlaps(taken, b.x(), b.y(), spec)) {
                toMove.add(b);
            } else {
                mark(taken, new int[] {b.x(), b.y()}, b);
            }
        }
        for (Building b : toMove) {
            Optional<int[]> spot = nearestFree(camp, taken, poison, catalog.spec(b.type()), ring);
            if (spot.isEmpty()) {
                return Optional.empty();
            }
            targets.put(b.id(), spot.get());
            mark(taken, spot.get(), b);
        }
        Map<String, int[]> moves = new LinkedHashMap<>();
        for (Building b : camp.buildings()) {
            int[] t = targets.get(b.id());
            if (t != null && (t[0] != b.x() || t[1] != b.y())) {
                moves.put(b.id(), t);
            }
        }
        return Optional.of(new Plan(ring, moves));
    }

    /** Where each building goes in {@code grid}, or null when they don't all fit. */
    private int[][] pack(List<Building> buildings, boolean[][] grid) {
        int[][] placed = new int[buildings.size()][];
        return pack(buildings, 0, grid, placed, new int[] {PACKING_BUDGET}) ? placed : null;
    }

    /** Fits the buildings, largest first, into the free cells of {@code grid}, top-left first. */
    private boolean pack(List<Building> buildings, int index, boolean[][] grid, int[][] placed, int[] budget) {
        if (index == buildings.size()) {
            return true;
        }
        BuildingSpec spec = catalog.spec(buildings.get(index).type());
        int w = grid.length;
        int h = grid[0].length;
        for (int y = 0; y + spec.height() <= h; y++) {
            for (int x = 0; x + spec.width() <= w; x++) {
                if (--budget[0] < 0) {
                    return false;
                }
                if (!fits(grid, x, y, spec)) {
                    continue;
                }
                fill(grid, x, y, spec, true);
                placed[index] = new int[] {x, y};
                if (pack(buildings, index + 1, grid, placed, budget)) {
                    return true;
                }
                fill(grid, x, y, spec, false);
            }
        }
        return false;
    }

    private Ring ringOfTargets(List<Building> inside, Map<String, int[]> targets) {
        int x0 = Integer.MAX_VALUE;
        int y0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int y1 = Integer.MIN_VALUE;
        for (Building b : inside) {
            BuildingSpec spec = catalog.spec(b.type());
            int[] t = targets.get(b.id());
            x0 = Math.min(x0, t[0]);
            y0 = Math.min(y0, t[1]);
            x1 = Math.max(x1, t[0] + spec.width() - 1);
            y1 = Math.max(y1, t[1] + spec.height() - 1);
        }
        return new Ring(x0 - 1, y0 - 1, x1 + 1, y1 + 1);
    }

    /** A free spot outside the ring for a building that has to move, as close to the ring as it can be. */
    private Optional<int[]> nearestFree(Camp camp, boolean[][] taken, boolean[][] poison, BuildingSpec spec, Ring ring) {
        int[] best = null;
        double bestDistance = Double.MAX_VALUE;
        double cx = (ring.x0() + ring.x1()) / 2.0;
        double cy = (ring.y0() + ring.y1()) / 2.0;
        for (int y = 0; y + spec.height() <= camp.mapHeight(); y++) {
            for (int x = 0; x + spec.width() <= camp.mapWidth(); x++) {
                if (ring.touches(x, y, spec.width(), spec.height()) || overlaps(taken, x, y, spec)
                        || overlaps(poison, x, y, spec)) {
                    continue;
                }
                double d = Math.hypot(x + spec.width() / 2.0 - cx, y + spec.height() / 2.0 - cy);
                if (d < bestDistance) {
                    bestDistance = d;
                    best = new int[] {x, y};
                }
            }
        }
        return Optional.ofNullable(best);
    }

    private int area(Building b) {
        BuildingSpec spec = catalog.spec(b.type());
        return spec.width() * spec.height();
    }

    private void mark(boolean[][] taken, int[] at, Building b) {
        BuildingSpec spec = catalog.spec(b.type());
        for (int x = at[0]; x < at[0] + spec.width(); x++) {
            for (int y = at[1]; y < at[1] + spec.height(); y++) {
                taken[x][y] = true;
            }
        }
    }

    private static boolean overlaps(boolean[][] cells, int x, int y, BuildingSpec spec) {
        for (int dx = 0; dx < spec.width(); dx++) {
            for (int dy = 0; dy < spec.height(); dy++) {
                if (cells[x + dx][y + dy]) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean fits(boolean[][] grid, int x, int y, BuildingSpec spec) {
        return !overlaps(grid, x, y, spec);
    }

    private static void fill(boolean[][] grid, int x, int y, BuildingSpec spec, boolean value) {
        for (int dx = 0; dx < spec.width(); dx++) {
            for (int dy = 0; dy < spec.height(); dy++) {
                grid[x + dx][y + dy] = value;
            }
        }
    }

    private boolean[][] occupancy(Camp camp, java.util.function.Predicate<Building> which) {
        boolean[][] cells = new boolean[camp.mapWidth()][camp.mapHeight()];
        for (Building b : camp.buildings()) {
            if (which.test(b)) {
                BuildingSpec spec = catalog.spec(b.type());
                for (int x = Math.max(0, b.x()); x < Math.min(camp.mapWidth(), b.x() + spec.width()); x++) {
                    for (int y = Math.max(0, b.y()); y < Math.min(camp.mapHeight(), b.y() + spec.height()); y++) {
                        cells[x][y] = true;
                    }
                }
            }
        }
        return cells;
    }

    private boolean[][] poison(Camp camp) {
        boolean[][] cells = new boolean[camp.mapWidth()][camp.mapHeight()];
        for (int x = 0; x < camp.mapWidth(); x++) {
            for (int y = 0; y < camp.mapHeight(); y++) {
                cells[x][y] = camp.onPoison(new Building("tile", BuildingType.WALL, x, y, 0, null), 1, 1);
            }
        }
        return cells;
    }
}
