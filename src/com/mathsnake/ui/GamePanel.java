package com.mathsnake.ui;

import com.mathsnake.logic.GameLevel;
import com.mathsnake.logic.SaveManager;
import com.mathsnake.logic.SaveManager.SaveData;

import javax.swing.*;
import java.awt.*;


public class GamePanel extends JPanel {

    private static final int PROGRESS_STEP = 20;

    private final MainFrame mainFrame;
    private final JLabel levelLabel;
    private final JLabel questionLabel;
    private final JLabel livesLabel;
    private final GameCanvas gameCanvas;
    private final JProgressBar progressBar;
    private int lives = 3;
    private int currentLevel = 1;
    private int maxUnlockedLevel = 1;

    public GamePanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        setLayout(new BorderLayout());

        int canvasWidth = GameCanvas.GRID_COLS * GameCanvas.TILE_SIZE;
        JPanel hudPanel = new JPanel(new GridLayout(2, 1, 0, 8));
        hudPanel.setBackground(new Color(47, 54, 64));
        hudPanel.setPreferredSize(new Dimension(canvasWidth, 105));
        hudPanel.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));

        JPanel topRow = new JPanel(new BorderLayout(10, 0));
        topRow.setOpaque(false);

        JPanel leftGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftGroup.setOpaque(false);

        JButton backBtn = new JButton("← MENU");
        backBtn.setBackground(new Color(87, 96, 111));
        backBtn.setForeground(Color.WHITE);
        backBtn.setFocusPainted(false);
        backBtn.setBorderPainted(false);
        backBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        backBtn.addActionListener(e -> {
            pauseGame();
            saveCurrentProgress();
            mainFrame.switchWindow("MENU");
        });

        levelLabel = new JLabel();
        levelLabel.setForeground(Color.WHITE);
        levelLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));

        leftGroup.add(backBtn);
        leftGroup.add(levelLabel);

        questionLabel = new JLabel("", SwingConstants.CENTER);
        questionLabel.setForeground(new Color(255, 221, 89));
        questionLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));

        livesLabel = new JLabel("LIVES: ♥ ♥ ♥");
        livesLabel.setForeground(new Color(255, 94, 87));
        livesLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));

        topRow.add(leftGroup, BorderLayout.WEST);
        topRow.add(questionLabel, BorderLayout.CENTER);
        topRow.add(livesLabel, BorderLayout.EAST);

        progressBar = new JProgressBar(0, 100);
        progressBar.setValue(0);
        progressBar.setStringPainted(true);
        progressBar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        progressBar.setForeground(new Color(11, 232, 119));
        progressBar.setBackground(new Color(30, 39, 46));

        hudPanel.add(topRow);
        hudPanel.add(progressBar);

        gameCanvas = new GameCanvas(this);
        SaveData existingSave = SaveManager.load();
        if (existingSave != null) {
            maxUnlockedLevel = existingSave.maxUnlockedLevel;
        }
        setLevel(1);

        add(hudPanel, BorderLayout.NORTH);
        add(gameCanvas, BorderLayout.CENTER);
    }


    public boolean onCorrectAnswer() {
        int val = Math.min(100, progressBar.getValue() + PROGRESS_STEP);
        progressBar.setValue(val);

        if (val == 100) {
            gameCanvas.stopGame();
            if (currentLevel >= GameLevel.MAX_LEVEL) {
                maxUnlockedLevel = GameLevel.MAX_LEVEL;
                JOptionPane.showMessageDialog(this,
                        "Congratulations! You completed all 11 levels of Math Snake!");
                setLevel(1);
                resetGame();
                gameCanvas.stopGame();
                saveCurrentProgress();
                mainFrame.switchWindow("MENU");
                return true;
            }

            GameLevel nextLevel = GameLevel.fromNumber(currentLevel + 1);
            maxUnlockedLevel = Math.max(maxUnlockedLevel, nextLevel.getNumber());
            JOptionPane.showMessageDialog(this,
                    "Level Complete! Next: " + nextLevel.getDisplayLabel());
            setLevel(nextLevel.getNumber());
            resetGame();
            saveCurrentProgress();
            return true;
        }

        saveCurrentProgress();
        return false;
    }


    public boolean onWrongAnswer() {
        progressBar.setValue(Math.max(0, progressBar.getValue() - PROGRESS_STEP));

        if (lives > 0) {
            lives--;
            updateLivesDisplay();
        }
        if (lives == 0) {
            gameCanvas.stopGame();
            JOptionPane.showMessageDialog(this, "Game Over! 3 Mistakes Exceeded.");
            resetGame();
            saveCurrentProgress();
            return true;
        }

        saveCurrentProgress();
        return false;
    }

    private void updateLivesDisplay() {
        String hearts = "♥ ".repeat(lives) + "♡ ".repeat(3 - lives);
        livesLabel.setText("LIVES: " + hearts.trim());
    }

    public void updateQuestionText(String text) {
        int fontSize = text.length() > 22 ? 17 : (text.length() > 15 ? 20 : 23);
        questionLabel.setFont(new Font("Segoe UI", Font.BOLD, fontSize));
        questionLabel.setText(text);
    }

    public int getCurrentLevel() {
        return currentLevel;
    }

    public void setLevel(int level) {
        GameLevel lvl = GameLevel.fromNumber(level);
        this.currentLevel = lvl.getNumber();
        this.maxUnlockedLevel = Math.max(this.maxUnlockedLevel, this.currentLevel);
        levelLabel.setText("LEVEL " + lvl.getNumber() + ": " + lvl.getTitle());
    }

    public GameCanvas getGameCanvas() {
        return gameCanvas;
    }

    public void focusGameCanvas() {
        SwingUtilities.invokeLater(gameCanvas::requestFocusInWindow);
    }

    public void resetGame() {
        lives = 3;
        updateLivesDisplay();
        progressBar.setValue(0);
        gameCanvas.resetCanvas();
    }

    public void loadFromSave(SaveData data) {
        if (data == null) {
            resetGame();
            return;
        }
        this.maxUnlockedLevel = Math.max(this.maxUnlockedLevel, data.maxUnlockedLevel);
        setLevel(data.currentLevel);
        this.lives = data.lives;
        updateLivesDisplay();
        progressBar.setValue(data.progress);
        gameCanvas.resetCanvas(data.snakeLength);
    }

    public void saveCurrentProgress() {
        SaveData data = new SaveData(
                currentLevel,
                progressBar.getValue(),
                lives,
                maxUnlockedLevel,
                gameCanvas.getSnakeLength()
        );
        SaveManager.save(data);
    }

    public void resumeGame() {
        gameCanvas.resumeGame();
    }

    public void pauseGame() {
        gameCanvas.stopGame();
    }
}
