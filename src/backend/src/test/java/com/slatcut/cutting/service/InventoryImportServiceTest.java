package com.slatcut.cutting.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.slatcut.cutting.AbstractIntegrationTest;
import com.slatcut.cutting.config.ImportValidationException;
import com.slatcut.cutting.domain.InventoryBatch;
import com.slatcut.cutting.domain.SlatGroup;
import com.slatcut.cutting.domain.SlatMaterial;
import com.slatcut.cutting.dto.ImportRowError;
import com.slatcut.cutting.dto.ImportSkippedRows;
import com.slatcut.cutting.dto.InventoryImportResult;
import com.slatcut.cutting.repository.InventoryBatchRepository;
import com.slatcut.cutting.repository.SlatMaterialRepository;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

class InventoryImportServiceTest extends AbstractIntegrationTest {

    private static final Object[] HEADER = {"material", "material_description", "batch", "unrestricted"};

    private static final Path REAL_DATASET = Path.of("..", "..", "dataset", "v_mchb_batch_stock.xlsx");
    private static final Path REAL_BOM_DATASET = Path.of("..", "..", "dataset", "v_door_slats_norm.xlsx");

    /** Bản xuất thô (17/11): mọi nhà máy, mọi vật tư, kể cả lô không có độ dài. */
    private static final Path RAW_DIR = Path.of("..", "..", "dataset", "new data 17-11");

    @Autowired
    private InventoryImportService service;

    @Autowired
    private BomImportService bomImportService;

    @Autowired
    private SlatMaterialRepository slatMaterialRepository;

    @Autowired
    private InventoryBatchRepository inventoryBatchRepository;

    /** Dựng file .xlsx trong bộ nhớ: mỗi Object[] là 1 dòng, phần tử null = ô trống. */
    private MultipartFile excel(Object[]... rows) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
                ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("stock");
            for (int r = 0; r < rows.length; r++) {
                Row row = sheet.createRow(r);
                Object[] values = rows[r];
                for (int c = 0; c < values.length; c++) {
                    Object value = values[c];
                    if (value == null) {
                        continue;
                    }
                    Cell cell = row.createCell(c);
                    if (value instanceof Number number) {
                        cell.setCellValue(number.doubleValue());
                    } else {
                        cell.setCellValue(value.toString());
                    }
                }
            }
            workbook.write(out);
            return new MockMultipartFile(
                    "file",
                    "ton-kho.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    out.toByteArray());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private SlatMaterial persistMaterial(long code, String name, SlatGroup group) {
        SlatMaterial entity = new SlatMaterial();
        entity.setSlatMaterial(code);
        entity.setSlatMaterialName(name);
        entity.setSlatGroup(group);
        return slatMaterialRepository.save(entity);
    }

    /** Mã thanh nan đã có trong danh mục — tồn kho chỉ nhận mã đã có (danh mục do định mức tạo). */
    private SlatMaterial known(long code) {
        return persistMaterial(code, "Nan " + code, SlatGroup.MAIN_SLAT);
    }

    private InventoryBatch persistBatch(SlatMaterial material, int lengthMm, int count) {
        InventoryBatch entity = new InventoryBatch();
        entity.setSlatMaterial(material);
        entity.setDoDaiThanhMm(lengthMm);
        entity.setSoThanh(count);
        return inventoryBatchRepository.save(entity);
    }

    private List<ImportRowError> errorsOf(MultipartFile file) {
        ImportValidationException exception =
                catchThrowableOfType(ImportValidationException.class, () -> service.importFromExcel(file));
        assertThat(exception).isNotNull();
        return exception.getErrors();
    }

