package com.example.fruitninjaclone;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeType;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.TimeUtils;

import java.util.ArrayList;
import java.util.Random;


/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class FruitNinjaClone extends ApplicationAdapter implements InputProcessor {
    private SpriteBatch batch;
    Texture background;
    Texture banana; //alındığında skor 1 artar.
    Texture coconut; //alındığında skor 5 artar.
    Texture coin; //alındığında can 1 artar.
    Texture heart; //can barımız.
    Texture trap; //alındığında can 1 azalır.

    BitmapFont font;
    FreeTypeFontGenerator fontGenerator; //libGDX'den sınıfı indirdim.

   Random random = new Random();
   Array<Fruit> fruitArray = new Array<Fruit>();
    int lives = 4;
    int score = 0;

    float genCounter = 0;
    private final float startGenSpeed = 1.1f;
    float genSpeed = startGenSpeed;

    private double currentTime;
    private double gameOverTime = -1.0f;

    @Override
    public void create() {
        batch = new SpriteBatch();
        background = new Texture("island_background.png");
        banana = new Texture("banana.png");
        coconut = new Texture("coconut.png");
        coin = new Texture("coin.png");
        heart = new Texture("heart.png");
        trap = new Texture("trap.png");

        Fruit.radius = Math.max(Gdx.graphics.getHeight(),Gdx.graphics.getWidth()) / 20f;

        Gdx.input.setInputProcessor(this);

        fontGenerator = new FreeTypeFontGenerator(Gdx.files.internal("robotobold.ttf"));
        FreeTypeFontGenerator.FreeTypeFontParameter params = new FreeTypeFontGenerator.FreeTypeFontParameter();
        params.color = Color.BROWN;
        params.size = 60;
        params.characters = "0123456789 CutToPlay:!+-Score ";
        font = fontGenerator.generateFont(params);


        currentTime = TimeUtils.millis() / 1000.0;

    }

    @Override
    public void render() {
        batch.begin();
        batch.draw(background,0,0, Gdx.graphics.getWidth(),Gdx.graphics.getHeight());

        double newTime = TimeUtils.millis()/ 1000.0;
        System.out.println("newTime: "+ newTime);
        double frameTime =  Math.min(newTime - currentTime,0.3);
        System.out.println("frameTime: " + frameTime);
        float deltaTime = (float) frameTime;
        System.out.println("deltaTime: " + deltaTime);
        currentTime = newTime;

        if (lives > 0)
        {
            //oyun devam.
            genSpeed -= deltaTime * 0.015f;
            if (genCounter <= 0f)
            {
                genCounter = genSpeed;
                addItem();
            }
            else
            {
                genCounter -= deltaTime;
            }
            for (int i =0; i<lives; i++)
            {
                batch.draw(heart, i*60f + 20f, Gdx.graphics.getHeight()-90f, 70f, 70f);
            }

            for(Fruit fruit : fruitArray)
            {
                fruit.update(deltaTime);

                switch (fruit.type)
                {
                    case regular:
                        batch.draw(banana,fruit.getPos().x,fruit.getPos().y,Fruit.radius,Fruit.radius);
                        break;
                    case extra:
                        batch.draw(coconut,fruit.getPos().x,fruit.getPos().y,Fruit.radius,Fruit.radius);
                        break;
                    case enemy:
                        batch.draw(trap,fruit.getPos().x,fruit.getPos().y,Fruit.radius,Fruit.radius);
                        break;
                    case life:
                        batch.draw(coin,fruit.getPos().x,fruit.getPos().y,Fruit.radius,Fruit.radius);
                        break;
                }
            }
boolean holdlives = false;
            Array<Fruit>toRemove = new Array<>();
            for (Fruit fruit : fruitArray)
            {
               if (fruit.outofScreen())
               {
                   toRemove.add(fruit);

                   if(fruit.living && fruit.type == Fruit.Type.regular)
                   {
                       lives--;
                       holdlives = true;
                       break;
                   }
               }

            }
            if (holdlives)
            {
                for (Fruit f : fruitArray)
                {
                    f.living = false;
                }
            }
            for (Fruit f : toRemove)
            {
                fruitArray.removeValue(f,true);
            }
        }
        if (lives <= 0 && gameOverTime == 0f ){
            //oyun bitti.
            gameOverTime = currentTime;

        }


        font.draw(batch,"Score: "+score,40,60);
        if(lives <= 0)
        {
            font.draw(batch,"Cut To Play!",Gdx.graphics.getWidth()*0.4f,Gdx.graphics.getHeight()*0.7f);
        }

        batch.end();
    }
    private void addItem(){
        float pos = random.nextFloat() * Math.max(Gdx.graphics.getHeight(),Gdx.graphics.getWidth());
        Fruit item = new Fruit(new Vector2(pos,-Fruit.radius),new Vector2((Gdx.graphics.getWidth()*0.5f - pos)* (0.3f +random.nextFloat() - 0.5f),Gdx.graphics.getHeight()*0.5f));

        float type = random.nextFloat();
        if(type>0.98)
        {
            item.type = Fruit.Type.life;
        }
        else if (type>0.88)
        {
            item.type = Fruit.Type.extra;
        }
        else if (type>0.78)
        {
            item.type = Fruit.Type.enemy;
        }
        fruitArray.add(item);
    }


    @Override
    public void dispose() {
        batch.dispose();
        font.dispose();
        fontGenerator.dispose();
    }

    @Override
    public boolean keyDown(int keycode) {
        return false;
    }

    @Override
    public boolean keyUp(int keycode) {
        return false;
    }

    @Override
    public boolean keyTyped(char character) {
        return false;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        return false;
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        return false;
    }

    @Override
    public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
        return false;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        //kullacı sürükledi.
        if (lives <=0 && currentTime - gameOverTime > 2f)
        {
            gameOverTime = 0;
            score = 0;
            lives = 4;
            genSpeed = startGenSpeed;
            fruitArray.clear();
        }
        else
        {
            Array<Fruit> toRemove = new Array<Fruit>();
            Vector2 pos = new Vector2(screenX,Gdx.graphics.getHeight() - screenY);
            int plusScore = 0;
            for (Fruit f: fruitArray)
            {
                if(f.clicked(pos))
                {
                    toRemove.add(f);

                    switch (f.type)
                    {
                        case regular:
                            plusScore ++;
                            break;

                        case extra:
                            plusScore +=2;
                            break;

                        case enemy:
                            lives --;
                            break;

                        case life:
                            lives++;
                            break;
                    }
                }
            }
            score+=plusScore*plusScore;
            for (Fruit f: toRemove)
            {
                fruitArray.removeValue(f,true);

            }
        }
        return false;
    }

    @Override
    public boolean mouseMoved(int screenX, int screenY) {
        return false;
    }

    @Override
    public boolean scrolled(float amountX, float amountY) {
        return false;
    }
}
