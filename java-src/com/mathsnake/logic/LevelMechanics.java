package com.mathsnake.logic;

import com.mathsnake.ui.GameCanvas;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Stroke;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;


public final class LevelMechanics {

    private LevelMechanics() {
    }


    public static class MovingBoxes implements RuleMechanic {
        private final int intervalTicks;
        private int counter = 0;

        public MovingBoxes(int intervalTicks) {
            this.intervalTicks = intervalTicks;
        }

        @Override
        public String getBadgeLabel() {
            return "MOVING";
        }

        @Override
        public void onLevelStart(GameCanvas canvas) {
            counter = 0;
        }

        @Override
        public boolean onTick(GameCanvas canvas) {
            counter++;
            if (counter >= intervalTicks) {
                counter = 0;
                canvas.moveOptionsRandomly();
            }
            return false;
        }
    }


    public static class ReverseControls implements RuleMechanic {
        @Override
        public String getBadgeLabel() {
            return "REVERSE";
        }

        @Override
        public char transformDirection(char dir) {
            switch (dir) {
                case 'L':
                    return 'R';
                case 'R':
                    return 'L';
                case 'U':
                    return 'D';
                case 'D':
                    return 'U';
                default:
                    return dir;
            }
        }

        @Override
        public void onDraw(Graphics2D g2d, GameCanvas canvas) {
            Stroke old = g2d.getStroke();
            g2d.setColor(new Color(236, 72, 153, 140));
            g2d.setStroke(new BasicStroke(4));
            g2d.drawRect(2, 2, canvas.getWidth() - 5, canvas.getHeight() - 5);
            g2d.setStroke(old);
        }
    }


    public static class Countdown implements RuleMechanic {
        private final int totalMs;
        private int remainingMs;

        public Countdown(int secondsPerQuestion) {
            this.totalMs = secondsPerQuestion * 1000;
            this.remainingMs = this.totalMs;
        }

        @Override
        public String getBadgeLabel() {
            return "TIMER";
        }

        @Override
        public void onLevelStart(GameCanvas canvas) {
            remainingMs = totalMs;
        }

        @Override
        public void onQuestionLoaded(GameCanvas canvas) {
            remainingMs = totalMs;
        }

        @Override
        public boolean onTick(GameCanvas canvas) {
            remainingMs -= canvas.getTickDelay();
            if (remainingMs <= 0) {
                remainingMs = 0;
                canvas.shrinkSnake();
                boolean ended = canvas.getGamePanel().onWrongAnswer();
                return !ended;
            }
            return false;
        }

