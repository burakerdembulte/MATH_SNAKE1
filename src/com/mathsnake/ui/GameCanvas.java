package com.mathsnake.ui;

import com.mathsnake.logic.GameLevel;
import com.mathsnake.logic.LevelRuleAble;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;


public class GameCanvas extends JPanel {

    public static final int TILE_SIZE = 45;
    public static final int GRID_COLS = 18;
    public static final int GRID_ROWS = 12;

    private List<Point> snakeBody;
    private char direction = 'R';
    private final Deque<Character> directionQueue = new ArrayDeque<>();
    private Timer gameTimer;
    private int tickDelayMs = 140;
    private final GamePanel gamePanel;
    private LevelRuleAble currentRule;

    private final Point[] optionPositions = new Point[3];
    private String[] optionValues = new String[3];
    private int correctIndex = 0;

    public GameCanvas(GamePanel gamePanel) {
        this.gamePanel = gamePanel;
        setPreferredSize(new Dimension(GRID_COLS * TILE_SIZE, GRID_ROWS * TILE_SIZE));
        setBackground(new Color(30, 39, 46));
        setFocusable(true);

        initSnake();
        setupKeyBindings();

        gameTimer = new Timer(tickDelayMs, e -> {
            stepTick();
            repaint();
        });

        applyLevelRule();
    }


    public void stepTick() {
        moveSnake();
        if (currentRule != null) {
            currentRule.onTick(this);
        }
        checkCollision();
    }


    public void queueDirection(char rawDir) {
        char next = currentRule != null ? currentRule.transformDirection(rawDir) : rawDir;
        char lastPlanned = directionQueue.isEmpty() ? direction : directionQueue.peekLast();
        if (next != lastPlanned && next != oppositeDir(lastPlanned) && directionQueue.size() < 2) {
            directionQueue.addLast(next);
        }
    }

    private void applyLevelRule() {
        int lvl = gamePanel.getCurrentLevel();
        currentRule = GameLevel.fromNumber(lvl).createRule();
        initSnake(snakeBody != null ? snakeBody.size() : 4, currentRule.getInitialSnakeRow());
        currentRule.onLevelStart(this);
    }

    private void initSnake() {
        initSnake(4, 6);
    }

    private void initSnake(int initialLength) {
        initSnake(initialLength, currentRule != null ? currentRule.getInitialSnakeRow() : 6);
    }

    private void initSnake(int initialLength, int startRow) {
        direction = 'R';
        directionQueue.clear();
        snakeBody = new ArrayList<>();
        int count = Math.max(2, initialLength);
        for (int i = 0; i < count; i++) {
            int col = Math.max(1, 4 - i);
            snakeBody.add(new Point(col * TILE_SIZE, startRow * TILE_SIZE));
        }
    }

    private void setupKeyBindings() {
        InputMap im = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();

        bindDirectionKey(im, am, KeyEvent.VK_LEFT, "MOVE_LEFT", 'L');
        bindDirectionKey(im, am, KeyEvent.VK_RIGHT, "MOVE_RIGHT", 'R');
        bindDirectionKey(im, am, KeyEvent.VK_UP, "MOVE_UP", 'U');
        bindDirectionKey(im, am, KeyEvent.VK_DOWN, "MOVE_DOWN", 'D');
    }

