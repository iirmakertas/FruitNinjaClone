package com.example.fruitninjaclone;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Vector2;

public class Fruit {
    public static float radius = 60f; //değişken yarıçapı.
    public enum Type{
        regular, extra, enemy, life
    }
    Type type;
    Vector2 pos,velocity;
    public boolean living = true;
    Fruit(Vector2 pos, Vector2 velocity){
        type= Type.regular;
        this.pos = pos;
        this.velocity = velocity;
    }
    public boolean clicked(Vector2 click){
        if(pos.dst2(click) <= radius * radius + 1) return true;

        return false;
    }

    public final Vector2 getPos(){
        return pos;
    }

    public boolean outofScreen(){
        return (pos.y < -2f * radius); //değiştirebilirim?
    }

    public void update(float dt){
        velocity.y -= dt * (Gdx.graphics.getHeight() * 0.2f);
        velocity.x -= dt * Math.signum(velocity.x) * 5f;
        pos.mulAdd(velocity,dt);
    }

}