    @Test
    void importFromExcel_skipsMaterialsNotInTheCatalogInsteadOfCreatingThem() {
        SlatMaterial material = known(74000001L);

        // Dòng vật tư không phải thanh nan trong file thô thường thiếu cả tên — vẫn chỉ bị bỏ qua, không lỗi.
        InventoryImportResult result = service.importFromExcel(excel(
                HEADER,
                new Object[] {74000001L, "Nan có trong danh mục", 2500, 15},
                new Object[] {74000025L, null, 2500, 15}));

        assertThat(result.totalRowsImported()).isEqualTo(1);
        assertThat(result.zeroedOutCount()).isZero();
        assertThat(result.skippedRows())
                .containsExactly(new ImportSkippedRows(InventoryImportService.SKIP_NOT_SLAT, 1));
        assertThat(slatMaterialRepository.findBySlatMaterial(74000025L)).isEmpty();
        assertThat(inventoryBatchRepository
                        .findBySlatMaterial_IdAndDoDaiThanhMm(material.getId(), 2500)
                        .orElseThrow()
                        .getSoThanh())
                .isEqualTo(6);
    }

    @Test
    void importFromExcel_neverOverwritesNameOrGroupOfExistingMaterial() {
        persistMaterial(74000002L, "Tên gốc trong hệ thống", SlatGroup.MAIN_SLAT);

        service.importFromExcel(excel(HEADER, new Object[] {74000002L, "Tên khác trong file", 2500, 15}));

        SlatMaterial unchanged = slatMaterialRepository.findBySlatMaterial(74000002L).orElseThrow();
        assertThat(unchanged.getSlatMaterialName()).isEqualTo("Tên gốc trong hệ thống");
        assertThat(unchanged.getSlatGroup()).isEqualTo(SlatGroup.MAIN_SLAT);
    }

    @Test
    void importFromExcel_updatesExistingBatchInPlaceKeepingItsId() {
        SlatMaterial material = persistMaterial(74000003L, "Nan có sẵn lô", SlatGroup.MAIN_SLAT);
        InventoryBatch existing = persistBatch(material, 2500, 2);

        service.importFromExcel(excel(HEADER, new Object[] {74000003L, "Nan có sẵn lô", 2500, 15}));

        InventoryBatch updated = inventoryBatchRepository.findById(existing.getId()).orElseThrow();
        assertThat(updated.getSoThanh()).isEqualTo(6);
    }

    @Test
    void importFromExcel_zeroesOutBatchesMissingFromTheFile() {
        SlatMaterial material = persistMaterial(74000004L, "Nan hai độ dài", SlatGroup.MAIN_SLAT);
        persistBatch(material, 2500, 4);
        InventoryBatch disappearing = persistBatch(material, 3000, 7);

        InventoryImportResult result =
                service.importFromExcel(excel(HEADER, new Object[] {74000004L, "Nan hai độ dài", 2500, 15}));

        assertThat(result.zeroedOutCount()).isEqualTo(1);
        assertThat(inventoryBatchRepository
                        .findById(disappearing.getId())
                        .orElseThrow()
                        .getSoThanh())
                .isZero();
    }

    @Test
    void importFromExcel_doesNotCountBatchesAlreadyAtZero() {
        SlatMaterial material = persistMaterial(74000005L, "Nan đã hết", SlatGroup.MAIN_SLAT);
        persistBatch(material, 3000, 0);

        InventoryImportResult result =
                service.importFromExcel(excel(HEADER, new Object[] {74000005L, "Nan đã hết", 2500, 15}));

        assertThat(result.zeroedOutCount()).isZero();
    }

    @Test
    void importFromExcel_withHeaderOnlyZeroesOutEveryExistingBatch() {
        SlatMaterial material = persistMaterial(74000006L, "Nan bị quét sạch", SlatGroup.MAIN_SLAT);
        InventoryBatch batch = persistBatch(material, 2500, 9);

        InventoryImportResult result = service.importFromExcel(excel(HEADER));

        assertThat(result.totalRowsImported()).isZero();
        assertThat(result.zeroedOutCount()).isEqualTo(1);
        assertThat(inventoryBatchRepository.findById(batch.getId()).orElseThrow().getSoThanh())
                .isZero();
    }

