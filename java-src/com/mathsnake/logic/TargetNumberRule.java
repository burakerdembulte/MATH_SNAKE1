package com.mathsnake.logic;

import com.mathsnake.ui.GameCanvas;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Target Number rule: reach the target value within bounded range and move limit.
 * Exceeding bounds [0, 60] or running out of moves costs one life.
 */
public class TargetNumberRule implements LevelRuleAble {

    private static final int MIN_VALUE = 0;
    private static final int MAX_VALUE = 60;
    private static final int MAX_MOVES = 8;

    private int currentVal = 0;
    private int targetVal = 24;
    private int movesLeft = MAX_MOVES;
    private final Random rand = new Random();

    @Override
    public void onLevelStart(GameCanvas canvas) {
        canvas.setTickDelay(StandardRule.DEFAULT_TICK_MS);
        generateNewTarget(canvas);
    }

    @Override
    public void onTick(GameCanvas canvas) {
    }

    @Override
    public void onBoxEaten(GameCanvas canvas, int boxIndex) {
        String eaten = canvas.getOptionValues()[boxIndex];
        if (eaten == null || eaten.length() < 2) {
            generateNewTarget(canvas);
            return;
        }

        char op = eaten.charAt(0);
        int num = Integer.parseInt(eaten.substring(1));
        int nextVal = applyOperation(currentVal, op, num);
        movesLeft--;

        if (nextVal == targetVal) {
            canvas.growSnake();
            boolean ended = canvas.getGamePanel().onCorrectAnswer();
            if (!ended) {
                generateNewTarget(canvas);
            }
            return;
        }

        if (nextVal < MIN_VALUE || nextVal > MAX_VALUE || movesLeft <= 0) {
            canvas.shrinkSnake();
            boolean ended = canvas.getGamePanel().onWrongAnswer();
            if (!ended) {
                generateNewTarget(canvas);
            }
            return;
        }

        currentVal = nextVal;
        spawnOperationBoxes(canvas);
    }

    private int applyOperation(int val, char op, int num) {
        switch (op) {
            case '+':
                return val + num;
            case '-':
                return val - num;
            case '*':
                return val * num;
            case '/':
                return num != 0 ? val / num : val;
            default:
                return val;
        }
    }

    private void generateNewTarget(GameCanvas canvas) {
        currentVal = 0;
        targetVal = rand.nextInt(25) + 12; // 12..36
        movesLeft = MAX_MOVES;
        spawnOperationBoxes(canvas);
    }

    private void spawnOperationBoxes(GameCanvas canvas) {
        Set<String> usedOps = new HashSet<>();
        List<String> boxes = new ArrayList<>();

        String winningOp = findDirectWinningOp();
        if (winningOp != null && rand.nextInt(100) < 75) {
            usedOps.add(winningOp);
            boxes.add(winningOp);
        }

        int safety = 0;
        while (boxes.size() < 3 && safety < 60) {
            safety++;
            String candidate = createBoundedOperation();
            if (usedOps.add(candidate)) {
                boxes.add(candidate);
            }
        }

        while (boxes.size() < 3) {
            String fallback = "+" + (boxes.size() + 1);
            if (usedOps.add(fallback)) {
                boxes.add(fallback);
            } else {
                boxes.add("-" + (boxes.size() + 1));
            }
        }

        Collections.shuffle(boxes, rand);
        canvas.setOptions(boxes.toArray(new String[0]), -1);
        canvas.getGamePanel().updateQuestionText(
                "Cur: " + currentVal + "  |  Target: " + targetVal + "  |  Moves: " + movesLeft);
        canvas.randomizeOptions();
    }

    private String findDirectWinningOp() {
        int diff = targetVal - currentVal;
        if (diff > 0 && diff <= 9) {
            return "+" + diff;
        }
        if (diff < 0 && diff >= -9) {
            return "-" + Math.abs(diff);
        }
        if (currentVal > 0 && targetVal % currentVal == 0) {
            int factor = targetVal / currentVal;
            if (factor >= 2 && factor <= 5) {
                return "*" + factor;
            }
        }
        if (currentVal > targetVal && targetVal > 0 && currentVal % targetVal == 0) {
            int divisor = currentVal / targetVal;
            if (divisor == 2 || divisor == 3) {
                return "/" + divisor;
            }
        }
        return null;
    }

    private String createBoundedOperation() {
        List<String> valid = new ArrayList<>();

        int addAmt = rand.nextInt(9) + 1;
        if (currentVal + addAmt <= MAX_VALUE) {
            valid.add("+" + addAmt);
        }

        int subAmt = rand.nextInt(8) + 1;
        if (currentVal - subAmt >= MIN_VALUE) {
            valid.add("-" + subAmt);
        }

        int mulAmt = rand.nextInt(3) + 2; // 2..4
        if (currentVal >= 2 && currentVal * mulAmt <= MAX_VALUE) {
            valid.add("*" + mulAmt);
        }

        if (currentVal >= 4 && currentVal % 2 == 0) {
            valid.add("/2");
        } else if (currentVal >= 6 && currentVal % 3 == 0) {
            valid.add("/3");
        }

        if (valid.isEmpty()) {
            return currentVal < targetVal ? "+3" : "-3";
        }
        return valid.get(rand.nextInt(valid.size()));
    }
}
