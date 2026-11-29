package com.slatcut.cutting.service;

import com.slatcut.cutting.config.ImportValidationException;
import com.slatcut.cutting.domain.InventoryBatch;
import com.slatcut.cutting.domain.SlatMaterial;
import com.slatcut.cutting.dto.ImportRowError;
import com.slatcut.cutting.dto.ImportSkippedRows;
import com.slatcut.cutting.dto.InventoryImportResult;
import com.slatcut.cutting.repository.InventoryBatchRepository;
import com.slatcut.cutting.repository.SlatMaterialRepository;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.CellValue;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Nhập ảnh chụp tồn kho từ file Excel (view SAP "v_mchb_batch_stock"): mỗi tổ hợp (mã thanh nan, độ
 * dài) trong file ghi đè số thanh đang lưu, tổ hợp vắng mặt bị đưa về 0.
 *
 * <p>File xuất thô từ SAP chứa tồn kho của mọi nhà máy và mọi loại vật tư (kg, m², tấm…), kể cả dòng
 * không có độ dài lô. Những dòng nằm ngoài phạm vi hệ thống bị BỎ QUA và đếm theo lý do, không làm hủy
 * lượt nhập: dòng của nhà máy khác ({@link ImportPlantFilter}), mã vật tư chưa có trong danh mục thanh
 * nan, đơn vị tính không phải mét, không có độ dài lô hợp lệ, và tổng mét không chia hết cho độ dài.
 * Lỗi dữ liệu thật của một dòng thanh nan (thiếu mã, thiếu tên, tổng mét âm…) vẫn làm hủy cả lượt.
 *
 * <p>Danh mục thanh nan do luồng nhập định mức tạo ra; luồng này KHÔNG tạo mã mới. Nhờ vậy nhập tồn kho
 * trước định mức không còn sinh ra mã kẹt ở nhóm "Khác" — mọi dòng sẽ bị bỏ qua và lượt nhập báo lỗi.
 */
@Service
public class InventoryImportService {

    /** Không private: {@link ImportTemplateService} đối chiếu cột của file mẫu với danh sách này lúc khởi động. */
    static final List<String> REQUIRED_COLUMNS =
            List.of("material", "material_description", "batch", "unrestricted");

    /** Cột đơn vị tính — tùy chọn; vắng mặt thì coi mọi dòng tính bằng mét như file đã lọc sẵn. */
    static final String OPTIONAL_UNIT_COLUMN = "base_unit";

    static final String METRE_UNIT = "M";

    static final String SKIP_NOT_SLAT = "Mã vật tư chưa có trong danh mục thanh nan (không thuộc định mức nào)";
    static final String SKIP_NOT_METRE = "Đơn vị tính không phải mét";
    static final String SKIP_NO_LENGTH =
            "Không có độ dài lô hợp lệ (cột batch trống, bằng 0 hoặc không phải số nguyên dương)";
    static final String SKIP_NOT_DIVISIBLE = "Tổng mét tồn không chia hết cho độ dài lô";

    private final SlatMaterialRepository slatMaterialRepository;
    private final InventoryBatchRepository inventoryBatchRepository;
    private final ImportPlantFilter plantFilter;

    public InventoryImportService(
            SlatMaterialRepository slatMaterialRepository,
            InventoryBatchRepository inventoryBatchRepository,
            ImportPlantFilter plantFilter) {
        this.slatMaterialRepository = slatMaterialRepository;
        this.inventoryBatchRepository = inventoryBatchRepository;
        this.plantFilter = plantFilter;
    }

    @Transactional
    public InventoryImportResult importFromExcel(MultipartFile file) {
        Map<Long, SlatMaterial> catalog = new HashMap<>();
        for (SlatMaterial material : slatMaterialRepository.findAll()) {
            catalog.put(material.getSlatMaterial(), material);
        }
        ParseOutcome outcome = parseAndValidate(file, catalog.keySet());
        List<ParsedRow> rows = outcome.rows();

        // File có dữ liệu mà không dòng nào dùng được thì dừng: đi tiếp sẽ đưa TOÀN BỘ tồn kho về 0.
        // Trường hợp hay gặp nhất là nhập tồn kho khi danh mục thanh nan còn trống (chưa nhập định mức).
        if (rows.isEmpty() && !outcome.skipped().isEmpty()) {
            throw new ImportValidationException(List.of(new ImportRowError(
                    1,
                    "Không có dòng tồn kho nào nhập được, mọi dòng đều bị bỏ qua (" + describe(outcome.skipped())
                            + "). Tồn kho chỉ nhận mã thanh nan đã có trong danh mục: nếu chưa nhập định mức"
                            + " thì hãy nhập định mức trước.")));
        }

        // Một mã thanh nan có thể tồn tại ở nhiều kho (nhiều dòng trùng (material, batch) trong cùng
        // file) — cộng dồn số thanh của các dòng đó thành một lô duy nhất, không coi là lỗi.
        Map<RawKey, Integer> quantityByKey = new LinkedHashMap<>();
        for (ParsedRow row : rows) {
            RawKey key = new RawKey(row.material(), row.doDaiThanhMm());
            quantityByKey.merge(key, row.soThanh(), Integer::sum);
        }

        Set<BatchKey> fileKeys = new HashSet<>();
        for (Map.Entry<RawKey, Integer> entry : quantityByKey.entrySet()) {
            RawKey key = entry.getKey();
            SlatMaterial material = catalog.get(key.material());
            upsertInventoryBatch(material, key.doDaiThanhMm(), entry.getValue());
            fileKeys.add(new BatchKey(material.getId(), key.doDaiThanhMm()));
        }

        int mergedRowCount = rows.size() - quantityByKey.size();
        int zeroedOut = zeroOutMissingBatches(fileKeys);
        return new InventoryImportResult(
                rows.size(), zeroedOut, mergedRowCount, ImportSkippedRows.from(outcome.skipped()));
    }

