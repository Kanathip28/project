package world;

import items.Crop;
import items.Seed;
import java.awt.*;

/**
 * Class: FarmTile (แปลงเกษตร)
 * Association กับ Seed และ Crop
 * Encapsulation: private state machine
 */
public class FarmTile {
    public enum TileState {
        WILD,    // ดินทั่วไป
        TILLED,  // ดินที่ไถแล้ว
        WATERED, // ดินที่รดน้ำแล้ว
        PLANTED, // ปลูกแล้ว
        GROWING, // กำลังเติบโต
        READY    // พร้อมเก็บเกี่ยว
    }

    private int gridX, gridY;
    private int pixelX, pixelY;
    private static final int TILE_SIZE = 32;

    private TileState state;
    private Seed plantedSeed;
    private int growthDays;
    private int wateredStreak; // วันติดต่อกันที่รดน้ำ
    private boolean hasFertilizer;

    // Colors for pixel art style
    private static final Color WILD_COLOR = new Color(100, 140, 60);
    private static final Color TILLED_COLOR = new Color(120, 80, 40);
    private static final Color WATERED_COLOR = new Color(90, 60, 30);
    private static final Color READY_GLOW = new Color(255, 215, 0, 80);
    private static final Color GRID_LINE = new Color(60, 40, 20, 100);

    public FarmTile(int gridX, int gridY) {
        this.gridX = gridX;
        this.gridY = gridY;
        this.pixelX = gridX * TILE_SIZE;
        this.pixelY = gridY * TILE_SIZE;
        this.state = TileState.WILD;
        this.growthDays = 0;
        this.wateredStreak = 0;
        this.hasFertilizer = false;
    }

    public void render(Graphics2D g) {
        Color baseColor = switch (state) {
            case WILD -> WILD_COLOR;
            case TILLED -> TILLED_COLOR;
            case WATERED, PLANTED, GROWING, READY -> WATERED_COLOR;
        };

        // Base tile
        g.setColor(baseColor);
        g.fillRect(pixelX, pixelY, TILE_SIZE, TILE_SIZE);

        // Texture lines for tilled/watered
        if (state != TileState.WILD) {
            g.setColor(new Color(0, 0, 0, 30));
            for (int i = 0; i < TILE_SIZE; i += 4) {
                g.drawLine(pixelX, pixelY + i, pixelX + TILE_SIZE, pixelY + i);
            }
        }

        // Wild grass texture
        if (state == TileState.WILD) {
            g.setColor(new Color(80, 160, 40));
            for (int i = 0; i < 3; i++) {
                int gx = pixelX + 4 + i * 10;
                int gy = pixelY + 8;
                g.fillRect(gx, gy, 2, 8);
                g.fillRect(gx - 2, gy + 3, 2, 5);
                g.fillRect(gx + 2, gy + 3, 2, 5);
            }
        }

        // Watered effect
        if (state == TileState.WATERED || state == TileState.PLANTED ||
            state == TileState.GROWING || state == TileState.READY) {
            g.setColor(new Color(60, 120, 200, 40));
            g.fillRect(pixelX, pixelY, TILE_SIZE, TILE_SIZE);
        }

        // Plant rendering
        if (plantedSeed != null && (state == TileState.PLANTED ||
            state == TileState.GROWING || state == TileState.READY)) {
            drawPlant(g);
        }

        // Ready glow effect
        if (state == TileState.READY) {
            g.setColor(READY_GLOW);
            g.fillRect(pixelX, pixelY, TILE_SIZE, TILE_SIZE);
            // Sparkle effect
            g.setColor(new Color(255, 215, 0, 180));
            int cx = pixelX + TILE_SIZE / 2;
            int cy = pixelY + 4;
            g.fillOval(cx - 2, cy - 2, 4, 4);
        }

        // Fertilizer indicator
        if (hasFertilizer) {
            g.setColor(new Color(0, 200, 100, 120));
            g.fillRect(pixelX + 2, pixelY + 2, 4, 4);
        }

        // Grid outline
        g.setColor(GRID_LINE);
        g.drawRect(pixelX, pixelY, TILE_SIZE, TILE_SIZE);
    }

