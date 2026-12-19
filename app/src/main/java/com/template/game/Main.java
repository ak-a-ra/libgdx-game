package com.template.game;

import com.badlogic.gdx.Game;

public class Main extends Game {
    @Override
    public void create() {
        setScreen(new GameScreen());
    }

    @Override
    public void dispose() {
        if (screen != null) {
            screen.dispose();
        }
        super.dispose();
    }
}
