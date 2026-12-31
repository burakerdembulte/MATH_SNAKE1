package com.mathsnake.logic;

import com.mathsnake.logic.QuestionGenerator.QuestionData;
import com.mathsnake.logic.QuestionGenerator.QuestionType;
import com.mathsnake.ui.GameCanvas;

import java.awt.Graphics2D;
import java.awt.Point;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;


public class ChaosRule implements LevelRuleAble {

    private static final int SWAP_INTERVAL_MS = 5000;

    private final Random rand = new Random();
    private List<RuleMechanic> activeMechanics = List.of();
    private int lastComboIndex = -1;
    private int swapElapsedMs = 0;

    @Override
    public void onLevelStart(GameCanvas canvas) {
        lastComboIndex = -1;
        swapElapsedMs = 0;
        canvas.setTickDelay(StandardRule.DEFAULT_TICK_MS);
        switchToNextPair(canvas);
        loadNewQuestion(canvas);
    }

    @Override
    public void onTick(GameCanvas canvas) {
        swapElapsedMs += canvas.getTickDelay();
        if (swapElapsedMs >= SWAP_INTERVAL_MS) {
            swapElapsedMs = 0;
            switchToNextPair(canvas);
        }

        boolean shouldReload = false;
        for (RuleMechanic mechanic : activeMechanics) {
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
        for (RuleMechanic mechanic : activeMechanics) {
            transformed = mechanic.transformDirection(transformed);
        }
        return transformed;
    }

    @Override
    public boolean isCellBlockedForSpawn(Point p) {
        for (RuleMechanic mechanic : activeMechanics) {
            if (mechanic.isCellBlockedForSpawn(p)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isWall(Point p, GameCanvas canvas) {
        for (RuleMechanic mechanic : activeMechanics) {
            if (mechanic.isWall(p, canvas)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean allowWrapAround() {
        for (RuleMechanic mechanic : activeMechanics) {
            if (!mechanic.allowWrapAround()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void onDraw(Graphics2D g2d, GameCanvas canvas) {
        for (RuleMechanic mechanic : activeMechanics) {
            mechanic.onDraw(g2d, canvas);
        }
        double remainingSec = Math.max(0.0, (SWAP_INTERVAL_MS - swapElapsedMs) / 1000.0);
        String comboText = String.format("CHAOS (%.1fs): %s", remainingSec,
                activeMechanics.stream()
                        .map(RuleMechanic::getBadgeLabel)
                        .collect(Collectors.joining(" + ")));
        StandardRule.drawRuleBadge(g2d, comboText);
    }

    private void switchToNextPair(GameCanvas canvas) {
        int comboIndex;
        do {
            comboIndex = rand.nextInt(5);
        } while (comboIndex == lastComboIndex);
        lastComboIndex = comboIndex;

        switch (comboIndex) {
            case 0:
                activeMechanics = Arrays.asList(
                        new LevelMechanics.ReverseControls(),
                        new LevelMechanics.Magnet(5, 3));
                break;
            case 1:
                activeMechanics = Arrays.asList(
                        new LevelMechanics.Portal(28, false),
                        new LevelMechanics.MovingBoxes(4));
                break;
            case 2:
                activeMechanics = Arrays.asList(
                        new LevelMechanics.Mirror(18),
                        new LevelMechanics.MovingBoxes(5));
                break;
            case 3:
                activeMechanics = Arrays.asList(
                        new LevelMechanics.ReverseControls(),
                        new LevelMechanics.Portal(28, false));
                break;
            case 4:
            default:
                activeMechanics = Arrays.asList(
                        new LevelMechanics.Mirror(18),
                        new LevelMechanics.Magnet(5, 3));
                break;
        }

        for (RuleMechanic mechanic : activeMechanics) {
            mechanic.onLevelStart(canvas);
        }
    }

    private void loadNewQuestion(GameCanvas canvas) {
        QuestionType[] types = QuestionType.values();
        QuestionType qType = types[rand.nextInt(types.length)];
        QuestionData q = QuestionGenerator.generate(qType);
        canvas.setOptions(q.options, q.correctIndex);
        canvas.getGamePanel().updateQuestionText(q.questionText);
        canvas.randomizeOptions();

        for (RuleMechanic mechanic : activeMechanics) {
            mechanic.onQuestionLoaded(canvas);
        }
    }
}