    private void drawPlant(Graphics2D g) {
        if (plantedSeed == null) return;
        int cx = pixelX + TILE_SIZE / 2;
        int cy = pixelY + TILE_SIZE;

        double growPercent = Math.min(1.0, (double) growthDays / plantedSeed.getDaysToGrow());
        int plantHeight = (int)(growPercent * 20);

        // Stem
        g.setColor(new Color(60, 160, 40));
        g.fillRect(cx - 1, cy - plantHeight, 2, plantHeight);

        // Leaves at different growth stages
        if (growPercent > 0.3) {
            g.setColor(new Color(40, 200, 60));
            g.fillRect(cx - 5, cy - (int)(plantHeight * 0.6), 4, 3);
            g.fillRect(cx + 1, cy - (int)(plantHeight * 0.4), 4, 3);
        }

        // Fruit when ready
        if (state == TileState.READY) {
            g.setColor(getFruitColor(plantedSeed.getCropType()));
            g.fillOval(cx - 5, cy - plantHeight - 4, 10, 10);
            // Highlight
            g.setColor(new Color(255, 255, 255, 120));
            g.fillOval(cx - 3, cy - plantHeight - 2, 3, 3);
        }
    }

    private Color getFruitColor(Crop.CropType type) {
        return switch (type) {
            case CARROT -> new Color(255, 140, 0);
            case TOMATO -> new Color(220, 50, 40);
            case POTATO -> new Color(180, 150, 80);
            case STRAWBERRY -> new Color(220, 50, 80);
            case CORN -> new Color(255, 220, 0);
            case PUMPKIN -> new Color(220, 120, 20);
            case BLUEBERRY -> new Color(80, 100, 200);
            case MELON -> new Color(60, 180, 80);
        };
    }

    // Actions
    public boolean till() {
        if (state == TileState.WILD) {
            state = TileState.TILLED;
            return true;
        }
        return false;
    }

    public boolean water() {
        if (state == TileState.TILLED || state == TileState.PLANTED || state == TileState.GROWING) {
            state = (state == TileState.TILLED) ? TileState.WATERED : state;
            wateredStreak++;
            return true;
        }
        return false;
    }

    public boolean plant(Seed seed) {
        if (state == TileState.WATERED || state == TileState.TILLED) {
            this.plantedSeed = seed;
            this.state = TileState.PLANTED;
            return true;
        }
        return false;
    }

    public boolean addFertilizer() {
        if (state == TileState.PLANTED || state == TileState.GROWING) {
            hasFertilizer = true;
            return true;
        }
        return false;
    }

    public void advanceDay() {
        if (state == TileState.PLANTED || state == TileState.GROWING) {
            int growth = hasFertilizer ? 2 : 1;
            growthDays += growth;
            state = TileState.GROWING;
            if (growthDays >= plantedSeed.getDaysToGrow()) {
                state = TileState.READY;
            }
        }
        // Plants need daily watering or they lose progress
        if (state == TileState.GROWING || state == TileState.PLANTED) {
            wateredStreak = 0;
        }
    }

    public Crop harvest() {
        if (state == TileState.READY && plantedSeed != null) {
            int quality = calculateQuality();
            Crop crop = new Crop(plantedSeed.getCropType(), quality);
            // Reset tile
            state = TileState.TILLED;
            plantedSeed = null;
            growthDays = 0;
            hasFertilizer = false;
            wateredStreak = 0;
            return crop;
        }
        return null;
    }

    private int calculateQuality() {
        if (hasFertilizer && wateredStreak >= 3) return 3; // Gold
        if (hasFertilizer || wateredStreak >= 3) return 2; // Silver
        return 1; // Normal
    }

    // Getters
    public TileState getState() { return state; }
    public int getPixelX() { return pixelX; }
    public int getPixelY() { return pixelY; }
    public int getGridX() { return gridX; }
    public int getGridY() { return gridY; }
    public boolean isReady() { return state == TileState.READY; }
    public Seed getPlantedSeed() { return plantedSeed; }
    public int getGrowthDays() { return growthDays; }

    public Rectangle getBounds() {
        return new Rectangle(pixelX, pixelY, TILE_SIZE, TILE_SIZE);
    }
}
