package com.mathsnake.logic;

import com.mathsnake.logic.QuestionGenerator.QuestionData;
import com.mathsnake.logic.QuestionGenerator.QuestionType;
import com.mathsnake.ui.GameCanvas;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;


public class StandardRule implements LevelRuleAble {

    public static final int DEFAULT_TICK_MS = 140;

    private final QuestionType questionType;
    private final int tickDelayMs;
    private final List<RuleMechanic> mechanics;

    public StandardRule() {
        this(QuestionType.BASIC, DEFAULT_TICK_MS);
    }

    public StandardRule(QuestionType questionType) {
        this(questionType, DEFAULT_TICK_MS);
    }

    public StandardRule(QuestionType questionType, int tickDelayMs, RuleMechanic... mechanics) {
        this.questionType = questionType;
        this.tickDelayMs = tickDelayMs;
        this.mechanics = Arrays.asList(mechanics);
    }

    @Override
    public void onLevelStart(GameCanvas canvas) {
        canvas.setTickDelay(tickDelayMs);
        for (RuleMechanic mechanic : mechanics) {
            mechanic.onLevelStart(canvas);
        }
        loadNewQuestion(canvas);
    }

    @Override
    public void onTick(GameCanvas canvas) {
        boolean shouldReload = false;
        for (RuleMechanic mechanic : mechanics) {
            if (mechanic.onTick(canvas)) {
                shouldReload = true;
            }
        }
        if (shouldReload) {
            loadNewQuestion(canvas);
        }
    }

    @Override
    public void onBoxEaten(GameCanvas canvas, int boxIndex) {
        boolean levelOrGameEnded;
        if (boxIndex == canvas.getCorrectIndex()) {
            canvas.growSnake();
            levelOrGameEnded = canvas.getGamePanel().onCorrectAnswer();
        } else {
            canvas.shrinkSnake();
            levelOrGameEnded = canvas.getGamePanel().onWrongAnswer();
        }

        if (!levelOrGameEnded) {
            loadNewQuestion(canvas);
        }
    }

    @Override
    public char transformDirection(char dir) {
        char transformed = dir;
        for (RuleMechanic mechanic : mechanics) {
            transformed = mechanic.transformDirection(transformed);
        }
        return transformed;
    }

    @Override
    public boolean isCellBlockedForSpawn(Point p) {
        for (RuleMechanic mechanic : mechanics) {
            if (mechanic.isCellBlockedForSpawn(p)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isWall(Point p, GameCanvas canvas) {
        for (RuleMechanic mechanic : mechanics) {
            if (mechanic.isWall(p, canvas)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean allowWrapAround() {
        for (RuleMechanic mechanic : mechanics) {
            if (!mechanic.allowWrapAround()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int getInitialSnakeRow() {
        for (RuleMechanic mechanic : mechanics) {
            int row = mechanic.getInitialSnakeRow();
            if (row != 6) {
                return row;
            }
        }
        return 6;
    }

    @Override
    public void onDraw(Graphics2D g2d, GameCanvas canvas) {
        for (RuleMechanic mechanic : mechanics) {
            mechanic.onDraw(g2d, canvas);
        }
        if (!mechanics.isEmpty()) {
            String badge = mechanics.stream()
                    .map(RuleMechanic::getBadgeLabel)
                    .collect(Collectors.joining(" + "));
            drawRuleBadge(g2d, badge);
        }
    }

    public static void drawRuleBadge(Graphics2D g2d, String text) {
        g2d.setFont(new Font("Segoe UI", Font.BOLD, 12));
        FontMetrics fm = g2d.getFontMetrics();
        int padX = 10;
        int w = fm.stringWidth(text) + padX * 2;
        int h = 22;
        g2d.setColor(new Color(20, 26, 32, 200));
        g2d.fillRoundRect(12, 11, w, h, 10, 10);
        g2d.setColor(new Color(255, 221, 89));
        g2d.drawString(text, 12 + padX, 11 + (h - fm.getHeight()) / 2 + fm.getAscent());
    }

    private void loadNewQuestion(GameCanvas canvas) {
        QuestionData q = QuestionGenerator.generate(questionType);
        canvas.setOptions(q.options, q.correctIndex);
        canvas.getGamePanel().updateQuestionText(q.questionText);
        canvas.randomizeOptions();
        for (RuleMechanic mechanic : mechanics) {
            mechanic.onQuestionLoaded(canvas);
        }
    }
}
