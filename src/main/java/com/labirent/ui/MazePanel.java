package com.labirent.ui;

import com.labirent.model.CellType;
import com.labirent.model.GameEngine;
import com.labirent.model.Maze;
import com.labirent.model.PlayerState;
import com.labirent.model.Position;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Modern koyu çerçeveli, 3B derinlikli tuğla duvarlı, canlı AI arama izli,
 * aktif keşif dallı ve vektörel fare/peynir çizimli Java2D labirent paneli.
 */
public class MazePanel extends JPanel {

    private static final Color FLOOR_COLOR = new Color(216, 224, 234);
    private static final Color FLOOR_GRID = new Color(196, 207, 220);

    private static final Color BRICK_BASE = new Color(194, 76, 42);
    private static final Color BRICK_ALT = new Color(168, 60, 32);
    private static final Color BRICK_MORTAR = new Color(76, 28, 16);
    private static final Color BRICK_HIGHLIGHT = new Color(230, 118, 82);

    private static final Color AI_VISITED_FILL = new Color(14, 165, 233, 62);
    private static final Color AI_RECENT_FILL = new Color(56, 189, 248, 130);
    private static final Color AI_BRANCH_STROKE = new Color(14, 165, 233, 215);
    private static final Color AI_PATH_GLOW = new Color(251, 191, 36, 95);
    private static final Color AI_PATH_STROKE = new Color(245, 158, 11, 240);

    private GameEngine engine;
    private Set<Position> aiVisitedCells = Collections.emptySet();
    private Position aiActiveCell;
    private List<Position> aiActiveBranch = Collections.emptyList();
    private List<Position> aiOptimalPath = Collections.emptyList();
    private boolean aiSearchingNow = false;
    private Position hintCell;
    private int bumpedPlayerId = 0;
    private long bumpTimestamp = 0;

    public MazePanel(GameEngine engine) {
        this.engine = engine;
        setOpaque(false);
        setPreferredSize(new Dimension(740, 510));
        setDoubleBuffered(true);
    }

    public void setEngine(GameEngine engine) {
        this.engine = engine;
        repaint();
    }

    public void setAiOverlay(Set<Position> visited, List<Position> optimalPath) {
        setAiSearchOverlay(visited, null, List.of(), optimalPath, false);
    }

    public void setAiSearchOverlay(
            Set<Position> visited,
            Position activeCell,
            List<Position> activeBranch,
            List<Position> optimalPath,
            boolean searchingNow
    ) {
        this.aiVisitedCells = visited != null ? new LinkedHashSet<>(visited) : Collections.emptySet();
        this.aiActiveCell = activeCell;
        this.aiActiveBranch = activeBranch != null ? List.copyOf(activeBranch) : Collections.emptyList();
        this.aiOptimalPath = optimalPath != null ? List.copyOf(optimalPath) : Collections.emptyList();
        this.aiSearchingNow = searchingNow;
        repaint();
    }

    public void clearAiOverlay() {
        this.aiVisitedCells = Collections.emptySet();
        this.aiActiveCell = null;
        this.aiActiveBranch = Collections.emptyList();
        this.aiOptimalPath = Collections.emptyList();
        this.aiSearchingNow = false;
        repaint();
    }

    public void setHintCell(Position hintCell) {
        this.hintCell = hintCell;
        repaint();
    }

