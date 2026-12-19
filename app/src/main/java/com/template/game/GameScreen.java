package com.template.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.physics.box2d.Body;
import com.badlogic.gdx.physics.box2d.BodyDef;
import com.badlogic.gdx.physics.box2d.CircleShape;
import com.badlogic.gdx.physics.box2d.FixtureDef;
import com.badlogic.gdx.physics.box2d.PolygonShape;
import com.badlogic.gdx.physics.box2d.World;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

public class GameScreen implements Screen {
    private static final float WORLD_WIDTH = 9f;
    private static final float WORLD_HEIGHT = 16f;
    private static final float UI_WIDTH = 540f;
    private static final float UI_HEIGHT = 960f;
    private static final int MAX_BALLS = 24;

    private final OrthographicCamera worldCamera = new OrthographicCamera();
    private final Viewport worldViewport = new FitViewport(WORLD_WIDTH, WORLD_HEIGHT, worldCamera);
    private final OrthographicCamera uiCamera = new OrthographicCamera();
    private final Viewport uiViewport = new FitViewport(UI_WIDTH, UI_HEIGHT, uiCamera);

    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final GlyphLayout layout = new GlyphLayout();
    private final Vector3 touchPoint = new Vector3();

    private final World physicsWorld = new World(new Vector2(0f, -14f), true);
    private final Array<BallEntity> balls = new Array<>();
    private final Color[] palette = new Color[] {
        new Color(0.95f, 0.36f, 0.32f, 1f),
        new Color(0.26f, 0.72f, 0.96f, 1f),
        new Color(0.98f, 0.78f, 0.24f, 1f),
        new Color(0.35f, 0.85f, 0.56f, 1f),
        new Color(0.76f, 0.48f, 0.96f, 1f)
    };
    private int colorIndex = 0;

    private static final class BallEntity {
        final Body body;
        final float radius;
        final Color color;

        BallEntity(Body body, float radius, Color color) {
            this.body = body;
            this.radius = radius;
            this.color = color;
        }
    }

    public GameScreen() {
        createWalls();
        font.getData().setScale(1.8f);
        spawnBall(WORLD_WIDTH * 0.5f, WORLD_HEIGHT * 0.72f);
        spawnBall(WORLD_WIDTH * 0.35f, WORLD_HEIGHT * 0.82f);
    }

    private void createWalls() {
        createBox(WORLD_WIDTH * 0.5f, 0.5f, WORLD_WIDTH * 0.5f, 0.5f);
        createBox(0.25f, WORLD_HEIGHT * 0.5f, 0.25f, WORLD_HEIGHT * 0.5f);
        createBox(WORLD_WIDTH - 0.25f, WORLD_HEIGHT * 0.5f, 0.25f, WORLD_HEIGHT * 0.5f);
    }

    private void createBox(float cx, float cy, float halfW, float halfH) {
        BodyDef def = new BodyDef();
        def.type = BodyDef.BodyType.StaticBody;
        def.position.set(cx, cy);
        Body body = physicsWorld.createBody(def);
        PolygonShape shape = new PolygonShape();
        shape.setAsBox(halfW, halfH);
        body.createFixture(shape, 0f);
        shape.dispose();
    }

    private void spawnBall(float x, float y) {
        if (balls.size >= MAX_BALLS) {
            BallEntity oldest = balls.removeIndex(0);
            physicsWorld.destroyBody(oldest.body);
        }

        float clampedX = Math.max(1.1f, Math.min(WORLD_WIDTH - 1.1f, x));
        float clampedY = Math.max(1.6f, Math.min(WORLD_HEIGHT - 1.2f, y));
        float radius = 0.42f + (colorIndex % 3) * 0.08f;

        BodyDef def = new BodyDef();
        def.type = BodyDef.BodyType.DynamicBody;
        def.position.set(clampedX, clampedY);

        Body body = physicsWorld.createBody(def);
        body.setLinearVelocity((colorIndex % 2 == 0 ? 1.5f : -1.5f), 2.0f);

        CircleShape circle = new CircleShape();
        circle.setRadius(radius);

        FixtureDef fixture = new FixtureDef();
        fixture.shape = circle;
        fixture.density = 1.0f;
        fixture.friction = 0.35f;
        fixture.restitution = 0.78f;
        body.createFixture(fixture);
        circle.dispose();

        Color color = palette[colorIndex % palette.length];
        colorIndex++;
        balls.add(new BallEntity(body, radius, color));
    }

    @Override
    public void render(float delta) {
        float dt = Math.min(delta, 1f / 30f);

        if (Gdx.input.justTouched()) {
            touchPoint.set(Gdx.input.getX(), Gdx.input.getY(), 0f);
            worldViewport.unproject(touchPoint);
            spawnBall(touchPoint.x, touchPoint.y);
        }

        physicsWorld.step(dt, 6, 2);

        Gdx.gl.glClearColor(0.07f, 0.09f, 0.15f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        worldViewport.apply();
        shapes.setProjectionMatrix(worldCamera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);

        // Floor and side rails
        shapes.setColor(0.16f, 0.21f, 0.31f, 1f);
        shapes.rect(0f, 0f, WORLD_WIDTH, 1.0f);
        shapes.rect(0f, 0f, 0.5f, WORLD_HEIGHT);
        shapes.rect(WORLD_WIDTH - 0.5f, 0f, 0.5f, WORLD_HEIGHT);

        // Active physics bodies
        for (int i = 0; i < balls.size; i++) {
            BallEntity ball = balls.get(i);
            Vector2 pos = ball.body.getPosition();
            shapes.setColor(ball.color);
            shapes.circle(pos.x, pos.y, ball.radius, 28);
            shapes.setColor(1f, 1f, 1f, 0.22f);
            shapes.circle(pos.x - ball.radius * 0.28f, pos.y + ball.radius * 0.28f, ball.radius * 0.28f, 16);
        }
        shapes.end();

        uiViewport.apply();
        batch.setProjectionMatrix(uiCamera.combined);
        batch.begin();
        font.setColor(Color.WHITE);
        drawCenteredText("libGDX 1.14.2 + Box2D", UI_HEIGHT - 84f);
        font.setColor(0.72f, 0.80f, 0.94f, 1f);
        drawCenteredText("Tap anywhere to spawn (" + balls.size + ")", UI_HEIGHT - 132f);
        batch.end();
    }

    private void drawCenteredText(String text, float y) {
        layout.setText(font, text);
        font.draw(batch, text, (UI_WIDTH - layout.width) * 0.5f, y);
    }

    @Override
    public void resize(int width, int height) {
        worldViewport.update(width, height, true);
        uiViewport.update(width, height, true);
    }

    @Override
    public void show() {
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void hide() {
    }

    @Override
    public void dispose() {
        shapes.dispose();
        batch.dispose();
        font.dispose();
        physicsWorld.dispose();
    }
}
