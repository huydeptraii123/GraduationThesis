package com.slatcut.cutting.dto;

import java.util.List;

/** @param skippedRows dòng bị bỏ qua theo lý do (hiện chỉ có dòng của nhà máy khác); rỗng khi không bỏ dòng nào */
public record BomImportResult(int totalRowsImported, List<ImportSkippedRows> skippedRows) {}
