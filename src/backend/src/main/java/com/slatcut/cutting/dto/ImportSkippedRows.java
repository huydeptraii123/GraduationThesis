package com.slatcut.cutting.dto;

import java.util.List;
import java.util.Map;

/**
 * Số dòng trong file bị bỏ qua (không nhập, nhưng cũng không làm hỏng lượt nhập) theo từng lý do. Khác
 * {@link ImportRowError}: dòng lỗi làm hủy cả lượt nhập, còn dòng bị bỏ qua là dòng nằm ngoài phạm vi
 * hệ thống — chẳng hạn của nhà máy khác hay vật tư không phải thanh nan trong file xuất thô từ SAP.
 */
public record ImportSkippedRows(String reason, int count) {

    /** Giữ thứ tự lý do theo lần đầu gặp trong file (map đầu vào nên là {@code LinkedHashMap}). */
    public static List<ImportSkippedRows> from(Map<String, Integer> countsByReason) {
        return countsByReason.entrySet().stream()
                .map(entry -> new ImportSkippedRows(entry.getKey(), entry.getValue()))
                .toList();
    }
}
