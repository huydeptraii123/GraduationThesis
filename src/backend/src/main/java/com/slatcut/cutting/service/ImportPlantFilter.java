package com.slatcut.cutting.service;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Lọc dòng theo nhà máy cho cả ba luồng nhập Excel. Hệ thống lập kế hoạch cắt cho MỘT nhà máy
 * ({@code slatcut.import.plant}, mặc định 1111), trong khi file xuất từ SAP có thể chứa dữ liệu của
 * nhiều nhà máy: mỗi nhà máy có định mức, đơn hàng và kho riêng, nên trộn chúng sẽ cắt đơn của nhà
 * máy này bằng thanh nan nằm ở kho nhà máy khác.
 *
 * <p>Cột {@code plant} là TÙY CHỌN: file không có cột này (file mẫu, file đã lọc sẵn) được nhập
 * nguyên như trước. Ô nhà máy để trống cũng được nhận, vì không có căn cứ để loại.
 */
@Component
public class ImportPlantFilter {

    static final String PLANT_COLUMN = "plant";

    private final String plant;

    public ImportPlantFilter(@Value("${slatcut.import.plant:1111}") String plant) {
        this.plant = plant.trim();
    }

    public String plant() {
        return plant;
    }

    /** Chỉ số cột nhà máy, hoặc {@code null} khi file không có cột này. */
    public Integer plantColumn(Map<String, Integer> header) {
        return header.get(PLANT_COLUMN);
    }

    /** Dòng thuộc nhà máy khác — ô trống hoặc file không có cột nhà máy thì luôn {@code false}. */
    public boolean isOtherPlant(String plantValue) {
        return plantValue != null && !plantValue.isBlank() && !plantValue.trim().equals(plant);
    }

    /** Lý do hiển thị cho dòng bị bỏ vì thuộc nhà máy khác — dùng chung cho cả ba luồng nhập. */
    public String otherPlantReason() {
        return "Thuộc nhà máy khác (hệ thống đang lập kế hoạch cho nhà máy " + plant + ")";
    }
}