    public void triggerWallBump(int playerId) {
        this.bumpedPlayerId = playerId;
        this.bumpTimestamp = System.currentTimeMillis();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (engine == null || engine.getMaze() == null) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        Maze maze = engine.getMaze();
        int rows = maze.getRows();
        int cols = maze.getCols();

        int padding = 14;
        int availW = Math.max(100, getWidth() - padding * 2);
        int availH = Math.max(100, getHeight() - padding * 2);
        int tile = Math.max(16, Math.min(availW / cols, availH / rows));

        int boardW = tile * cols;
        int boardH = tile * rows;
        int originX = (getWidth() - boardW) / 2;
        int originY = (getHeight() - boardH) / 2;

        // Modern yumuşak dış gölge & neon çerçeve
        g2.setColor(new Color(0, 0, 0, 115));
        g2.fillRoundRect(originX - 4, originY - 2, boardW + 8, boardH + 10, 12, 12);

        // Hücreler
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int x = originX + c * tile;
                int y = originY + r * tile;
                CellType cell = maze.getCell(r, c);
                Position pos = new Position(r, c);

                if (cell == CellType.WALL) {
                    drawBrickTile(g2, x, y, tile, BRICK_BASE, BRICK_ALT, BRICK_MORTAR, BRICK_HIGHLIGHT);
                } else {
                    g2.setColor(FLOOR_COLOR);
                    g2.fillRect(x, y, tile, tile);
                    g2.setColor(FLOOR_GRID);
                    g2.drawRect(x, y, tile, tile);

                    if (aiVisitedCells.contains(pos)) {
                        g2.setColor(pos.equals(aiActiveCell) ? AI_RECENT_FILL : AI_VISITED_FILL);
                        g2.fillRect(x + 1, y + 1, tile - 2, tile - 2);
                        // Keşfedilmiş hücrede küçük merkez noktası
                        int dot = Math.max(3, tile / 10);
                        g2.setColor(new Color(2, 132, 199, 125));
                        g2.fillOval(x + tile / 2 - dot / 2, y + tile / 2 - dot / 2, dot, dot);
                    }
                }
            }
        }

        // Canlı AI arama dalı (başlangıçtan farenin o an aradığı hücreye camgöbeği çizgi)
        if (aiActiveBranch.size() > 1) {
            drawPolyline(g2, maze, aiActiveBranch, originX, originY, tile,
                    new Color(14, 165, 233, 60), AI_BRANCH_STROKE, true);
        }

        // Bulunan optimal / nihai çözüm yolu (parlayan altın çizgi)
        if (aiOptimalPath.size() > 1) {
            drawPolyline(g2, maze, aiOptimalPath, originX, originY, tile,
                    AI_PATH_GLOW, AI_PATH_STROKE, false);
        }

        // İpucu vurgusu
        if (hintCell != null) {
            int hx = originX + hintCell.col() * tile;
            int hy = originY + hintCell.row() * tile;
            g2.setColor(new Color(251, 191, 36, 120));
            g2.fillOval(hx + tile / 6, hy + tile / 6, tile * 2 / 3, tile * 2 / 3);
            g2.setColor(new Color(217, 119, 6));
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawOval(hx + tile / 6, hy + tile / 6, tile * 2 / 3, tile * 2 / 3);
        }

        // Peynir çizimi (hafif altın parıltı)
        Position cheese = maze.getCheesePosition();
        drawCheese(g2, originX + cheese.col() * tile, originY + cheese.row() * tile, tile);

        // Fare(ler) çizimi
        boolean bumpActive = (System.currentTimeMillis() - bumpTimestamp) < 180;
        if (engine.isTwoPlayerMode()) {
            drawMouse(g2, engine.getPlayer2(), originX, originY, tile,
                    new Color(225, 29, 72), new Color(253, 164, 175), "2",
                    bumpActive && bumpedPlayerId == 2, false);
            drawMouse(g2, engine.getPlayer1(), originX, originY, tile,
                    new Color(37, 99, 235), new Color(147, 197, 253), "1",
                    bumpActive && bumpedPlayerId == 1, false);
        } else {
            drawMouse(g2, engine.getPlayer1(), originX, originY, tile,
                    new Color(24, 30, 44), new Color(244, 148, 172), null,
                    bumpActive && bumpedPlayerId == 1, aiSearchingNow);
        }

        // Dış çerçeve vurgusu
        g2.setColor(new Color(56, 189, 248, 95));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRect(originX - 1, originY - 1, boardW + 2, boardH + 2);

        g2.dispose();
    }

    private void drawPolyline(
            Graphics2D g2,
            Maze maze,
            List<Position> points,
            int originX,
            int originY,
            int tile,
            Color glowColor,
            Color strokeColor,
            boolean dashed
    ) {
        Path2D pathShape = new Path2D.Double();
        for (int i = 0; i < points.size(); i++) {
            Position p = points.get(i);
            double cx = originX + (p.col() + 0.5) * tile;
            double cy = originY + (p.row() + 0.5) * tile;
            if (i == 0) {
                pathShape.moveTo(cx, cy);
            } else {
                pathShape.lineTo(cx, cy);
            }
        }

        // Yumuşak dış parıltı
        g2.setColor(glowColor);
        g2.setStroke(new BasicStroke(Math.max(6f, tile / 4.2f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(pathShape);

        // Ana çizgi
        g2.setColor(strokeColor);
        if (dashed) {
            float[] dash = {6f, 5f};
            g2.setStroke(new BasicStroke(Math.max(2.4f, tile / 10f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, dash, 0f));
        } else {
            g2.setStroke(new BasicStroke(Math.max(3f, tile / 8.5f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        }
        g2.draw(pathShape);

        if (!dashed) {
            g2.setColor(new Color(217, 119, 6));
            int dot = Math.max(4, tile / 7);
            for (Position p : points) {
                int cx = originX + p.col() * tile + tile / 2;
                int cy = originY + p.row() * tile + tile / 2;
                g2.fillOval(cx - dot / 2, cy - dot / 2, dot, dot);
            }
        }
    }

    private void drawBrickTile(Graphics2D g2, int x, int y, int size,
                               Color base, Color alt, Color mortar, Color highlight) {
        g2.setColor(mortar);
        g2.fillRect(x, y, size, size);

        int brickRows = 3;
        int rowH = Math.max(4, size / brickRows);
        for (int br = 0; br < brickRows; br++) {
            int by = y + br * rowH;
            int bh = (br == brickRows - 1) ? (y + size - by - 1) : (rowH - 1);
            if (bh <= 1) continue;

            int offset = (br % 2 == 1) ? size / 2 : 0;
            if (offset == 0) {
                int half = size / 2;
                paintSingleBrick(g2, x + 1, by + 1, half - 2, bh - 1, base, highlight);
                paintSingleBrick(g2, x + half + 1, by + 1, size - half - 2, bh - 1, alt, highlight);
            } else {
                int q = size / 4;
                paintSingleBrick(g2, x + 1, by + 1, q - 1, bh - 1, alt, highlight);
                paintSingleBrick(g2, x + q + 1, by + 1, size - 2 * q - 2, bh - 1, base, highlight);
                paintSingleBrick(g2, x + size - q + 1, by + 1, q - 2, bh - 1, alt, highlight);
            }
        }
    }

    private void paintSingleBrick(Graphics2D g2, int x, int y, int w, int h, Color fill, Color highlight) {
        if (w <= 0 || h <= 0) return;
        g2.setColor(fill);
        g2.fillRect(x, y, w, h);
        g2.setColor(highlight);
        g2.drawLine(x, y, x + w - 1, y);
    }

    private void drawCheese(Graphics2D g2, int x, int y, int tile) {
        // Altın parıltı halesi
        g2.setColor(new Color(251, 191, 36, 55));
        g2.fillOval(x + 2, y + 2, tile - 4, tile - 4);

        int pad = Math.max(3, tile / 7);
        int w = tile - pad * 2;
        int h = tile - pad * 2;
        int cx = x + pad;
        int cy = y + pad;

        g2.setColor(new Color(0, 0, 0, 42));
        g2.fillOval(cx + 2, cy + h - 4, w - 4, 6);

        Polygon top = new Polygon(
                new int[]{cx + 1, cx + w - 2, cx + w - 2},
                new int[]{cy + h / 2, cy + 2, cy + h / 2 + 2},
                3
        );
        g2.setPaint(new GradientPaint(cx, cy, new Color(254, 240, 138), cx + w, cy + h, new Color(250, 204, 21)));
        g2.fillPolygon(top);

        int frontY = cy + h / 2;
        int frontH = Math.max(6, h - h / 2 - 1);
        g2.setColor(new Color(245, 180, 24));
        g2.fillRoundRect(cx + 1, frontY - 1, w - 2, frontH, 5, 5);

        g2.setColor(new Color(161, 98, 7));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawPolygon(top);
        g2.drawRoundRect(cx + 1, frontY - 1, w - 2, frontH, 5, 5);

        g2.setColor(new Color(202, 138, 4));
        int r1 = Math.max(3, tile / 8);
        int r2 = Math.max(2, tile / 10);
        g2.fillOval(cx + w / 4, frontY + 2, r1, r1);
        g2.fillOval(cx + w * 3 / 5, frontY + frontH / 3, r2 + 1, r2 + 1);
        g2.fillOval(cx + w * 3 / 5, cy + h / 3, r2, r2);
    }

    private void drawMouse(Graphics2D g2, PlayerState player, int originX, int originY, int tile,
                           Color bodyColor, Color earInnerColor, String badge, boolean bumped, boolean searchingHalo) {
        Position pos = player.getPosition();
        int x = originX + pos.col() * tile;
        int y = originY + pos.row() * tile;
        int cx = x + tile / 2;
        int cy = y + tile / 2;

        if (searchingHalo) {
            g2.setColor(new Color(14, 165, 233, 85));
            g2.fillOval(x + 1, y + 1, tile - 2, tile - 2);
            g2.setColor(new Color(56, 189, 248, 200));
            g2.setStroke(new BasicStroke(2f));
            g2.drawOval(x + 2, y + 2, tile - 4, tile - 4);
        }

        if (bumped) {
            g2.setColor(new Color(244, 63, 94, 110));
            g2.fillOval(x + 2, y + 2, tile - 4, tile - 4);
        }

        AffineTransform oldTx = g2.getTransform();
        g2.translate(cx, cy);
        double angle = switch (player.getFacing()) {
            case RIGHT -> 0.0;
            case DOWN -> Math.PI / 2.0;
            case LEFT -> Math.PI;
            case UP -> -Math.PI / 2.0;
        };
        g2.rotate(angle);

        double s = tile / 36.0;

        // Zemin gölgesi
        g2.setColor(new Color(0, 0, 0, 50));
        g2.fillOval((int) Math.round(-10 * s), (int) Math.round(-5 * s),
                (int) Math.round(21 * s), (int) Math.round(14 * s));

        // Kuyruk
        g2.setColor(new Color(160, 122, 134));
        g2.setStroke(new BasicStroke((float) Math.max(1.6, 2.3 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D tail = new Path2D.Double();
        tail.moveTo(-10 * s, 0);
        tail.curveTo(-15 * s, -6 * s, -17 * s, 6 * s, -14 * s, 9 * s);
        g2.draw(tail);

        // Gövde
        g2.setColor(bodyColor);
        g2.fillOval((int) Math.round(-11 * s), (int) Math.round(-7.5 * s),
                (int) Math.round(21 * s), (int) Math.round(15 * s));

        // Kulaklar
        int earSize = (int) Math.round(7.5 * s);
        g2.setColor(bodyColor);
        g2.fillOval((int) Math.round(1 * s), (int) Math.round(-11 * s), earSize, earSize);
        g2.fillOval((int) Math.round(1 * s), (int) Math.round(3.5 * s), earSize, earSize);

        int innerEar = (int) Math.round(4.2 * s);
        g2.setColor(earInnerColor);
        g2.fillOval((int) Math.round(2.6 * s), (int) Math.round(-9.3 * s), innerEar, innerEar);
        g2.fillOval((int) Math.round(2.6 * s), (int) Math.round(5.1 * s), innerEar, innerEar);

        // Gözler
        int eye = Math.max(2, (int) Math.round(2.6 * s));
        g2.setColor(Color.WHITE);
        g2.fillOval((int) Math.round(5.5 * s), (int) Math.round(-4.2 * s), eye, eye);
        g2.fillOval((int) Math.round(5.5 * s), (int) Math.round(1.6 * s), eye, eye);

        // Burun
        int nose = Math.max(2, (int) Math.round(3.3 * s));
        g2.setColor(new Color(251, 113, 133));
        g2.fillOval((int) Math.round(8.5 * s), (int) Math.round(-1.6 * s), nose, nose);

        // Bıyıklar
        g2.setColor(new Color(226, 232, 240, 220));
        g2.setStroke(new BasicStroke((float) Math.max(1.0, 1.1 * s)));
        g2.drawLine((int) Math.round(9 * s), (int) Math.round(-2 * s), (int) Math.round(13 * s), (int) Math.round(-5 * s));
        g2.drawLine((int) Math.round(9 * s), (int) Math.round(2 * s), (int) Math.round(13 * s), (int) Math.round(5 * s));

        g2.setTransform(oldTx);

        if (badge != null) {
            int br = Math.max(13, tile / 3);
            g2.setColor(bodyColor);
            g2.fillOval(x + tile - br - 1, y + 1, br, br);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawOval(x + tile - br - 1, y + 1, br, br);
            g2.setFont(new Font("SansSerif", Font.BOLD, Math.max(9, br - 3)));
            int tw = g2.getFontMetrics().stringWidth(badge);
            g2.drawString(badge, x + tile - br / 2 - tw / 2 - 1, y + br - 2);
        }
    }
}
