package com.mathsnake.ui;

import com.mathsnake.logic.GameLevel;
import com.mathsnake.logic.SaveManager;
import com.mathsnake.logic.SaveManager.SaveData;

import javax.swing.*;
import java.awt.*;


public class MenuPanel extends JPanel {

    private final JButton continueBtn;

    public MenuPanel(MainFrame mainFrame) {
        setPreferredSize(new Dimension(
                GameCanvas.GRID_COLS * GameCanvas.TILE_SIZE,
                GameCanvas.GRID_ROWS * GameCanvas.TILE_SIZE + 105));
        setLayout(new GridBagLayout());
        setBackground(new Color(30, 39, 46));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(12, 10, 12, 10);
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel titleLabel = new JLabel("MATH SNAKE", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 48));
        titleLabel.setForeground(new Color(11, 232, 129));
        gbc.gridy = 0;
        gbc.insets = new Insets(10, 10, 40, 10);
        add(titleLabel, gbc);

        gbc.insets = new Insets(10, 10, 10, 10);

        JButton newGameBtn = createStyledButton("NEW GAME", new Color(11, 232, 129), Color.BLACK);
        newGameBtn.addActionListener(e -> mainFrame.startNewGame());
        gbc.gridy = 1;
        add(newGameBtn, gbc);

        continueBtn = createStyledButton("CONTINUE GAME", new Color(72, 84, 96), Color.WHITE);
        continueBtn.addActionListener(e -> mainFrame.continueGame());
        gbc.gridy = 2;
        add(continueBtn, gbc);

        JButton levelSelectBtn = createStyledButton("SELECT LEVEL", new Color(52, 172, 224), Color.WHITE);
        levelSelectBtn.addActionListener(e -> showLevelSelector(mainFrame));
        gbc.gridy = 3;
        add(levelSelectBtn, gbc);

        JButton exitBtn = createStyledButton("EXIT", new Color(255, 94, 87), Color.WHITE);
        exitBtn.addActionListener(e -> System.exit(0));
        gbc.gridy = 4;
        gbc.insets = new Insets(18, 10, 10, 10);
        add(exitBtn, gbc);

        refreshFromSave();
    }

    public void refreshFromSave() {
        SaveData save = SaveManager.load();
        if (save != null) {
            continueBtn.setEnabled(true);
            continueBtn.setText("CONTINUE (LVL " + save.currentLevel + " · " + save.progress + "%)");
            continueBtn.setBackground(new Color(72, 84, 96));
            continueBtn.setForeground(Color.WHITE);
        } else {
            continueBtn.setEnabled(false);
            continueBtn.setText("CONTINUE GAME");
            continueBtn.setBackground(new Color(52, 60, 68));
            continueBtn.setForeground(new Color(140, 150, 160));
        }
    }

    private void showLevelSelector(MainFrame mainFrame) {
        SaveData save = SaveManager.load();
        int maxUnlocked = save != null ? save.maxUnlockedLevel : 1;

        GameLevel[] allLevels = GameLevel.values();
        String[] labels = new String[allLevels.length];
        for (int i = 0; i < allLevels.length; i++) {
            String badge = allLevels[i].getNumber() <= maxUnlocked ? "★ " : "";
            labels[i] = badge + allLevels[i].getDisplayLabel() + " — " + allLevels[i].getSubtitle();
        }

        String selected = (String) JOptionPane.showInputDialog(
                this,
                "Choose a level (1-11):",
                "Level Selection",
                JOptionPane.QUESTION_MESSAGE,
                null,
                labels,
                labels[0]
        );

        if (selected != null) {
            for (int i = 0; i < labels.length; i++) {
                if (labels[i].equals(selected)) {
                    mainFrame.startNewGame(allLevels[i].getNumber());
                    break;
                }
            }
        }
    }

    private JButton createStyledButton(String text, Color bgcolor, Color txtcolor) {
        JButton btn = new JButton(text);
        btn.setPreferredSize(new Dimension(280, 50));
        btn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        btn.setBackground(bgcolor);
        btn.setForeground(txtcolor);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }
}
