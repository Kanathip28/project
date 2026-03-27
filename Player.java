package entities;

import items.*;
import interfaces.Interactable;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Class: Player
 * Inheritance จาก Entity
 * Association กับ Item (inventory)
 * Polymorphism: override update(), render()
 */
public class Player extends Entity {
    // Encapsulation: private fields
    private int gold;
    private int energy;
    private int maxEnergy;
    private int speed;
    private int animFrame;
    private int animTimer;
    private int facing; // 0=down, 1=up, 2=left, 3=right
    private boolean moving;
    private boolean isInShop;

    // Association: Player has Items
    private Map<String, Item> inventory;
    private Tool equippedTool;
    private List<String> activityLog;

    // Pixel art colors
    private static final Color SKIN = new Color(255, 220, 177);
    private static final Color HAIR = new Color(101, 67, 33);
    private static final Color SHIRT = new Color(100, 149, 237);
    private static final Color PANTS = new Color(70, 90, 140);
    private static final Color SHOES = new Color(80, 50, 30);
    private static final Color OUTLINE = new Color(40, 20, 10);

    public Player(int x, int y) {
        super(x, y, 16, 24, "ผู้เล่น");
        this.gold = 1000;
        this.energy = 100;
        this.maxEnergy = 100;
        this.speed = 3;
        this.animFrame = 0;
        this.animTimer = 0;
        this.facing = 0;
        this.moving = false;
        this.inventory = new HashMap<>();
        this.activityLog = new ArrayList<>();

        // Start with basic tools
        addItem(new Tool(Tool.ToolType.HOE));
        addItem(new Tool(Tool.ToolType.WATERING_CAN));
        addItem(new Tool(Tool.ToolType.SICKLE));
    }

    // Polymorphism: Override abstract methods
    @Override
    public void update() {
        animTimer++;
        if (moving && animTimer >= 8) {
            animFrame = (animFrame + 1) % 4;
            animTimer = 0;
        } else if (!moving) {
            animFrame = 0;
        }
    }

    @Override
    public void render(Graphics2D g) {
        int px = x;
        int py = y;
        int scale = 2; // pixel scale
        int bobY = moving ? (animFrame % 2 == 0 ? 0 : -1) : 0;

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        // Shadow
        g.setColor(new Color(0, 0, 0, 50));
        g.fillOval(px - 4, py + height * scale - 4, 16 * scale / 2, 4);

        // Draw pixel character
        drawPixelCharacter(g, px, py + bobY, scale);
    }

    private void drawPixelCharacter(Graphics2D g, int px, int py, int s) {
        // Shoes
        g.setColor(SHOES);
        g.fillRect(px + s * 2, py + s * 14, s * 4, s * 2);
        g.fillRect(px + s * 8, py + s * 14, s * 4, s * 2);

        // Pants
        g.setColor(PANTS);
        g.fillRect(px + s * 3, py + s * 9, s * 4, s * 6);
        g.fillRect(px + s * 7, py + s * 9, s * 4, s * 6);

        // Body/Shirt
        g.setColor(SHIRT);
        g.fillRect(px + s * 2, py + s * 5, s * 10, s * 8);

        // Arms
        int armSwing = moving ? (animFrame < 2 ? s : -s) : 0;
        g.fillRect(px, py + s * 5 + armSwing, s * 2, s * 6);
        g.fillRect(px + s * 12, py + s * 5 - armSwing, s * 2, s * 6);

        // Hands
        g.setColor(SKIN);
        g.fillRect(px, py + s * 10 + armSwing, s * 2, s * 2);
        g.fillRect(px + s * 12, py + s * 10 - armSwing, s * 2, s * 2);

        // Neck & Head
        g.fillRect(px + s * 5, py + s * 3, s * 4, s * 3);
        g.fillRect(px + s * 3, py - s * 2, s * 8, s * 7);

        // Hair
        g.setColor(HAIR);
        g.fillRect(px + s * 3, py - s * 2, s * 8, s * 3);
        g.fillRect(px + s * 3, py + s * 0, s * 2, s * 2);
        g.fillRect(px + s * 9, py + s * 0, s * 2, s * 2);

        // Face - eyes based on direction
        g.setColor(OUTLINE);
        if (facing == 0) { // Down
            g.fillRect(px + s * 5, py + s * 2, s * 2, s * 2);
            g.fillRect(px + s * 8, py + s * 2, s * 2, s * 2);
        } else if (facing == 1) { // Up - no eyes visible
        } else if (facing == 2) { // Left
            g.fillRect(px + s * 4, py + s * 2, s * 2, s * 2);
        } else { // Right
            g.fillRect(px + s * 8, py + s * 2, s * 2, s * 2);
        }

        // Tool in hand
        if (equippedTool != null) {
            g.setColor(new Color(139, 90, 43));
            g.fillRect(px + s * 13, py + s * 3, s * 2, s * 10);
        }

        // Outline
        g.setColor(OUTLINE);
        g.drawRect(px + s * 3, py - s * 2, s * 8, s * 7);
        g.drawRect(px + s * 2, py + s * 5, s * 10, s * 8);
    }

    // Movement
    public void move(int dx, int dy) {
        if (energy <= 0) return;
        x += dx * speed;
        y += dy * speed;
        moving = (dx != 0 || dy != 0);
        if (dx < 0) facing = 2;
        else if (dx > 0) facing = 3;
        else if (dy < 0) facing = 1;
        else if (dy > 0) facing = 0;
    }

    public void stopMoving() { moving = false; }

    // Inventory management
    public void addItem(Item item) {
        String key = item.getItemName();
        if (inventory.containsKey(key)) {
            inventory.get(key).addQuantity(1);
        } else {
            item.addQuantity(1);
            inventory.put(key, item);
        }
    }

    public boolean hasItem(String name) {
        return inventory.containsKey(name) && inventory.get(name).getQuantity() > 0;
    }

    public boolean removeItem(String name, int amount) {
        if (!hasItem(name)) return false;
        Item item = inventory.get(name);
        if (item.getQuantity() < amount) return false;
        item.setQuantity(item.getQuantity() - amount);
        return true;
    }

    public Map<String, Item> getInventory() { return inventory; }

    // Economy
    public boolean spendGold(int amount) {
        if (gold >= amount) { gold -= amount; return true; }
        return false;
    }

    public void earnGold(int amount) {
        gold += amount;
        log("ได้รับเงิน " + amount + "G (รวม " + gold + "G)");
    }

    public void useEnergy(int amount) {
        energy = Math.max(0, energy - amount);
    }

    public void restoreEnergy(int amount) {
        energy = Math.min(maxEnergy, energy + amount);
    }

    public void log(String msg) { activityLog.add(msg); }
    public List<String> getLog() { return activityLog; }

    // Getters
    public int getGold() { return gold; }
    public int getEnergy() { return energy; }
    public int getMaxEnergy() { return maxEnergy; }
    public Tool getEquippedTool() { return equippedTool; }
    public void equipTool(Tool tool) { this.equippedTool = tool; }
    public boolean isInShop() { return isInShop; }
    public void setInShop(boolean inShop) { this.isInShop = inShop; }
}
