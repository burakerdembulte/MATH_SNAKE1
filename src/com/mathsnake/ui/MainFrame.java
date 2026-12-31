package com.mathsnake.ui;

import com.mathsnake.logic.SaveManager;
import com.mathsnake.logic.SaveManager.SaveData;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;


public class MainFrame extends JFrame {
    private final CardLayout cardLayout;
    private final JPanel mainContainer;
    private final MenuPanel menuPanel;
    private final GamePanel gamePanel;
    private boolean gameStarted = false;

    public MainFrame() {
        setTitle("Math Snake");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        cardLayout = new CardLayout();
        mainContainer = new JPanel(cardLayout);

        menuPanel = new MenuPanel(this);
        gamePanel = new GamePanel(this);

        mainContainer.add(menuPanel, "MENU");
        mainContainer.add(gamePanel, "GAME");

        add(mainContainer);
        pack();
        setLocationRelativeTo(null);
        cardLayout.show(mainContainer, "MENU");

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (gameStarted) {
                    gamePanel.pauseGame();
                    gamePanel.saveCurrentProgress();
                }
            }
        });
    }

    public void switchWindow(String windowName) {
        cardLayout.show(mainContainer, windowName);
        if ("GAME".equals(windowName)) {
            gamePanel.resumeGame();
            gamePanel.focusGameCanvas();
        } else {
            gamePanel.pauseGame();
            menuPanel.refreshFromSave();
        }
    }

    public void startNewGame() {
        SaveData existing = SaveManager.load();
        if (existing != null && (existing.currentLevel > 1 || existing.progress > 0)) {
            int choice = JOptionPane.showConfirmDialog(
                    this,
                    "Start a new game from Level 1? Current saved progress will be overwritten.",
                    "New Game",
                    JOptionPane.YES_NO_OPTION
            );
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }
        startNewGame(1);
    }

    public void startNewGame(int level) {
        gameStarted = true;
        gamePanel.setLevel(level);
        gamePanel.resetGame();
        gamePanel.saveCurrentProgress();
        switchWindow("GAME");
    }

    public void continueGame() {
        if (gameStarted) {
            switchWindow("GAME");
            return;
        }
        SaveData saved = SaveManager.load();
        if (saved != null) {
            gameStarted = true;
            gamePanel.loadFromSave(saved);
            switchWindow("GAME");
        } else {
            startNewGame(1);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainFrame window = new MainFrame();
            window.setVisible(true);
        });
    }
}
