package com.werabe.inventory.util;

import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.util.Duration;

/**
 * Subtle hardware-accelerated JavaFX transitions for 3D-inspired elevation and view fades.
 */
public final class AnimationUtil {

    private AnimationUtil() {
    }

    public static void fadeIn(Node node, double millis) {
        if (node == null) return;
        node.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(millis), node);
        ft.setFromValue(0);
        ft.setToValue(1);
        ft.play();
    }

    public static void slideUpFade(Node node, double offsetY, double millis) {
        if (node == null) return;
        node.setOpacity(0);
        node.setTranslateY(offsetY);

        FadeTransition ft = new FadeTransition(Duration.millis(millis), node);
        ft.setFromValue(0);
        ft.setToValue(1);

        TranslateTransition tt = new TranslateTransition(Duration.millis(millis), node);
        tt.setFromY(offsetY);
        tt.setToY(0);

        ft.play();
        tt.play();
    }

    public static void attachHoverElevation(Node card) {
        if (card == null) return;
        card.setOnMouseEntered(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(150), card);
            st.setToX(1.015);
            st.setToY(1.015);
            st.play();
        });
        card.setOnMouseExited(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(150), card);
            st.setToX(1.0);
            st.setToY(1.0);
            st.play();
        });
    }
}
