package world;

import entities.Player;
import items.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Class: GameWorld
 * Association กับ FarmTile, Shop, Player
 * Manages all world objects
 */
public class GameWorld {
    public static final int TILE_SIZE = 32;
    public static final int FARM_COLS = 8;
    public static final int FARM_ROWS = 6;

    private FarmTile[][] farmTiles;
    private Shop shop;
    private int worldDay;
    private int worldSeason; // 0=spring, 1=summer, 2=fall, 3=winter
    private static final String[] SEASON_NAMES = {"ฤดูใบไม้ผลิ", "ฤดูร้อน", "ฤดูใบไม้ร่วง", "ฤดูหนาว"};

    // World boundaries
    private int farmOffsetX = 60;
    private int farmOffsetY = 100;

    // Color theme
    private static final Color[] SKY_COLORS = {
        new Color(135, 200, 235), // spring
        new Color(100, 180, 255), // summer
        new Color(200, 160, 100), // fall
        new Color(180, 200, 230)  // winter
    };

    public GameWorld() {
        this.worldDay = 1;
        this.worldSeason = 0;
        initFarm();
        this.shop = new Shop(farmOffsetX + FARM_COLS * TILE_SIZE + 30, farmOffsetY);
    }

    private void initFarm() {
        farmTiles = new FarmTile[FARM_ROWS][FARM_COLS];
        for (int row = 0; row < FARM_ROWS; row++) {
            for (int col = 0; col < FARM_COLS; col++) {
                farmTiles[row][col] = new FarmTile(col, row);
            }
        }
    }

    public void render(Graphics2D g, int screenW, int screenH, int camX, int camY) {
        // Sky / background
        g.setColor(SKY_COLORS[worldSeason]);
        g.fillRect(0, 0, screenW, screenH);

        // Ground
        drawGround(g, screenW, screenH, camX, camY);

        // Farm tiles
        g.translate(farmOffsetX - camX, farmOffsetY - camY);
        for (int row = 0; row < FARM_ROWS; row++) {
            for (int col = 0; col < FARM_COLS; col++) {
                farmTiles[row][col].render(g);
            }
        }
        g.translate(-(farmOffsetX - camX), -(farmOffsetY - camY));

        // Shop
        g.translate(-camX, -camY);
        shop.render(g);
        g.translate(camX, camY);

        // Trees and decoration
        drawDecorations(g, camX, camY);
    }

    private void drawGround(Graphics2D g, int sw, int sh, int cx, int cy) {
        // Grass
        g.setColor(new Color(80, 140, 60));
        g.fillRect(0, 0, sw, sh);

        // Grass detail
        g.setColor(new Color(70, 120, 50));
        for (int gx = (-cx % 24); gx < sw; gx += 24) {
            for (int gy = (-cy % 24); gy < sh; gy += 24) {
                g.fillRect(gx, gy, 8, 2);
                g.fillRect(gx + 12, gy + 12, 8, 2);
            }
        }

        // Path to shop
        g.setColor(new Color(180, 150, 100));
        g.fillRect(farmOffsetX - cx + FARM_COLS * TILE_SIZE,
                   farmOffsetY - cy + FARM_ROWS * TILE_SIZE / 2 - 16, 40, 32);

        // Farm border fence
        g.setColor(new Color(160, 110, 50));
        int fx = farmOffsetX - cx - 4;
        int fy = farmOffsetY - cy - 4;
        int fw = FARM_COLS * TILE_SIZE + 8;
        int fh = FARM_ROWS * TILE_SIZE + 8;
        for (int i = 0; i <= fw; i += 16) {
            g.fillRect(fx + i, fy - 4, 6, 12);
            g.fillRect(fx + i, fy + fh, 6, 12);
        }
        for (int i = 0; i <= fh; i += 16) {
            g.fillRect(fx - 4, fy + i, 12, 6);
            g.fillRect(fx + fw, fy + i, 12, 6);
        }
        g.setColor(new Color(130, 90, 40));
        g.drawRect(fx, fy, fw, fh);
    }

