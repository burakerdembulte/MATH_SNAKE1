package com.mathsnake.logic;

import com.mathsnake.logic.QuestionGenerator.QuestionType;
import java.util.function.Supplier;


public enum GameLevel {
    BASIC_OPERATIONS(1, "Basic Operations", "Four Operations (+, -, ×, ÷)",
            () -> new StandardRule(QuestionType.BASIC)),
    OPERATOR_HUNT(2, "Operator Hunt", "Find the Missing Operator",
            () -> new StandardRule(QuestionType.OPERATOR_HUNT)),
    MOVING_BOXES(3, "Moving Boxes", "Chasing Moving Options",
            () -> new StandardRule(QuestionType.BASIC, StandardRule.DEFAULT_TICK_MS,
                    new LevelMechanics.MovingBoxes(4))),
    SPEED_TIMER(4, "Speed & Timer", "Fast Snake + 10s Countdown",
            () -> new StandardRule(QuestionType.BASIC, 100,
                    new LevelMechanics.Countdown(10))),
    TARGET_NUMBER(5, "Target Number", "Build Equations to Reach Target",
            TargetNumberRule::new),
    MAGNET_TRAP(6, "Magnet Trap", "Wrong Boxes Pull Toward You",
            () -> new StandardRule(QuestionType.BASIC, StandardRule.DEFAULT_TICK_MS,
                    new LevelMechanics.Magnet(5, 3))),
    SYMMETRY_MIRROR(7, "Symmetry Mirror", "Boxes Reflect Across the Center",
            () -> new StandardRule(QuestionType.BASIC, StandardRule.DEFAULT_TICK_MS,
                    new LevelMechanics.Mirror(18))),
    REVERSE_WORLD(8, "Reverse World", "Mirrored Arrow Key Controls",
            () -> new StandardRule(QuestionType.BASIC, StandardRule.DEFAULT_TICK_MS,
                    new LevelMechanics.ReverseControls())),
    REVERSE_MOVING(9, "Reverse & Moving", "Reversed Controls + Moving Boxes",
            () -> new StandardRule(QuestionType.BASIC, StandardRule.DEFAULT_TICK_MS,
                    new LevelMechanics.ReverseControls(),
                    new LevelMechanics.MovingBoxes(4))),
    DOUBLE_NIGHTMARE(10, "Double Nightmare", "Mirror + Moving + Order of Ops",
            () -> new StandardRule(QuestionType.ORDER_OF_OPERATIONS, StandardRule.DEFAULT_TICK_MS,
                    new LevelMechanics.Mirror(18),
                    new LevelMechanics.MovingBoxes(5))),
    CHAOS_FINAL(11, "CHAOS (Final)", "Random Rule Combo Every Question",
            ChaosRule::new);

    public static final int MAX_LEVEL = 11;

    private final int number;
    private final String title;
    private final String subtitle;
    private final Supplier<LevelRuleAble> ruleFactory;

    GameLevel(int number, String title, String subtitle, Supplier<LevelRuleAble> ruleFactory) {
        this.number = number;
        this.title = title;
        this.subtitle = subtitle;
        this.ruleFactory = ruleFactory;
    }

    public int getNumber() {
        return number;
    }

    public String getTitle() {
        return title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public String getDisplayLabel() {
        return "Level " + number + ": " + title;
    }

    public LevelRuleAble createRule() {
        return ruleFactory.get();
    }

    public static GameLevel fromNumber(int levelNumber) {
        for (GameLevel lvl : values()) {
            if (lvl.number == levelNumber) {
                return lvl;
            }
        }
        return BASIC_OPERATIONS;
    }
}
