package interfaces;

/**
 * Interface: Interactable
 * สิ่งที่ตัวละครสามารถโต้ตอบได้
 */
public interface Interactable {
    void interact(String action);
    String getInteractionHint();
    boolean isInteractable();
}