    @Test
    void importFromExcel_skipsBlankRowsWithoutCountingThem() {
        known(74000007L);
        known(74000008L);
        InventoryImportResult result = service.importFromExcel(excel(
                HEADER,
                new Object[] {74000007L, "Nan dòng 2", 2500, 15},
                new Object[] {},
                new Object[] {74000008L, "Nan dòng 4", 2500, 15}));

        assertThat(result.totalRowsImported()).isEqualTo(2);
    }

    @Test
    void importFromExcel_acceptsHeaderWithPaddingAndExtraColumnsInAnyOrder() {
        known(74000009L);
        InventoryImportResult result = service.importFromExcel(excel(
                new Object[] {"unrestricted", "ghi_chu", " material ", "batch", "material_description"},
                new Object[] {15, "cột thừa bị bỏ qua", 74000009L, 2500, "Nan đảo cột"}));

        assertThat(result.totalRowsImported()).isEqualTo(1);
        assertThat(slatMaterialRepository.findBySlatMaterial(74000009L)).isPresent();
    }

    @Test
    void importFromExcel_acceptsZeroQuantityAsValidRow() {
        known(74000010L);
        InventoryImportResult result =
                service.importFromExcel(excel(HEADER, new Object[] {74000010L, "Nan tồn 0", 2500, 0}));

        assertThat(result.totalRowsImported()).isEqualTo(1);
        SlatMaterial material = slatMaterialRepository.findBySlatMaterial(74000010L).orElseThrow();
        assertThat(inventoryBatchRepository
                        .findBySlatMaterial_IdAndDoDaiThanhMm(material.getId(), 2500)
                        .orElseThrow()
                        .getSoThanh())
                .isZero();
    }

