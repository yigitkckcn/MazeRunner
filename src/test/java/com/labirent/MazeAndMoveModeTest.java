package com.labirent;

import com.labirent.model.Direction;
import com.labirent.model.GameEngine;
import com.labirent.model.Maze;
import com.labirent.model.Position;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TEST CASE 1 (TC-01): Labirent Hareketi, Duvar Çarpışması ve Hamle Modu Testleri.
 */
@DisplayName("TC-01: Hareket, Duvar Çarpışması ve Hamle Modu Testleri")
public class MazeAndMoveModeTest {

    private Maze createControlledTestMaze() {
        String[] layout = {
                "#######",
                "#1....#",
                "#.###.#",
                "#2...C#",
                "#######"
        };
        return Maze.fromLines("Kontrollü Test Labirenti", layout);
    }

    @Test
    @DisplayName("TC-01.1: Geçerli hareket hamle sayacını artırmalı, duvar çarpışması engellenmelidir")
    void wallCollisionAndMoveCounting() {
        Maze maze = createControlledTestMaze();
        GameEngine engine = new GameEngine(maze, false);

        assertEquals(new Position(1, 1), engine.getPlayer1().getPosition());
        assertEquals(0, engine.getPlayer1().getMoveCount());

        // Üstteki duvara çarpma: konum ve hamle sayısı değişmemeli
        GameEngine.MoveOutcome wallHit = engine.attemptMove(1, Direction.UP);
        assertEquals(GameEngine.MoveOutcome.BLOCKED_WALL, wallHit);
        assertEquals(new Position(1, 1), engine.getPlayer1().getPosition());
        assertEquals(0, engine.getPlayer1().getMoveCount());

        // Sağa geçerli hareket: konum (1,2) ve hamle 1 olmalı
        GameEngine.MoveOutcome validMove = engine.attemptMove(1, Direction.RIGHT);
        assertEquals(GameEngine.MoveOutcome.MOVED, validMove);
        assertEquals(new Position(1, 2), engine.getPlayer1().getPosition());
        assertEquals(1, engine.getPlayer1().getMoveCount());
    }

    @Test
    @DisplayName("TC-01.2: Fare peynire ulaştığında oyun kazanılmalı ve hamle sayısı doğru kaydedilmelidir")
    void reachingCheeseWinsGame() {
        Maze maze = createControlledTestMaze();
        GameEngine engine = new GameEngine(maze, false);
        engine.setMoveLimitEnabled(true);
        engine.setMoveLimit(8);

        // (1,1) -> (1,2) -> (1,3) -> (1,4) -> (1,5) -> (2,5) -> (3,5)[C] = 6 hamle
        assertEquals(GameEngine.MoveOutcome.MOVED, engine.attemptMove(1, Direction.RIGHT));
        assertEquals(GameEngine.MoveOutcome.MOVED, engine.attemptMove(1, Direction.RIGHT));
        assertEquals(GameEngine.MoveOutcome.MOVED, engine.attemptMove(1, Direction.RIGHT));
        assertEquals(GameEngine.MoveOutcome.MOVED, engine.attemptMove(1, Direction.RIGHT));
        assertEquals(GameEngine.MoveOutcome.MOVED, engine.attemptMove(1, Direction.DOWN));
        GameEngine.MoveOutcome win = engine.attemptMove(1, Direction.DOWN);

        assertEquals(GameEngine.MoveOutcome.WON, win);
        assertTrue(engine.isGameOver());
        assertEquals(1, engine.getWinnerPlayerId());
        assertEquals(6, engine.getPlayer1().getMoveCount());
        assertEquals(2, engine.getRemainingMoves(1));
    }

    @Test
    @DisplayName("TC-01.3: Sınırlı Hamle Modunda hamle hakkı dolduğunda oyun sona ermelidir")
    void moveLimitExhaustionEndsGame() {
        Maze maze = createControlledTestMaze();
        GameEngine engine = new GameEngine(maze, false);
        engine.setMoveLimitEnabled(true);
        engine.setMoveLimit(5);

        // 5 kez ileri-geri hareket ederek peynire ulaşmadan limiti tüket
        assertEquals(GameEngine.MoveOutcome.MOVED, engine.attemptMove(1, Direction.RIGHT));
        assertEquals(GameEngine.MoveOutcome.MOVED, engine.attemptMove(1, Direction.LEFT));
        assertEquals(GameEngine.MoveOutcome.MOVED, engine.attemptMove(1, Direction.RIGHT));
        assertEquals(GameEngine.MoveOutcome.MOVED, engine.attemptMove(1, Direction.LEFT));
        GameEngine.MoveOutcome last = engine.attemptMove(1, Direction.RIGHT);

        assertEquals(GameEngine.MoveOutcome.OUT_OF_MOVES, last);
        assertTrue(engine.isGameOver());
        assertEquals(0, engine.getWinnerPlayerId());
        assertEquals(0, engine.getRemainingMoves(1));
        assertEquals(GameEngine.MoveOutcome.GAME_ALREADY_OVER, engine.attemptMove(1, Direction.RIGHT));
    }
}
