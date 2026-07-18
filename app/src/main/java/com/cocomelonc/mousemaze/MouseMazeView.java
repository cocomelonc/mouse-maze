/*
 * Mouse Maze
 * Author: cocomelonc
 * Copyright (c) 2026 cocomelonc (Zhassulan Zhussupov)
 * SPDX-License-Identifier: MIT
 */
package com.cocomelonc.mousemaze;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Dependency-free renderer and input layer. The 1280x720 logical canvas scales
 * uniformly to phones, tablets, foldables, Chromebooks, and resizable windows.
 */
final class MouseMazeView extends View implements MazeWorld.Listener {
    private static final float WORLD_WIDTH = 1280f;
    private static final float WORLD_HEIGHT = 720f;
    private static final float BOARD_LEFT = 164f;
    private static final float BOARD_TOP = 102f;
    private static final float TILE = 68f;
    private static final float PAUSE_X = 1218f;
    private static final float PAUSE_Y = 53f;
    private static final float OVERLAY_LEFT = 310f;
    private static final float OVERLAY_TOP = 168f;
    private static final float OVERLAY_RIGHT = 970f;
    private static final float OVERLAY_BOTTOM = 552f;
    private static final float OVERLAY_PADDING = 72f;
    private static final String PREFS = "mouse_maze_progress";
    private static final String PREF_RESUME_LEVEL = "resume_level";
    private static final String PREF_LANGUAGE = "language";

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final android.graphics.Typeface regular;
    private final android.graphics.Typeface bold;
    private final SharedPreferences preferences;
    private final AudioEngine audio = new AudioEngine();
    private final MusicEngine music;
    private final MazeWorld world;
    private final List<Particle> particles = new ArrayList<>();
    private final Random random = new Random(0xC0C04D0L);

    private Context localizedContext;
    private String language;
    private LinearGradient outsideGradient;
    private LinearGradient levelGradient;
    private float viewScale = 1f;
    private float viewOffsetX;
    private float viewOffsetY;
    private long lastFrameNanos;
    private boolean hostResumed = true;
    private float hintTime;
    private int targetRow = -1;
    private int targetCol = -1;
    private MazeWorld.State lastVisualState = MazeWorld.State.TITLE;
    private float overlayProgress = 1f;

    MouseMazeView(Context context) {
        super(context);
        music = new MusicEngine(context);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setClickable(true);
        setKeepScreenOn(true);
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);

        preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        language = preferences.getString(PREF_LANGUAGE, "en");
        if (!"ru".equals(language)) {
            language = "en";
        }
        applyLanguage(language);
        android.graphics.Typeface font = context.getResources().getFont(R.font.nunito);
        regular = android.graphics.Typeface.create(font, android.graphics.Typeface.NORMAL);
        bold = android.graphics.Typeface.create(font, android.graphics.Typeface.BOLD);
        setContentDescription(text(R.string.accessibility_game));

        world = new MazeWorld(MazeLevel.createAll(), this);
        outsideGradient = new LinearGradient(
                0f, 0f, 0f, WORLD_HEIGHT,
                new int[]{0xFFF8EAE5, 0xFFE8E0E2, 0xFFDDD8E8},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP
        );
        rebuildLevelGradient();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        viewScale = Math.min(width / WORLD_WIDTH, height / WORLD_HEIGHT);
        viewOffsetX = (width - WORLD_WIDTH * viewScale) * 0.5f;
        viewOffsetY = (height - WORLD_HEIGHT * viewScale) * 0.5f;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long now = System.nanoTime();
        float dt = lastFrameNanos == 0L ? 0f : (now - lastFrameNanos) / 1_000_000_000f;
        lastFrameNanos = now;
        dt = Math.min(dt, 0.05f);
        if (hostResumed) {
            world.update(dt);
            updateParticles(dt);
            hintTime += dt;
        }

        MazeWorld.State visualState = world.getState();
        music.setPlaying(hostResumed && visualState == MazeWorld.State.PLAYING);
        if (visualState != lastVisualState) {
            lastVisualState = visualState;
            overlayProgress = isOverlayState(visualState) ? 0f : 1f;
        }
        if (isOverlayState(visualState) && hostResumed) {
            overlayProgress = Math.min(1f, overlayProgress + dt * 5.5f);
        }

        paint.setStyle(Paint.Style.FILL);
        paint.setShader(outsideGradient);
        canvas.drawRect(0f, 0f, getWidth(), getHeight(), paint);
        paint.setShader(null);

