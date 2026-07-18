/*
 * Mouse Maze
 * Author: cocomelonc
 * Copyright (c) 2026 cocomelonc (Zhassulan Zhussupov)
 * SPDX-License-Identifier: MIT
 */
package com.cocomelonc.mousemaze;

/** Immutable 14x8 tilemap and gentle palette for one maze. */
final class MazeLevel {
    static final int COLS = 14;
    static final int ROWS = 8;

    static final char FLOOR = '.';
    static final char WALL = '#';
    static final char CRATE = 'X';
    static final char START = 'S';
    static final char CHEESE = 'C';
    static final char HOLE = 'H';

    final int nameRes;
    final int backgroundTop;
    final int backgroundBottom;
    final int floorA;
    final int floorB;
    final int wallColor;
    final int wallTopColor;
    final int accentColor;
    final int cheeseColor;
    final int seed;
    final String[] map;
    final int startRow;
    final int startCol;
    final int holeRow;
    final int holeCol;
    final int cheeseCount;

    private MazeLevel(
            int nameRes,
            int backgroundTop,
            int backgroundBottom,
            int floorA,
            int floorB,
            int wallColor,
            int wallTopColor,
            int accentColor,
            int cheeseColor,
            int seed,
            String... map
    ) {
        this.nameRes = nameRes;
        this.backgroundTop = backgroundTop;
        this.backgroundBottom = backgroundBottom;
        this.floorA = floorA;
        this.floorB = floorB;
        this.wallColor = wallColor;
        this.wallTopColor = wallTopColor;
        this.accentColor = accentColor;
        this.cheeseColor = cheeseColor;
        this.seed = seed;
        this.map = map.clone();

        if (map.length != ROWS) {
            throw new IllegalArgumentException("Maze must contain exactly " + ROWS + " rows");
        }
        int foundStartRow = -1;
        int foundStartCol = -1;
        int foundHoleRow = -1;
        int foundHoleCol = -1;
        int starts = 0;
        int holes = 0;
        int cheeses = 0;
        for (int row = 0; row < ROWS; row++) {
            if (map[row].length() != COLS) {
                throw new IllegalArgumentException(
                        "Maze row " + row + " must contain " + COLS + " tiles");
            }
            for (int col = 0; col < COLS; col++) {
                char tile = map[row].charAt(col);
                if (!isKnownTile(tile)) {
                    throw new IllegalArgumentException("Unknown maze tile: " + tile);
                }
                if (tile == START) {
                    starts++;
                    foundStartRow = row;
                    foundStartCol = col;
                } else if (tile == HOLE) {
                    holes++;
                    foundHoleRow = row;
                    foundHoleCol = col;
                } else if (tile == CHEESE) {
                    cheeses++;
                }
            }
        }
        if (starts != 1 || holes != 1) {
            throw new IllegalArgumentException("Maze needs exactly one start and one hole");
        }
        if (cheeses != 3) {
            throw new IllegalArgumentException("Maze needs exactly three cheese pieces");
        }
        startRow = foundStartRow;
        startCol = foundStartCol;
        holeRow = foundHoleRow;
        holeCol = foundHoleCol;
        cheeseCount = cheeses;
    }

    char tileAt(int row, int col) {
        return map[row].charAt(col);
    }

    boolean isWalkable(int row, int col) {
        if (row < 0 || row >= ROWS || col < 0 || col >= COLS) {
            return false;
        }
        char tile = tileAt(row, col);
        return tile != WALL && tile != CRATE;
    }

    static MazeLevel[] createAll() {
        return new MazeLevel[]{
                gentleNook(), biscuitBend(), pantryPath(), ribbonRooms(), cozyCrates(),
                blueberryTurn(), mintyMaze(), peachPassage(), moonlitHall(), goldenHideaway()
        };
    }

    private static MazeLevel gentleNook() {
        return new MazeLevel(
                R.string.level_1,
                0xFFF8EAE3, 0xFFE9DDEB, 0xFFF2E5D5, 0xFFEADCCB,
                0xFFC6A99C, 0xFFD9BEB2, 0xFFEAA58F, 0xFFFFCF67, 1201,
                "##############",
                "#S...#....C..#",
                "#.#..#..##...#",
                "#.#..#....C..#",
                "#.#..####....#",
                "#C...........#",
                "#...######..H#",
                "##############"
        );
    }

    private static MazeLevel biscuitBend() {
        return new MazeLevel(
                R.string.level_2,
                0xFFF6EEDD, 0xFFE2E7D8, 0xFFF0E4C9, 0xFFE7D9BD,
                0xFFB8A68D, 0xFFD0BFA7, 0xFFC99B7B, 0xFFFFD06D, 2311,
                "##############",
                "#S..#.....#C.#",
                "#.#.#.###.#..#",
                "#.#...#C#....#",
                "#.#####.#.##.#",
                "#C......#....#",
                "#...##.....#H#",
                "##############"
        );
    }

