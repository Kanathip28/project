package game;

import entities.Player;
import items.*;
import world.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferStrategy;
import java.util.HashSet;
import java.util.Set;

/**
 * Class: Game (Main game loop)
 * Manages game state, input, rendering
 */
public class Game extends Canvas implements Runnable {
    public static final int WIDTH = 800;
    public static final int HEIGHT = 600;
    private static final String TITLE = "🌱 Veggie Valley - เกมปลูกผัก";

    private Thread gameThread;
    private boolean running;
    private JFrame frame;

    // Game components
    private Player player;
    private GameWorld world;

    // Camera
    private int camX = 0, camY = 0;

    // Input
    private Set<Integer> keysDown = new HashSet<>();
    private int mouseX, mouseY;
    private boolean mouseClicked;

    // UI State
    private String notification = "";
    private int notifTimer = 0;
    private int selectedSeedIndex = -1;
    private Seed selectedSeed = null;
    private String selectedAction = "HOE";
    private static final String[] ACTIONS = {"HOE", "WATER", "HARVEST", "FERTILIZE", "PLANT"};
    private int actionIndex = 0;
    private boolean showHelp = false;
    private int shopBuyIndex = 0;

    public Game() {
        frame = new JFrame(TITLE);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);

        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        frame.add(this);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                keysDown.add(e.getKeyCode());
                handleKeyPress(e.getKeyCode());
            }
            @Override
            public void keyReleased(KeyEvent e) {
                keysDown.remove(e.getKeyCode());
                if (!isMovementKey(e.getKeyCode())) player.stopMoving();
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                mouseX = e.getX(); mouseY = e.getY();
                mouseClicked = true;
                handleMouseClick(e.getX(), e.getY());
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) { mouseX = e.getX(); mouseY = e.getY(); }
        });

        setFocusable(true);
        requestFocus();
    }

    private boolean isMovementKey(int key) {
        return key == KeyEvent.VK_W || key == KeyEvent.VK_S ||
               key == KeyEvent.VK_A || key == KeyEvent.VK_D ||
               key == KeyEvent.VK_UP || key == KeyEvent.VK_DOWN ||
               key == KeyEvent.VK_LEFT || key == KeyEvent.VK_RIGHT;
    }

    public void init() {
        player = new Player(200, 200);
        world = new GameWorld();

        // Give starting seeds
        player.addItem(new Seed(Crop.CropType.CARROT));
        player.addItem(new Seed(Crop.CropType.TOMATO));
        player.addItem(new Seed(Crop.CropType.CARROT));
        player.addItem(new Seed(Crop.CropType.CARROT));
    }

    private void handleKeyPress(int key) {
        Shop shop = world.getShop();

        // Shop controls
        if (shop.isOpen()) {
            switch (key) {
                case KeyEvent.VK_ESCAPE, KeyEvent.VK_E -> { shop.interact("close"); player.setInShop(false); }
                case KeyEvent.VK_1 -> shop.setMode(Shop.ShopMode.BUY_SEEDS);
                case KeyEvent.VK_2 -> shop.setMode(Shop.ShopMode.BUY_TOOLS);
                case KeyEvent.VK_3 -> shop.setMode(Shop.ShopMode.SELL);
                case KeyEvent.VK_ENTER -> {
                    if (shop.getMode() == Shop.ShopMode.SELL) {
                        int earned = shop.sellAllCrops(player);
                        if (earned > 0) {
                            player.earnGold(earned);
                            showNotification("ขายผักได้ " + earned + "G!");
                        }
                    } else if (shop.getMode() == Shop.ShopMode.BUY_SEEDS) {
                        if (shop.buySeed(player, shopBuyIndex)) {
                            showNotification("ซื้อเมล็ดแล้ว!");
                        } else { showNotification("เงินไม่พอ!"); }
                    } else if (shop.getMode() == Shop.ShopMode.BUY_TOOLS) {
                        if (shop.buyTool(player, shopBuyIndex)) {
                            showNotification("ซื้ออุปกรณ์แล้ว!");
                        } else { showNotification("เงินไม่พอ!"); }
                    }
                }
                case KeyEvent.VK_UP -> shopBuyIndex = Math.max(0, shopBuyIndex - 1);
                case KeyEvent.VK_DOWN -> {
                    int maxIdx = shop.getMode() == Shop.ShopMode.BUY_SEEDS ?
                        shop.getSeedsForSale().size() - 1 : shop.getToolsForSale().size() - 1;
                    shopBuyIndex = Math.min(maxIdx, shopBuyIndex + 1);
                }
            }
            return;
        }

        switch (key) {
            case KeyEvent.VK_E -> {
                // Check shop interaction
                Rectangle shopBounds = world.getShop().getBounds();
                Rectangle playerBounds = new Rectangle(player.getX(), player.getY(), player.getWidth(), player.getHeight());
                Rectangle expanded = new Rectangle(shopBounds.x - 30, shopBounds.y - 30,
                                                   shopBounds.width + 60, shopBounds.height + 60);
                if (expanded.intersects(playerBounds)) {
                    shop.interact("open");
                    player.setInShop(true);
                }
            }
            case KeyEvent.VK_TAB -> {
                actionIndex = (actionIndex + 1) % ACTIONS.length;
                selectedAction = ACTIONS[actionIndex];
                showNotification("เลือก: " + getActionName(selectedAction));
            }
            case KeyEvent.VK_N -> {
                world.advanceDay();
                player.restoreEnergy(50);
                showNotification("วันที่ " + world.getWorldDay() + " - " + world.getSeasonName());
            }
            case KeyEvent.VK_H -> showHelp = !showHelp;
            case KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3, KeyEvent.VK_4, KeyEvent.VK_5 -> {
                if (key >= KeyEvent.VK_1 && key <= KeyEvent.VK_5) {
                    actionIndex = key - KeyEvent.VK_1;
                    if (actionIndex < ACTIONS.length) {
                        selectedAction = ACTIONS[actionIndex];
                        showNotification("เลือก: " + getActionName(selectedAction));
                    }
                }
            }
        }
    }

    private void handleMouseClick(int mx, int my) {
        if (world.getShop().isOpen()) { world.getShop().handleClick(mx, my, player, this::showNotification); return; }

        int worldX = mx + camX;
        int worldY = my + camY;
        int col = world.getTileColAtPixel(worldX);
        int row = world.getTileRowAtPixel(worldY);

        if (selectedAction.equals("PLANT")) {
            // Find first available seed
            Seed seedToPlant = findSeedInInventory();
            if (seedToPlant != null) {
                if (world.plantSeed(player, col, row, seedToPlant)) {
                    showNotification("ปลูก " + seedToPlant.getItemName() + " แล้ว!");
                }
            } else {
                showNotification("ไม่มีเมล็ดพันธุ์ในกระเป๋า");
            }
        } else {
            if (world.performAction(player, col, row, selectedAction)) {
                showNotification(getActionName(selectedAction) + " สำเร็จ!");
            }
        }
    }

    private Seed findSeedInInventory() {
        for (var item : player.getInventory().values()) {
            if (item instanceof Seed seed && seed.getQuantity() > 0) return seed;
        }
        return null;
    }

    private String getActionName(String action) {
        return switch (action) {
            case "HOE" -> "ไถดิน 🪴";
            case "WATER" -> "รดน้ำ 💧";
            case "HARVEST" -> "เก็บเกี่ยว ⚔️";
            case "FERTILIZE" -> "ใส่ปุ๋ย 💊";
            case "PLANT" -> "ปลูก 🌱";
            default -> action;
        };
    }

    private void showNotification(String msg) {
        notification = msg;
        notifTimer = 120;
    }

    public void start() {
        running = true;
        gameThread = new Thread(this, "VeggieValley");
        gameThread.start();
    }

    @Override
    public void run() {
        init();
        long lastTime = System.nanoTime();
        double nsPerTick = 1_000_000_000.0 / 60.0;
        double delta = 0;
        long lastFPS = System.currentTimeMillis();
        int frames = 0;

        while (running) {
            long now = System.nanoTime();
            delta += (now - lastTime) / nsPerTick;
            lastTime = now;

            while (delta >= 1) {
                update();
                delta--;
            }
            render();
            frames++;

            if (System.currentTimeMillis() - lastFPS >= 1000) {
                frame.setTitle(TITLE + " | FPS: " + frames + " | วัน " + world.getWorldDay());
                frames = 0;
                lastFPS = System.currentTimeMillis();
            }
        }
    }

    private void update() {
        if (world.getShop().isOpen()) return;

        int dx = 0, dy = 0;
        if (keysDown.contains(KeyEvent.VK_W) || keysDown.contains(KeyEvent.VK_UP)) dy = -1;
        if (keysDown.contains(KeyEvent.VK_S) || keysDown.contains(KeyEvent.VK_DOWN)) dy = 1;
        if (keysDown.contains(KeyEvent.VK_A) || keysDown.contains(KeyEvent.VK_LEFT)) dx = -1;
        if (keysDown.contains(KeyEvent.VK_D) || keysDown.contains(KeyEvent.VK_RIGHT)) dx = 1;

        if (dx != 0 || dy != 0) {
            player.move(dx, dy);
            // Clamp player
            player.setX(Math.max(0, Math.min(640, player.getX())));
            player.setY(Math.max(0, Math.min(450, player.getY())));
        } else {
            player.stopMoving();
        }

        player.update();

        // Camera follows player
        camX = player.getX() - WIDTH / 2;
        camY = player.getY() - HEIGHT / 2;
        camX = Math.max(0, Math.min(200, camX));
        camY = Math.max(0, Math.min(100, camY));

        if (notifTimer > 0) notifTimer--;
    }

    private void render() {
        BufferStrategy bs = getBufferStrategy();
        if (bs == null) { createBufferStrategy(3); return; }

        Graphics2D g = (Graphics2D) bs.getDrawGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        // World render
        world.render(g, WIDTH, HEIGHT, camX, camY);

        // Player render
        g.translate(-camX, -camY);
        player.render(g);
        g.translate(camX, camY);

        // HUD
        renderHUD(g);

        // Shop UI
        world.getShop().renderShopUI(g, player, WIDTH, HEIGHT);

        // Help
        if (showHelp) renderHelp(g);

        g.dispose();
        bs.show();
    }

    private void renderHUD(Graphics2D g) {
        // Top bar
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRect(0, 0, WIDTH, 36);

        // Day & Season
        g.setColor(new Color(255, 230, 100));
        g.setFont(FontHelper.bold( 13));
        g.drawString("📅 วัน " + world.getWorldDay() + " | " + world.getSeasonName(), 10, 22);

        // Gold
        g.setColor(new Color(255, 215, 0));
        g.drawString("💰 " + player.getGold() + "G", 240, 22);

        // Energy bar
        g.setColor(new Color(255, 255, 255, 180));
        g.setFont(FontHelper.plain( 11));
        g.drawString("⚡ พลังงาน:", 360, 22);
        int barW = 100;
        int barH = 10;
        int barX = 450;
        int barY = 12;
        g.setColor(new Color(60, 60, 60));
        g.fillRect(barX, barY, barW, barH);
        float energyRatio = (float) player.getEnergy() / player.getMaxEnergy();
        Color energyColor = energyRatio > 0.5f ? new Color(50, 220, 80) :
                            energyRatio > 0.25f ? new Color(255, 180, 0) : new Color(220, 50, 50);
        g.setColor(energyColor);
        g.fillRect(barX, barY, (int)(barW * energyRatio), barH);
        g.setColor(new Color(255, 255, 255, 100));
        g.drawRect(barX, barY, barW, barH);

        // Current action
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRoundRect(560, 5, 230, 26, 6, 6);
        g.setColor(new Color(150, 255, 150));
        g.setFont(FontHelper.bold( 12));
        g.drawString("กำลัง: " + getActionName(selectedAction), 568, 22);

        // Inventory bottom bar
        renderInventoryBar(g);

        // Notification
        if (notifTimer > 0) {
            float alpha = Math.min(1f, notifTimer / 30f);
            g.setColor(new Color(0, 0, 0, (int)(180 * alpha)));
            int nw = notification.length() * 9 + 20;
            g.fillRoundRect(WIDTH / 2 - nw / 2, HEIGHT - 80, nw, 26, 8, 8);
            g.setColor(new Color(255, 255, 150, (int)(255 * alpha)));
            g.setFont(FontHelper.bold( 13));
            g.drawString(notification, WIDTH / 2 - nw / 2 + 10, HEIGHT - 62);
        }

        // Help hint
        g.setColor(new Color(200, 200, 200, 150));
        g.setFont(FontHelper.plain( 10));
        g.drawString("[H] ช่วยเหลือ", WIDTH - 100, HEIGHT - 8);
    }

    private void renderInventoryBar(Graphics2D g) {
        // Show seeds and crops in inventory
        int barY = HEIGHT - 55;
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRoundRect(5, barY, 555, 50, 8, 8);
        g.setColor(new Color(100, 80, 40));
        g.drawRoundRect(5, barY, 555, 50, 8, 8);

        g.setColor(new Color(200, 180, 120));
        g.setFont(FontHelper.bold( 10));
        g.drawString("กระเป๋า:", 12, barY + 14);

        int slot = 0;
        for (var item : player.getInventory().values()) {
            if (item.getQuantity() <= 0) continue;
            int sx = 75 + slot * 58;
            if (sx > 555) break;

            g.setColor(new Color(50, 40, 20));
            g.fillRect(sx, barY + 3, 50, 44);
            g.setColor(new Color(120, 100, 50));
            g.drawRect(sx, barY + 3, 50, 44);

            g.setFont(FontHelper.emojiBig(18));
            g.setColor(Color.WHITE);
            g.drawString(item.getIconEmoji(), sx + 14, barY + 26);

            g.setFont(FontHelper.bold( 10));
            g.setColor(new Color(255, 215, 0));
            g.drawString("x" + item.getQuantity(), sx + 4, barY + 44);

            slot++;
        }

        // Controls bar
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRect(0, HEIGHT - 20, WIDTH, 20);
        g.setColor(new Color(160, 160, 160));
        g.setFont(FontHelper.plain( 10));
        g.drawString("[WASD] เดิน  [Tab/1-5] เลือกการกระทำ  [คลิก] กระทำ  [E] เข้าร้าน  [N] ข้ามวัน", 10, HEIGHT - 6);
    }

    private void renderHelp(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 200));
        g.fillRoundRect(150, 80, 500, 400, 12, 12);
        g.setColor(new Color(255, 200, 50));
        g.setFont(FontHelper.bold( 16));
        g.drawString("📖 วิธีการเล่น Veggie Valley", 200, 115);

        g.setFont(FontHelper.plain( 12));
        String[] help = {
            "🎮 การควบคุม:",
            "  WASD / ลูกศร = เดินเที่ยวชม",
            "  คลิกซ้าย = ใช้เครื่องมือบนแปลง",
            "  Tab หรือ 1-5 = เปลี่ยนการกระทำ",
            "  E = เข้าร้านค้า (เดินไปใกล้ๆ ก่อน)",
            "  N = ข้ามไปวันถัดไป",
            "  H = เปิด/ปิดหน้าต่างนี้",
            "",
            "🌱 วิธีปลูกผัก:",
            "  1. กด 1 เลือก 'ไถดิน' แล้วคลิกแปลง",
            "  2. กด 2 เลือก 'รดน้ำ' แล้วคลิกแปลง",
            "  3. กด 5 เลือก 'ปลูก' แล้วคลิกแปลง",
            "  4. รดน้ำทุกวัน กด N เพื่อข้ามวัน",
            "  5. กด 3 เลือก 'เก็บเกี่ยว' เมื่อพร้อม",
            "",
            "🏪 การขาย:",
            "  เดินไปที่ร้านค้า กด E เข้าร้าน",
            "  กด 3 เลือกแท็บ 'ขายผัก'",
            "  กด ENTER เพื่อขายทั้งหมด",
            "",
            "[H] ปิด"
        };

        g.setColor(new Color(220, 220, 180));
        for (int i = 0; i < help.length; i++) {
            if (help[i].startsWith("🎮") || help[i].startsWith("🌱") ||
                help[i].startsWith("🏪")) {
                g.setColor(new Color(255, 180, 50));
                g.setFont(FontHelper.bold( 12));
            } else {
                g.setColor(new Color(200, 200, 160));
                g.setFont(FontHelper.plain( 12));
            }
            g.drawString(help[i], 165, 140 + i * 16);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Game game = new Game();
            game.start();
        });
    }
}
