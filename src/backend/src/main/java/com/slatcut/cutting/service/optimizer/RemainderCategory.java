package com.slatcut.cutting.service.optimizer;

/**
 * Ngưỡng phân loại phần dư sau cắt, theo yêu cầu nghiệp vụ của doanh nghiệp.
 *
 * <p>Chỉ có hai loại phần dư hợp lệ: {@link #DISCARDED} và {@link #RESTOCK}. Phần dư 30cm–3m là
 * vùng cấm — không đủ ngắn để bỏ qua, không đủ dài để tái sử dụng — nên không có hằng nào cho nó:
 * thuật toán không bao giờ cắt một thanh nếu phần dư rơi vào khoảng đó (xem
 * {@link InventoryPool#findRestockFit}), thà báo thiếu vật tư.
 */
public enum RemainderCategory {
    /** < 30cm — chấp nhận bỏ đi, hao tổn nhỏ không đáng kể. */
    DISCARDED,
    /** > 3m — nhập lại kho, chờ ghép với đơn hàng phù hợp sau. */
    RESTOCK;

    /** Dùng lại ở InventoryPool.findNearFit()/findCombination() — cùng ngưỡng "dư dự kiến < 30cm". */
    public static final int DISCARD_THRESHOLD_MM = 300;
    public static final int RESTOCK_THRESHOLD_MM = 3000;

    /**
     * Phần dư 30cm–3m (kể cả đúng 300mm và đúng 3000mm) không thuộc loại nào: nếu tới được đây thì
     * thuật toán đã cắt sai luật, nên dừng hẳn lần chạy thay vì lưu một phương án vi phạm vùng cấm.
     */
    public static RemainderCategory classify(int remainderMm) {
        if (remainderMm < DISCARD_THRESHOLD_MM) {
            return DISCARDED;
        }
        if (remainderMm > RESTOCK_THRESHOLD_MM) {
            return RESTOCK;
        }
        throw new IllegalStateException(
                "Phần dư " + remainderMm + "mm nằm trong vùng cấm 30cm–3m — thuật toán không được tạo ra phần dư này");
    }
}