    private static String describe(Map<String, Integer> skipped) {
        StringBuilder text = new StringBuilder();
        skipped.forEach((reason, count) -> {
            if (!text.isEmpty()) {
                text.append("; ");
            }
            text.append(count).append(" dòng: ").append(reason.toLowerCase());
        });
        return text.toString();
    }

    private ParseOutcome parseAndValidate(MultipartFile file, Set<Long> catalogCodes) {
        try (InputStream inputStream = file.getInputStream();
                Workbook workbook = WorkbookFactory.create(inputStream)) {
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();
            Sheet sheet = workbook.getSheetAt(0);
            Map<String, Integer> columnIndex = readHeader(sheet.getRow(0));

            List<ParsedRow> rows = new ArrayList<>();
            List<ImportRowError> errors = new ArrayList<>();
            Map<String, Integer> skipped = new LinkedHashMap<>();

            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null || isBlankRow(row)) {
                    continue;
                }
                String skipReason = parseRow(row, columnIndex, r + 1, evaluator, catalogCodes, rows, errors);
                if (skipReason != null) {
                    skipped.merge(skipReason, 1, Integer::sum);
                }
            }

            if (!errors.isEmpty()) {
                throw new ImportValidationException(errors);
            }
            return new ParseOutcome(rows, skipped);
        } catch (ImportValidationException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new ImportValidationException(
                    List.of(new ImportRowError(1, "File Excel không đọc được hoặc không hợp lệ: " + e.getMessage())));
        }
    }

    /**
     * Đọc một dòng. Thứ tự kiểm có chủ ý: các phép LỌC phạm vi (nhà máy, mã có phải thanh nan, đơn vị)
     * đứng trước kiểm lỗi, vì dòng vật tư khác trong file thô thường thiếu hoặc lệch đúng những cột mà
     * dòng thanh nan bắt buộc phải có — báo lỗi cho chúng sẽ làm hủy cả file vì dòng không liên quan.
     *
     * @return lý do khi dòng bị bỏ qua; {@code null} khi dòng được nhận hoặc có lỗi (lỗi ghi vào {@code errors})
     */
    private String parseRow(
            Row row,
            Map<String, Integer> col,
            int excelRowNumber,
            FormulaEvaluator evaluator,
            Set<Long> catalogCodes,
            List<ParsedRow> rows,
            List<ImportRowError> errors) {
        Integer plantCol = plantFilter.plantColumn(col);
        if (plantCol != null && plantFilter.isOtherPlant(readString(row, plantCol, evaluator))) {
            return plantFilter.otherPlantReason();
        }

        List<String> rowErrors = new ArrayList<>();

        String materialRaw = readString(row, col.get("material"), evaluator);
        Long material = null;
        if (materialRaw == null || materialRaw.isBlank()) {
            rowErrors.add("Thiếu mã thanh nan (material)");
        } else {
            try {
                material = Long.parseLong(materialRaw);
            } catch (NumberFormatException e) {
                rowErrors.add("Mã thanh nan không hợp lệ: " + materialRaw);
            }
        }
        if (material != null && !catalogCodes.contains(material)) {
            return SKIP_NOT_SLAT;
        }

        Integer unitCol = col.get(OPTIONAL_UNIT_COLUMN);
        String unit = unitCol == null ? null : readString(row, unitCol, evaluator);
        if (unit != null && !unit.isBlank() && !unit.equalsIgnoreCase(METRE_UNIT)) {
            return SKIP_NOT_METRE;
        }

        String materialName = readString(row, col.get("material_description"), evaluator);
        if (materialName == null || materialName.isBlank()) {
            rowErrors.add("Thiếu tên thanh nan (material_description)");
        }

        // Cột nguồn thật (SAP) là "batch" (độ dài, mm) và "unrestricted" (tổng mét tồn) —
        // không phải "do_dai_thanh_mm"/"so_thanh" như file CSV đã qua xử lý dùng để phân tích.
        // so_thanh = unrestricted (mét) * 1000 / batch (mm). Lô không mang độ dài (batch "0000" ở các kho
        // vật tư rời) không cắt được nên bị bỏ qua, không phải lỗi.
        Double lengthRaw = readNumeric(row, col.get("batch"), evaluator);
        Integer doDaiThanhMm = null;
        String skipReason = null;
        if (lengthRaw == null || lengthRaw <= 0 || lengthRaw != Math.floor(lengthRaw)) {
            skipReason = SKIP_NO_LENGTH;
        } else {
            doDaiThanhMm = lengthRaw.intValue();
        }

        Double totalMetersRaw = readNumeric(row, col.get("unrestricted"), evaluator);
        Integer soThanh = null;
        if (totalMetersRaw == null) {
            rowErrors.add("Thiếu hoặc sai định dạng tổng mét tồn (unrestricted)");
        } else if (totalMetersRaw < 0) {
            rowErrors.add("Tổng mét tồn không được âm: " + totalMetersRaw);
        } else if (doDaiThanhMm != null) {
            double computed = totalMetersRaw * 1000 / doDaiThanhMm;
            if (Math.abs(computed - Math.round(computed)) > 0.01) {
                skipReason = SKIP_NOT_DIVISIBLE;
            } else {
                soThanh = (int) Math.round(computed);
            }
        }

        if (!rowErrors.isEmpty()) {
            rowErrors.forEach(msg -> errors.add(new ImportRowError(excelRowNumber, msg)));
            return null;
        }
        if (skipReason != null) {
            return skipReason;
        }

        rows.add(new ParsedRow(material, doDaiThanhMm, soThanh));
        return null;
    }

    private void upsertInventoryBatch(SlatMaterial material, Integer doDaiThanhMm, Integer soThanh) {
        InventoryBatch entity = inventoryBatchRepository
                .findBySlatMaterial_IdAndDoDaiThanhMm(material.getId(), doDaiThanhMm)
                .orElseGet(InventoryBatch::new);
        entity.setSlatMaterial(material);
        entity.setDoDaiThanhMm(doDaiThanhMm);
        entity.setSoThanh(soThanh);
        inventoryBatchRepository.save(entity);
    }

    private int zeroOutMissingBatches(Set<BatchKey> fileKeys) {
        int zeroedOut = 0;
        for (InventoryBatch batch : inventoryBatchRepository.findAll()) {
            BatchKey key = new BatchKey(batch.getSlatMaterial().getId(), batch.getDoDaiThanhMm());
            if (!fileKeys.contains(key) && batch.getSoThanh() != 0) {
                batch.setSoThanh(0);
                inventoryBatchRepository.save(batch);
                zeroedOut++;
            }
        }
        return zeroedOut;
    }

    private Map<String, Integer> readHeader(Row headerRow) {
        if (headerRow == null) {
            throw new ImportValidationException(List.of(new ImportRowError(1, "File không có dòng tiêu đề")));
        }

        Map<String, Integer> index = new HashMap<>();
        for (Cell cell : headerRow) {
            if (cell.getCellType() == CellType.STRING) {
                index.put(cell.getStringCellValue().trim(), cell.getColumnIndex());
            }
        }

        List<ImportRowError> missing = REQUIRED_COLUMNS.stream()
                .filter(name -> !index.containsKey(name))
                .map(name -> new ImportRowError(1, "Thiếu cột bắt buộc: " + name))
                .toList();
        if (!missing.isEmpty()) {
            throw new ImportValidationException(missing);
        }
        return index;
    }

    private boolean isBlankRow(Row row) {
        for (Cell cell : row) {
            if (cell.getCellType() != CellType.BLANK) {
                return false;
            }
        }
        return true;
    }

    private String readString(Row row, int colIndex, FormulaEvaluator evaluator) {
        Cell cell = row.getCell(colIndex);
        if (cell == null) {
            return null;
        }
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            case FORMULA -> stringFromValue(evaluator.evaluate(cell));
            default -> null;
        };
    }

    private Double readNumeric(Row row, int colIndex, FormulaEvaluator evaluator) {
        Cell cell = row.getCell(colIndex);
        if (cell == null) {
            return null;
        }
        return switch (cell.getCellType()) {
            case NUMERIC -> cell.getNumericCellValue();
            case STRING -> parseDoubleOrNull(cell.getStringCellValue());
            case FORMULA -> numericFromValue(evaluator.evaluate(cell));
            default -> null;
        };
    }

    private String stringFromValue(CellValue value) {
        return switch (value.getCellType()) {
            case STRING -> value.getStringValue().trim();
            case NUMERIC -> String.valueOf((long) value.getNumberValue());
            default -> null;
        };
    }

    private Double numericFromValue(CellValue value) {
        return value.getCellType() == CellType.NUMERIC ? value.getNumberValue() : null;
    }

    private Double parseDoubleOrNull(String value) {
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private record ParseOutcome(List<ParsedRow> rows, Map<String, Integer> skipped) {}

    private record ParsedRow(Long material, Integer doDaiThanhMm, Integer soThanh) {}

    private record BatchKey(Long slatMaterialId, Integer doDaiThanhMm) {}

    private record RawKey(Long material, Integer doDaiThanhMm) {}
}
