package com.slatcut.cutting.dto;

import java.util.List;

/** @param skippedRows dòng bị bỏ qua theo lý do (nhà máy khác, không phải thanh nan, không có độ dài lô…) */
public record InventoryImportResult(
        int totalRowsImported, int zeroedOutCount, int mergedRowCount, List<ImportSkippedRows> skippedRows) {
}