    @Test
    void importFromExcel_throwsWhenHeaderRowIsMissing() {
        assertThat(errorsOf(excel()))
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.rowNumber()).isEqualTo(1);
                    assertThat(error.message()).contains("dòng tiêu đề");
                });
    }

    @Test
    void importFromExcel_reportsEveryMissingRequiredColumn() {
        MultipartFile file = excel(new Object[] {"material", "batch"}, new Object[] {74000011L, 2500});

        assertThat(errorsOf(file))
                .hasSize(2)
                .allSatisfy(error -> assertThat(error.rowNumber()).isEqualTo(1))
                .extracting(ImportRowError::message)
                .anySatisfy(message -> assertThat(message).contains("material_description"))
                .anySatisfy(message -> assertThat(message).contains("unrestricted"));
    }

    @Test
    void importFromExcel_throwsWhenFileIsNotAnExcelWorkbook() {
        MultipartFile file = new MockMultipartFile(
                "file", "ton-kho.xlsx", "text/plain", "khong phai excel".getBytes(StandardCharsets.UTF_8));

        assertThat(errorsOf(file)).singleElement().satisfies(error -> assertThat(error.message())
                .contains("không đọc được"));
    }

    @Test
    void importFromExcel_reportsErrorsUsingRealExcelRowNumbers() {
        known(74000012L);
        MultipartFile file = excel(
                HEADER,
                new Object[] {74000012L, "Nan hợp lệ", 2500, 15},
                new Object[] {null, "Nan thiếu mã", 2500, 15});

        assertThat(errorsOf(file)).singleElement().satisfies(error -> {
            assertThat(error.rowNumber()).isEqualTo(3);
            assertThat(error.message()).contains("Thiếu mã thanh nan");
        });
    }

    @Test
    void importFromExcel_rejectsUnparsableMaterialCode() {
        MultipartFile file = excel(HEADER, new Object[] {"ABC", "Nan mã chữ", 2500, 15});

        assertThat(errorsOf(file)).singleElement().satisfies(error -> assertThat(error.message())
                .contains("Mã thanh nan không hợp lệ"));
    }

    @Test
    void importFromExcel_rejectsBlankMaterialDescription() {
        known(74000013L);
        MultipartFile file = excel(HEADER, new Object[] {74000013L, "   ", 2500, 15});

        assertThat(errorsOf(file)).singleElement().satisfies(error -> assertThat(error.message())
                .contains("Thiếu tên thanh nan"));
    }

    @Test
    void importFromExcel_skipsRowsWithoutAValidLength() {
        known(74000014L);

        // Lô không mang độ dài (batch "0000" ở kho vật tư rời), độ dài lẻ hoặc không phải số: không cắt được.
        InventoryImportResult result = service.importFromExcel(excel(
                HEADER,
                new Object[] {74000014L, "Nan dài 0", "0000", 15},
                new Object[] {74000014L, "Nan dài lẻ", 2500.5, 15},
                new Object[] {74000014L, "Nan dài chữ", "ABC", 15},
                new Object[] {74000014L, "Nan hợp lệ", 2500, 15}));

        assertThat(result.totalRowsImported()).isEqualTo(1);
        assertThat(result.skippedRows())
                .containsExactly(new ImportSkippedRows(InventoryImportService.SKIP_NO_LENGTH, 3));
    }

    @Test
    void importFromExcel_rejectsNegativeTotalMeters() {
        known(74000016L);
        MultipartFile file = excel(HEADER, new Object[] {74000016L, "Nan tồn âm", 2500, -15});

        assertThat(errorsOf(file)).singleElement().satisfies(error -> assertThat(error.message())
                .contains("không được âm"));
    }

    @Test
    void importFromExcel_skipsRowsWhoseTotalIsNotDivisibleByLength() {
        SlatMaterial material = known(74000017L);

        InventoryImportResult result = service.importFromExcel(excel(
                HEADER,
                new Object[] {74000017L, "Nan lệch số", 2500, 16},
                new Object[] {74000017L, "Nan đúng số", 3000, 15}));

        assertThat(result.totalRowsImported()).isEqualTo(1);
        assertThat(result.skippedRows())
                .containsExactly(new ImportSkippedRows(InventoryImportService.SKIP_NOT_DIVISIBLE, 1));
        assertThat(inventoryBatchRepository.findBySlatMaterial_IdAndDoDaiThanhMm(material.getId(), 2500))
                .isEmpty();
    }

    @Test
    void importFromExcel_toleratesRoundingNoiseBelowThreshold() {
        known(74000018L);
        InventoryImportResult result =
                service.importFromExcel(excel(HEADER, new Object[] {74000018L, "Nan lệch rất nhỏ", 2500, 15.00001}));

        assertThat(result.totalRowsImported()).isEqualTo(1);
        SlatMaterial material = slatMaterialRepository.findBySlatMaterial(74000018L).orElseThrow();
        assertThat(inventoryBatchRepository
                        .findBySlatMaterial_IdAndDoDaiThanhMm(material.getId(), 2500)
                        .orElseThrow()
                        .getSoThanh())
                .isEqualTo(6);
    }

    @Test
    void importFromExcel_sumsQuantitiesOfDuplicateMaterialAndLengthWithinSameFile() {
        known(74000019L);
        InventoryImportResult result = service.importFromExcel(excel(
                HEADER,
                new Object[] {74000019L, "Nan trùng", 2500, 15},
                new Object[] {74000019L, "Nan trùng", 2500, 20}));

        assertThat(result.totalRowsImported()).isEqualTo(2);
        assertThat(result.mergedRowCount()).isEqualTo(1);
        SlatMaterial material = slatMaterialRepository.findBySlatMaterial(74000019L).orElseThrow();
        assertThat(inventoryBatchRepository
                        .findBySlatMaterial_IdAndDoDaiThanhMm(material.getId(), 2500)
                        .orElseThrow()
                        .getSoThanh())
                .isEqualTo(14);
    }

    @Test
    void importFromExcel_sumsThreeOrMoreDuplicateRowsAtOnce() {
        known(74000023L);
        InventoryImportResult result = service.importFromExcel(excel(
                HEADER,
                new Object[] {74000023L, "Nan trùng ba dòng", 2500, 10},
                new Object[] {74000023L, "Nan trùng ba dòng", 2500, 5},
                new Object[] {74000023L, "Nan trùng ba dòng", 2500, 2.5}));

        assertThat(result.totalRowsImported()).isEqualTo(3);
        assertThat(result.mergedRowCount()).isEqualTo(2);
        SlatMaterial material = slatMaterialRepository.findBySlatMaterial(74000023L).orElseThrow();
        assertThat(inventoryBatchRepository
                        .findBySlatMaterial_IdAndDoDaiThanhMm(material.getId(), 2500)
                        .orElseThrow()
                        .getSoThanh())
                .isEqualTo(7);
    }

    @Test
    void importFromExcel_skipsOnlyTheIndivisibleRowOfADuplicateGroup() {
        SlatMaterial material = known(74000024L);

        InventoryImportResult result = service.importFromExcel(excel(
                HEADER,
                new Object[] {74000024L, "Nan trùng", 2500, 15},
                new Object[] {74000024L, "Nan trùng", 2500, 16}));

        assertThat(result.totalRowsImported()).isEqualTo(1);
        assertThat(result.mergedRowCount()).isZero();
        assertThat(result.skippedRows())
                .containsExactly(new ImportSkippedRows(InventoryImportService.SKIP_NOT_DIVISIBLE, 1));
        assertThat(inventoryBatchRepository
                        .findBySlatMaterial_IdAndDoDaiThanhMm(material.getId(), 2500)
                        .orElseThrow()
                        .getSoThanh())
                .isEqualTo(6);
    }

    @Test
    void importFromExcel_collectsEveryErrorOfEveryRowInsteadOfFailingFast() {
        known(74000020L);
        MultipartFile file = excel(
                HEADER,
                new Object[] {null, null, 2500, 15},
                new Object[] {74000020L, "Nan tồn âm", 2500, -15});

        List<ImportRowError> errors = errorsOf(file);

        assertThat(errors).hasSize(3);
        assertThat(errors).filteredOn(error -> error.rowNumber() == 2).hasSize(2);
        assertThat(errors).filteredOn(error -> error.rowNumber() == 3).hasSize(1);
    }

    @Test
    void importFromExcel_writesNothingWhenAnyRowIsInvalid() {
        SlatMaterial material = persistMaterial(74000021L, "Nan không được đụng", SlatGroup.MAIN_SLAT);
        InventoryBatch batch = persistBatch(material, 2500, 4);
        known(74000022L);
        MultipartFile file = excel(
                HEADER,
                new Object[] {74000021L, "Nan không được đụng", 2500, 25},
                new Object[] {74000022L, "Nan lỗi", 2500, -16});

        assertThatThrownBy(() -> service.importFromExcel(file)).isInstanceOf(ImportValidationException.class);

        assertThat(inventoryBatchRepository.findById(batch.getId()).orElseThrow().getSoThanh())
                .isEqualTo(4);
    }

    @Test
    void importFromExcel_importsTheRealInventoryFileConsistently() throws IOException {
        Assumptions.assumeTrue(Files.exists(REAL_DATASET), "Không có file tồn kho thật trên máy này");
        Assumptions.assumeTrue(Files.exists(REAL_BOM_DATASET), "Không có file định mức thật trên máy này");

        // Đúng thứ tự vận hành: định mức tạo danh mục thanh nan, tồn kho chỉ nhận mã đã có trong đó.
        bomImportService.importFromExcel(upload(REAL_BOM_DATASET));
        InventoryImportResult result = service.importFromExcel(upload(REAL_DATASET));

        assertThat(result.totalRowsImported()).isPositive();
        assertThat(inventoryBatchRepository.findAll())
                .hasSize(result.totalRowsImported() - result.mergedRowCount())
                .allSatisfy(batch -> {
                    assertThat(batch.getDoDaiThanhMm()).isPositive();
                    assertThat(batch.getSoThanh()).isNotNegative();
                });
    }

    private static MultipartFile upload(Path path) throws IOException {
        return new MockMultipartFile(
                "file",
                path.getFileName().toString(),
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                Files.readAllBytes(path));
    }

    /** Thêm một cột vào cuối một dòng (tiêu đề hoặc dữ liệu). */
    private static Object[] with(Object[] row, Object value) {
        Object[] out = Arrays.copyOf(row, row.length + 1);
        out[row.length] = value;
        return out;
    }

    @Test
    void importFromExcel_skipsRowsOfOtherPlants() {
        SlatMaterial material = known(74000026L);

        InventoryImportResult result = service.importFromExcel(excel(
                with(HEADER, "plant"),
                with(new Object[] {74000026L, "Nan nhà máy này", 2500, 15}, 1111),
                with(new Object[] {74000026L, "Nan nhà máy khác", 2500, 20}, "1801")));

        assertThat(result.totalRowsImported()).isEqualTo(1);
        assertThat(result.skippedRows()).singleElement().satisfies(skip -> {
            assertThat(skip.reason()).contains("nhà máy khác");
            assertThat(skip.count()).isEqualTo(1);
        });
        assertThat(inventoryBatchRepository
                        .findBySlatMaterial_IdAndDoDaiThanhMm(material.getId(), 2500)
                        .orElseThrow()
                        .getSoThanh())
                .isEqualTo(6);
    }

    @Test
    void importFromExcel_skipsRowsWhoseUnitIsNotMetre() {
        known(74000027L);

        InventoryImportResult result = service.importFromExcel(excel(
                with(HEADER, "base_unit"),
                with(new Object[] {74000027L, "Nan tính bằng mét", 2500, 15}, "M"),
                with(new Object[] {74000027L, "Vật tư tính bằng kg", 3000, 15}, "KG")));

        assertThat(result.totalRowsImported()).isEqualTo(1);
        assertThat(result.skippedRows())
                .containsExactly(new ImportSkippedRows(InventoryImportService.SKIP_NOT_METRE, 1));
    }

    @Test
    void importFromExcel_rejectsAFileWhoseEveryRowIsSkippedAndKeepsTheStock() {
        // Nhập tồn kho khi danh mục chưa có mã nào trong file (chưa nhập định mức): đi tiếp sẽ đưa
        // toàn bộ tồn kho về 0, nên lượt nhập phải dừng và nói rõ cách khắc phục.
        SlatMaterial material = known(74000028L);
        InventoryBatch batch = persistBatch(material, 2500, 4);

        assertThat(errorsOf(excel(HEADER, new Object[] {74000029L, "Nan chưa có định mức", 2500, 15})))
                .singleElement()
                .satisfies(error -> assertThat(error.message()).contains("nhập định mức trước"));
        assertThat(inventoryBatchRepository.findById(batch.getId()).orElseThrow().getSoThanh())
                .isEqualTo(4);
    }

    @Test
    void importFromExcel_importsTheRawMultiPlantInventoryFile() throws IOException {
        Path bom = RAW_DIR.resolve("v_door_slats_norm.xlsx");
        Path stock = RAW_DIR.resolve("v_mchb_batch_stock.xlsx");
        Assumptions.assumeTrue(Files.exists(bom) && Files.exists(stock), "Không có file nhiều nhà máy trên máy này");

        bomImportService.importFromExcel(upload(bom));
        InventoryImportResult result = service.importFromExcel(upload(stock));

        assertThat(result.totalRowsImported()).isPositive();
        assertThat(result.skippedRows())
                .extracting(ImportSkippedRows::reason)
                .contains(InventoryImportService.SKIP_NOT_SLAT, InventoryImportService.SKIP_NO_LENGTH)
                .anySatisfy(reason -> assertThat(reason).contains("nhà máy khác"));
        assertThat(inventoryBatchRepository.findAll()).allSatisfy(batch -> {
            assertThat(batch.getDoDaiThanhMm()).isPositive();
            assertThat(batch.getSoThanh()).isNotNegative();
        });
    }
}
