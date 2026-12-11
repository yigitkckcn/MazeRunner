package com.labirent;

import com.labirent.ai.AlgorithmType;
import com.labirent.ai.Pathfinder;
import com.labirent.ai.SearchResult;
import com.labirent.model.Maze;
import com.labirent.model.Position;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TEST CASE 2 (TC-02): Bilgisayar Peyniri Bulsun (BFS, A*, DFS) Algoritma Doğruluk Testleri.
 */
@DisplayName("TC-02: Bilgisayar (AI) Yol Bulma Algoritmaları Testleri")
public class PathfinderTest {

    @Test
    @DisplayName("TC-02.1: Klasik, Arena ve Büyük hazır haritalarda BFS, A* ve DFS geçerli çözüm bulmalıdır")
    void allPresetsAreSolvableByAllAlgorithms() {
        Maze.Preset[] presets = {Maze.Preset.KLASIK, Maze.Preset.ARENA, Maze.Preset.BUYUK};

        for (Maze.Preset preset : presets) {
            Maze maze = Maze.fromPreset(preset);
            SearchResult bfs = Pathfinder.findPath(maze, maze.getStartP1(), maze.getCheesePosition(), AlgorithmType.BFS);
            SearchResult aStar = Pathfinder.findPath(maze, maze.getStartP1(), maze.getCheesePosition(), AlgorithmType.A_STAR);
            SearchResult dfs = Pathfinder.findPath(maze, maze.getStartP1(), maze.getCheesePosition(), AlgorithmType.DFS);

            assertTrue(bfs.isFound(), preset + " BFS çözümü bulunamadı!");
            assertTrue(aStar.isFound(), preset + " A* çözümü bulunamadı!");
            assertTrue(dfs.isFound(), preset + " DFS çözümü bulunamadı!");

            // BFS ve A* her zaman aynı optimal en kısa hamle sayısını vermelidir
            assertEquals(bfs.getMoveCount(), aStar.getMoveCount(),
                    preset + " için BFS ve A* aynı en kısa yolu bulmalı");
            assertTrue(dfs.getMoveCount() >= bfs.getMoveCount(),
                    preset + " için DFS yolu BFS'den kısa olamaz");

            assertValidContinuousWalkablePath(maze, maze.getStartP1(), maze.getCheesePosition(), bfs.getPath());
            assertValidContinuousWalkablePath(maze, maze.getStartP1(), maze.getCheesePosition(), aStar.getPath());
            assertValidContinuousWalkablePath(maze, maze.getStartP1(), maze.getCheesePosition(), dfs.getPath());

            // 2. Oyuncu başlangıcı da peynire ulaşabilmelidir
            SearchResult p2Bfs = Pathfinder.bfs(maze, maze.getStartP2(), maze.getCheesePosition());
            assertTrue(p2Bfs.isFound(), preset + " haritasında Oyuncu 2 peynire ulaşabilmeli!");
        }

        // Simetrik Arena'da Oyuncu 1 ve Oyuncu 2 eşit en kısa mesafeye sahip olmalıdır
        Maze arena = Maze.fromPreset(Maze.Preset.ARENA);
        int p1Opt = Pathfinder.bfs(arena, arena.getStartP1(), arena.getCheesePosition()).getMoveCount();
        int p2Opt = Pathfinder.bfs(arena, arena.getStartP2(), arena.getCheesePosition()).getMoveCount();
        assertEquals(p1Opt, p2Opt, "Simetrik Arena'da her iki oyuncunun mesafesi eşit olmalıdır");
    }

    @Test
    @DisplayName("TC-02.2: Rastgele üretilen labirent her zaman çözülebilir olmalıdır")
    void randomGeneratedMazeIsAlwaysSolvable() {
        for (long seed = 100L; seed < 105L; seed++) {
            Maze randomMaze = Maze.generateRandom(13, 19, seed);
            SearchResult p1Res = Pathfinder.bfs(randomMaze, randomMaze.getStartP1(), randomMaze.getCheesePosition());
            SearchResult p2Res = Pathfinder.bfs(randomMaze, randomMaze.getStartP2(), randomMaze.getCheesePosition());

            assertTrue(p1Res.isFound(), "Seed " + seed + " için P1 yolu bulunamadı");
            assertTrue(p2Res.isFound(), "Seed " + seed + " için P2 yolu bulunamadı");
            assertValidContinuousWalkablePath(randomMaze, randomMaze.getStartP1(), randomMaze.getCheesePosition(), p1Res.getPath());
        }
    }

