package com.mathsnake.logic;

import com.mathsnake.ui.GameCanvas;
import java.awt.Graphics2D;
import java.awt.Point;


public interface RuleMechanic {

    String getBadgeLabel();

    default void onLevelStart(GameCanvas canvas) {
    }

    default void onQuestionLoaded(GameCanvas canvas) {
    }

    default boolean onTick(GameCanvas canvas) {
        return false;
    }

    default char transformDirection(char dir) {
        return dir;
    }

    default void onDraw(Graphics2D g2d, GameCanvas canvas) {
    }

    default boolean isCellBlockedForSpawn(Point p) {
        return false;
    }

    default boolean isWall(Point p, GameCanvas canvas) {
        return false;
    }

    default boolean allowWrapAround() {
        return true;
    }

    default int getInitialSnakeRow() {
        return 6;
    }
}
