package com.example.fruitninjaclone;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.TimeUtils;

import java.util.Random;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class FruitNinjaClone extends ApplicationAdapter implements InputProcessor {

    // ==================== ENUMS ====================

    enum GameState { MENU, PLAYING, PAUSED, GAME_OVER }

    enum Difficulty {
        EASY(5, 1.4f, 0.010f, 0.98f, 0.85f, 0.80f, "Kolay"),
        MEDIUM(4, 1.1f, 0.015f, 0.98f, 0.88f, 0.78f, "Orta"),
        HARD(3, 0.8f, 0.025f, 0.99f, 0.92f, 0.74f, "Zor");

        final int startLives;
        final float startGenSpeed;
        final float speedMultiplier;
        final float lifeThreshold;   // random > bu değer → life spawn
        final float extraThreshold;  // random > bu değer → extra spawn
        final float enemyThreshold;  // random > bu değer → enemy spawn
        final String displayName;

        Difficulty(int startLives, float startGenSpeed, float speedMult,
                   float lifeThresh, float extraThresh, float enemyThresh, String name) {
            this.startLives = startLives;
            this.startGenSpeed = startGenSpeed;
            this.speedMultiplier = speedMult;
            this.lifeThreshold = lifeThresh;
            this.extraThreshold = extraThresh;
            this.enemyThreshold = enemyThresh;
            this.displayName = name;
        }
    }

    // ==================== FIELDS ====================

    private SpriteBatch batch;
    private ShapeRenderer shapeRenderer;

    // Texture'lar
    Texture background, banana, coconut, coin, heart, trap, knife;

    // Fontlar
    BitmapFont font, titleFont, smallFont;
    FreeTypeFontGenerator fontGenerator;
    GlyphLayout glyphLayout;

    // Oyun durumu
    GameState gameState = GameState.MENU;
    Difficulty difficulty = Difficulty.MEDIUM;

    Random random = new Random();
    Array<Fruit> fruitArray = new Array<Fruit>();
    int lives;
    int score;
    int highScore;
    boolean newHighScore;

    float genCounter;
    float genSpeed;

    private double currentTime;
    private double gameOverTime = -1.0;

    // Skor kayıt
    Preferences prefs;

    // Bıçak izi
    Array<Vector2> trailPoints = new Array<Vector2>();
    private static final int MAX_TRAIL_POINTS = 20;
    boolean isTouching = false;

    // Pause butonu boyutu
    float pauseBtnSize;

    // UI buton sınırları [x, y, genişlik, yükseklik]
    float[][] menuBtnBounds = new float[3][4];
    float[] resumeBtnBounds = new float[4];
    float[] menuReturnBtnBounds = new float[4];

    // Ekran boyutları
    float W, H;

    // ==================== LIFECYCLE ====================

    @Override
    public void create() {
        batch = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();

        background = new Texture("island_background.png");
        banana = new Texture("banana.png");
        coconut = new Texture("coconut.png");
        coin = new Texture("coin.png");
        heart = new Texture("heart.png");
        trap = new Texture("trap.png");
        knife = new Texture("knife.png");

        W = Gdx.graphics.getWidth();
        H = Gdx.graphics.getHeight();

        Fruit.radius = Math.max(H, W) / 20f;

        Gdx.input.setInputProcessor(this);

        // --- Font Kurulumu ---
        fontGenerator = new FreeTypeFontGenerator(Gdx.files.internal("robotobold.ttf"));
        String chars = FreeTypeFontGenerator.DEFAULT_CHARS + "ÇçĞğİıÖöŞşÜü";

        // Ana font (skor, buton yazıları)
        FreeTypeFontGenerator.FreeTypeFontParameter params = new FreeTypeFontGenerator.FreeTypeFontParameter();
        params.color = Color.WHITE;
        params.size = 60;
        params.borderWidth = 2.5f;
        params.borderColor = new Color(0.15f, 0.08f, 0f, 1f);
        params.characters = chars;
        font = fontGenerator.generateFont(params);

        // Başlık fontu (büyük)
        FreeTypeFontGenerator.FreeTypeFontParameter titleParams = new FreeTypeFontGenerator.FreeTypeFontParameter();
        titleParams.color = new Color(1f, 0.85f, 0.1f, 1f); // Altın sarısı
        titleParams.size = Math.max(60, (int) (W * 0.09f));
        titleParams.borderWidth = 4f;
        titleParams.borderColor = new Color(0.4f, 0.15f, 0f, 1f);
        titleParams.characters = chars;
        titleFont = fontGenerator.generateFont(titleParams);

        // Küçük font (high score, alt yazılar)
        FreeTypeFontGenerator.FreeTypeFontParameter smallParams = new FreeTypeFontGenerator.FreeTypeFontParameter();
        smallParams.color = new Color(0.9f, 0.9f, 0.85f, 1f);
        smallParams.size = 36;
        smallParams.borderWidth = 1.5f;
        smallParams.borderColor = new Color(0.15f, 0.08f, 0f, 1f);
        smallParams.characters = chars;
        smallFont = fontGenerator.generateFont(smallParams);

        glyphLayout = new GlyphLayout();

        // Preferences (skor kaydı)
        prefs = Gdx.app.getPreferences("FruitNinjaClone");

        currentTime = TimeUtils.millis() / 1000.0;
        pauseBtnSize = 60f;
    }

    @Override
    public void render() {
        W = Gdx.graphics.getWidth();
        H = Gdx.graphics.getHeight();

        Gdx.gl.glClearColor(0, 0, 0, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // ShapeRenderer ve SpriteBatch aynı projeksiyon matrisini kullansın
        shapeRenderer.setProjectionMatrix(batch.getProjectionMatrix());

        double newTime = TimeUtils.millis() / 1000.0;
        double frameTime = Math.min(newTime - currentTime, 0.3);
        float deltaTime = (float) frameTime;
        currentTime = newTime;

        switch (gameState) {
            case MENU:
                renderMenu();
                break;
            case PLAYING:
                renderPlaying(deltaTime);
                break;
            case PAUSED:
                renderPaused();
                break;
            case GAME_OVER:
                renderGameOver();
                break;
        }
    }

    // ==================== RENDER DURUMLARI ====================

    /** Menü ekranı: zorluk seçimi + high score gösterimi */
    private void renderMenu() {
        // Arka plan
        batch.begin();
        batch.draw(background, 0, 0, W, H);
        batch.end();

        // Karanlık overlay + buton arkaplanları
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        shapeRenderer.setColor(0, 0, 0, 0.5f);
        shapeRenderer.rect(0, 0, W, H);

        float btnW = W * 0.5f;
        float btnH = H * 0.08f;
        float btnX = (W - btnW) / 2f;
        float gap = btnH * 1.8f;
        float startY = H * 0.45f;

        Color[] colors = {
            new Color(0.18f, 0.72f, 0.28f, 0.9f),  // Yeşil — Kolay
            new Color(0.95f, 0.65f, 0.1f, 0.9f),    // Turuncu — Orta
            new Color(0.88f, 0.18f, 0.18f, 0.9f)    // Kırmızı — Zor
        };

        for (int i = 0; i < 3; i++) {
            float btnY = startY - i * gap;
            shapeRenderer.setColor(colors[i]);
            shapeRenderer.rect(btnX, btnY, btnW, btnH);
            menuBtnBounds[i] = new float[]{btnX, btnY, btnW, btnH};
        }

        shapeRenderer.end();

        // Başlık ve buton yazıları
        batch.begin();
        drawCentered(titleFont, "Fruit Ninja", H * 0.80f);

        Difficulty[] diffs = Difficulty.values();
        for (int i = 0; i < 3; i++) {
            float btnY = startY - i * gap;
            Difficulty d = diffs[i];
            int hs = prefs.getInteger("highscore_" + d.name(), 0);

            drawCentered(font, d.displayName, btnY + btnH / 2f + 20f);
            drawCentered(smallFont, "En Y\u00fcksek: " + hs, btnY - 15f);
        }
        batch.end();
    }

    /** Oyun ekranı: meyve spawn, fizik, çizim, skor */
    private void renderPlaying(float deltaTime) {
        // --- Oyun Mantığı ---
        genSpeed -= deltaTime * difficulty.speedMultiplier;
        if (genCounter <= 0f) {
            genCounter = genSpeed;
            addItem();
        } else {
            genCounter -= deltaTime;
        }

        // --- Çizim ---
        batch.begin();
        batch.draw(background, 0, 0, W, H);

        // Meyveleri güncelle ve çiz
        for (Fruit fruit : fruitArray) {
            fruit.update(deltaTime);
            drawFruit(fruit);
        }

        // Can barı
        for (int i = 0; i < lives; i++) {
            batch.draw(heart, i * 60f + 20f, H - 90f, 70f, 70f);
        }

        // Skor
        font.draw(batch, "Score: " + score, 40, 60);

        // Bıçağı son dokunma noktasına çiz
        if (isTouching && trailPoints.size > 0) {
            drawKnife();
        }

        batch.end();

        // Pause butonu ve bıçak izi (ShapeRenderer ile)
        drawPauseButton();
        drawKnifeTrail();

        // --- Ekran dışı meyve kontrolü ---
        boolean holdlives = false;
        Array<Fruit> toRemove = new Array<>();
        for (Fruit fruit : fruitArray) {
            if (fruit.outofScreen()) {
                toRemove.add(fruit);
                if (fruit.living && fruit.type == Fruit.Type.regular) {
                    lives--;
                    holdlives = true;
                    break;
                }
            }
        }
        if (holdlives) {
            for (Fruit f : fruitArray) {
                f.living = false;
            }
        }
        for (Fruit f : toRemove) {
            fruitArray.removeValue(f, true);
        }

        // --- Oyun bitti kontrolü ---
        if (lives <= 0) {
            gameState = GameState.GAME_OVER;
            gameOverTime = currentTime;

            // High score kontrolü ve kayıt
            highScore = prefs.getInteger("highscore_" + difficulty.name(), 0);
            if (score > highScore) {
                highScore = score;
                newHighScore = true;
                prefs.putInteger("highscore_" + difficulty.name(), score);
                prefs.flush();
            } else {
                newHighScore = false;
            }

            trailPoints.clear();
            isTouching = false;
        }
    }

    /** Durdurma ekranı: oyun görüntüsü + overlay + butonlar */
    private void renderPaused() {
        // Mevcut oyun görüntüsünü çiz (hareketsiz)
        batch.begin();
        batch.draw(background, 0, 0, W, H);

        for (Fruit fruit : fruitArray) {
            drawFruit(fruit);
        }

        for (int i = 0; i < lives; i++) {
            batch.draw(heart, i * 60f + 20f, H - 90f, 70f, 70f);
        }

        font.draw(batch, "Score: " + score, 40, 60);
        batch.end();

        // Karanlık overlay + butonlar
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        shapeRenderer.setColor(0, 0, 0, 0.6f);
        shapeRenderer.rect(0, 0, W, H);

        float btnW = W * 0.45f;
        float btnH = H * 0.08f;
        float btnX = (W - btnW) / 2f;

        // Devam Et butonu (yeşil)
        float resumeY = H * 0.48f;
        shapeRenderer.setColor(0.18f, 0.72f, 0.28f, 0.9f);
        shapeRenderer.rect(btnX, resumeY, btnW, btnH);
        resumeBtnBounds = new float[]{btnX, resumeY, btnW, btnH};

        // Men\u00fcye D\u00f6n butonu (turuncu)
        float menuY = H * 0.34f;
        shapeRenderer.setColor(0.95f, 0.65f, 0.1f, 0.9f);
        shapeRenderer.rect(btnX, menuY, btnW, btnH);
        menuReturnBtnBounds = new float[]{btnX, menuY, btnW, btnH};

        shapeRenderer.end();

        // Yazılar
        batch.begin();
        drawCentered(titleFont, "DURDURULDU", H * 0.75f);
        drawCentered(font, "Devam Et", resumeY + btnH / 2f + 20f);
        drawCentered(font, "Men\u00fcye D\u00f6n", menuY + btnH / 2f + 20f);
        batch.end();
    }

    /** Oyun bitti ekranı: skor + high score + yeni rekor */
    private void renderGameOver() {
        batch.begin();
        batch.draw(background, 0, 0, W, H);
        batch.end();

        // Karanlık overlay
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0, 0, 0, 0.65f);
        shapeRenderer.rect(0, 0, W, H);
        shapeRenderer.end();

        batch.begin();

        drawCentered(titleFont, "Oyun Bitti!", H * 0.72f);
        drawCentered(font, "Skor: " + score, H * 0.55f);
        drawCentered(font, "En Y\u00fcksek: " + highScore, H * 0.45f);

        // Yeni rekor göstergesi (altın rengi)
        if (newHighScore) {
            font.setColor(1f, 0.85f, 0.1f, 1f);
            drawCentered(font, "Yeni Rekor!", H * 0.35f);
            font.setColor(1f, 1f, 1f, 1f);
        }

        drawCentered(smallFont, "Tekrar oynamak i\u00e7in s\u00fcr\u00fckle!", H * 0.20f);

        batch.end();
    }

    // ==================== ÇİZİM YARDIMCILARI ====================

    /** Metni yatayda ortalayarak çizer */
    private void drawCentered(BitmapFont f, String text, float y) {
        glyphLayout.setText(f, text);
        f.draw(batch, text, (W - glyphLayout.width) / 2f, y);
    }

    /** Meyve türüne göre ilgili texture'ı çizer */
    private void drawFruit(Fruit fruit) {
        switch (fruit.type) {
            case regular:
                batch.draw(banana, fruit.getPos().x, fruit.getPos().y, Fruit.radius, Fruit.radius);
                break;
            case extra:
                batch.draw(coconut, fruit.getPos().x, fruit.getPos().y, Fruit.radius, Fruit.radius);
                break;
            case enemy:
                batch.draw(trap, fruit.getPos().x, fruit.getPos().y, Fruit.radius, Fruit.radius);
                break;
            case life:
                batch.draw(coin, fruit.getPos().x, fruit.getPos().y, Fruit.radius, Fruit.radius);
                break;
        }
    }

    /** Bıçak texture'ını son dokunma noktasında, hareket yönüne döndürerek çizer */
    private void drawKnife() {
        Vector2 lastPos = trailPoints.get(trailPoints.size - 1);
        float rotation = -45f;
        if (trailPoints.size > 1) {
            Vector2 prev = trailPoints.get(trailPoints.size - 2);
            rotation = MathUtils.atan2(lastPos.y - prev.y, lastPos.x - prev.x) * MathUtils.radiansToDegrees + 180f;
        }
        float knifeW = Fruit.radius * 1.8f;
        float knifeH = Fruit.radius * 0.8f;
        batch.draw(knife,
            lastPos.x - knifeW / 2f, lastPos.y - knifeH / 2f,
            knifeW / 2f, knifeH / 2f,
            knifeW, knifeH,
            1f, 1f, rotation,
            0, 0, knife.getWidth(), knife.getHeight(),
            false, false);
    }

    /** Pause butonunu çizer (sağ üst köşe, yarı şeffaf daire + iki beyaz çubuk) */
    private void drawPauseButton() {
        float px = W - pauseBtnSize - 20f;
        float py = H - pauseBtnSize - 20f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        float cx = px + pauseBtnSize / 2f;
        float cy = py + pauseBtnSize / 2f;

        // Arka plan dairesi
        shapeRenderer.setColor(0, 0, 0, 0.4f);
        shapeRenderer.circle(cx, cy, pauseBtnSize / 2f);

        // İki beyaz pause çubuğu
        shapeRenderer.setColor(1, 1, 1, 0.9f);
        float barW = pauseBtnSize * 0.14f;
        float barH = pauseBtnSize * 0.5f;
        float barGap = pauseBtnSize * 0.1f;
        shapeRenderer.rect(cx - barGap - barW, cy - barH / 2f, barW, barH);
        shapeRenderer.rect(cx + barGap, cy - barH / 2f, barW, barH);

        shapeRenderer.end();
    }

    /** Parmak izini çizer (solan, kalınlaşan beyaz çizgi) */
    private void drawKnifeTrail() {
        if (trailPoints.size < 2) return;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        for (int i = 1; i < trailPoints.size; i++) {
            float t = (float) i / trailPoints.size; // 0'dan 1'e (eski → yeni)
            float width = t * 12f + 1f;
            shapeRenderer.setColor(1f, 1f, 1f, t * 0.6f);
            shapeRenderer.rectLine(trailPoints.get(i - 1), trailPoints.get(i), width);
        }

        shapeRenderer.end();
    }

    // ==================== OYUN MANTIĞI ====================

    /** Zorluk seviyesine göre yeni meyve/düşman ekler */
    private void addItem() {
        float pos = random.nextFloat() * Math.max(H, W);
        Fruit item = new Fruit(
            new Vector2(pos, -Fruit.radius),
            new Vector2((W * 0.5f - pos) * (0.3f + random.nextFloat() - 0.5f), H * 0.5f)
        );

        float type = random.nextFloat();
        if (type > difficulty.lifeThreshold) {
            item.type = Fruit.Type.life;
        } else if (type > difficulty.extraThreshold) {
            item.type = Fruit.Type.extra;
        } else if (type > difficulty.enemyThreshold) {
            item.type = Fruit.Type.enemy;
        }
        // else: regular (varsayılan)

        fruitArray.add(item);
    }

    /** Seçilen zorluk ile yeni oyun başlatır */
    private void startGame(Difficulty diff) {
        this.difficulty = diff;
        this.lives = diff.startLives;
        this.score = 0;
        this.genSpeed = diff.startGenSpeed;
        this.genCounter = 0;
        this.gameOverTime = -1.0;
        this.newHighScore = false;
        this.highScore = prefs.getInteger("highscore_" + diff.name(), 0);
        fruitArray.clear();
        trailPoints.clear();
        isTouching = false;
        currentTime = TimeUtils.millis() / 1000.0;
        gameState = GameState.PLAYING;
    }

    /** Dokunma noktasının dikdörtgen içinde olup olmadığını kontrol eder */
    private boolean isInRect(float tx, float ty, float[] bounds) {
        return bounds != null
            && tx >= bounds[0] && tx <= bounds[0] + bounds[2]
            && ty >= bounds[1] && ty <= bounds[1] + bounds[3];
    }

    // ==================== INPUT ====================

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        float tx = screenX;
        float ty = H - screenY;

        switch (gameState) {
            case MENU:
                // Zorluk butonlarını kontrol et
                Difficulty[] diffs = Difficulty.values();
                for (int i = 0; i < 3; i++) {
                    if (isInRect(tx, ty, menuBtnBounds[i])) {
                        startGame(diffs[i]);
                        return true;
                    }
                }
                break;

            case PLAYING:
                // Pause butonunu kontrol et
                float cx = W - pauseBtnSize / 2f - 20f;
                float cy = H - pauseBtnSize / 2f - 20f;
                float dx = tx - cx;
                float dy = ty - cy;
                if (dx * dx + dy * dy <= pauseBtnSize * pauseBtnSize / 4f) {
                    gameState = GameState.PAUSED;
                    return true;
                }
                // Bıçak izini başlat
                isTouching = true;
                trailPoints.clear();
                trailPoints.add(new Vector2(tx, ty));
                break;

            case PAUSED:
                // Devam Et butonu
                if (isInRect(tx, ty, resumeBtnBounds)) {
                    gameState = GameState.PLAYING;
                    currentTime = TimeUtils.millis() / 1000.0; // Büyük deltaTime'ı önle
                    return true;
                }
                // Menüye Dön butonu
                if (isInRect(tx, ty, menuReturnBtnBounds)) {
                    fruitArray.clear();
                    trailPoints.clear();
                    gameState = GameState.MENU;
                    return true;
                }
                break;

            case GAME_OVER:
                // touchDragged'de işleniyor
                break;
        }

        return false;
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        isTouching = false;
        trailPoints.clear();
        return false;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        float tx = screenX;
        float ty = H - screenY;

        // Oyun bitti → menüye dön (2 saniye bekle)
        if (gameState == GameState.GAME_OVER) {
            if (currentTime - gameOverTime > 2.0) {
                fruitArray.clear();
                gameState = GameState.MENU;
            }
            return false;
        }

        if (gameState != GameState.PLAYING) return false;

        // Bıçak izini güncelle
        trailPoints.add(new Vector2(tx, ty));
        if (trailPoints.size > MAX_TRAIL_POINTS) {
            trailPoints.removeIndex(0);
        }

        // Meyveleri kes
        Array<Fruit> toRemove = new Array<>();
        Vector2 pos = new Vector2(tx, ty);
        int plusScore = 0;
        for (Fruit f : fruitArray) {
            if (f.clicked(pos)) {
                toRemove.add(f);
                switch (f.type) {
                    case regular:
                        plusScore++;
                        break;
                    case extra:
                        plusScore += 2;
                        break;
                    case enemy:
                        lives--;
                        break;
                    case life:
                        lives++;
                        break;
                }
            }
        }
        score += plusScore * plusScore;
        for (Fruit f : toRemove) {
            fruitArray.removeValue(f, true);
        }

        return false;
    }

    @Override
    public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
        isTouching = false;
        trailPoints.clear();
        return false;
    }

    @Override
    public boolean keyDown(int keycode) { return false; }

    @Override
    public boolean keyUp(int keycode) { return false; }

    @Override
    public boolean keyTyped(char character) { return false; }

    @Override
    public boolean mouseMoved(int screenX, int screenY) { return false; }

    @Override
    public boolean scrolled(float amountX, float amountY) { return false; }

    // ==================== DISPOSE ====================

    @Override
    public void dispose() {
        batch.dispose();
        shapeRenderer.dispose();
        font.dispose();
        titleFont.dispose();
        smallFont.dispose();
        fontGenerator.dispose();
        background.dispose();
        banana.dispose();
        coconut.dispose();
        coin.dispose();
        heart.dispose();
        trap.dispose();
        knife.dispose();
    }
}