    @Test
    @DisplayName("TC-02.3: Duvarlarla kapatılmış ulaşılamaz peynir durumunda algoritmalar güvenle bulunamadı dönmelidir")
    void unreachableCheeseReturnsNotFound() {
        String[] blockedLayout = {
                "#######",
                "#1..#C#",
                "#...#.#",
                "#2..###",
                "#######"
        };
        Maze blocked = Maze.fromLines("Kapalı Labirent", blockedLayout);

        for (AlgorithmType algo : AlgorithmType.values()) {
            SearchResult res = Pathfinder.findPath(blocked, blocked.getStartP1(), blocked.getCheesePosition(), algo);
            assertFalse(res.isFound(), algo + " kapalı haritada false dönmeli");
            assertTrue(res.getPath().isEmpty(), algo + " boş yol listesi dönmeli");
            assertEquals(-1, res.getMoveCount());
        }
    }

    @Test
    @DisplayName("TC-02.4: Tüm algoritmalarda (BFS, A*, DFS) canlı fare keşfi sıçrama yapmadan sokak sokak komşu adımlarla ilerlemelidir")
    void liveExplorationWalkAndBranchConsistency() {
        Maze[] mazes = {
                Maze.fromPreset(Maze.Preset.KLASIK),
                Maze.generateRandom(13, 19, 42L)
        };

        for (Maze maze : mazes) {
            for (AlgorithmType algo : AlgorithmType.values()) {
                SearchResult res = Pathfinder.findPath(maze, maze.getStartP1(), maze.getCheesePosition(), algo);
                assertTrue(res.isFound(), algo + " çözüm bulmalı");
                List<Position> walk = res.getExplorationWalk();
                assertFalse(walk.isEmpty());
                assertEquals(maze.getStartP1(), walk.get(0));
                assertEquals(maze.getCheesePosition(), walk.get(walk.size() - 1));

                // Tüm algoritmalarda fare bir sokaktan diğerine sıçramadan yalnızca komşu adımlarla yürümeli
                for (int i = 1; i < walk.size(); i++) {
                    assertTrue(maze.isWalkable(walk.get(i)));
                    assertTrue(walk.get(i - 1).isAdjacentTo(walk.get(i)),
                            algo + " canlı keşif adımları sıçrama yapmadan komşu olmalı: "
                                    + walk.get(i - 1) + " -> " + walk.get(i));
                }
            }
        }

        // BFS'de herhangi bir keşfedilen hücrenin başlangıca giden aktif dalı geçerli olmalı
        Maze classic = mazes[0];
        SearchResult bfs = Pathfinder.bfs(classic, classic.getStartP1(), classic.getCheesePosition());
        Position mid = bfs.getVisitedOrder().get(bfs.getVisitedOrder().size() / 2);
        List<Position> branch = bfs.getBranchTo(mid);
        assertEquals(classic.getStartP1(), branch.get(0));
        assertEquals(mid, branch.get(branch.size() - 1));
    }

    private void assertValidContinuousWalkablePath(Maze maze, Position start, Position goal, List<Position> path) {
        assertFalse(path.isEmpty());
        assertEquals(start, path.get(0));
        assertEquals(goal, path.get(path.size() - 1));
        for (int i = 0; i < path.size(); i++) {
            Position p = path.get(i);
            assertTrue(maze.isWalkable(p), "Yol üzerindeki hücre yürünebilir olmalı: " + p);
            if (i > 0) {
                assertTrue(path.get(i - 1).isAdjacentTo(p),
                        "Ardışık adımlar komşu olmalı: " + path.get(i - 1) + " -> " + p);
            }
        }
    }
}