        canvas.save();
        canvas.translate(viewOffsetX, viewOffsetY);
        canvas.scale(viewScale, viewScale);
        float time = now / 1_000_000_000f;
        if (visualState == MazeWorld.State.TITLE) {
            drawTitle(canvas, time);
        } else {
            drawLevel(canvas, time);
        }
        canvas.restore();

        if (hostResumed) {
            postInvalidateOnAnimation();
        }
    }

    private static boolean isOverlayState(MazeWorld.State state) {
        return state == MazeWorld.State.PAUSED || state == MazeWorld.State.LEVEL_COMPLETE;
    }

    private void drawTitle(Canvas canvas, float time) {
        paint.setShader(outsideGradient);
        canvas.drawRect(0f, 0f, WORLD_WIDTH, WORLD_HEIGHT, paint);
        paint.setShader(null);

        drawSun(canvas, 156f, 128f);
        drawCloud(canvas, 1010f, 121f, 1.05f);
        drawCloud(canvas, 242f, 255f, 0.72f);
        drawHill(canvas, 0xFFD9CFC6, 520f, 64f, 0.013f);
        drawHill(canvas, 0xFFC8BDB5, 584f, 46f, 0.017f);
        drawTitleMaze(canvas, time);

        drawFittedText(canvas, text(R.string.game_title), 640f, 151f,
                70f, 780f, 0xFF62596D, true);
        drawFittedText(canvas, text(R.string.game_subtitle), 640f, 207f,
                25f, 720f, 0xFF817789, false);

        canvas.save();
        canvas.translate(307f, 434f + (float) Math.sin(time * 2f) * 3f);
        canvas.scale(1.75f, 1.75f);
        drawMouseAtOrigin(canvas, time, 1f);
        canvas.restore();

        float pulse = 0.98f + 0.025f * (float) Math.sin(time * 2.6f);
        canvas.save();
        canvas.scale(pulse, pulse, 692f, 337f);
        drawPill(canvas, 504f, 294f, 880f, 380f, 0xF7FFF9F1, 0x265F576A);
        drawFittedText(canvas, text(R.string.touch_to_begin), 692f, 347f,
                29f, 325f, 0xFF675E72, true);
        canvas.restore();

        drawFittedText(canvas, text(R.string.tap_to_walk), 700f, 423f,
                21f, 580f, 0xE8635D6D, false);
        drawFittedText(canvas, text(R.string.collect_cheese), 700f, 458f,
                21f, 580f, 0xE8635D6D, false);
        drawLanguageSwitch(canvas, 1167f, 56f);

        int resume = preferences.getInt(PREF_RESUME_LEVEL, 0);
        float first = 640f - (world.getLevelCount() - 1) * 11f;
        for (int i = 0; i < world.getLevelCount(); i++) {
            paint.setColor(i == resume ? 0xFFFFCE72 : 0x78FFFFFF);
            canvas.drawCircle(first + i * 22f, 674f, i == resume ? 6f : 4f, paint);
        }
    }

    private void drawLevel(Canvas canvas, float time) {
        paint.setShader(levelGradient);
        canvas.drawRect(0f, 0f, WORLD_WIDTH, WORLD_HEIGHT, paint);
        paint.setShader(null);
        drawCloud(canvas, 74f, 56f, 0.56f);
        drawCloud(canvas, 1085f, 650f, 0.48f);

        drawBoard(canvas, time);
        drawTarget(canvas, time);
        drawParticles(canvas);
        float mouseX = BOARD_LEFT + (world.getVisualCol() + 0.5f) * TILE;
        float mouseY = BOARD_TOP + (world.getVisualRow() + 0.5f) * TILE + 6f;
        canvas.save();
        canvas.translate(mouseX, mouseY);
        canvas.scale(0.72f, 0.72f);
        drawMouseAtOrigin(canvas, time, world.getFacing());
        canvas.restore();
        drawHud(canvas, time);

        if (hintTime < 5.5f && world.getState() == MazeWorld.State.PLAYING) {
            float alpha = hintTime < 4f ? 1f : Math.max(0f, (5.5f - hintTime) / 1.5f);
            drawHint(canvas, alpha);
        }

        if (world.getState() == MazeWorld.State.PAUSED) {
            drawOverlay(canvas, R.string.paused, R.string.touch_to_continue, time);
        } else if (world.getState() == MazeWorld.State.LEVEL_COMPLETE) {
            drawOverlay(canvas, R.string.level_complete, R.string.touch_to_continue, time);
        } else if (world.getState() == MazeWorld.State.JOURNEY_COMPLETE) {
            drawJourneyComplete(canvas, time);
        }
    }

    private void drawBoard(Canvas canvas, float time) {
        MazeLevel level = world.getLevel();
        rect.set(BOARD_LEFT - 12f, BOARD_TOP - 12f,
                BOARD_LEFT + MazeLevel.COLS * TILE + 12f,
                BOARD_TOP + MazeLevel.ROWS * TILE + 12f);
        paint.setColor(0x2A5B5260);
        canvas.drawRoundRect(rect.left + 5f, rect.top + 8f, rect.right + 5f,
                rect.bottom + 8f, 31f, 31f, paint);
        paint.setColor(0xBFF9F3E6);
        canvas.drawRoundRect(rect, 31f, 31f, paint);

        for (int row = 0; row < MazeLevel.ROWS; row++) {
            for (int col = 0; col < MazeLevel.COLS; col++) {
                float left = BOARD_LEFT + col * TILE;
                float top = BOARD_TOP + row * TILE;
                int floor = ((row + col) & 1) == 0 ? level.floorA : level.floorB;
                paint.setColor(floor);
                canvas.drawRoundRect(left + 1.5f, top + 1.5f,
                        left + TILE - 1.5f, top + TILE - 1.5f, 13f, 13f, paint);
                drawFloorDetails(canvas, left, top, row, col, level.seed);
            }
        }

        for (int row = 0; row < MazeLevel.ROWS; row++) {
            for (int col = 0; col < MazeLevel.COLS; col++) {
                float cx = BOARD_LEFT + (col + 0.5f) * TILE;
                float cy = BOARD_TOP + (row + 0.5f) * TILE;
                char tile = level.tileAt(row, col);
                if (tile == MazeLevel.WALL) {
                    drawWall(canvas, cx, cy, level.wallColor, level.wallTopColor);
                } else if (tile == MazeLevel.CRATE) {
                    drawCrate(canvas, cx, cy, level.accentColor);
                } else if (tile == MazeLevel.CHEESE && !world.isCheeseCollected(row, col)) {
                    drawCheese(canvas, cx, cy, level.cheeseColor,
                            time + row * 0.7f + col);
                } else if (tile == MazeLevel.HOLE) {
                    drawHole(canvas, cx, cy, world.allCheeseCollected(), time);
                }
            }
        }
    }

    private void drawFloorDetails(Canvas canvas, float left, float top,
                                  int row, int col, int seed) {
        int value = seed + row * 97 + col * 53;
        if (Math.floorMod(value, 4) == 0) {
            paint.setColor(0x2D8C7668);
            paint.setStrokeWidth(1.5f);
            paint.setStyle(Paint.Style.STROKE);
            float x = left + 13f + Math.floorMod(value, 31);
            float y = top + 43f;
            canvas.drawLine(x - 5f, y, x + 6f, y - 2f, paint);
            paint.setStyle(Paint.Style.FILL);
        }
        if (Math.floorMod(value, 11) == 0) {
            paint.setColor(0x7AFFF7E5);
            canvas.drawCircle(left + 18f, top + 18f, 2.4f, paint);
        }
    }

    private void drawWall(Canvas canvas, float cx, float cy, int wallColor, int topColor) {
        paint.setColor(0x31594A4F);
        canvas.drawRoundRect(cx - 31f, cy - 27f, cx + 32f, cy + 34f,
                11f, 11f, paint);
        paint.setColor(wallColor);
        canvas.drawRoundRect(cx - 31f, cy - 31f, cx + 31f, cy + 29f,
                11f, 11f, paint);
        paint.setColor(topColor);
        canvas.drawRoundRect(cx - 27f, cy - 27f, cx + 27f, cy - 10f,
                8f, 8f, paint);
        paint.setColor(0x28FFFFFF);
        canvas.drawRoundRect(cx - 24f, cy - 24f, cx + 6f, cy - 19f,
                3f, 3f, paint);
        paint.setColor(0x2453454B);
        canvas.drawRoundRect(cx - 17f, cy + 3f, cx + 23f, cy + 7f,
                2f, 2f, paint);
    }

    private void drawCrate(Canvas canvas, float cx, float cy, int accent) {
        paint.setColor(0x3456494A);
        canvas.drawRoundRect(cx - 26f, cy - 22f, cx + 30f, cy + 31f,
                9f, 9f, paint);
        paint.setColor(darken(accent, 0.84f));
        canvas.drawRoundRect(cx - 28f, cy - 28f, cx + 28f, cy + 27f,
                9f, 9f, paint);
        paint.setColor(lighten(accent, 0.12f));
        canvas.drawRoundRect(cx - 22f, cy - 22f, cx + 22f, cy + 21f,
                6f, 6f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(0x71836A64);
        canvas.drawLine(cx - 17f, cy - 17f, cx + 17f, cy + 16f, paint);
        canvas.drawLine(cx + 17f, cy - 17f, cx - 17f, cy + 16f, paint);
        paint.setStrokeCap(Paint.Cap.BUTT);
        paint.setStyle(Paint.Style.FILL);
    }

    private void drawCheese(Canvas canvas, float cx, float cy, int color, float time) {
        float bob = (float) Math.sin(time * 2.5f) * 2.8f;
        float pulse = 1f + (float) Math.sin(time * 2f) * 0.025f;
        canvas.save();
        canvas.translate(cx, cy + bob);
        canvas.scale(pulse, pulse);
        paint.setColor(0x255A4C47);
        canvas.drawOval(-27f, 18f, 28f, 29f, paint);
        path.reset();
        path.moveTo(-25f, 18f);
        path.lineTo(-25f, -14f);
        path.quadTo(4f, -24f, 27f, -7f);
        path.lineTo(27f, 18f);
        path.close();
        paint.setColor(color);
        canvas.drawPath(path, paint);
        paint.setColor(darken(color, 0.89f));
        path.reset();
        path.moveTo(-25f, -14f);
        path.quadTo(4f, -24f, 27f, -7f);
        path.lineTo(20f, -1f);
        path.quadTo(1f, -12f, -25f, -5f);
        path.close();
        canvas.drawPath(path, paint);
        paint.setColor(0x5F9A713E);
        canvas.drawCircle(-9f, 5f, 5f, paint);
        canvas.drawCircle(12f, 10f, 4f, paint);
        canvas.drawCircle(7f, -9f, 3.5f, paint);
        paint.setColor(0x78FFFFFF);
        canvas.drawCircle(-13f, -9f, 3f, paint);
        canvas.restore();
    }

    private void drawHole(Canvas canvas, float cx, float cy, boolean ready, float time) {
        if (ready) {
            paint.setColor(0x38FFE59A);
            canvas.drawCircle(cx, cy + 2f,
                    34f + (float) Math.sin(time * 2.2f) * 3f, paint);
        }
        paint.setColor(ready ? 0xFF88747F : 0xFFAAA0A1);
        canvas.drawOval(cx - 29f, cy - 23f, cx + 29f, cy + 27f, paint);
        paint.setColor(ready ? 0xFF4F4653 : 0xFF766F74);
        canvas.drawOval(cx - 22f, cy - 16f, cx + 22f, cy + 24f, paint);
        paint.setColor(0x24FFFFFF);
        canvas.drawOval(cx - 13f, cy - 10f, cx + 5f, cy - 4f, paint);
        if (ready) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3f);
            paint.setColor(0xCBFFE39A);
            canvas.drawArc(cx - 12f, cy - 3f, cx + 12f, cy + 17f,
                    205f, 130f, false, paint);
            paint.setStyle(Paint.Style.FILL);
        }
    }

    private void drawMouseAtOrigin(Canvas canvas, float time, float facing) {
        canvas.save();
        canvas.scale(facing < 0f ? -1f : 1f, 1f);
        float bounce = (float) Math.sin(time * 7f) * (world.getPathLength() > 0 ? 2.2f : 0.8f);
        canvas.translate(0f, bounce);

        paint.setColor(0x27625262);
        canvas.drawOval(-53f, 28f, 53f, 42f, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(0xFF9D8792);
        path.reset();
        path.moveTo(-35f, 14f);
        path.cubicTo(-55f, 4f, -66f, 21f, -75f, 10f);
        path.cubicTo(-83f, 1f, -73f, -8f, -64f, -3f);
        canvas.drawPath(path, paint);
        paint.setStrokeCap(Paint.Cap.BUTT);
        paint.setStyle(Paint.Style.FILL);

        paint.setColor(0xFF8E828F);
        canvas.drawCircle(2f, -20f, 18f, paint);
        canvas.drawCircle(25f, -17f, 16f, paint);
        paint.setColor(0xFFE7AFB6);
        canvas.drawCircle(2f, -20f, 10f, paint);
        canvas.drawCircle(25f, -17f, 9f, paint);

        paint.setColor(0xFFA79BA8);
        canvas.drawOval(-39f, -11f, 35f, 35f, paint);
        paint.setColor(0xFFB8ADB8);
        canvas.drawOval(4f, -10f, 50f, 31f, paint);
        paint.setColor(0xFF665E69);
        canvas.drawCircle(34f, 1f, 4.5f, paint);
        paint.setColor(0xFFFFFFFF);
        canvas.drawCircle(35.2f, -0.2f, 1.4f, paint);
        paint.setColor(0xFF514952);
        canvas.drawCircle(50f, 13f, 5.8f, paint);
        paint.setColor(0x78EFA3AC);
        canvas.drawCircle(37f, 17f, 5f, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.8f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(0x8A665E69);
        canvas.drawLine(42f, 12f, 66f, 5f, paint);
        canvas.drawLine(43f, 15f, 68f, 15f, paint);
        canvas.drawLine(42f, 18f, 64f, 25f, paint);
        paint.setStrokeCap(Paint.Cap.BUTT);
        paint.setStyle(Paint.Style.FILL);

        paint.setColor(0xFF8D7D8A);
        canvas.drawOval(-22f, 27f, -4f, 38f, paint);
        canvas.drawOval(17f, 27f, 35f, 38f, paint);
        canvas.restore();
    }

    private void drawTarget(Canvas canvas, float time) {
        if (targetRow < 0 || world.getState() != MazeWorld.State.PLAYING) {
            return;
        }
        float cx = BOARD_LEFT + (targetCol + 0.5f) * TILE;
        float cy = BOARD_TOP + (targetRow + 0.5f) * TILE;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3f);
        paint.setColor(0xA8FFF9E6);
        float radius = 17f + (float) Math.sin(time * 4f) * 3f;
        canvas.drawCircle(cx, cy, radius, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void drawHud(Canvas canvas, float time) {
        MazeLevel level = world.getLevel();
        drawPill(canvas, 178f, 18f, 1104f, 86f, 0xDFFFFFF5, 0x20594F5E);
        drawFittedText(canvas, (world.getLevelIndex() + 1) + " / " + world.getLevelCount()
                        + "  ·  " + text(level.nameRes),
                640f, 60f, 27f, 430f, 0xFF625A67, true);

        canvas.save();
        canvas.translate(224f, 51f);
        canvas.scale(0.62f, 0.62f);
        drawCheese(canvas, 0f, 0f, level.cheeseColor, time);
        canvas.restore();
        drawFittedText(canvas, text(R.string.cheese_label) + "  "
                        + world.getCollectedCount() + "/" + level.cheeseCount,
                320f, 61f, 20f, 160f, 0xFF625A67, true);
        canvas.save();
        canvas.translate(936f, 51f);
        canvas.scale(0.62f, 0.62f);
        drawHole(canvas, 0f, 0f, world.allCheeseCollected(), time);
        canvas.restore();
        drawFittedText(canvas, text(R.string.hole_label) + "  "
                        + (world.allCheeseCollected() ? "✓" : "…"),
                1023f, 61f, 20f, 145f, 0xFF625A67, true);

        paint.setColor(0xEFFFFFF5);
        canvas.drawCircle(PAUSE_X, PAUSE_Y, 34f, paint);
        paint.setColor(0xFF716877);
        canvas.drawRoundRect(PAUSE_X - 9f, PAUSE_Y - 12f,
                PAUSE_X - 3f, PAUSE_Y + 12f, 3f, 3f, paint);
        canvas.drawRoundRect(PAUSE_X + 3f, PAUSE_Y - 12f,
                PAUSE_X + 9f, PAUSE_Y + 12f, 3f, 3f, paint);
    }

    private void drawHint(Canvas canvas, float alpha) {
        int a = Math.round(alpha * 220f);
        drawPill(canvas, 338f, 660f, 942f, 708f,
                Color.argb(a, 255, 251, 241), Color.argb(Math.round(alpha * 24f), 80, 70, 90));
        drawFittedText(canvas, text(R.string.tap_to_walk), 640f, 691f,
                19f, 555f, Color.argb(Math.round(alpha * 255f), 101, 91, 107), false);
    }

    private void drawOverlay(Canvas canvas, int titleRes, int subtitleRes, float time) {
        float eased = overlayProgress * overlayProgress * (3f - 2f * overlayProgress);
        paint.setColor(Color.argb(Math.round(120f * eased), 99, 91, 107));
        canvas.drawRect(0f, 0f, WORLD_WIDTH, WORLD_HEIGHT, paint);

        float cardScale = 0.95f + 0.05f * eased;
        int layer = canvas.saveLayerAlpha(
                OVERLAY_LEFT - 12f, OVERLAY_TOP - 12f,
                OVERLAY_RIGHT + 16f, OVERLAY_BOTTOM + 20f,
                Math.round(255f * eased)
        );
        canvas.scale(cardScale, cardScale, 640f, 360f);
        paint.setColor(0x255B5260);
        canvas.drawRoundRect(OVERLAY_LEFT + 4f, OVERLAY_TOP + 7f,
                OVERLAY_RIGHT + 4f, OVERLAY_BOTTOM + 7f, 46f, 46f, paint);
        paint.setColor(0xF8FFF9EE);
        canvas.drawRoundRect(OVERLAY_LEFT, OVERLAY_TOP,
                OVERLAY_RIGHT, OVERLAY_BOTTOM, 46f, 46f, paint);

        float contentWidth = OVERLAY_RIGHT - OVERLAY_LEFT - OVERLAY_PADDING * 2f;
        float iconPulse = 1f + 0.03f * (float) Math.sin(time * 2.2f);
        canvas.save();
        canvas.translate(640f, 251f);
        canvas.scale(iconPulse, iconPulse);
        drawCheese(canvas, 0f, 0f, world.getLevel().cheeseColor, time);
        canvas.restore();
        drawFittedText(canvas, text(titleRes), 640f, 355f,
                39f, contentWidth, 0xFF625A69, true);
        drawFittedText(canvas, text(subtitleRes), 640f, 420f,
                22f, contentWidth, 0xFF817685, false);
        if (world.getState() == MazeWorld.State.PAUSED) {
            drawLanguageSwitch(canvas, 640f, 492f);
        }
        canvas.restoreToCount(layer);
    }

    private void drawJourneyComplete(Canvas canvas, float time) {
        paint.setColor(0x84635B6B);
        canvas.drawRect(0f, 0f, WORLD_WIDTH, WORLD_HEIGHT, paint);
        rect.set(278f, 123f, 1002f, 596f);
        paint.setColor(0xFAFFF9ED);
        canvas.drawRoundRect(rect, 48f, 48f, paint);
        canvas.save();
        canvas.translate(640f, 259f);
        canvas.scale(1.3f, 1.3f);
        drawMouseAtOrigin(canvas, time, 1f);
        canvas.restore();
        drawFittedText(canvas, text(R.string.journey_complete), 640f, 392f,
                42f, 620f, 0xFF605868, true);
        drawFittedText(canvas, text(R.string.journey_complete_subtitle), 640f, 444f,
                22f, 590f, 0xFF817686, false);
        drawPill(canvas, 454f, 480f, 826f, 548f, 0xFFFFE7A8, 0x245B5360);
        drawFittedText(canvas, text(R.string.play_again), 640f, 523f,
                23f, 325f, 0xFF665D6B, true);
    }

    private void drawLanguageSwitch(Canvas canvas, float cx, float cy) {
        drawPill(canvas, cx - 58f, cy - 27f, cx + 58f, cy + 27f,
                0xEFFFFFF4, 0x20584F60);
        paint.setColor(0xFF716877);
        paint.setStrokeWidth(2f);
        float selectedX = "en".equals(language) ? cx - 28f : cx + 28f;
        paint.setColor(0xFFFFD980);
        canvas.drawCircle(selectedX, cy, 21f, paint);
        drawFittedText(canvas, "EN", cx - 28f, cy + 7f, 17f, 36f, 0xFF615969, true);
        drawFittedText(canvas, "RU", cx + 28f, cy + 7f, 17f, 36f, 0xFF615969, true);
    }

    private void drawTitleMaze(Canvas canvas, float time) {
        paint.setColor(0xFFB9AA9F);
        canvas.drawRect(0f, 611f, WORLD_WIDTH, WORLD_HEIGHT, paint);
        int[] gaps = {2, 5, 8, 12, 15};
        for (int i = 0; i < 18; i++) {
            boolean gap = false;
            for (int candidate : gaps) {
                gap |= i == candidate;
            }
            if (!gap) {
                drawWall(canvas, 25f + i * 75f, 664f,
                        0xFFA9938A, 0xFFC4AEA4);
            }
        }
        drawCheese(canvas, 212f, 665f, 0xFFFFCF67, time);
        drawCheese(canvas, 662f, 665f, 0xFFFFCF67, time + 1f);
        drawHole(canvas, 1112f, 665f, true, time);
    }

    private void drawSun(Canvas canvas, float cx, float cy) {
        paint.setColor(0x65FFF0A8);
        canvas.drawCircle(cx, cy, 78f, paint);
        paint.setColor(0xFFFFD985);
        canvas.drawCircle(cx, cy, 48f, paint);
    }

    private void drawCloud(Canvas canvas, float cx, float cy, float scale) {
        canvas.save();
        canvas.translate(cx, cy);
        canvas.scale(scale, scale);
        paint.setColor(0x8AFFFDF4);
        canvas.drawCircle(-34f, 8f, 25f, paint);
        canvas.drawCircle(0f, -4f, 34f, paint);
        canvas.drawCircle(35f, 9f, 24f, paint);
        canvas.drawRoundRect(-58f, 6f, 58f, 34f, 17f, 17f, paint);
        canvas.restore();
    }

    private void drawHill(Canvas canvas, int color, float top, float amplitude, float frequency) {
        path.reset();
        path.moveTo(0f, WORLD_HEIGHT);
        path.lineTo(0f, top);
        for (int x = 0; x <= 1280; x += 32) {
            path.lineTo(x, top + (float) Math.sin(x * frequency) * amplitude);
        }
        path.lineTo(WORLD_WIDTH, WORLD_HEIGHT);
        path.close();
        paint.setColor(color);
        canvas.drawPath(path, paint);
    }

    private void drawPill(Canvas canvas, float left, float top, float right, float bottom,
                          int fillColor, int shadowColor) {
        float radius = (bottom - top) * 0.5f;
        paint.setColor(shadowColor);
        canvas.drawRoundRect(left + 3f, top + 5f, right + 3f, bottom + 5f,
                radius, radius, paint);
        paint.setColor(fillColor);
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, paint);
    }

    private void drawFittedText(Canvas canvas, String value, float centerX, float baseline,
                                float preferredSize, float maxWidth, int color, boolean useBold) {
        paint.setTypeface(useBold ? bold : regular);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(preferredSize);
        float width = paint.measureText(value);
        if (width > maxWidth && width > 0f) {
            paint.setTextSize(preferredSize * maxWidth / width);
        }
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawText(value, centerX, baseline, paint);
    }

    private void spawnParticles(float col, float row, int color, int count) {
        float x = BOARD_LEFT + (col + 0.5f) * TILE;
        float y = BOARD_TOP + (row + 0.5f) * TILE;
        for (int i = 0; i < count; i++) {
            float angle = random.nextFloat() * (float) Math.PI * 2f;
            float speed = 45f + random.nextFloat() * 80f;
            particles.add(new Particle(
                    x, y,
                    (float) Math.cos(angle) * speed,
                    (float) Math.sin(angle) * speed - 25f,
                    0.7f + random.nextFloat() * 0.55f,
                    3f + random.nextFloat() * 4f,
                    color
            ));
        }
    }

    private void updateParticles(float dt) {
        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle particle = particles.get(i);
            particle.life -= dt;
            if (particle.life <= 0f) {
                particles.remove(i);
                continue;
            }
            particle.x += particle.velocityX * dt;
            particle.y += particle.velocityY * dt;
            particle.velocityY += 34f * dt;
        }
    }

    private void drawParticles(Canvas canvas) {
        for (Particle particle : particles) {
            float alpha = Math.min(1f, particle.life * 2f);
            paint.setColor(Color.argb(Math.round(alpha * 255f),
                    Color.red(particle.color), Color.green(particle.color), Color.blue(particle.color)));
            canvas.drawCircle(particle.x, particle.y, particle.radius * alpha, paint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() != MotionEvent.ACTION_UP || viewScale <= 0f) {
            return true;
        }
        float x = (event.getX() - viewOffsetX) / viewScale;
        float y = (event.getY() - viewOffsetY) / viewScale;
        performClick();
        MazeWorld.State state = world.getState();

        if (state == MazeWorld.State.TITLE) {
            if (isLanguageHit(x, y, 1167f, 56f)) {
                toggleLanguage();
            } else {
                world.startJourney(preferences.getInt(PREF_RESUME_LEVEL, 0));
                hintTime = 0f;
                targetRow = -1;
                rebuildLevelGradient();
                performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
            }
        } else if (state == MazeWorld.State.PLAYING) {
            if (distance(x, y, PAUSE_X, PAUSE_Y) <= 43f) {
                world.pause();
            } else {
                int col = (int) ((x - BOARD_LEFT) / TILE);
                int row = (int) ((y - BOARD_TOP) / TILE);
                if (x >= BOARD_LEFT && y >= BOARD_TOP
                        && col >= 0 && col < MazeLevel.COLS
                        && row >= 0 && row < MazeLevel.ROWS
                        && world.tapCell(row, col)) {
                    targetRow = row;
                    targetCol = col;
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                }
            }
        } else if (state == MazeWorld.State.PAUSED) {
            if (isLanguageHit(x, y, 640f, 492f)) {
                toggleLanguage();
            } else {
                world.resume();
            }
        } else if (state == MazeWorld.State.LEVEL_COMPLETE) {
            world.continueAfterLevel();
            targetRow = -1;
            hintTime = 0f;
            rebuildLevelGradient();
        } else if (state == MazeWorld.State.JOURNEY_COMPLETE) {
            preferences.edit().putInt(PREF_RESUME_LEVEL, 0).apply();
            world.restartJourney();
            targetRow = -1;
            hintTime = 0f;
            rebuildLevelGradient();
        }
        invalidate();
        return true;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private boolean isLanguageHit(float x, float y, float centerX, float centerY) {
        return Math.abs(x - centerX) <= 70f && Math.abs(y - centerY) <= 42f;
    }

    private static float distance(float x1, float y1, float x2, float y2) {
        return (float) Math.hypot(x1 - x2, y1 - y2);
    }

    private void toggleLanguage() {
        language = "en".equals(language) ? "ru" : "en";
        preferences.edit().putString(PREF_LANGUAGE, language).apply();
        applyLanguage(language);
        setContentDescription(text(R.string.accessibility_game));
        sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);
        invalidate();
    }

    private void applyLanguage(String languageCode) {
        Configuration configuration = new Configuration(getResources().getConfiguration());
        configuration.setLocale(Locale.forLanguageTag(languageCode));
        localizedContext = getContext().createConfigurationContext(configuration);
    }

    private String text(int resource) {
        return localizedContext.getString(resource);
    }

    private void rebuildLevelGradient() {
        MazeLevel level = world.getLevel();
        levelGradient = new LinearGradient(0f, 0f, 0f, WORLD_HEIGHT,
                new int[]{level.backgroundTop, level.backgroundBottom}, null, Shader.TileMode.CLAMP);
    }

    @Override
    public void onCheeseCollected(float col, float row) {
        audio.playCheese(world.getCollectedCount());
        spawnParticles(col, row, world.getLevel().cheeseColor, 16);
        announceForAccessibility(text(R.string.accessibility_cheese_found));
    }

    @Override
    public void onLevelComplete(int completedLevel) {
        int resume = Math.min(completedLevel + 1, world.getLevelCount() - 1);
        preferences.edit().putInt(PREF_RESUME_LEVEL, resume).apply();
        audio.playLevelComplete();
        targetRow = -1;
        announceForAccessibility(text(R.string.accessibility_level_complete));
    }

    @Override
    public void onJourneyComplete() {
        audio.playJourneyComplete();
    }

    boolean handleBack() {
        MazeWorld.State state = world.getState();
        if (state == MazeWorld.State.PLAYING) {
            world.pause();
            invalidate();
            return true;
        }
        if (state == MazeWorld.State.PAUSED
                || state == MazeWorld.State.LEVEL_COMPLETE
                || state == MazeWorld.State.JOURNEY_COMPLETE) {
            world.showTitle();
            targetRow = -1;
            invalidate();
            return true;
        }
        return false;
    }

    void onHostPause() {
        hostResumed = false;
        music.setPlaying(false);
        lastFrameNanos = 0L;
        world.pause();
    }

    void onHostResume() {
        hostResumed = true;
        lastFrameNanos = 0L;
        invalidate();
    }

    void close() {
        hostResumed = false;
        music.close();
        audio.close();
    }

    private static int lighten(int color, float amount) {
        int red = Math.min(255, Math.round(Color.red(color) + (255 - Color.red(color)) * amount));
        int green = Math.min(255, Math.round(Color.green(color) + (255 - Color.green(color)) * amount));
        int blue = Math.min(255, Math.round(Color.blue(color) + (255 - Color.blue(color)) * amount));
        return Color.rgb(red, green, blue);
    }

    private static int darken(int color, float factor) {
        return Color.rgb(Math.round(Color.red(color) * factor),
                Math.round(Color.green(color) * factor),
                Math.round(Color.blue(color) * factor));
    }

    private static final class Particle {
        float x;
        float y;
        final float velocityX;
        float velocityY;
        float life;
        final float radius;
        final int color;

        Particle(float x, float y, float velocityX, float velocityY,
                 float life, float radius, int color) {
            this.x = x;
            this.y = y;
            this.velocityX = velocityX;
            this.velocityY = velocityY;
            this.life = life;
            this.radius = radius;
            this.color = color;
        }
    }
}
