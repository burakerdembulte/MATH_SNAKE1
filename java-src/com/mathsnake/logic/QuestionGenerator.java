package com.mathsnake.logic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;


public class QuestionGenerator {

    public enum QuestionType {
        BASIC,
        OPERATOR_HUNT,
        ORDER_OF_OPERATIONS
    }

    public static class QuestionData {
        public final String questionText;
        public final String[] options;
        public final int correctIndex;

        public QuestionData(String questionText, String[] options, int correctIndex) {
            this.questionText = questionText;
            this.options = options;
            this.correctIndex = correctIndex;
        }
    }

    private static final Random rand = new Random();
    private static final String[] OPERATORS = {"+", "-", "×", "÷"};

    public static QuestionData generate(int level) {
        if (level == 2) {
            return generate(QuestionType.OPERATOR_HUNT);
        }
        if (level == 10) {
            return generate(QuestionType.ORDER_OF_OPERATIONS);
        }
        return generate(QuestionType.BASIC);
    }

    public static QuestionData generate(QuestionType type) {
        switch (type) {
            case OPERATOR_HUNT:
                return generateOperatorQuestion();
            case ORDER_OF_OPERATIONS:
                return generateOrderOfOperationsQuestion();
            case BASIC:
            default:
                return generateBasicMathQuestion();
        }
    }

    private static QuestionData generateBasicMathQuestion() {
        int op = rand.nextInt(4);
        int a;
        int b;
        int answer;
        String text;

        if (op == 0) {
            a = rand.nextInt(15) + 2;
            b = rand.nextInt(12) + 2;
            answer = a + b;
            text = a + " + " + b + " = ?";
        } else if (op == 1) {
            a = rand.nextInt(16) + 4;
            b = rand.nextInt(a - 1) + 1;
            answer = a - b;
            text = a + " - " + b + " = ?";
        } else if (op == 2) {
            a = rand.nextInt(9) + 2;
            b = rand.nextInt(9) + 2;
            answer = a * b;
            text = a + " × " + b + " = ?";
        } else {
            b = rand.nextInt(8) + 2;
            answer = rand.nextInt(9) + 2;
            a = b * answer;
            text = a + " ÷ " + b + " = ?";
        }

        return buildNumericQuestion(text, answer, new int[0]);
    }

    private static QuestionData generateOperatorQuestion() {
        while (true) {
            int op = rand.nextInt(4);
            int a;
            int b;
            int result;
            String correctOp = OPERATORS[op];

            if (op == 0) {
                a = rand.nextInt(10) + 2;
                b = rand.nextInt(10) + 2;
                result = a + b;
            } else if (op == 1) {
                a = rand.nextInt(12) + 5;
                b = rand.nextInt(a - 2) + 2;
                result = a - b;
            } else if (op == 2) {
                a = rand.nextInt(8) + 2;
                b = rand.nextInt(8) + 2;
                result = a * b;
            } else {
                b = rand.nextInt(7) + 2;
                result = rand.nextInt(8) + 2;
                a = b * result;
            }


            List<String> wrongOps = new ArrayList<>();
            for (String candidate : OPERATORS) {
                if (candidate.equals(correctOp)) continue;
                Integer eval = evaluateOperator(a, b, candidate);
                if (eval == null || eval != result) {
                    wrongOps.add(candidate);
                }
            }

            if (wrongOps.size() < 2) {
                continue;
            }

            Collections.shuffle(wrongOps, rand);
            List<String> chosen = new ArrayList<>(Arrays.asList(correctOp, wrongOps.get(0), wrongOps.get(1)));
            Collections.shuffle(chosen, rand);

            int correctIdx = chosen.indexOf(correctOp);
            String text = a + "  _  " + b + " = " + result;
            return new QuestionData(text, chosen.toArray(new String[0]), correctIdx);
        }
    }

    private static Integer evaluateOperator(int a, int b, String op) {
        switch (op) {
            case "+":
                return a + b;
            case "-":
                return a - b;
            case "×":
                return a * b;
            case "÷":
                return (b != 0 && a % b == 0) ? (a / b) : null;
            default:
                return null;
        }
    }

    private static QuestionData generateOrderOfOperationsQuestion() {
        int pattern = rand.nextInt(4);
        int a = rand.nextInt(7) + 2;
        int b = rand.nextInt(6) + 2;
        int c = rand.nextInt(5) + 2;

        String text;
        int answer;
        int trap;

        if (pattern == 0) {
            answer = a + b * c;
            trap = (a + b) * c;
            text = a + " + " + b + " × " + c + " = ?";
        } else if (pattern == 1) {
            answer = a * b + c;
            trap = a * (b + c);
            text = a + " × " + b + " + " + c + " = ?";
        } else if (pattern == 2) {
            int prod = b * c;
            a = prod + rand.nextInt(10) + 2;
            answer = a - prod;
            trap = Math.max(1, Math.abs((a - b) * c));
            text = a + " - " + b + " × " + c + " = ?";
        } else {
            answer = (a + b) * c;
            trap = a + b * c;
            text = "(" + a + " + " + b + ") × " + c + " = ?";
        }

        return buildNumericQuestion(text, answer, new int[]{trap});
    }

    private static QuestionData buildNumericQuestion(String text, int answer, int[] priorityWrongs) {
        Set<Integer> used = new HashSet<>();
        used.add(answer);

        List<Integer> wrongs = new ArrayList<>();
        for (int candidate : priorityWrongs) {
            if (candidate >= 0 && used.add(candidate)) {
                wrongs.add(candidate);
            }
        }

        while (wrongs.size() < 2) {
            int delta = rand.nextInt(6) + 1;
            int candidate = rand.nextBoolean() ? answer + delta : Math.max(0, answer - delta);
            if (used.add(candidate)) {
                wrongs.add(candidate);
            }
        }

        String[] opts = new String[3];
        int correctIdx = rand.nextInt(3);
        opts[correctIdx] = String.valueOf(answer);
        opts[(correctIdx + 1) % 3] = String.valueOf(wrongs.get(0));
        opts[(correctIdx + 2) % 3] = String.valueOf(wrongs.get(1));

        return new QuestionData(text, opts, correctIdx);
    }
}
