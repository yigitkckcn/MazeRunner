package com.labirent.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Labirent haritasını, hazır şablonları ve rastgele çözülebilir labirent üreticisini yönetir.
 */
public class Maze {

    public enum Preset {
        KLASIK("Klasik Ödev Labirenti (11x16)"),
        ARENA("Simetrik Arena - 2 Oyuncu (11x17)"),
        BUYUK("Büyük Labirent (15x21)"),
        RASTGELE("Rastgele Labirent (13x19)");

        private final String displayName;

        Preset(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    private static final String[] CLASSIC_LAYOUT = {
        "################",
        "#.#..#.#...#C..#",
        "#..1.#.#.#.#.#.#",
        "#.##.....#...#.#",
        "#.#..###.#.#...#",
        "#.#..#...#...#.#",
        "#..###.#.#.#.#.#",
        "#.#....#.#.#.#.#",
        "#.#.##.#.#.#.#.#",
        "#2..#....#...#.#",
        "################"
    };

    private static final String[] SYMMETRIC_ARENA_LAYOUT = {
        "#################",
        "#1..#.......#..2#",
        "#.#.#.#####.#.#.#",
        "#.#.....#.....#.#",
        "#.###.#.#.#.###.#",
        "#...#.#...#.#...#",
        "###.#.#####.#.###",
        "#...#.......#...#",
        "#.#####.#.#####.#",
        "#.......C.......#",
        "#################"
    };

    private static final String[] LARGE_LAYOUT = {
        "#####################",
        "#1..#.....#.....#..C#",
        "#.#.#.###.#.###.#.#.#",
        "#.#...#...#...#...#.#",
        "#.#####.#####.#####.#",
        "#.....#.....#.....#.#",
        "###.#.#####.###.#.#.#",
        "#...#.....#...#.#...#",
        "#.#######.#.#.#.###.#",
        "#.#.......#.#.....#.#",
        "#.#.#######.#####.#.#",
        "#...#.....#.....#...#",
        "#.###.###.#####.###.#",
        "#2....#...........#.#",
        "#####################"
    };

    private final int rows;
    private final int cols;
    private final CellType[][] grid;
    private final Position startP1;
    private final Position startP2;
    private final Position cheesePosition;
    private final String name;

    public Maze(String name, CellType[][] grid, Position startP1, Position startP2, Position cheesePosition) {
        this.name = name;
        this.rows = grid.length;
        this.cols = grid[0].length;
        this.grid = new CellType[rows][cols];
        for (int r = 0; r < rows; r++) {
            this.grid[r] = Arrays.copyOf(grid[r], cols);
        }
        this.startP1 = startP1;
        this.startP2 = startP2;
        this.cheesePosition = cheesePosition;
    }

    public static Maze fromPreset(Preset preset) {
        return switch (preset) {
            case KLASIK -> fromLines(preset.getDisplayName(), CLASSIC_LAYOUT);
            case ARENA -> fromLines(preset.getDisplayName(), SYMMETRIC_ARENA_LAYOUT);
            case BUYUK -> fromLines(preset.getDisplayName(), LARGE_LAYOUT);
            case RASTGELE -> generateRandom(13, 19, System.currentTimeMillis());
        };
    }

    public static Maze fromLines(String name, String[] lines) {
        if (lines == null || lines.length == 0) {
            throw new IllegalArgumentException("Labirent satırları boş olamaz.");
        }
        int rows = lines.length;
        int cols = lines[0].length();
        CellType[][] grid = new CellType[rows][cols];
        Position p1 = null;
        Position p2 = null;
        Position cheese = null;

        for (int r = 0; r < rows; r++) {
            if (lines[r].length() != cols) {
                throw new IllegalArgumentException("Tüm labirent satırları eşit uzunlukta olmalıdır.");
            }
            for (int c = 0; c < cols; c++) {
                CellType cell = CellType.fromSymbol(lines[r].charAt(c));
                grid[r][c] = cell;
                if (cell == CellType.START_P1) {
                    p1 = new Position(r, c);
                } else if (cell == CellType.START_P2) {
                    p2 = new Position(r, c);
                } else if (cell == CellType.CHEESE) {
                    cheese = new Position(r, c);
                }
            }
        }

        if (p1 == null || cheese == null) {
            throw new IllegalArgumentException("Labirent en az 1. oyuncu başlangıcı ('1') ve peynir ('C') içermelidir.");
        }
        if (p2 == null) {
            p2 = p1;
        }
        return new Maze(name, grid, p1, p2, cheese);
    }

    /**
     * Özyinelemeli geri izleme (DFS) ile %100 çözülebilir rastgele labirent üretir.
     */
    public static Maze generateRandom(int rows, int cols, long seed) {
        int rCount = (rows % 2 == 0) ? rows + 1 : rows;
        int cCount = (cols % 2 == 0) ? cols + 1 : cols;
        Random rnd = new Random(seed);

        CellType[][] grid = new CellType[rCount][cCount];
        for (int r = 0; r < rCount; r++) {
            Arrays.fill(grid[r], CellType.WALL);
        }

        boolean[][] visited = new boolean[rCount][cCount];
        carve(1, 1, grid, visited, rnd);

        // Stratejik çeşitlilik için iç duvarların yaklaşık %10'unu aç
        int extraOpenings = Math.max(2, (rCount * cCount) / 35);
        for (int i = 0; i < extraOpenings; i++) {
            int rr = 1 + rnd.nextInt(rCount - 2);
            int cc = 1 + rnd.nextInt(cCount - 2);
            if (grid[rr][cc] == CellType.WALL) {
                boolean horizontalOpen = grid[rr][cc - 1].isWalkable() && grid[rr][cc + 1].isWalkable();
                boolean verticalOpen = grid[rr - 1][cc].isWalkable() && grid[rr + 1][cc].isWalkable();
                if (horizontalOpen ^ verticalOpen) {
                    grid[rr][cc] = CellType.PATH;
                }
            }
        }

        Position p1 = new Position(1, 1);
        Position p2 = new Position(rCount - 2, 1);
        Position cheese = new Position(1, cCount - 2);

        grid[p1.row()][p1.col()] = CellType.START_P1;
        grid[p2.row()][p2.col()] = CellType.START_P2;
        grid[cheese.row()][cheese.col()] = CellType.CHEESE;

        return new Maze("Rastgele Labirent (" + rCount + "x" + cCount + ")", grid, p1, p2, cheese);
    }

    private static void carve(int r, int c, CellType[][] grid, boolean[][] visited, Random rnd) {
        visited[r][c] = true;
        grid[r][c] = CellType.PATH;

        List<Direction> dirs = new ArrayList<>(List.of(Direction.values()));
        Collections.shuffle(dirs, rnd);

        for (Direction d : dirs) {
            int nr = r + d.getDRow() * 2;
            int nc = c + d.getDCol() * 2;
            if (nr > 0 && nr < grid.length - 1 && nc > 0 && nc < grid[0].length - 1 && !visited[nr][nc]) {
                grid[r + d.getDRow()][c + d.getDCol()] = CellType.PATH;
                carve(nr, nc, grid, visited, rnd);
            }
        }
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    public String getName() {
        return name;
    }

    public Position getStartP1() {
        return startP1;
    }

    public Position getStartP2() {
        return startP2;
    }

    public Position getCheesePosition() {
        return cheesePosition;
    }

    public boolean inBounds(Position pos) {
        return pos != null && pos.row() >= 0 && pos.row() < rows && pos.col() >= 0 && pos.col() < cols;
    }

    public CellType getCell(int row, int col) {
        return grid[row][col];
    }

    public CellType getCell(Position pos) {
        return grid[pos.row()][pos.col()];
    }

    public boolean isWalkable(Position pos) {
        return inBounds(pos) && grid[pos.row()][pos.col()].isWalkable();
    }

    /**
     * Labirenti ağ üzerinden göndermek için düz metin satırlarına dönüştürür.
     */
    public String serializeRows() {
        StringBuilder sb = new StringBuilder();
        for (int r = 0; r < rows; r++) {
            if (r > 0) {
                sb.append('/');
            }
            for (int c = 0; c < cols; c++) {
                sb.append(grid[r][c].getSymbol());
            }
        }
        return sb.toString();
    }

    public static Maze deserializeRows(String name, String serialized) {
        String[] lines = serialized.split("/");
        return fromLines(name, lines);
    }
}
