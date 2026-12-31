package io.github.pa3udi.infernum;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.Controllers;

/** Menü ekranları için klavye ve gamepad girdisi. Her karede bir kez update() çağrılmalı. */
class MenuInput {

    private static final int   GAMEPAD_BUTTON_A    = 0;
    private static final int   GAMEPAD_BUTTON_B    = 1;
    private static final int   GAMEPAD_AXIS_LEFT_Y = 1;
    private static final float DEADZONE            = 0.5f;

    boolean up, down, confirm, back;

    private boolean heldA, heldB, heldUp, heldDown;

    MenuInput() {
        // Önceki ekranda basılı tutulan tuş bu ekranda yeni basılmış sayılmasın.
        update();
    }

    void update() {
        Controller c = Controllers.getControllers().size > 0 ? Controllers.getControllers().first() : null;
        float   stickY    = c != null ? c.getAxis(GAMEPAD_AXIS_LEFT_Y) : 0f;
        boolean stickUp   = stickY < -DEADZONE;
        boolean stickDown = stickY >  DEADZONE;
        boolean a = c != null && c.getButton(GAMEPAD_BUTTON_A);
        boolean b = c != null && c.getButton(GAMEPAD_BUTTON_B);

        up      = pressed(Input.Keys.UP)    || pressed(Input.Keys.W)     || stickUp && !heldUp;
        down    = pressed(Input.Keys.DOWN)  || pressed(Input.Keys.S)     || stickDown && !heldDown;
        confirm = pressed(Input.Keys.ENTER) || pressed(Input.Keys.SPACE) || a && !heldA;
        back    = pressed(Input.Keys.ESCAPE) || b && !heldB;

        heldA    = a;
        heldB    = b;
        heldUp   = stickUp;
        heldDown = stickDown;
    }

    private static boolean pressed(int key) {
        return Gdx.input.isKeyJustPressed(key);
    }
}
