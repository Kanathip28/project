package world;

import entities.Player;
import game.FontHelper;
import interfaces.Interactable;
import items.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class Shop implements Interactable {
    public enum ShopMode { BUY_SEEDS, BUY_TOOLS, SELL }

    private int x, y, width, height;
    private String shopName;
    private boolean interactable, isOpen;
    private ShopMode mode;
    private int selectedIndex;

    private Rectangle tabSeed, tabTool, tabSell;
    private int panelX, panelY, panelW, panelH;
    private List<Rectangle> itemRowBounds = new ArrayList<>();

    private List<Seed> seedsForSale;
    private List<Tool> toolsForSale;

    private static final Color SHOP_BG   = new Color(40, 25, 15);
    private static final Color SHOP_ROOF = new Color(160, 60, 30);
    private static final Color SHOP_WALL = new Color(200, 160, 100);
    private static final Color WINDOW_COLOR = new Color(180, 220, 255, 180);
    private static final Color SIGN_COLOR   = new Color(230, 180, 60);
    private static final Color DOOR_COLOR   = new Color(100, 60, 20);

    public Shop(int x, int y) {
        this.x = x; this.y = y;
        this.width = 96; this.height = 80;
        this.shopName = "ร้านค้าของปิแยร์";
        this.interactable = true;
        this.isOpen = false;
        this.mode = ShopMode.BUY_SEEDS;
        this.selectedIndex = 0;
        initShopInventory();
    }

    private void initShopInventory() {
        seedsForSale = new ArrayList<>();
        for (Crop.CropType type : Crop.CropType.values()) seedsForSale.add(new Seed(type));
        toolsForSale = new ArrayList<>();
        toolsForSale.add(new Tool(Tool.ToolType.FERTILIZER));
        toolsForSale.add(new Tool(Tool.ToolType.GOLDEN_HOE));
        toolsForSale.add(new Tool(Tool.ToolType.GOLDEN_WATERING));
    }

    public void render(Graphics2D g) {
        int[] rx = {x-8, x+width/2, x+width+8};
        int[] ry = {y+20, y-10, y+20};
        g.setColor(SHOP_ROOF); g.fillPolygon(rx, ry, 3);
        g.setColor(new Color(120,40,20)); g.drawPolygon(rx, ry, 3);
        g.setColor(SHOP_WALL); g.fillRect(x, y+20, width, height-20);
        g.setColor(new Color(160,120,60));
        for (int i=0;i<4;i++) g.drawLine(x, y+30+i*12, x+width, y+30+i*12);
        g.setColor(WINDOW_COLOR);
        g.fillRect(x+8, y+25, 20, 18); g.fillRect(x+width-28, y+25, 20, 18);
        g.setColor(SHOP_BG);
        g.drawLine(x+18,y+25,x+18,y+43); g.drawLine(x+8,y+34,x+28,y+34);
        g.drawLine(x+width-18,y+25,x+width-18,y+43); g.drawLine(x+width-28,y+34,x+width-8,y+34);
        g.setColor(DOOR_COLOR); g.fillRect(x+width/2-10, y+45, 20, height-65);
        g.setColor(new Color(200,150,80)); g.fillOval(x+width/2+5, y+52, 4, 4);
        g.setColor(SIGN_COLOR); g.fillRect(x+width/2-25, y-5, 50, 18);
        g.setColor(SHOP_BG); g.setFont(FontHelper.bold(8));
        g.drawString("SHOP", x+width/2-12, y+8);
        g.drawRect(x, y+20, width, height-20);
        if (interactable) {
            g.setColor(new Color(255,255,255,200));
            g.setFont(FontHelper.plain(9));
            g.drawString("กด E เพื่อเข้าร้าน", x+5, y+height+12);
        }
    }

    public void renderShopUI(Graphics2D g, Player player, int sw, int sh) {
        if (!isOpen) return;
        g.setColor(new Color(0,0,0,160)); g.fillRect(0,0,sw,sh);
        panelW=520; panelH=440;
        panelX=sw/2-panelW/2; panelY=sh/2-panelH/2;
        g.setColor(new Color(30,20,10)); g.fillRoundRect(panelX,panelY,panelW,panelH,8,8);
        g.setColor(new Color(160,120,50)); g.drawRoundRect(panelX,panelY,panelW,panelH,8,8);

        g.setColor(new Color(255,200,50)); g.setFont(FontHelper.bold(16));
        g.drawString(shopName, panelX+20, panelY+30);
        g.setColor(new Color(255,215,0)); g.setFont(FontHelper.bold(14));
        g.drawString("เงิน: "+player.getGold()+"G", panelX+panelW-160, panelY+30);

        int ty=panelY+46, th=28;
        tabSeed = new Rectangle(panelX+12,  ty, 135, th);
        tabTool = new Rectangle(panelX+155, ty, 135, th);
        tabSell = new Rectangle(panelX+298, ty, 110, th);
        drawTab(g, tabSeed, "1  ซื้อเมล็ด",   mode==ShopMode.BUY_SEEDS);
        drawTab(g, tabTool, "2  ซื้ออุปกรณ์", mode==ShopMode.BUY_TOOLS);
        drawTab(g, tabSell, "3  ขายผัก",       mode==ShopMode.SELL);

        g.setColor(new Color(110,110,110)); g.setFont(FontHelper.plain(10));
        g.drawString("คลิกแถบหรือกด 1/2/3 เพื่อเปลี่ยนหมวด", panelX+420, panelY+65);

        g.setColor(new Color(18,11,4));
        g.fillRect(panelX+10, panelY+82, panelW-20, panelH-118);

        itemRowBounds.clear();
        if      (mode==ShopMode.BUY_SEEDS) renderSeedShop (g, player, panelX+10, panelY+87);
        else if (mode==ShopMode.BUY_TOOLS) renderToolShop (g, player, panelX+10, panelY+87);
        else                               renderSellShop  (g, player, panelX+10, panelY+87);

        g.setColor(new Color(130,130,130)); g.setFont(FontHelper.plain(10));
        g.drawString("E / ESC = ปิด  |  คลิกรายการเพื่อซื้อ/ขาย  |  ENTER = ดำเนินการรายการแรก", panelX+12, panelY+panelH-10);
    }

    private void drawTab(Graphics2D g, Rectangle r, String label, boolean active) {
        g.setColor(active ? new Color(155,115,48) : new Color(50,37,15));
        g.fillRoundRect(r.x, r.y, r.width, r.height, 6, 6);
        g.setColor(active ? new Color(255,225,70) : new Color(130,110,65));
        g.drawRoundRect(r.x, r.y, r.width, r.height, 6, 6);
        g.setColor(active ? new Color(255,230,80) : new Color(155,135,85));
        g.setFont(FontHelper.bold(11));
        g.drawString(label, r.x+8, r.y+19);
    }

    private void renderSeedShop(Graphics2D g, Player player, int ox, int oy) {
        int row=0;
        for (Seed seed : seedsForSale) {
            int sy=oy+row*36;
            boolean ok = player.getGold()>=seed.getBuyPrice();
            int owned = player.hasItem(seed.getItemName())
                        ? player.getInventory().get(seed.getItemName()).getQuantity() : 0;
            Rectangle rr = new Rectangle(ox+4, sy, panelW-22, 32);
            itemRowBounds.add(rr);
            g.setColor(ok ? new Color(52,40,16) : new Color(33,23,12));
            g.fillRect(rr.x,rr.y,rr.width,rr.height);
            g.setColor(ok ? new Color(115,86,38) : new Color(60,44,18));
            g.drawRect(rr.x,rr.y,rr.width,rr.height);

            g.setFont(FontHelper.emojiBig(13));
            g.setColor(ok ? new Color(240,220,150) : new Color(115,100,70));
            g.drawString(seed.getIconEmoji(), ox+13, sy+17);

            g.setFont(FontHelper.bold(12));
            g.setColor(ok ? new Color(240,220,150) : new Color(115,100,70));
            g.drawString(seed.getItemName(), ox+34, sy+16);

            g.setFont(FontHelper.plain(10));
            g.setColor(new Color(130,190,130));
            g.drawString("เติบโต "+seed.getDaysToGrow()+" วัน", ox+34, sy+27);

            g.setFont(FontHelper.bold(11));
            g.setColor(new Color(255,215,0));
            g.drawString(seed.getBuyPrice()+"G", ox+345, sy+16);

            g.setFont(FontHelper.plain(10));
            g.setColor(new Color(130,190,255));
            g.drawString("มี:"+owned, ox+415, sy+16);
            row++;
        }
    }

    private void renderToolShop(Graphics2D g, Player player, int ox, int oy) {
        int row=0;
        for (Tool tool : toolsForSale) {
            int sy=oy+row*44;
            boolean ok = player.getGold()>=tool.getBuyPrice();
            Rectangle rr = new Rectangle(ox+4, sy, panelW-22, 40);
            itemRowBounds.add(rr);
            g.setColor(ok ? new Color(52,40,16) : new Color(33,23,12));
            g.fillRect(rr.x,rr.y,rr.width,rr.height);
            g.setColor(ok ? new Color(115,86,38) : new Color(60,44,18));
            g.drawRect(rr.x,rr.y,rr.width,rr.height);

            g.setFont(FontHelper.emojiBig(15));
            g.setColor(ok ? new Color(240,220,150) : new Color(115,100,70));
            g.drawString(tool.getIconEmoji(), ox+13, sy+20);

            g.setFont(FontHelper.bold(12));
            g.setColor(ok ? new Color(240,220,150) : new Color(115,100,70));
            g.drawString(tool.getItemName(), ox+38, sy+18);

            g.setFont(FontHelper.plain(10));
            g.setColor(new Color(170,170,170));
            g.drawString(tool.getDescription(), ox+38, sy+32);

            g.setFont(FontHelper.bold(12));
            g.setColor(new Color(255,215,0));
            g.drawString(tool.getBuyPrice()+"G", ox+405, sy+22);
            row++;
        }
    }

    private void renderSellShop(Graphics2D g, Player player, int ox, int oy) {
        int row=0; boolean has=false;
        for (var e : player.getInventory().entrySet()) {
            if (!(e.getValue() instanceof Crop crop) || crop.getQuantity()<=0) continue;
            has=true;
            int sy=oy+row*36;
            Rectangle rr = new Rectangle(ox+4, sy, panelW-22, 32);
            itemRowBounds.add(rr);
            g.setColor(new Color(25,46,25)); g.fillRect(rr.x,rr.y,rr.width,rr.height);
            g.setColor(new Color(50,90,50));  g.drawRect(rr.x,rr.y,rr.width,rr.height);

            g.setFont(FontHelper.emojiBig(13));
            g.setColor(new Color(190,255,175));
            g.drawString(crop.getIconEmoji(), ox+13, sy+17);

            g.setFont(FontHelper.bold(12));
            g.setColor(new Color(190,255,175));
            g.drawString(crop.getItemName(), ox+34, sy+16);

            String q = switch(crop.getQuality()){case 3->"[ทอง]";case 2->"[เงิน]";default->"[ธรรมดา]";};
            g.setFont(FontHelper.plain(10));
            g.setColor(new Color(255,215,50));
            g.drawString(q+" x"+crop.getQuantity(), ox+215, sy+14);

            g.setFont(FontHelper.bold(11));
            g.setColor(new Color(100,255,100));
            g.drawString(crop.getSellPrice()+"G/ชิ้น", ox+330, sy+14);
            g.setColor(new Color(255,215,0));
            g.drawString("รวม:"+(crop.getSellPrice()*crop.getQuantity())+"G", ox+330, sy+26);
            row++;
        }
        if (!has) {
            g.setColor(new Color(150,130,90)); g.setFont(FontHelper.plain(13));
            g.drawString("ไม่มีผักในกระเป๋า ไปเก็บเกี่ยวก่อนนะ!", ox+70, oy+85);
        } else {
            g.setColor(new Color(90,240,90)); g.setFont(FontHelper.bold(12));
            g.drawString("คลิกรายการหรือกด ENTER เพื่อขายทั้งหมด", ox+100, oy+row*36+26);
        }
    }

    /** เรียกจาก Game.java เมื่อ mouse click ขณะร้านเปิด */
    public boolean handleClick(int mx, int my, Player player, Consumer<String> notify) {
        if (!isOpen) return false;
        if (tabSeed!=null && tabSeed.contains(mx,my)) { mode=ShopMode.BUY_SEEDS; selectedIndex=0; return true; }
        if (tabTool!=null && tabTool.contains(mx,my)) { mode=ShopMode.BUY_TOOLS; selectedIndex=0; return true; }
        if (tabSell!=null && tabSell.contains(mx,my)) { mode=ShopMode.SELL;       selectedIndex=0; return true; }
        for (int i=0; i<itemRowBounds.size(); i++) {
            if (!itemRowBounds.get(i).contains(mx,my)) continue;
            selectedIndex=i;
            if (mode==ShopMode.BUY_SEEDS) {
                if (buySeed(player,i)) notify.accept("ซื้อ "+seedsForSale.get(i).getItemName()+" แล้ว!");
                else notify.accept("เงินไม่พอ!");
            } else if (mode==ShopMode.BUY_TOOLS) {
                if (buyTool(player,i)) notify.accept("ซื้ออุปกรณ์แล้ว!");
                else notify.accept("เงินไม่พอ!");
            } else {
                int earned=sellAllCrops(player);
                if (earned>0) { player.earnGold(earned); notify.accept("ขายได้ "+earned+"G!"); }
                else notify.accept("ไม่มีผักขาย!");
            }
            return true;
        }
        return false;
    }

    public int sellAllCrops(Player player) {
        int total=0;
        for (var e : player.getInventory().entrySet())
            if (e.getValue() instanceof Crop c && c.getQuantity()>0) { total+=c.getSellPrice()*c.getQuantity(); c.setQuantity(0); }
        return total;
    }
    public boolean buySeed(Player player, int i) {
        if (i<0||i>=seedsForSale.size()) return false;
        Seed s=seedsForSale.get(i);
        if (!player.spendGold(s.getBuyPrice())) return false;
        player.addItem(new Seed(s.getCropType())); player.log("ซื้อ "+s.getItemName()); return true;
    }
    public boolean buyTool(Player player, int i) {
        if (i<0||i>=toolsForSale.size()) return false;
        Tool t=toolsForSale.get(i);
        if (!player.spendGold(t.getBuyPrice())) return false;
        player.addItem(new Tool(t.getToolType())); player.log("ซื้อ "+t.getItemName()); return true;
    }

    @Override public void interact(String a) { if(a.equals("open"))isOpen=true; else if(a.equals("close"))isOpen=false; }
    @Override public String getInteractionHint() { return "กด E เพื่อเข้าร้านค้า"; }
    @Override public boolean isInteractable()    { return interactable; }

    public boolean isOpen()   { return isOpen; }
    public ShopMode getMode() { return mode; }
    public void setMode(ShopMode m) { mode=m; selectedIndex=0; }
    public Rectangle getBounds() { return new Rectangle(x,y,width,height); }
    public List<Seed> getSeedsForSale() { return seedsForSale; }
    public List<Tool> getToolsForSale() { return toolsForSale; }
    public int getSelectedIndex()       { return selectedIndex; }
}