    private void drawDecorations(Graphics2D g, int cx, int cy) {
        // Trees
        drawTree(g, 20 - cx, 50 - cy);
        drawTree(g, 520 - cx, 80 - cy);
        drawTree(g, 580 - cx, 200 - cy);
        drawTree(g, 15 - cx, 280 - cy);
    }

    private void drawTree(Graphics2D g, int tx, int ty) {
        // Trunk
        g.setColor(new Color(100, 70, 30));
        g.fillRect(tx + 8, ty + 30, 8, 20);
        // Foliage layers
        g.setColor(new Color(40, 120, 30));
        g.fillOval(tx, ty + 15, 24, 22);
        g.setColor(new Color(50, 150, 40));
        g.fillOval(tx + 2, ty + 5, 20, 22);
        g.setColor(new Color(70, 180, 50));
        g.fillOval(tx + 5, ty, 14, 16);
        // Highlight
        g.setColor(new Color(100, 210, 80, 100));
        g.fillOval(tx + 7, ty + 2, 6, 6);
    }

    // Player actions on farm tiles
    public boolean performAction(Player player, int tileCol, int tileRow, String action) {
        if (tileCol < 0 || tileCol >= FARM_COLS || tileRow < 0 || tileRow >= FARM_ROWS) return false;
        FarmTile tile = farmTiles[tileRow][tileCol];

        switch (action) {
            case "HOE" -> {
                if (player.hasItem("จอบ") || player.hasItem("จอบทอง")) {
                    if (tile.till()) { player.useEnergy(2); return true; }
                }
            }
            case "WATER" -> {
                if (player.hasItem("บัวรดน้ำ") || player.hasItem("บัวรดน้ำทอง")) {
                    if (tile.water()) { player.useEnergy(1); return true; }
                }
            }
            case "HARVEST" -> {
                if (tile.isReady() && player.hasItem("เคียว")) {
                    Crop crop = tile.harvest();
                    if (crop != null) {
                        player.addItem(crop);
                        player.useEnergy(2);
                        player.log("เก็บเกี่ยว " + crop.getItemName() + " [" + crop.getQualityName() + "]");
                        return true;
                    }
                }
            }
            case "FERTILIZE" -> {
                if (player.hasItem("ปุ๋ย")) {
                    if (tile.addFertilizer()) {
                        player.removeItem("ปุ๋ย", 1);
                        player.useEnergy(1);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean plantSeed(Player player, int col, int row, Seed seed) {
        if (col < 0 || col >= FARM_COLS || row < 0 || row >= FARM_ROWS) return false;
        FarmTile tile = farmTiles[row][col];

        if (player.removeItem(seed.getItemName(), 1)) {
            if (tile.plant(seed)) {
                player.useEnergy(2);
                player.log("ปลูก " + seed.getItemName());
                return true;
            } else {
                player.addItem(seed); // return seed
            }
        }
        return false;
    }

    public void advanceDay() {
        worldDay++;
        for (int r = 0; r < FARM_ROWS; r++) {
            for (int c = 0; c < FARM_COLS; c++) {
                farmTiles[r][c].advanceDay();
            }
        }
        if (worldDay % 28 == 0) {
            worldSeason = (worldSeason + 1) % 4;
        }
    }

    public FarmTile getTileAtPixel(int px, int py) {
        int col = (px - farmOffsetX) / TILE_SIZE;
        int row = (py - farmOffsetY) / TILE_SIZE;
        if (col < 0 || col >= FARM_COLS || row < 0 || row >= FARM_ROWS) return null;
        return farmTiles[row][col];
    }

    public int getTileColAtPixel(int px) { return (px - farmOffsetX) / TILE_SIZE; }
    public int getTileRowAtPixel(int py) { return (py - farmOffsetY) / TILE_SIZE; }

    public FarmTile[][] getFarmTiles() { return farmTiles; }
    public Shop getShop() { return shop; }
    public int getWorldDay() { return worldDay; }
    public String getSeasonName() { return SEASON_NAMES[worldSeason]; }
    public int getFarmOffsetX() { return farmOffsetX; }
    public int getFarmOffsetY() { return farmOffsetY; }
}