    private void bindDirectionKey(InputMap im, ActionMap am, int keyCode, String actionName, char rawDir) {
        im.put(KeyStroke.getKeyStroke(keyCode, 0), actionName);
        am.put(actionName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (gameTimer == null || !gameTimer.isRunning()) {
                    return;
                }
                queueDirection(rawDir);
            }
        });
    }

    private char oppositeDir(char dir) {
        if (dir == 'L') return 'R';
        if (dir == 'R') return 'L';
        if (dir == 'U') return 'D';
        return 'U';
    }

    private void moveSnake() {
        if (!directionQueue.isEmpty()) {
            direction = directionQueue.pollFirst();
        }

        Point head = snakeBody.get(0);
        int nextX = head.x;
        int nextY = head.y;
        if (direction == 'R') nextX += TILE_SIZE;
        if (direction == 'L') nextX -= TILE_SIZE;
        if (direction == 'U') nextY -= TILE_SIZE;
        if (direction == 'D') nextY += TILE_SIZE;

        int maxW = GRID_COLS * TILE_SIZE;
        int maxH = GRID_ROWS * TILE_SIZE;
        boolean wrap = currentRule == null || currentRule.allowWrapAround();

        if (wrap) {
            if (nextX >= maxW) nextX = 0;
            if (nextX < 0) nextX = maxW - TILE_SIZE;
            if (nextY >= maxH) nextY = 0;
            if (nextY < 0) nextY = maxH - TILE_SIZE;
        } else if (nextX < 0 || nextX >= maxW || nextY < 0 || nextY >= maxH) {
            handleBarrierHit();
            return;
        }

        Point nextHead = new Point(nextX, nextY);
        if (currentRule != null && currentRule.isWall(nextHead, this)) {
            handleBarrierHit();
            return;
        }

        for (int i = snakeBody.size() - 1; i > 0; i--) {
            snakeBody.get(i).setLocation(snakeBody.get(i - 1));
        }
        head.setLocation(nextHead);
    }

    private void handleBarrierHit() {
        int currentLen = snakeBody.size();
        shrinkSnake();
        boolean ended = gamePanel.onWrongAnswer();
        if (!ended) {
            initSnake(Math.max(2, currentLen - 1));
        }
    }

    private void checkCollision() {
        Point head = snakeBody.get(0);

        for (int i = 0; i < optionPositions.length; i++) {
            if (optionPositions[i] != null && head.equals(optionPositions[i])) {
                if (currentRule != null) {
                    currentRule.onBoxEaten(this, i);
                }
                break;
            }
        }
    }

    public void moveOptionsRandomly() {
        int[] dx = {TILE_SIZE, -TILE_SIZE, 0, 0};
        int[] dy = {0, 0, TILE_SIZE, -TILE_SIZE};

        for (int i = 0; i < optionPositions.length; i++) {
            Point p = optionPositions[i];
            if (p == null) continue;

            int dir = (int) (Math.random() * 4);
            Point candidate = new Point(p.x + dx[dir], p.y + dy[dir]);

            if (isWithinBounds(candidate)
                    && !snakeBody.contains(candidate)
                    && !isCellOccupiedByOption(candidate, i)
                    && !isCellBlockedByRule(candidate)) {
                p.setLocation(candidate);
            }
        }
    }

    public void randomizeOptions() {
        for (int i = 0; i < optionPositions.length; i++) {
            optionPositions[i] = null;
        }

        for (int i = 0; i < optionPositions.length; i++) {
            Point candidate = null;
            int attempts = 0;

            while (attempts < 300) {
                attempts++;
                int randX = ((int) (Math.random() * GRID_COLS)) * TILE_SIZE;
                int randY = ((int) (Math.random() * GRID_ROWS)) * TILE_SIZE;
                Point trial = new Point(randX, randY);

                if (snakeBody.contains(trial)) continue;
                if (isWithinHeadSafeZone(trial)) continue;
                if (isCellOccupiedByOption(trial, i)) continue;
                if (isCellBlockedByRule(trial)) continue;

                candidate = trial;
                break;
            }

            if (candidate == null) {
                candidate = new Point(i * TILE_SIZE, 0);
            }
            optionPositions[i] = candidate;
        }
    }

    public boolean isWithinBounds(Point p) {
        return p.x >= 0 && p.x < GRID_COLS * TILE_SIZE
                && p.y >= 0 && p.y < GRID_ROWS * TILE_SIZE;
    }


    public boolean isWithinHeadSafeZone(Point p) {
        Point head = getSnakeHead();
        return Math.abs(p.x - head.x) <= TILE_SIZE && Math.abs(p.y - head.y) <= TILE_SIZE;
    }

    public boolean isCellOccupiedBySnake(Point p) {
        return snakeBody.contains(p);
    }

    public boolean isCellOccupiedByOption(Point p, int ignoreIndex) {
        for (int j = 0; j < optionPositions.length; j++) {
            if (j == ignoreIndex) continue;
            if (optionPositions[j] != null && optionPositions[j].equals(p)) {
                return true;
            }
        }
        return false;
    }

    public boolean isCellBlockedByRule(Point p) {
        return currentRule != null && (currentRule.isCellBlockedForSpawn(p) || currentRule.isWall(p, this));
    }

    public void growSnake() {
        snakeBody.add(new Point(snakeBody.get(snakeBody.size() - 1)));
    }

    public void shrinkSnake() {
        if (snakeBody.size() > 2) {
            snakeBody.remove(snakeBody.size() - 1);
        }
    }

    public void setOptions(String[] values, int correctIndex) {
        this.optionValues = values;
        this.correctIndex = correctIndex;
    }

    public String[] getOptionValues() {
        return optionValues;
    }

    public Point[] getOptionPositions() {
        return optionPositions;
    }

    public int getCorrectIndex() {
        return correctIndex;
    }

    public Point getSnakeHead() {
        return snakeBody.get(0);
    }

    public int getTileSize() {
        return TILE_SIZE;
    }

    public int getGridCols() {
        return GRID_COLS;
    }

    public int getGridRows() {
        return GRID_ROWS;
    }

    public int getTickDelay() {
        return tickDelayMs;
    }

    public void setTickDelay(int delayMs) {
        this.tickDelayMs = delayMs;
        if (gameTimer != null) {
            gameTimer.setDelay(delayMs);
        }
    }

    public int getSnakeLength() {
        return snakeBody.size();
    }

    public GamePanel getGamePanel() {
        return gamePanel;
    }

    public void resetCanvas() {
        resetCanvas(4);
    }

    public void resetCanvas(int initialSnakeLength) {
        initSnake(initialSnakeLength);
        applyLevelRule();
        if (!gameTimer.isRunning()) {
            gameTimer.start();
        }
        repaint();
    }

    public void stopGame() {
        if (gameTimer != null && gameTimer.isRunning()) {
            gameTimer.stop();
        }
    }

    public void resumeGame() {
        if (gameTimer != null && !gameTimer.isRunning()) {
            gameTimer.start();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2d.setColor(new Color(42, 52, 62));
        for (int x = 0; x <= GRID_COLS * TILE_SIZE; x += TILE_SIZE) {
            g2d.drawLine(x, 0, x, GRID_ROWS * TILE_SIZE);
        }
        for (int y = 0; y <= GRID_ROWS * TILE_SIZE; y += TILE_SIZE) {
            g2d.drawLine(0, y, GRID_COLS * TILE_SIZE, y);
        }

        if (currentRule != null) {
            currentRule.onDraw(g2d, this);
        }

        drawOptionBoxes(g2d);
        drawSnake(g2d);
    }

    private void drawOptionBoxes(Graphics2D g2d) {
        for (int i = 0; i < optionPositions.length; i++) {
            Point p = optionPositions[i];
            if (p == null || optionValues[i] == null) continue;

            g2d.setColor(new Color(52, 172, 224));
            g2d.fillRoundRect(p.x + 3, p.y + 3, TILE_SIZE - 6, TILE_SIZE - 6, 12, 12);

            g2d.setColor(new Color(120, 210, 245));
            g2d.drawRoundRect(p.x + 3, p.y + 3, TILE_SIZE - 6, TILE_SIZE - 6, 12, 12);

            String text = optionValues[i];
            int fontSize = text.length() >= 3 ? 15 : 19;
            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("Segoe UI", Font.BOLD, fontSize));
            FontMetrics fm = g2d.getFontMetrics();
            int textX = p.x + (TILE_SIZE - fm.stringWidth(text)) / 2;
            int textY = p.y + (TILE_SIZE - fm.getHeight()) / 2 + fm.getAscent();
            g2d.drawString(text, textX, textY);
        }
    }

    private void drawSnake(Graphics2D g2d) {
        for (int i = snakeBody.size() - 1; i >= 0; i--) {
            Point p = snakeBody.get(i);

            if (i == 0) {
                drawSnakeHead(g2d, p);
            } else {
                int shrink = (i == snakeBody.size() - 1) ? 12 : (i == snakeBody.size() - 2 ? 8 : 5);
                g2d.setColor(i % 2 == 0 ? new Color(5, 196, 107) : new Color(11, 210, 115));
                g2d.fillOval(p.x + shrink / 2, p.y + shrink / 2, TILE_SIZE - shrink, TILE_SIZE - shrink);
            }
        }
    }

    private void drawSnakeHead(Graphics2D g2d, Point p) {
        g2d.setColor(new Color(16, 240, 135));
        g2d.fillRoundRect(p.x + 2, p.y + 2, TILE_SIZE - 4, TILE_SIZE - 4, 20, 20);

        g2d.setColor(new Color(255, 71, 87));
        int eyeSize = 10;
        int pupilSize = 5;
        int eyeNear = 9;
        int eyeFar = TILE_SIZE - 9 - eyeSize;
        int eye1X = 0, eye1Y = 0, eye2X = 0, eye2Y = 0;

        if (direction == 'R') {
            g2d.fillRect(p.x + TILE_SIZE - 3, p.y + TILE_SIZE / 2 - 2, 10, 5);
            eye1X = p.x + eyeFar; eye1Y = p.y + eyeNear;
            eye2X = p.x + eyeFar; eye2Y = p.y + eyeFar;
        } else if (direction == 'L') {
            g2d.fillRect(p.x - 7, p.y + TILE_SIZE / 2 - 2, 10, 5);
            eye1X = p.x + eyeNear; eye1Y = p.y + eyeNear;
            eye2X = p.x + eyeNear; eye2Y = p.y + eyeFar;
        } else if (direction == 'U') {
            g2d.fillRect(p.x + TILE_SIZE / 2 - 2, p.y - 7, 5, 10);
            eye1X = p.x + eyeNear; eye1Y = p.y + eyeNear;
            eye2X = p.x + eyeFar;  eye2Y = p.y + eyeNear;
        } else if (direction == 'D') {
            g2d.fillRect(p.x + TILE_SIZE / 2 - 2, p.y + TILE_SIZE - 3, 5, 10);
            eye1X = p.x + eyeNear; eye1Y = p.y + eyeFar;
            eye2X = p.x + eyeFar;  eye2Y = p.y + eyeFar;
        }

        g2d.setColor(Color.WHITE);
        g2d.fillOval(eye1X, eye1Y, eyeSize, eyeSize);
        g2d.fillOval(eye2X, eye2Y, eyeSize, eyeSize);

        g2d.setColor(Color.BLACK);
        int offset = (eyeSize - pupilSize) / 2;
        g2d.fillOval(eye1X + offset, eye1Y + offset, pupilSize, pupilSize);
        g2d.fillOval(eye2X + offset, eye2Y + offset, pupilSize, pupilSize);
    }
}
