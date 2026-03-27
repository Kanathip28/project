package interfaces;

/**
 * Interface: Sellable
 * สิ่งที่สามารถขายได้ในร้านค้า
 */
public interface Sellable {
    int getSellPrice();
    String getItemName();
    int getQuantity();
    void setQuantity(int qty);
}
