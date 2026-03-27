package entities;

import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Abstract Class: Entity
 * คลาสแม่ของทุกสิ่งที่มีตำแหน่งในโลกเกม
 * ใช้หลัก: Abstract Class, Encapsulation
 */
public abstract class Entity {
    // Encapsulation: private fields with getters/setters
    protected int x, y;
    protected int width, height;
    protected String name;
    protected boolean active;

    public Entity(int x, int y, int width, int height, String name) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.name = name;
        this.active = true;
    }

    // Abstract methods: subclasses must implement
    public abstract void update();
    public abstract void render(Graphics2D g);

    // Concrete method shared by all entities
    public Rectangle getBounds() {
        return new Rectangle(x, y, width, height);
    }

    public boolean collidesWith(Entity other) {
        return getBounds().intersects(other.getBounds());
    }

    // Getters and Setters (Encapsulation)
    public int getX() { return x; }
    public int getY() { return y; }
    public void setX(int x) { this.x = x; }
    public void setY(int y) { this.y = y; }
    public String getName() { return name; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
}