    private static MazeLevel pantryPath() {
        return new MazeLevel(
                R.string.level_3,
                0xFFE9EEF4, 0xFFD9E2E8, 0xFFE6E0D7, 0xFFDBD5CC,
                0xFFA7A6B4, 0xFFC4C1CE, 0xFF8FAFC1, 0xFFF7C95E, 3463,
                "##############",
                "#S.....#...C.#",
                "#.###..#.#...#",
                "#...#C...#.#.#",
                "###.#####..#.#",
                "#C.......#...#",
                "#..######...H#",
                "##############"
        );
    }

    private static MazeLevel ribbonRooms() {
        return new MazeLevel(
                R.string.level_4,
                0xFFFFE9EA, 0xFFF0DCE7, 0xFFF2DFDB, 0xFFE8D3D0,
                0xFFC39FA9, 0xFFD9B9C1, 0xFFE59BAE, 0xFFFFCF6A, 4597,
                "##############",
                "#S.#.....#C..#",
                "#..#.###.#.#.#",
                "##.#...#...#.#",
                "#C.###.#####.#",
                "#....C.......#",
                "#.########.#H#",
                "##############"
        );
    }

    private static MazeLevel cozyCrates() {
        return new MazeLevel(
                R.string.level_5,
                0xFFF3EAE4, 0xFFDEDEE7, 0xFFE9DED2, 0xFFDDD2C7,
                0xFFAD9DA4, 0xFFC7B8BE, 0xFFB08F89, 0xFFFFD36F, 5689,
                "##############",
                "#S..X....#C..#",
                "#.#.X.##.#.#.#",
                "#.#...C#...#.#",
                "#.###.#####..#",
                "#C..X........#",
                "#...X.#####.H#",
                "##############"
        );
    }

    private static MazeLevel blueberryTurn() {
        return new MazeLevel(
                R.string.level_6,
                0xFFE8E8F4, 0xFFD9DEEE, 0xFFE1DEE9, 0xFFD6D3E0,
                0xFF9894B5, 0xFFB3AFCE, 0xFF8D87C3, 0xFFF8CD69, 6743,
                "##############",
                "#S....#...C..#",
                "#.###.#.####.#",
                "#...#.#..C...#",
                "#.#.#.#####..#",
                "#C#..........#",
                "#...######..H#",
                "##############"
        );
    }

    private static MazeLevel mintyMaze() {
        return new MazeLevel(
                R.string.level_7,
                0xFFEAF3ED, 0xFFD7E8E1, 0xFFE0E9DF, 0xFFD3DED3,
                0xFF92AB9D, 0xFFADC3B7, 0xFF80B39C, 0xFFFFCE70, 7877,
                "##############",
                "#S.#C......#.#",
                "#..#.#####.#.#",
                "##.#.....#...#",
                "#..#####.###.#",
                "#C.....#...C.#",
                "#.###....###H#",
                "##############"
        );
    }

    private static MazeLevel peachPassage() {
        return new MazeLevel(
                R.string.level_8,
                0xFFFFEBE2, 0xFFF1D9D4, 0xFFF0DDCE, 0xFFE5D0C3,
                0xFFC49587, 0xFFDAB1A4, 0xFFED9C82, 0xFFFFCF68, 8941,
                "##############",
                "#S...#C......#",
                "#.##.#.####..#",
                "#....#..X.#C.#",
                "####.####.#..#",
                "#C........#..#",
                "#..######...H#",
                "##############"
        );
    }

    private static MazeLevel moonlitHall() {
        return new MazeLevel(
                R.string.level_9,
                0xFFDAD9EA, 0xFFC8D5E1, 0xFFD7D7E1, 0xFFCBCBD7,
                0xFF85849E, 0xFFA5A4BC, 0xFF9B91C4, 0xFFF2CC67, 9029,
                "##############",
                "#S....#...C..#",
                "#.##.##.#.##.#",
                "#..#....#....#",
                "##.####...##.#",
                "#C....###.C..#",
                "#...X.......H#",
                "##############"
        );
    }

    private static MazeLevel goldenHideaway() {
        return new MazeLevel(
                R.string.level_10,
                0xFFF3E6CE, 0xFFD9D3E4, 0xFFE9DCC0, 0xFFDDD0B4,
                0xFFAA9275, 0xFFC6AD8D, 0xFFE7B95F, 0xFFFFC957, 10177,
                "##############",
                "#S.#...C....##",
                "#..#.#####.#.#",
                "##.#.....#...#",
                "#..#####.###.#",
                "#C.....#...C.#",
                "#.###....###H#",
                "##############"
        );
    }

    private static boolean isKnownTile(char tile) {
        return tile == FLOOR || tile == WALL || tile == CRATE
                || tile == START || tile == CHEESE || tile == HOLE;
    }
}