        @Override
        public void onDraw(Graphics2D g2d, GameCanvas canvas) {
            int barWidth = 170;
            int barHeight = 20;
            int x = canvas.getWidth() - barWidth - 14;
            int y = 12;

            double ratio = Math.max(0.0, Math.min(1.0, (double) remainingMs / totalMs));
            Color fillColor = ratio > 0.5
                    ? new Color(11, 232, 129)
                    : (ratio > 0.25 ? new Color(255, 195, 18) : new Color(255, 94, 87));

            g2d.setColor(new Color(20, 26, 32, 210));
            g2d.fillRoundRect(x, y, barWidth, barHeight, 10, 10);

            g2d.setColor(fillColor);
            int fillW = (int) Math.round((barWidth - 4) * ratio);
            if (fillW > 0) {
                g2d.fillRoundRect(x + 2, y + 2, fillW, barHeight - 4, 8, 8);
            }

            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("Segoe UI", Font.BOLD, 12));
            String label = String.format("%.1fs", remainingMs / 1000.0);
            FontMetrics fm = g2d.getFontMetrics();
            int tx = x + (barWidth - fm.stringWidth(label)) / 2;
            int ty = y + (barHeight - fm.getHeight()) / 2 + fm.getAscent();
            g2d.drawString(label, tx, ty);
        }
    }


    public static class Magnet implements RuleMechanic {
        private final int rangeTiles;
        private final int pullIntervalTicks;
        private int tickCounter = 0;
        private final Set<Integer> activePullIndices = new HashSet<>();

        public Magnet(int rangeTiles, int pullIntervalTicks) {
            this.rangeTiles = rangeTiles;
            this.pullIntervalTicks = pullIntervalTicks;
        }

        @Override
        public String getBadgeLabel() {
            return "MAGNET";
        }

        @Override
        public void onLevelStart(GameCanvas canvas) {
            tickCounter = 0;
            activePullIndices.clear();
        }

        @Override
        public void onQuestionLoaded(GameCanvas canvas) {
            tickCounter = 0;
            activePullIndices.clear();
        }

        @Override
        public boolean onTick(GameCanvas canvas) {
            Point head = canvas.getSnakeHead();
            Point[] options = canvas.getOptionPositions();
            int tile = canvas.getTileSize();
            int correctIdx = canvas.getCorrectIndex();

            activePullIndices.clear();
            for (int i = 0; i < options.length; i++) {
                if (i == correctIdx || options[i] == null) continue;
                int dist = Math.abs(options[i].x - head.x) / tile + Math.abs(options[i].y - head.y) / tile;
                if (dist > 0 && dist <= rangeTiles) {
                    activePullIndices.add(i);
                }
            }

            tickCounter++;
            if (tickCounter < pullIntervalTicks) {
                return false;
            }
            tickCounter = 0;

            for (int idx : activePullIndices) {
                Point box = options[idx];
                int dx = Integer.compare(head.x, box.x) * tile;
                int dy = Integer.compare(head.y, box.y) * tile;

                boolean preferX = Math.abs(head.x - box.x) >= Math.abs(head.y - box.y);
                Point primary = preferX && dx != 0
                        ? new Point(box.x + dx, box.y)
                        : (dy != 0 ? new Point(box.x, box.y + dy) : new Point(box.x + dx, box.y));
                Point secondary = preferX && dy != 0
                        ? new Point(box.x, box.y + dy)
                        : (dx != 0 ? new Point(box.x + dx, box.y) : primary);

                if (canMagnetMoveTo(canvas, primary, idx)) {
                    box.setLocation(primary);
                } else if (!secondary.equals(primary) && canMagnetMoveTo(canvas, secondary, idx)) {
                    box.setLocation(secondary);
                }
            }
            return false;
        }

        private boolean canMagnetMoveTo(GameCanvas canvas, Point target, int selfIndex) {
            return canvas.isWithinBounds(target)
                    && !canvas.isCellOccupiedByOption(target, selfIndex)
                    && !canvas.isCellBlockedByRule(target);
        }

        @Override
        public void onDraw(Graphics2D g2d, GameCanvas canvas) {
            Point[] options = canvas.getOptionPositions();
            Point head = canvas.getSnakeHead();
            int tile = canvas.getTileSize();
            Stroke old = g2d.getStroke();

            g2d.setColor(new Color(255, 71, 87, 190));
            g2d.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    0, new float[]{5, 5}, 0));

            for (int idx : activePullIndices) {
                Point p = options[idx];
                if (p == null) continue;
                g2d.drawOval(p.x - 4, p.y - 4, tile + 8, tile + 8);
                g2d.drawLine(p.x + tile / 2, p.y + tile / 2, head.x + tile / 2, head.y + tile / 2);
            }
            g2d.setStroke(old);
        }
    }


    public static class Mirror implements RuleMechanic {
        private final int flipIntervalTicks;
        private int tickCounter = 0;

        public Mirror(int flipIntervalTicks) {
            this.flipIntervalTicks = flipIntervalTicks;
        }

        @Override
        public String getBadgeLabel() {
            return "MIRROR";
        }

        @Override
        public void onLevelStart(GameCanvas canvas) {
            tickCounter = 0;
        }

        @Override
        public void onQuestionLoaded(GameCanvas canvas) {
            tickCounter = 0;
        }

        @Override
        public boolean onTick(GameCanvas canvas) {
            tickCounter++;
            if (tickCounter >= flipIntervalTicks) {
                tickCounter = 0;
                flipBoxes(canvas);
            }
            return false;
        }

        private void flipBoxes(GameCanvas canvas) {
            Point[] options = canvas.getOptionPositions();
            int cols = canvas.getGridCols();
            int rows = canvas.getGridRows();
            int tile = canvas.getTileSize();
            Point head = canvas.getSnakeHead();

            for (int i = 0; i < options.length; i++) {
                Point p = options[i];
                if (p == null) continue;

                int col = p.x / tile;
                int row = p.y / tile;
                int mirroredCol = cols - 1 - col;
                Point candidate = new Point(mirroredCol * tile, row * tile);

                if (candidate.equals(head) || canvas.isCellBlockedByRule(candidate)) {
                    int altRow = (row + 1) % rows;
                    Point alt = new Point(mirroredCol * tile, altRow * tile);
                    if (!alt.equals(head) && !canvas.isCellOccupiedByOption(alt, i) && !canvas.isCellBlockedByRule(alt)) {
                        candidate = alt;
                    } else {
                        continue;
                    }
                }
                p.setLocation(candidate);
            }
        }

        @Override
        public void onDraw(Graphics2D g2d, GameCanvas canvas) {
            int centerX = (canvas.getGridCols() / 2) * canvas.getTileSize();
            int h = canvas.getHeight();
            int halfH = h / 2;
            double ratio = Math.min(1.0, (double) tickCounter / flipIntervalTicks);
            int fillH = (int) Math.round(halfH * ratio);

            // Base vertical mirror track
            g2d.setColor(new Color(72, 219, 251, 55));
            g2d.fillRect(centerX - 3, 0, 6, h);

            // Yellow timer bars filling from top and bottom toward the center
            g2d.setColor(new Color(255, 221, 89, 230));
            if (fillH > 0) {
                g2d.fillRect(centerX - 3, 0, 6, fillH);
                g2d.fillRect(centerX - 3, h - fillH, 6, fillH);
            }

            // Center target node where both bars meet
            boolean almostFull = (flipIntervalTicks - tickCounter) <= 3;
            g2d.setColor(almostFull ? new Color(255, 94, 87) : new Color(255, 221, 89));
            int nodeSize = almostFull ? 14 : 10;
            g2d.fillOval(centerX - nodeSize / 2, halfH - nodeSize / 2, nodeSize, nodeSize);
            g2d.setColor(Color.WHITE);
            g2d.drawOval(centerX - nodeSize / 2, halfH - nodeSize / 2, nodeSize, nodeSize);
        }
    }


    public static class Portal implements RuleMechanic {
        private static final int CHASM_COL_START = 8;
        private static final int CHASM_COL_END = 9;
        private static final int RIGHT_CHASM_ROW_START = 5;
        private static final int RIGHT_CHASM_ROW_END = 6;

        private static final Color[] PORTAL_COLORS = {
                new Color(0, 210, 211),    // Cyan: Left -> Top-Right
                new Color(255, 159, 67),   // Orange: Top-Right -> Bottom-Right
                new Color(162, 155, 254)   // Violet: Bottom-Right -> Left
        };

        private final int relocateIntervalTicks;
        private final boolean islandMode;
        private final Random rand = new Random();
        private Point[] entryPortals;
        private Point[] exitPortals;
        private int cooldownTicks = 0;
        private int relocateCounter = 0;

        public Portal(int relocateIntervalTicks) {
            this(relocateIntervalTicks, false);
        }

        public Portal(int relocateIntervalTicks, boolean islandMode) {
            this.relocateIntervalTicks = relocateIntervalTicks;
            this.islandMode = islandMode;
        }

        @Override
        public String getBadgeLabel() {
            return islandMode ? "PUZZLE PORTALS" : "PORTALS";
        }

        @Override
        public boolean allowWrapAround() {
            return !islandMode;
        }

        @Override
        public boolean isWall(Point p, GameCanvas canvas) {
            if (!islandMode) {
                return false;
            }
            int tile = canvas.getTileSize();
            int col = p.x / tile;
            int row = p.y / tile;
            if (col >= CHASM_COL_START && col <= CHASM_COL_END) {
                return true;
            }
            return col > CHASM_COL_END && row >= RIGHT_CHASM_ROW_START && row <= RIGHT_CHASM_ROW_END;
        }

        @Override
        public void onLevelStart(GameCanvas canvas) {
            cooldownTicks = 0;
            relocateCounter = 0;
            spawnPortals(canvas);
        }

        @Override
        public void onQuestionLoaded(GameCanvas canvas) {
            if (entryPortals == null || exitPortals == null) {
                spawnPortals(canvas);
            }
            if (islandMode) {
                distributeOptionsAcrossIslands(canvas);
            }
        }

        private void distributeOptionsAcrossIslands(GameCanvas canvas) {
            int tile = canvas.getTileSize();
            Point[] opts = canvas.getOptionPositions();
            int[] islands = {0, 1, 2};
            // Shuffle island assignment so correct answer can appear on any of the 3 islands
            for (int i = islands.length - 1; i > 0; i--) {
                int j = rand.nextInt(i + 1);
                int tmp = islands[i];
                islands[i] = islands[j];
                islands[j] = tmp;
            }

            for (int i = 0; i < opts.length && i < 3; i++) {
                Point cell = pickFreeCellOnIsland(canvas, islands[i], tile, i);
                if (cell != null && opts[i] != null) {
                    opts[i].setLocation(cell);
                }
            }
        }

        @Override
        public boolean onTick(GameCanvas canvas) {
            if (entryPortals == null || exitPortals == null) {
                spawnPortals(canvas);
            }

            if (cooldownTicks > 0) {
                cooldownTicks--;
            } else {
                Point head = canvas.getSnakeHead();
                for (int i = 0; i < entryPortals.length; i++) {
                    if (entryPortals[i] != null && head.equals(entryPortals[i])) {
                        head.setLocation(exitPortals[i]);
                        cooldownTicks = 2;
                        break;
                    }
                }
            }

            if (!islandMode) {
                relocateCounter++;
                if (relocateCounter >= relocateIntervalTicks && cooldownTicks == 0) {
                    relocateCounter = 0;
                    spawnPortals(canvas);
                }
            }
            return false;
        }

        private void spawnPortals(GameCanvas canvas) {
            int tile = canvas.getTileSize();
            if (islandMode) {
                // Fixed one-way puzzle route:
                // 0 (Cyan): Left (6,9) -> Top-Right (11,2)
                // 1 (Orange): Top-Right (16,2) -> Bottom-Right (16,9)
                // 2 (Violet): Bottom-Right (11,9) -> Left (6,2)
                entryPortals = new Point[]{
                        new Point(6 * tile, 9 * tile),
                        new Point(16 * tile, 2 * tile),
                        new Point(11 * tile, 9 * tile)
                };
                exitPortals = new Point[]{
                        new Point(11 * tile, 2 * tile),
                        new Point(16 * tile, 9 * tile),
                        new Point(6 * tile, 2 * tile)
                };
            } else {
                Point pA = pickFreeCellGlobal(canvas, null, tile);
                Point pB = pickFreeCellGlobal(canvas, pA, tile);
                // Two-way portals in Chaos mode
                entryPortals = new Point[]{pA, pB};
                exitPortals = new Point[]{pB, pA};
            }
        }

        private Point pickFreeCellOnIsland(GameCanvas canvas, int island, int tile, int ignoreOptIdx) {
            int minCol = (island == 0) ? 0 : CHASM_COL_END + 1;
            int maxCol = (island == 0) ? CHASM_COL_START - 1 : canvas.getGridCols() - 1;
            int minRow;
            int maxRow;
            if (island == 0) {
                minRow = 0;
                maxRow = canvas.getGridRows() - 1;
            } else if (island == 1) {
                minRow = 0;
                maxRow = RIGHT_CHASM_ROW_START - 1;
            } else {
                minRow = RIGHT_CHASM_ROW_END + 1;
                maxRow = canvas.getGridRows() - 1;
            }

            int colSpan = maxCol - minCol + 1;
            int rowSpan = maxRow - minRow + 1;

            for (int attempt = 0; attempt < 200; attempt++) {
                int col = minCol + rand.nextInt(colSpan);
                int row = minRow + rand.nextInt(rowSpan);
                Point candidate = new Point(col * tile, row * tile);

                if (canvas.isCellOccupiedBySnake(candidate)) continue;
                if (canvas.isWithinHeadSafeZone(candidate)) continue;
                if (canvas.isCellOccupiedByOption(candidate, ignoreOptIdx)) continue;
                if (isCellBlockedForSpawn(candidate)) continue;
                return candidate;
            }
            return new Point(minCol * tile, minRow * tile);
        }

        private Point pickFreeCellGlobal(GameCanvas canvas, Point otherPortal, int tile) {
            int cols = canvas.getGridCols();
            int rows = canvas.getGridRows();
            for (int attempt = 0; attempt < 250; attempt++) {
                int col = rand.nextInt(cols);
                int row = rand.nextInt(rows);
                Point candidate = new Point(col * tile, row * tile);

                if (canvas.isCellOccupiedBySnake(candidate) || canvas.isCellOccupiedByOption(candidate, -1)) {
                    continue;
                }
                if (otherPortal != null) {
                    int dist = Math.abs(candidate.x - otherPortal.x) / tile
                            + Math.abs(candidate.y - otherPortal.y) / tile;
                    if (dist < 5) continue;
                }
                return candidate;
            }
            return new Point(0, 0);
        }

        @Override
        public boolean isCellBlockedForSpawn(Point p) {
            if (entryPortals != null) {
                for (Point portal : entryPortals) {
                    if (portal != null && portal.equals(p)) return true;
                }
            }
            if (exitPortals != null) {
                for (Point exit : exitPortals) {
                    if (exit != null && exit.equals(p)) return true;
                }
            }
            return false;
        }

        @Override
        public void onDraw(Graphics2D g2d, GameCanvas canvas) {
            int tile = canvas.getTileSize();
            if (islandMode) {
                drawIslandChasms(g2d, canvas, tile);
            }
            if (entryPortals == null || exitPortals == null) return;

            if (islandMode) {
                // Draw exit preview rings first, then entry portals with directional arrows
                for (int i = 0; i < exitPortals.length; i++) {
                    drawExitRing(g2d, exitPortals[i], tile, PORTAL_COLORS[i]);
                }
                for (int i = 0; i < entryPortals.length; i++) {
                    drawEntryPortal(g2d, entryPortals[i], exitPortals[i], tile, PORTAL_COLORS[i]);
                }
            } else {
                drawEntryPortal(g2d, entryPortals[0], exitPortals[0], tile, PORTAL_COLORS[0]);
                drawEntryPortal(g2d, entryPortals[1], exitPortals[1], tile, PORTAL_COLORS[1]);
            }
        }

        private void drawIslandChasms(Graphics2D g2d, GameCanvas canvas, int tile) {
            int w = canvas.getGridCols() * tile;
            int h = canvas.getGridRows() * tile;
            int chasmX = CHASM_COL_START * tile;
            int chasmW = (CHASM_COL_END - CHASM_COL_START + 1) * tile;
            int rightX = (CHASM_COL_END + 1) * tile;
            int rightY = RIGHT_CHASM_ROW_START * tile;
            int rightH = (RIGHT_CHASM_ROW_END - RIGHT_CHASM_ROW_START + 1) * tile;

            g2d.setColor(new Color(14, 19, 25));
            g2d.fillRect(chasmX, 0, chasmW, h);
            g2d.fillRect(rightX, rightY, w - rightX, rightH);

            g2d.setColor(new Color(255, 94, 87, 65));
            for (int y = 0; y < h; y += tile) {
                g2d.drawLine(chasmX + 8, y + 8, chasmX + chasmW - 8, y + tile - 8);
                g2d.drawLine(chasmX + chasmW - 8, y + 8, chasmX + 8, y + tile - 8);
            }
            for (int x = rightX; x < w; x += tile) {
                g2d.drawLine(x + 8, rightY + 8, x + tile - 8, rightY + rightH - 8);
                g2d.drawLine(x + tile - 8, rightY + 8, x + 8, rightY + rightH - 8);
            }

            Stroke old = g2d.getStroke();
            g2d.setColor(new Color(0, 210, 211, 150));
            g2d.setStroke(new BasicStroke(2f));
            g2d.drawLine(chasmX, 0, chasmX, h);
            g2d.drawLine(chasmX + chasmW, 0, chasmX + chasmW, rightY);
            g2d.drawLine(chasmX + chasmW, rightY + rightH, chasmX + chasmW, h);
            g2d.drawLine(rightX, rightY, w, rightY);
            g2d.drawLine(rightX, rightY + rightH, w, rightY + rightH);
            g2d.setStroke(old);
        }

        private void drawEntryPortal(Graphics2D g2d, Point entry, Point exit, int tile, Color color) {
            if (entry == null) return;
            Stroke old = g2d.getStroke();

            g2d.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 80));
            g2d.fillOval(entry.x + 2, entry.y + 2, tile - 4, tile - 4);

            g2d.setColor(color);
            g2d.setStroke(new BasicStroke(3f));
            g2d.drawOval(entry.x + 3, entry.y + 3, tile - 6, tile - 6);

            // Directional arrow pointing toward the matching exit portal
            double angle = exit != null ? Math.atan2(exit.y - entry.y, exit.x - entry.x) : 0;
            int cx = entry.x + tile / 2;
            int cy = entry.y + tile / 2;
            int tipX = cx + (int) Math.round(Math.cos(angle) * 10);
            int tipY = cy + (int) Math.round(Math.sin(angle) * 10);
            int leftX = cx + (int) Math.round(Math.cos(angle + 2.4) * 8);
            int leftY = cy + (int) Math.round(Math.sin(angle + 2.4) * 8);
            int rightX = cx + (int) Math.round(Math.cos(angle - 2.4) * 8);
            int rightY = cy + (int) Math.round(Math.sin(angle - 2.4) * 8);

            g2d.setColor(Color.WHITE);
            g2d.fillPolygon(new int[]{tipX, leftX, rightX}, new int[]{tipY, leftY, rightY}, 3);
            g2d.setStroke(old);
        }

        private void drawExitRing(Graphics2D g2d, Point exit, int tile, Color color) {
            if (exit == null) return;
            Stroke old = g2d.getStroke();
            g2d.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 200));
            g2d.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    0, new float[]{5, 4}, 0));
            g2d.drawOval(exit.x + 8, exit.y + 8, tile - 16, tile - 16);

            g2d.setColor(color);
            g2d.fillOval(exit.x + tile / 2 - 3, exit.y + tile / 2 - 3, 6, 6);
            g2d.setStroke(old);
        }
    }
}
