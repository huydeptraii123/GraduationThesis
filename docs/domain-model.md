# 3.3.1 Mô hình domain (danh sách entity & quan hệ)

Mục này xác định danh sách entity nghiệp vụ và quan hệ giữa chúng ở mức khái niệm, trước khi ánh xạ sang bảng MySQL cụ thể (kiểu dữ liệu, khóa, chỉ mục) ở mục 3.3.2. Các entity được tổng hợp từ ba nguồn dữ liệu thật đã phân tích (`bom_dinh_muc`, `ton_kho_thanh_nan`, `don_hang`, ở `dataset/processed/`).

**Quy ước đặt tên trường**: tên trường ưu tiên **khớp nguyên văn với tên cột trong file dữ liệu thật** (thay vì đặt tên chung rồi ghi chú cột nguồn trong ngoặc) — để đối chiếu entity ↔ dataset trực tiếp, không cần tra ngược. Riêng các entity không xuất phát từ 1 file dữ liệu thật cụ thể (`Role`, `User`, và toàn bộ nhóm `CuttingPlan*`/`ShortageRecord` — đều là kết quả tính toán, không phải dữ liệu import) vẫn giữ tên tiếng Anh generic như cũ, vì không có cột nguồn nào để khớp.

## Danh sách entity

| Entity | Vai trò | Trường chính |
|---|---|---|
| `Role` | Vai trò tài khoản (ADMIN, PLANNER) | `code`, `name` |
| `User` | Tài khoản đăng nhập | `username`, `passwordHash`, `roleId` |
| `Customer` | Khách hàng đặt đơn (nguồn: `don_hang.csv`) | `customer`, `customerName` |
| `DoorProduct` | Mẫu cửa + màu cụ thể (nguồn: `bom_dinh_muc.csv`) | `material`, `doorMaterialName`, `mauSac` (cột `z_mau_sac`, xem quy ước tiền tố `z` ở 3.3.2), `materialGroup` (model cửa) |
| `SlatMaterial` | Loại thanh nan (nguồn: `bom_dinh_muc.csv` + `ton_kho_thanh_nan.csv`, xem lưu ý đặt tên ở dưới) | `slatMaterial`, `slatMaterialName`, `slatGroup` (Nan chính/Nan phụ/Thanh đáy/Ray/Khác) |
| `BomItem` | Định mức: 1 `DoorProduct` cần bao nhiêu đoạn của 1 `SlatMaterial` — thông số do đội kỹ thuật cung cấp trực tiếp (xem 3.3.2) | `widthOffsetM`, `heightOffsetM`, `slatCountSlope`, `slatCountIntercept`, `dinhMucTbMPerBoCua` |
| `InventoryBatch` | Một lô tồn kho: 1 `SlatMaterial` ở 1 độ dài chuẩn, còn bao nhiêu thanh (nguồn: `ton_kho_thanh_nan.csv`) | `doDaiThanhMm`, `soThanh` |
| `SalesOrder` | 1 bộ cửa cụ thể trong 1 lô sản xuất — đơn vị ưu tiên cắt (nguồn: `don_hang.csv`) | `ycsx`, `zItem` (khóa nghiệp vụ), `salesDocument`, `salesOrderItem` (khóa nghiệp vụ thứ hai, dùng để tra cứu/đối chiếu SAP), `lenhSx` (lệnh sản xuất bộ cửa), `zChieuCaoDh`, `zChieuRongDh`, `reqdDeliveryDate`, `approvedPlan` (phương án cắt đã duyệt đơn này, NULL khi đơn còn chờ) |
| `CuttingPlan` | Header 1 lần **duyệt** phương án cắt (lần tính không tạo bản ghi nào) | `runAt`, `status`, `totalWasteM`, `totalStockUsedM`, `scopeCutoffDate`, `scopeOrderCount` |
| `CuttingPlanDetail` | 1 hoặc nhiều phôi tồn kho vật lý **giống nhau** (cùng độ dài, cùng pattern, cùng tập đơn hàng phân bổ) đã dùng trong 1 lần chạy | `patternCode`, `remainderMm`, `remainderType` (DISCARDED/RESTOCK), `stickCount`, `cutLevel` (mức ưu tiên PA1–PA4 đã dùng để cắt), `remainingSticksAfter` (số phôi cùng loại và cùng độ dài còn lại sau lần chạy) |
| `CuttingPlanDetailItem` | Bảng nối: 1 phôi (`CuttingPlanDetail`) phục vụ 1 `SalesOrder` (1 bộ cửa), có thể nhiều dòng/phôi | `cutLengthMm`, `cutQuantity`, `isOriginalOrder` |
| `ShortageRecord` | Ghi nhận thiếu vật tư cho 1 `SlatMaterial` của 1 `SalesOrder` trong 1 lần chạy | `missingQuantity`, `missingLengthM` |
| `CuttingPlanStockSnapshot` | Ảnh chụp tồn kho tại thời điểm bắt đầu 1 lần duyệt, theo từng (`SlatMaterial`, độ dài) | `lengthMm`, `stickCount` |

## Quan hệ giữa các entity

```mermaid
erDiagram
    Role ||--o{ User : "có vai trò"
    Customer ||--o{ SalesOrder : "đặt"
    DoorProduct ||--o{ SalesOrder : "là mẫu cửa của"
    DoorProduct ||--o{ BomItem : "định mức cho"
    SlatMaterial ||--o{ BomItem : "cần dùng trong"
    SlatMaterial ||--o{ InventoryBatch : "tồn kho theo lô"
    SlatMaterial ||--o{ CuttingPlanDetail : "cắt từ"
    CuttingPlan ||--o{ CuttingPlanDetail : "gồm các phôi"
    CuttingPlan ||--o{ ShortageRecord : "phát sinh thiếu hụt"
    CuttingPlanDetail ||--o{ CuttingPlanDetailItem : "chia đoạn cho"
    SalesOrder ||--o{ CuttingPlanDetailItem : "được cắt bởi"
    SalesOrder ||--o{ ShortageRecord : "thiếu vật tư ở"
    SlatMaterial ||--o{ ShortageRecord : "loại thanh thiếu"
    CuttingPlan |o--o{ SalesOrder : "đã duyệt"
    CuttingPlan ||--o{ CuttingPlanStockSnapshot : "chụp tồn kho đầu lần chạy"
    SlatMaterial ||--o{ CuttingPlanStockSnapshot : "tồn kho của loại thanh"
```

Năm điểm cần lưu ý, đều xuất phát từ việc đối chiếu với báo cáo thật PLANNER đang dùng và dữ liệu thật ở `dataset/`, chứ không phải phác thảo domain model ban đầu:

**1. `SalesOrder` không tách header/detail — gộp `SalesOrder`+`SalesOrderLine` (bản trước) thành 1 entity duy nhất, đúng theo grain của `don_hang.csv`.** Đối chiếu toàn bộ 190 dòng dữ liệu thật: `z_chieu_cao_dh`/`z_chieu_rong_dh` (kích thước cửa), `customer`, `reqd_delivery_date` **đều thay đổi tự do giữa các dòng cùng `ycsx`** (ví dụ 1 `ycsx` có tới 5 độ rộng khác nhau, hoặc 3 khách hàng + 3 ngày giao khác nhau) — tức `ycsx` là một **lô sản xuất** gộp nhiều đơn của nhiều khách khác nhau lại để cắt chung, không phải header "1 đơn của 1 khách" như giả định ban đầu. Không có thuộc tính nghiệp vụ nào thực sự dùng chung ổn định ở mức `ycsx` (ngoài chính `ycsx` là một nhãn gộp lô), nên tách bảng header riêng chỉ tạo ra 1 bảng gần như rỗng. Đồng thời xác nhận `total_order_quantity` luôn đúng bằng `z_dien_tich_dh` (diện tích = cao×rộng) ở toàn bộ 190 dòng — mỗi dòng (`ycsx`, `z_item`) luôn là **đúng 1 bộ cửa**, không có khái niệm "số lượng bộ" độc lập trên 1 dòng — nên `SalesOrder` không cần trường `quantity`.

**2. `CuttingPlanDetail` — `SalesOrder` là quan hệ N-N, qua `CuttingPlanDetailItem`, không phải 1-1.** Ở Mức 2 (cắt bội số) và Mức 3 (ghép nối) của thuật toán, một phôi tồn kho có thể đồng thời phục vụ nhiều bộ cửa khác nhau — cột mô tả cách cắt ở báo cáo mức chi tiết theo đơn hàng cần thể hiện rõ **đơn hàng gốc** và **đơn hàng ghép thêm** dùng chung phôi đó. `CuttingPlanDetailItem` là bảng nối mang cờ `isOriginalOrder` để phân biệt hai vai trò này khi hiển thị, cùng `cutLengthMm`/`cutQuantity` cho biết đoạn cắt cụ thể của đơn đó trên phôi.

**3. `CuttingDemand` không phải là entity được lưu trữ.** Nhu cầu cắt (tổ hợp `slatMaterial`, `cutLength`, `quantity`, `dueDate`, `ycsx`/`zItem` — sinh từ `SalesOrder` × `BomItem`) chỉ là đối tượng tạm thời, tính lại mỗi lần chạy thuật toán, không cần bảng riêng: một khi đã có kết quả, nó được phản ánh đầy đủ qua `CuttingPlanDetailItem` (nếu cắt được) hoặc `ShortageRecord` (nếu thiếu vật tư). Lưu `CuttingDemand` như 1 entity sẽ tạo dữ liệu trùng lặp, không có giá trị tra cứu riêng.

**4. `CuttingPlanDetail.stickCount` — gộp nhiều phôi giống nhau thành 1 dòng, thay vì 1 dòng/1 phôi.** Đối chiếu `dataset/processed/ton_kho_thanh_nan.csv`: tồn kho thật lưu song song cả tổng số mét (`ton_m`) **và số lượng thanh** (`so_thanh`), với `ton_m = so_thanh × độ dài` luôn đúng chính xác (không có trường hợp lệch) — chứng tỏ tồn kho luôn là số nguyên lần độ dài chuẩn, và số lượng thanh là đơn vị vận hành thật, không phải mét là đơn vị chính. Điều này khớp với cột mô tả cách cắt ở `docs/requirements-functional.md` ("dùng phôi tồn kho độ dài bao nhiêu, **bao nhiêu phôi**, cắt ra bao nhiêu nan") — khi nhiều phôi cùng pattern cùng phục vụ đúng 1 tập đơn hàng (điển hình ở Mức 2 — cắt bội số, ví dụ "15 thanh 6m cắt đôi" đều phục vụ đúng 1 đơn), báo cáo gộp thành 1 dòng có cột số lượng, không tách 15 dòng riêng. `stickCount` (mặc định 1) chỉ được gộp > 1 khi tất cả các phôi trong nhóm có **cùng `patternCode`, cùng `cutLevel`, và cùng tập `CuttingPlanDetailItem` phân bổ** — bất biến này do tầng Service đảm bảo khi lưu, không có ràng buộc DB nào enforce được.

**5. Đơn hàng mang một trạng thái "đã duyệt" tường minh (`approvedPlan`), thay vì suy ra từ các bảng kết quả.** Bản thiết kế trước đây suy ra "đơn đã xử lý" bằng cách kiểm tra `SalesOrder` đó đã có `CuttingPlanDetailItem`/`ShortageRecord` nào tham chiếu tới hay chưa, và cố ý không thêm cột trạng thái để tránh rủi ro cột bị lệch với dữ liệu thật. Quyết định đó không còn phù hợp khi nhóm chức năng sinh phương án cắt tách làm hai (xem `docs/requirements-functional.md` Nhóm 3), vì ba lý do.

Thứ nhất, **"đã duyệt" là một quyết định nghiệp vụ, không phải một hệ quả phụ của việc có dòng dữ liệu.** Chức năng tính phương án cắt chạy trọn vẹn thuật toán nhưng không ghi gì; nếu trạng thái vẫn suy ra từ sự tồn tại của bản ghi kết quả thì hệ thống không phân biệt được "đơn đã được chốt đưa xuống xưởng" với "đơn mới chỉ được tính thử". Ghi thẳng phương án đã duyệt đơn nào là cách duy nhất diễn đạt đúng sự kiện đó.

Thứ hai, **cách suy ra cũ buộc truy vấn phạm vi phải chép lại luật bỏ qua của bước sinh nhu cầu cắt.** Một đơn không sinh ra nhu cầu cắt nào — mẫu cửa thiếu dòng định mức dùng được — sẽ không để lại `CuttingPlanDetailItem` lẫn `ShortageRecord` sau khi chạy, nên nếu cứ đưa vào phạm vi thì lần chạy sau vẫn thấy nó "chưa xử lý" và nó chiếm chỗ trong hạn mức 70 đơn mãi mãi. Cách duy nhất để tránh là loại nó khỏi phạm vi ngay từ đầu bằng một điều kiện phản chiếu đúng luật bỏ qua đó — nghĩa là cùng một quy tắc nghiệp vụ phải được viết ở hai nơi và giữ đồng bộ thủ công mãi mãi. Trạng thái tường minh không xóa được điều kiện lọc này (đơn thiếu định mức vẫn phải nằm ngoài phạm vi, xem đoạn dưới), nhưng nó tách bạch hai câu hỏi vốn bị trộn làm một: "đơn này đã được chốt chưa" và "đơn này có chạy ra kết quả gì không".

Thứ ba, **rủi ro lệch trạng thái mà quyết định cũ lo ngại đã không còn.** Cột chỉ được ghi ở đúng một chỗ — bước duyệt phương án cắt — và ghi trong **cùng giao dịch** với `CuttingPlan` tương ứng, nên không tồn tại trạng thái trung gian mà cột nói một đằng còn bảng kết quả nói một nẻo. Đây là khác biệt căn bản so với một cột đệm (cache column) được cập nhật rời rạc sau sự kiện. Cột giữ luôn khóa ngoại tới `CuttingPlan` chứ không chỉ một cờ đúng/sai, nhờ vậy trả lời được thêm câu hỏi "đơn này đã được duyệt trong phương án nào" mà cách suy ra cũ phải quét ngược hai bảng con mới ra.

Hệ quả: "nhóm 99" vẫn không cần cột riêng — nó vẫn là cách gọi nghiệp vụ cho tập đơn có `approvedPlan` còn rỗng nhưng nằm ngoài phạm vi t+3/70 đơn tại một thời điểm, suy ra động như cũ. Và đơn hàng **không bị xóa** khi duyệt: các phương án cắt cùng báo cáo thiếu vật tư đã ghi nhận phải truy ngược được về đúng bộ cửa đã sinh ra chúng.

**Đánh đổi cần lưu ý**: Nhóm 1 yêu cầu chức năng có đề cập PLANNER "lọc danh sách đơn hàng theo... trạng thái xử lý". Trạng thái này nay chỉ còn **một phần** là cột thật: việc đơn đã được duyệt hay chưa đọc thẳng từ `approved_plan_id`, nhưng kết quả của đơn đã duyệt là đủ hay thiếu vật tư vẫn phải suy ra từ `cutting_plan_detail_item` và `shortage_record` bằng `EXISTS`/`LEFT JOIN`, còn "đang bị chặn" phải suy ra từ `bom_item` của mẫu cửa. Ở quy mô dữ liệu hiện tại việc này không đáng lo về hiệu năng. Điều cần giữ là ranh giới: chỉ sự kiện "đã duyệt" mới xứng đáng có cột riêng vì nó là một quyết định được ghi tại một thời điểm xác định; đừng thêm cột đệm cho phần kết quả đủ/thiếu, vì phần đó thay đổi theo chính dữ liệu bảng con và sẽ tái tạo đúng rủi ro trạng thái lệch.

**Công thức suy ra "trạng thái xử lý" hiển thị cho PLANNER** (4 giá trị, khớp `requirements-functional.md` Nhóm 1): với đơn có `approved_plan_id` rỗng, "Đang bị chặn" nếu định mức của mẫu cửa chưa đầy đủ — không có dòng nào thuộc nhóm có công thức cắt, có dòng ray thiếu độ trừ chiều cao, hoặc có dòng nan chính nhưng không dòng nào đủ hệ số tính số nan (đơn này không vào được phạm vi xử lý cho tới khi ADMIN bổ sung định mức; điều kiện đầy đủ ở mục "Điều kiện lọc áp cho cả hai chức năng" của `requirements-functional.md` Nhóm 3) — và "Chưa xử lý" nếu ngược lại (kể cả khi mẫu cửa có dòng nan chính thiếu hệ số nằm cạnh một dòng đủ hệ số: dòng đó là profile phụ, được bỏ riêng và không làm đơn bị chặn) — đang chờ tới lượt trong hàng chờ; với đơn đã duyệt, "Đủ vật tư" nếu có ít nhất 1 `CuttingPlanDetailItem` và **không có** `ShortageRecord` nào, "Thiếu vật tư" nếu có **ít nhất 1** `ShortageRecord` (kể cả khi đồng thời cũng có `CuttingPlanDetailItem` cho các loại thanh khác — đủ từng phần vẫn tính là "thiếu vật tư" ở mức tổng quan, chi tiết từng loại thanh xem ở mức chi tiết theo đơn hàng). Bốn giá trị này phủ kín mọi đơn. Hai giá trị sau chỉ có ở đơn đã duyệt và luôn xác định được, vì phạm vi xử lý đã loại sẵn các đơn không sinh được nhu cầu cắt nào (xem đoạn về cột `approved_plan_id` ở mục bảng `sales_order` bên dưới): mọi đơn được duyệt đều để lại ít nhất một `CuttingPlanDetailItem` hoặc một `ShortageRecord`, không có đơn nào "đã duyệt mà rỗng". Tách "Đang bị chặn" khỏi "Chưa xử lý" là yêu cầu vận hành: hai nhóm này trông giống nhau trên danh sách nhưng cần hai hành động khác hẳn — một bên chỉ việc chờ, một bên phải báo ADMIN khai báo định mức thì mới nhúc nhích được.

## Ghi chú khác

- **"Đợt cắt" (đợt rút vật tư)** ở màn hình duyệt phương án cắt — nhóm theo `DoorProduct` (mẫu cửa + màu), tối đa 7 bộ/đợt — **không phải một entity riêng**. Đây là kết quả tính toán tại thời điểm hiển thị/xuất báo cáo (group theo `DoorProduct` trên tập `CuttingPlanDetailItem`/`SalesOrder` của 1 `CuttingPlan`, sắp theo `reqd_delivery_date`), suy ra hoàn toàn từ dữ liệu đã có, nên không cần bảng lưu trữ riêng — tránh phải đồng bộ lại nếu logic nhóm đợt cắt thay đổi sau này.
- `Role` giữ là bảng riêng (không phải enum trên `User`) để mở khả năng bổ sung vai trò mới sau khóa luận mà không cần đổi schema, dù ở phạm vi MVP chỉ có đúng 2 giá trị (ADMIN, PLANNER).
- `BomItem` về bản chất là bảng nối N-N giữa `DoorProduct` và `SlatMaterial`, mang thêm các thuộc tính công thức kỹ thuật (offset, hệ số tính số lượng đoạn) — không cần bảng nối trung gian nào khác.
- **`SlatMaterial` gom dữ liệu từ 2 file có tên cột khác nhau cho cùng 1 khái niệm**: `bom_dinh_muc.csv` gọi là `slat_material`/`slat_material_name`, nhưng `ton_kho_thanh_nan.csv` lại gọi chính khái niệm này là `material`/`material_description` (vì trong SAP, "material" là tên gọi chung cho mọi loại vật tư, không riêng gì thanh nan). Domain model chọn `slatMaterial`/`slatMaterialName` (theo `bom_dinh_muc.csv`) làm tên chuẩn; khi viết `ExcelImportService` cho tồn kho, cần map cột `material`/`material_description` của `ton_kho_thanh_nan.csv` vào đúng 2 trường này — **không được nhầm với `DoorProduct.material`** (cột tên giống nhau nhưng là 2 khái niệm khác nhau ở 2 file).

# 3.3.2 Ánh xạ sang bảng MySQL (ERD chi tiết)

Mục này ánh xạ các entity ở mục 3.3.1 sang bảng MySQL cụ thể: tên bảng, kiểu dữ liệu cột, khóa chính/khóa ngoại, ràng buộc UNIQUE và chỉ mục.

## Quy ước chung

- **Khóa chính**: mọi bảng dùng `id BIGINT AUTO_INCREMENT PRIMARY KEY` (chiến lược `GenerationType.IDENTITY` của Spring Data JPA), không dùng khóa nghiệp vụ (`ycsx`, `customer`,...) làm khóa chính trực tiếp — các trường này vẫn được đánh UNIQUE để đảm bảo tính duy nhất, nhưng để khóa chính là số nguyên tự tăng giúp khóa ngoại ở bảng con nhẹ hơn và không bị ảnh hưởng nếu định dạng khóa nghiệp vụ thay đổi.
- **Tên cột khớp dataset**: với các bảng có nguồn từ 1 file dữ liệu thật (`customer`, `door_product`, `slat_material`, `bom_item`, `inventory_batch`, `sales_order`), tên cột **giữ nguyên văn** theo tên cột trong file CSV/Excel gốc ở `dataset/` (kể cả khi đó là tên viết tắt tiếng Việt như `ycsx`, `z_chieu_cao_dh`, `do_dai_thanh_mm`) — mục đích để đối chiếu cột ↔ dataset trực tiếp khi viết `ExcelImportService`, không cần tra bảng mapping riêng. Các bảng không có nguồn dữ liệu thật (`role`, `app_user`, `cutting_plan` và các bảng con, `shortage_record`) vẫn dùng tên tiếng Anh generic.
- **Đơn vị độ dài**: trường tên kết thúc bằng `_mm` (mm, ví dụ `cut_length_mm`, `do_dai_thanh_mm`) lưu số nguyên (`INT`) — dùng cho các phép tính cắt cần chính xác tuyệt đối, tránh sai số dấu phẩy động khi cộng trừ nhiều đoạn. Trường kết thúc bằng `_m` (mét) có độ chính xác theo mục đích: số liệu tổng hợp/báo cáo như `total_waste_m`, `total_stock_used_m` lưu `DECIMAL(10,2)`; `missing_length_m` lưu `DECIMAL(10,3)` để giữ đủ milimet (xem bảng `shortage_record`); các tham số định mức `width_offset_m`, `height_offset_m` lưu `DECIMAL(6,3)` (xem bảng `bom_item`). Tồn kho (`inventory_batch`) là ngoại lệ — lưu trực tiếp số lượng thanh (`so_thanh`, số nguyên) thay vì tổng mét, xem giải thích ở bảng `inventory_batch`.
- **Tên bảng/cột trùng từ khóa dự trữ của MySQL**: entity `User` ánh xạ sang bảng `app_user` (`USER` là từ khóa dự trữ trong MySQL 8); trường `group` của `SlatMaterial` ánh xạ sang cột `slat_group` (tránh trùng `GROUP BY`).
- **Timestamp**: bảng dữ liệu nền tảng/nghiệp vụ có thể chỉnh sửa qua thời gian (Nhóm 1, Nhóm 2 yêu cầu chức năng) có thêm `created_at`, `updated_at DATETIME`. Bảng lưu kết quả một lần chạy thuật toán (`cutting_plan` và các bảng con) không cần `updated_at` vì chỉ ghi một lần, không có luồng chỉnh sửa sau đó.

## Sơ đồ ERD chi tiết

Sơ đồ dưới đây thể hiện đúng 13 bảng vật lý và các khóa ngoại tương ứng — cùng bộ quan hệ như sơ đồ khái niệm ở 3.3.1, nay gắn với tên bảng/cột thật và đánh dấu khóa chính (PK), khóa ngoại (FK), khóa duy nhất (UK).

```mermaid
erDiagram
    role {
        bigint id PK
        varchar code UK
        varchar name
    }
    app_user {
        bigint id PK
        varchar username UK
        varchar password_hash
        bigint role_id FK
        boolean enabled
    }
    customer {
        bigint id PK
        bigint customer UK
        varchar customer_name
    }
    door_product {
        bigint id PK
        bigint material UK "cùng z_mau_sac"
        varchar door_material_name
        varchar z_mau_sac UK "cùng material"
        varchar material_group "nullable, model cửa"
    }
    slat_material {
        bigint id PK
        bigint slat_material UK "alias material ở ton_kho_thanh_nan"
        varchar slat_material_name
        enum slat_group "5 giá trị, xem chú thích"
    }
    bom_item {
        bigint id PK
        bigint door_product_id FK "cùng slat_material_id"
        bigint slat_material_id FK "cùng door_product_id"
        decimal width_offset_m "nullable, chỉ Nan chính"
        decimal height_offset_m "nullable, chỉ Ray"
        decimal slat_count_slope "nullable, xem chú thích"
        decimal slat_count_intercept "nullable, xem chú thích"
        decimal dinh_muc_tb_m_per_bo_cua "nullable, xem chú thích"
    }
    inventory_batch {
        bigint id PK
        bigint slat_material_id FK "cùng do_dai_thanh_mm"
        int do_dai_thanh_mm UK "cùng slat_material_id"
        int so_thanh
    }
    sales_order {
        bigint id PK
        varchar ycsx UK "cùng z_item"
        int z_item UK "cùng ycsx"
        bigint sales_document UK "cùng sales_order_item, nullable"
        int sales_order_item UK "cùng sales_document, nullable"
        bigint lenh_sx "nullable, lệnh sản xuất bộ cửa"
        bigint customer_id FK
        bigint door_product_id FK
        bigint approved_plan_id FK "nullable, xem chú thích"
        decimal z_chieu_cao_dh
        decimal z_chieu_rong_dh
        date reqd_delivery_date
    }
    cutting_plan {
        bigint id PK
        datetime run_at
        enum status
        decimal total_waste_m
        decimal total_stock_used_m
        date scope_cutoff_date
        int scope_order_count
    }
    cutting_plan_detail {
        bigint id PK
        bigint cutting_plan_id FK
        bigint slat_material_id FK
        int source_length_mm
        varchar pattern_code
        int remainder_mm
        enum remainder_type
        int stick_count "xem chú thích"
        enum cut_level "PA1..PA4, nullable"
        int remaining_sticks_after "nullable"
    }
    cutting_plan_detail_item {
        bigint id PK
        bigint cutting_plan_detail_id FK "cùng sales_order_id"
        bigint sales_order_id FK "cùng cutting_plan_detail_id"
        int cut_length_mm
        int cut_quantity
        boolean is_original_order
    }
    shortage_record {
        bigint id PK
        bigint cutting_plan_id FK "cùng sales_order_id, slat_material_id"
        bigint sales_order_id FK "cùng cutting_plan_id, slat_material_id"
        bigint slat_material_id FK "cùng cutting_plan_id, sales_order_id"
        int missing_quantity
        decimal missing_length_m
    }

    role ||--o{ app_user : "có vai trò"
    customer ||--o{ sales_order : "đặt"
    door_product ||--o{ sales_order : "là mẫu cửa của"
    door_product ||--o{ bom_item : "định mức cho"
    slat_material ||--o{ bom_item : "cần dùng trong"
    slat_material ||--o{ inventory_batch : "tồn kho theo lô"
    slat_material ||--o{ cutting_plan_detail : "cắt từ"
    cutting_plan ||--o{ cutting_plan_detail : "gồm các phôi"
    cutting_plan ||--o{ shortage_record : "phát sinh thiếu hụt"
    cutting_plan_detail ||--o{ cutting_plan_detail_item : "chia đoạn cho"
    sales_order ||--o{ cutting_plan_detail_item : "được cắt bởi"
    sales_order ||--o{ shortage_record : "thiếu vật tư ở"
    slat_material ||--o{ shortage_record : "loại thanh thiếu"
    cutting_plan_stock_snapshot {
        bigint id PK
        bigint cutting_plan_id FK "cùng slat_material_id, do_dai_thanh_mm"
        bigint slat_material_id FK "cùng cutting_plan_id, do_dai_thanh_mm"
        int do_dai_thanh_mm UK "cùng cutting_plan_id, slat_material_id"
        int so_thanh
    }

    cutting_plan |o--o{ sales_order : "đã duyệt"
    cutting_plan ||--o{ cutting_plan_stock_snapshot : "chụp tồn kho đầu lần chạy"
    slat_material ||--o{ cutting_plan_stock_snapshot : "tồn kho của loại thanh"
```

Chú thích `"cùng ..."` trên một cột đánh dấu UK/FK nghĩa là ràng buộc UNIQUE hoặc mục đích của khóa ngoại đó là **composite** (nhiều cột cộng lại), mermaid không có ký hiệu riêng cho UNIQUE nhiều cột nên ghi chú trực tiếp bên cạnh — ví dụ `door_product.material` + `door_product.z_mau_sac` là một UNIQUE tổ hợp (không phải hai UNIQUE riêng lẻ). Chú thích `"nullable"`/`"xem chú thích"` đánh dấu các cột có ràng buộc hoặc quyết định thiết kế cần giải thích thêm ở phần bảng chi tiết bên dưới (không đủ chỗ ghi trực tiếp trên sơ đồ).

## Bảng dữ liệu nền tảng

### `role`
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK |
| code | VARCHAR(20) | NOT NULL, UNIQUE |
| name | VARCHAR(100) | NOT NULL |

### `app_user`
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK |
| username | VARCHAR(50) | NOT NULL, UNIQUE |
| password_hash | VARCHAR(255) | NOT NULL |
| role_id | BIGINT | NOT NULL, FK → `role.id` |
| enabled | BOOLEAN | NOT NULL, DEFAULT TRUE |
| created_at / updated_at | DATETIME | NOT NULL |

`enabled` bổ sung so với danh sách trường chính ở 3.3.1, phục vụ đúng yêu cầu "ADMIN khóa tài khoản PLANNER" ở Nhóm 4 — khóa tài khoản là đổi cờ, không xóa bản ghi.

### `customer`
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK |
| customer | BIGINT | NOT NULL, UNIQUE |
| customer_name | VARCHAR(255) | NOT NULL |
| created_at / updated_at | DATETIME | NOT NULL |

Cột `customer` (mã khách hàng SAP, ví dụ `1000000001`) khớp nguyên văn cột `customer` ở `don_hang.csv`; kiểu `BIGINT` vì toàn bộ giá trị mẫu là số nguyên không có số 0 dẫn đầu.

### `door_product`
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK |
| material | BIGINT | NOT NULL |
| door_material_name | VARCHAR(255) | NOT NULL |
| z_mau_sac | VARCHAR(20) | NOT NULL |
| material_group | VARCHAR(50) | NULL |
| created_at / updated_at | DATETIME | NOT NULL |

UNIQUE (`material`, `z_mau_sac`): xác nhận đúng với dữ liệu thật — cùng 1 `material` có thể tồn tại ở nhiều màu khác nhau (ví dụ `material=90000001` xuất hiện với `z_mau_sac` = `#02`/`#03`/`#05` trong `bom_dinh_muc.csv`), mỗi tổ hợp là một `DoorProduct` riêng.

**`material_group` — mã model cửa, để NULL được.** Đây là cột phân loại mẫu cửa theo dòng sản phẩm (ví dụ các model nan nhôm, nan thép, ray) và là trục của biểu đồ "số bộ cửa theo model" ở báo cáo mức tổng quan. Cột nằm trong file đơn hàng chứ không nằm trong file định mức, trong khi `DoorProduct` có thể được tạo ra từ cả hai luồng nhập — nên một mẫu cửa mới biết tới qua luồng định mức sẽ tạm thời chưa có model, và được điền khi luồng nhập đơn hàng gặp đúng mẫu cửa đó. Vì vậy cột để NULL được, và chỉ được ghi khi đang rỗng — không ghi đè giá trị đã có, đúng nguyên tắc chung của các luồng nhập dữ liệu là không phá bản ghi sẵn có.

**Quy ước đặt tên cho các trường có tiền tố `z` của SAP**: tên cột trong cơ sở dữ liệu giữ nguyên tiền tố theo đúng nguồn (`z_mau_sac`, và sau này `z_item`/`z_chieu_cao_dh`/`z_chieu_rong_dh` ở `sales_order`), nhưng thuộc tính tương ứng trong mã nguồn bỏ tiền tố này (`mauSac`, `item`, `chieuCaoDh`, `chieuRongDh`). Lý do: quy tắc đặt tên thuộc tính của Java (JavaBeans) coi một chữ cái thường đứng trước chữ hoa (`zMauSac`) là trường hợp đặc biệt và suy ra tên thuộc tính thành `ZMauSac`, khiến tên trường trong mã nguồn, tên thuộc tính khi ánh xạ dữ liệu và tên trường trong JSON của API lệch nhau. Bỏ tiền tố ở tầng mã nguồn giúp cả ba thống nhất; ánh xạ ngược về đúng cột nguồn được khai báo tường minh trên từng trường.

### `slat_material`
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK |
| slat_material | BIGINT | NOT NULL, UNIQUE |
| slat_material_name | VARCHAR(255) | NOT NULL |
| slat_group | ENUM('MAIN_SLAT','SUB_SLAT','BOTTOM_BAR','RAIL','OTHER') | NOT NULL |
| created_at / updated_at | DATETIME | NOT NULL |

5 giá trị `slat_group` đối chiếu trực tiếp với `dataset/processed/bom_dinh_muc.csv` cột `slat_group` (5 giá trị thật: Thanh đáy, Nan chính, Nan phụ, Ray, **Khác**). Cột `slat_material`/`slat_material_name` lấy tên theo `bom_dinh_muc.csv` — khi import từ `ton_kho_thanh_nan.csv` phải map từ cột `material`/`material_description` của file đó (xem "Ghi chú khác" ở 3.3.1).

### `bom_item`
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK |
| door_product_id | BIGINT | NOT NULL, FK → `door_product.id` |
| slat_material_id | BIGINT | NOT NULL, FK → `slat_material.id` |
| width_offset_m | DECIMAL(6,3) | NULL |
| height_offset_m | DECIMAL(6,3) | NULL |
| slat_count_slope | DECIMAL(10,6) | NULL |
| slat_count_intercept | DECIMAL(10,4) | NULL |
| dinh_muc_tb_m_per_bo_cua | DECIMAL(10,4) | NULL |
| created_at / updated_at | DATETIME | NOT NULL |

UNIQUE (`door_product_id`, `slat_material_id`): đã đối chiếu toàn bộ 1.860 dòng `dataset/processed/bom_dinh_muc.csv` theo đúng khóa (`material`, `z_mau_sac`, `slat_material`) — 0 trùng lặp, xác nhận ràng buộc này đúng với dữ liệu thật.

**Định mức BOM là thông số kỹ thuật do đội kỹ thuật cung cấp trực tiếp, không phải suy luận thống kê từ dữ liệu lịch sử** (đã xác nhận lại trực tiếp với doanh nghiệp — hướng đi chính thức). Bản thiết kế trước đó tham khảo view nội bộ `v_door_slats_norm` → `v_mps_kc04_slats_demand` (do PLANNER giải thích) để suy ra định mức bằng hồi quy tuyến tính trên dữ liệu lịch sử, kèm cơ chế fallback khi hồi quy không đủ tin cậy (`slat_count_r2 < 0.5`) — cách tiếp cận này chỉ mang tính tạm thời lúc thiết kế do chưa có xác nhận từ đội kỹ thuật, nay đã được thay thế. Vì thông số do kỹ thuật cung cấp luôn được dùng trực tiếp, không cần đánh giá độ tin cậy hay chọn giữa nhiều công thức thay thế, nên đã bỏ khỏi schema: `slat_count_r2` (độ tin cậy hồi quy — không còn ý nghĩa khi không còn hồi quy), `dinh_muc_m_per_m2` (phương án thay thế cho nan chính khi hồi quy không đủ tin cậy — không còn tình huống này), `bo_cua_count` (số lệnh sản xuất lịch sử dùng để đánh giá độ tin cậy định mức suy luận thống kê — không còn cần thiết khi định mức do kỹ thuật quy định trực tiếp). Tóm tắt vai trò các cột còn lại:
- `width_offset_m` (chỉ áp dụng cho nhóm Nan chính), `height_offset_m` (chỉ áp dụng cho nhóm Ray): dùng trực tiếp trong công thức (không phải chỉ tham khảo) — offset trừ vào chiều rộng/chiều cao cửa để ra độ dài cắt thực tế; mỗi loại offset chỉ áp dụng cho đúng 1 nhóm vật tư tương ứng, xem công thức đầy đủ theo từng nhóm ở `docs/sequence-diagrams.md` mục "Công thức tính nhu cầu cắt".
- `slat_count_slope`, `slat_count_intercept`: hệ số kỹ thuật cố định dùng cho Nan chính (số lượng thanh = `slat_count_slope × chiều cao cửa + slat_count_intercept`) — do đội kỹ thuật quy định trực tiếp, dùng thẳng không qua ngưỡng tin cậy nào.
- `dinh_muc_tb_m_per_bo_cua`: dùng khi nhóm vật tư (điển hình nhóm Khác) hoặc một `BomItem` cụ thể **chưa được kỹ thuật cung cấp công thức cắt riêng** — chỉ có tổng độ dài ước tính (mét/bộ cửa), không tách được thành đoạn cắt cụ thể.

**Các cột có trong dữ liệu thật (`v_door_slats_norm.xlsx`) nhưng chủ động không đưa vào schema** vì không dùng trong công thức tính nhu cầu cắt:
- `avg_door_height_m`, `avg_door_width_m`, `total_door_area_m2`, `total_issue_qty_m`: chỉ là số liệu thống kê/trung gian dùng để suy ra định mức ở phía nguồn (thuộc cách tiếp cận thống kê đã thay thế), không cần lưu lại.
- `width_offset_freq`, `height_offset_freq`, `slat_count_n_obs`, `is_pooled_across_colors`, `is_pooled_across_models`: cờ/chỉ số nội bộ phục vụ việc phía nguồn tự tính ra định mức đáng tin hay không (thuộc cách tiếp cận thống kê đã thay thế) — hệ thống của khóa luận chỉ tiêu thụ kết quả cuối (`bom_dinh_muc.csv`) nên không cần các cờ này.
- `slat_uom` (đơn vị tính): luôn là mét trong toàn bộ hệ thống, không cần lưu.
- `plant` (nhà máy): khóa join ở nguồn nhưng hệ thống chỉ phục vụ đúng 1 nhà máy trong phạm vi khóa luận, nên bỏ qua — nếu sau này mở rộng đa nhà máy mới cần thêm cột này vào khóa UNIQUE.

### `inventory_batch`
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK |
| slat_material_id | BIGINT | NOT NULL, FK → `slat_material.id` |
| do_dai_thanh_mm | INT | NOT NULL |
| so_thanh | INT | NOT NULL, DEFAULT 0 |
| created_at / updated_at | DATETIME | NOT NULL |

Đối chiếu dữ liệu thật: `ton_m = so_thanh × độ dài` đúng chính xác ở toàn bộ 2.283 dòng — tồn kho luôn là số nguyên lần độ dài chuẩn, nên lưu trực tiếp số lượng thanh (`so_thanh`) làm nguồn số liệu chính xác tuyệt đối; tổng số mét (nếu cần hiển thị cho PLANNER đúng theo yêu cầu chức năng Nhóm 1) tính lại từ `so_thanh × do_dai_thanh_mm / 1000`, không lưu trùng lặp.

**Đã bỏ trường `stock_status`** (khác với các phiên bản thiết kế trước — từng lưu nhãn hạn dùng tồn kho lấy từ cột `stock_status` của `ton_kho_thanh_nan.csv`, 3 giá trị "Hữu dụng trên 6 tháng"/"3-6 tháng"/"dưới 3 tháng"): xác nhận trực tiếp với doanh nghiệp, thanh nan được sản xuất từ nhôm, **không quản lý hạn sử dụng**. Nhãn "Hữu dụng..." ở dữ liệu nguồn thực chất phản ánh thời điểm giao dịch gần nhất của lô (đã bao lâu kể từ lần sử dụng gần nhất), không phải thông tin nghiệp vụ cần theo dõi cho quy trình cắt — cộng thêm việc trường này đã được xác nhận trước đó là không ảnh hưởng đến thứ tự thuật toán chọn thanh để cắt (thuật toán luôn xử lý theo đúng `reqd_delivery_date`/`ycsx`/`z_item`, không ưu tiên theo hạn dùng), nên loại bỏ hẳn khỏi schema thay vì giữ lại một trường không phục vụ mục đích nghiệp vụ nào.

UNIQUE (`slat_material_id`, `do_dai_thanh_mm`): xác nhận đúng với dữ liệu thật (0 trùng lặp trên (`material`, `do_dai_thanh_mm`) trong toàn bộ 2.283 dòng) — mỗi tổ hợp loại thanh + độ dài chỉ có 1 dòng.

**Có 2 luồng ghi khác bản chất vào `so_thanh`, cần phân biệt rõ (không nên gộp chung là "upsert cộng/trừ" — upsert đúng nghĩa là ghi đè, không phải cộng dồn):**
- **Nhập Excel / chỉnh sửa thủ công** (Nhóm 1 yêu cầu chức năng): `ton_kho_thanh_nan.csv` là một **snapshot** tồn kho tại một thời điểm (giống cách nguồn `v_mchb_batch_stock` được truy vấn), nên đây là **upsert ghi đè đúng nghĩa** — `SET so_thanh = giá trị mới` cho đúng (`slat_material_id`, `do_dai_thanh_mm`), giống hệt cách `sales_order` upsert theo (`ycsx`, `z_item`) ở Nhóm 1. Cần lưu ý thêm: nếu 1 tổ hợp (loại thanh, độ dài) từng có trong lần nhập trước nhưng **biến mất** khỏi snapshot mới (tồn kho về 0, không còn xuất hiện trong file), `ExcelImportService` cần chủ động đưa `so_thanh` dòng đó về 0 — không chỉ upsert những dòng có mặt trong file, tránh để lại số liệu ảo.
- **Thuật toán tự cập nhật khi chạy** (Mức 4, xem `docs/sequence-diagrams.md` mục "2. Luồng tính và duyệt phương án cắt"): đây mới thực sự là **cộng/trừ** (`UPDATE ... SET so_thanh = so_thanh - X` khi tiêu thụ, `UPSERT ... so_thanh = so_thanh + X` khi nhập lại kho phần dư > 3m) — khác bản chất với luồng ghi đè ở trên. UPSERT tạo **dòng mới** (độ dài phần dư chưa từng có trong kho) chỉ cần khởi tạo `so_thanh` bằng đúng số lượng vừa nhập lại; nếu UPSERT cộng thêm vào **dòng đã có sẵn** (trùng đúng độ dài phần dư với một lô đang tồn), cộng dồn `so_thanh` bình thường.

`InventoryPool.load()` chỉ cần `INDEX (slat_material_id)` (đã có sẵn từ UNIQUE phía trên) để nạp toàn bộ lô còn tồn theo từng loại thanh.

## Bảng nghiệp vụ đơn hàng

### `sales_order`
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK |
| ycsx | VARCHAR(20) | NOT NULL |
| z_item | INT | NOT NULL |
| sales_document | BIGINT | NULL |
| sales_order_item | INT | NULL |
| lenh_sx | BIGINT | NULL |
| customer_id | BIGINT | NOT NULL, FK → `customer.id` |
| door_product_id | BIGINT | NOT NULL, FK → `door_product.id` |
| approved_plan_id | BIGINT | NULL, FK → `cutting_plan.id` |
| z_chieu_cao_dh | DECIMAL(6,3) | NOT NULL |
| z_chieu_rong_dh | DECIMAL(6,3) | NOT NULL |
| reqd_delivery_date | DATE | NOT NULL |
| created_at / updated_at | DATETIME | NOT NULL |

UNIQUE (`ycsx`, `z_item`): khóa nghiệp vụ đúng theo grain của `don_hang.csv` — 1 dòng = 1 bộ cửa cụ thể trong 1 lô sản xuất, xác nhận không có `z_item` nào lặp lại trong cùng `ycsx` trên 190 dòng dữ liệu thật.

**UNIQUE (`sales_document`, `sales_order_item`) — khóa nghiệp vụ thứ hai, chỉ phục vụ tra cứu/đối chiếu SAP, không thay đổi thứ tự ưu tiên cắt.** Đối chiếu 190 dòng dữ liệu thật: cặp này cũng phân biệt tuyệt đối (190/190, không trùng), cùng grain với `(ycsx, z_item)` — 1 dòng dữ liệu có cả hai cặp khóa hợp lệ song song, vì `sales_document`/`sales_order_item` là mã đơn hàng khách thật trong SAP còn `ycsx`/`z_item` là mã lô sản xuất nội bộ gộp nhiều đơn khách khác nhau lại để cắt chung (xem điểm 1 ở trên). Thêm cột này để PLANNER tra ngược đúng đơn khách trên SAP khi cần đối chiếu, không phải vì thuật toán cần — thứ tự ưu tiên xử lý của thuật toán sinh phương án cắt vẫn giữ nguyên `(reqd_delivery_date, ycsx, z_item)` như `docs/requirements-functional.md` đã chốt, vì đơn vị "chưa xử lý/đã xử lý" của thuật toán gắn với `SalesOrder` (1 bộ cửa) chứ không phải khái niệm đơn hàng SAP. Cặp cột này để **NULL** được: PLANNER/ADMIN cũng có thể tạo đơn thủ công trực tiếp trên hệ thống (không qua import từ SAP), khi đó không có mã đơn khách SAP để điền — UNIQUE vẫn đúng vì MySQL coi mỗi hàng NULL là phân biệt trong ràng buộc tổ hợp.

**`lenh_sx` — lệnh sản xuất của bộ cửa, để NULL được.** Cột nguồn trong dữ liệu đơn hàng tên là `order`, trùng từ khóa dự trữ của MySQL nên đổi tên khi ánh xạ — cùng lý do với `slat_group` ở trên, và là ngoại lệ thứ hai của quy ước giữ nguyên tên cột nguồn. Đây là mã lệnh sản xuất mà hệ thống nguồn cấp cho từng bộ cửa; khác với `ycsx` (lô sản xuất gộp nhiều bộ) và khác hẳn với "lệnh sản xuất thanh nan" nói tới ở báo cáo thiếu vật tư. Cột này không tham gia khóa nghiệp vụ hay thứ tự ưu tiên, chỉ để in ra báo cáo cho khớp chứng từ mà xưởng đang dùng, nên để NULL được như cặp cột SAP ở trên — đơn tạo thủ công không có mã này.

**`approved_plan_id` — trạng thái "đã duyệt" của đơn, để NULL khi đơn còn chờ.** Đơn có cột này rỗng là đơn còn trong hàng chờ: chức năng tính phương án cắt lấy **toàn bộ** các đơn như vậy, chức năng duyệt lấy tập con của chúng theo quy tắc t+3/tối đa 70 đơn. Khi một phương án được duyệt, mọi đơn trong phạm vi được gán khóa ngoại tới đúng `cutting_plan` đó trong cùng giao dịch, kể cả đơn chỉ nhận kết quả thiếu vật tư. Đơn có định mức mẫu cửa chưa đầy đủ (không có dòng nào tính được, có dòng ray thiếu độ trừ chiều cao, hoặc có dòng nan chính nhưng không dòng nào đủ hệ số tính số nan) thì **không** nằm trong phạm vi nên không được gán và vẫn ở lại hàng chờ — đúng chủ ý, vì đó là đơn **đang bị chặn** chờ bổ sung định mức chứ không phải đơn đã xử lý xong; hệ thống đếm riêng và cảnh báo số đơn này thay vì để nó lẫn vào hàng chờ bình thường. Điều kiện lọc phạm vi viết bằng câu truy vấn nên chỉ kiểm được rằng tham số định mức có tồn tại, không kiểm được giá trị tính ra — một định mức cho ra 0 đoạn cắt vẫn lọt qua. Vì vậy bước duyệt còn một lớp phòng vệ cuối: đơn nào lọt vào phạm vi mà rốt cuộc không để lại một lát cắt lẫn một dòng thiếu vật tư nào thì **không** được gán, giữ nguyên ở hàng chờ và ghi nhật ký — thà để nó hiện ra còn hơn đánh dấu đã duyệt rồi biến mất khỏi mọi báo cáo. Lý do chọn cột tường minh thay vì suy ra từ các bảng kết quả, xem điểm 5 ở mục 3.3.1. **Đơn đã duyệt là bất biến**: mọi đường ghi dữ liệu đều phải tôn trọng ranh giới này — sửa thủ công bị từ chối, xóa bị từ chối, và luồng nhập hàng loạt giữ nguyên bản ghi rồi báo cảnh báo thay vì ghi đè. Ngoại lệ duy nhất là chức năng đặt lại toàn bộ dữ liệu vận hành, xóa đơn cùng lúc với mọi phương án trỏ tới nó (xem `docs/requirements-functional.md`, Nhóm 4); lịch sử phương án cắt cũng chỉ mất theo cách đó. Riêng việc cột này không bao giờ bị lượt nhập xóa đi là điều kiện tối thiểu: nếu không, mỗi lượt nhập định kỳ sẽ đẩy toàn bộ đơn đã duyệt trở lại hàng chờ và chúng bị cắt lần hai trên tồn kho đã trừ.

`INDEX (reqd_delivery_date)`: cột được lọc (`<= t+3`) và sắp xếp ưu tiên ở mọi lần duyệt phương án cắt — cần chỉ mục riêng để truy vấn phạm vi đợt xử lý không phải quét toàn bảng khi số đơn hàng lịch sử tăng dần theo thời gian. `INDEX (approved_plan_id)`: cột được lọc ở **mọi** lần tính lẫn lần duyệt (`IS NULL`), và là đường tra ngược từ một phương án về các đơn nó đã duyệt.

**Các cột có trong `don_hang.csv` nhưng chưa đưa vào schema** (vì chưa có yêu cầu chức năng nào cần dùng, và có thể suy ra hoặc trùng lặp): `item_description` (đã có ở `door_product`, nơi cũng lưu luôn `material_group`), `z_dien_tich_dh`/`total_order_quantity`/`cumul_confirmed_qty`/`base_unit_of_measure` (luôn bằng đúng diện tích cao×rộng, suy ra được, không lưu trùng), `z_lo_cuon` (2 giá trị TRONG/NGOÀI — hướng cuốn, chưa rõ có ảnh hưởng BOM/cắt hay không), `status`, `planned_order_delivery_date`. Nếu về sau phát hiện cần dùng, bổ sung cột tương ứng, tên khớp nguyên văn dataset như quy ước.

## Bảng kết quả phương án cắt

### `cutting_plan`
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK |
| run_at | DATETIME | NOT NULL |
| status | ENUM('COMPLETED','FAILED') | NOT NULL, DEFAULT 'COMPLETED' |
| total_waste_m | DECIMAL(10,2) | NOT NULL |
| total_stock_used_m | DECIMAL(10,2) | NOT NULL |
| scope_cutoff_date | DATE | NOT NULL |
| scope_order_count | INT | NOT NULL |

**Mỗi dòng là một lần duyệt, không phải một lần tính.** Chức năng tính phương án cắt chạy trọn vẹn thuật toán nhưng không tạo dòng nào ở bảng này, nên lịch sử ở đây đúng bằng lịch sử các quyết định đã chốt — không lẫn các lần chạy thử. `total_stock_used_m` là tổng độ dài các thanh đã cắt trong lần duyệt (không trừ phần dư nhập lại kho), tức mẫu số của tỷ lệ phế theo cách doanh nghiệp tính; khi định nghĩa này thay cho định nghĩa cũ (tổng độ dài thanh trừ phần dư nhập lại kho), một phiên bản di trú đã tính lại cột này cho mọi phương án đã lưu, nên tỷ lệ phế của các phương án cũ cũng hiển thị theo định nghĩa mới; lưu sẵn thay vì cộng lại từ bảng con mỗi lần đọc báo cáo. `scope_order_count` của một dòng đã lưu **không bao giờ bằng 0**: hệ thống từ chối duyệt khi phạm vi rỗng, nên không tồn tại bản ghi lần duyệt nào không chốt lấy một đơn hàng nào.

Không có `updated_at`: một `CuttingPlan` và toàn bộ bảng con được ghi trong đúng 1 transaction, không có luồng chỉnh sửa sau khi lưu. Giá trị `FAILED` mang tính dự phòng (nếu về sau cần một bước xử lý nhiều giai đoạn có thể thất bại giữa chừng); ở phạm vi khóa luận, transaction rollback khi lỗi thì không có dòng nào được lưu, nên hiện tại chỉ `COMPLETED` được set trong thực tế.

### `cutting_plan_detail`
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK |
| cutting_plan_id | BIGINT | NOT NULL, FK → `cutting_plan.id` |
| slat_material_id | BIGINT | NOT NULL, FK → `slat_material.id` |
| source_length_mm | INT | NOT NULL |
| pattern_code | VARCHAR(100) | NOT NULL |
| remainder_mm | INT | NOT NULL, DEFAULT 0 |
| remainder_type | ENUM('DISCARDED','RESTOCK') | NOT NULL |
| stick_count | INT | NOT NULL, DEFAULT 1 |
| cut_level | ENUM('PA1','PA2','PA3','PA4') | NULL |
| remaining_sticks_after | INT | NULL |

`INDEX (cutting_plan_id)`.

**`cut_level` — mức ưu tiên mà thuật toán đã dùng để cắt phôi này.** Bốn giá trị tương ứng bốn mức của thuật toán: khớp gần đúng, cắt bội số, ghép nối, và cắt để lại phần dư nhập kho. Mức này phải được lưu chứ không suy ngược được từ kết quả: một phôi cắt ra đúng một đoạn với phần dư dưới 30cm có thể đến từ mức một (khớp gần đúng ngay) hoặc từ mức ba (ghép nối nhưng đối tác ghép chỉ có một đoạn), và báo cáo gửi xuống xưởng phải nói đúng phương án nào đã được áp dụng. Cột để NULL được vì các phương án đã lưu trước khi bổ sung cột này không có thông tin đó — không suy đoán ngược cho dữ liệu lịch sử.

**`remaining_sticks_after` — số phôi cùng loại và cùng độ dài còn lại trong kho sau lần chạy.** Con số này xuất hiện ở cuối mỗi mệnh đề của cột mô tả cách cắt trong báo cáo. Phải lưu lại thay vì đọc `inventory_batch` lúc xuất báo cáo, vì tồn kho thay đổi hằng ngày: đọc lại thì cùng một phương án xuất ra ở hai thời điểm sẽ cho hai con số khác nhau, trong khi báo cáo đã phát hành xuống xưởng thì phải bất biến. Cũng để NULL được, cùng lý do với `cut_level`.

**`remainder_type` chỉ có hai giá trị.** Phần dư nằm trong khoảng 30cm–3m là vùng cấm nên không có giá trị nào cho nó: cả bốn mức cắt đều chỉ nhận thanh khi phần dư dưới 30cm hoặc trên 3m, hết cách thì báo thiếu vật tư (xem `docs/requirements-functional.md` Nhóm 3). Nếu thuật toán vì lỗi mà tạo ra một phần dư trong vùng cấm, bước phân loại phần dư dừng hẳn lần chạy với một lỗi thay vì lưu phương án vi phạm. Bản thiết kế đầu có giá trị thứ ba cho vùng này; một phiên bản di trú đã thu cột về hai giá trị, và phiên bản đó tự dừng nếu cơ sở dữ liệu còn dòng mang giá trị cũ, thay vì âm thầm sửa dữ liệu. Tử số của tỷ lệ phế chỉ gồm phần dư "bỏ", đúng cách doanh nghiệp tính; một phiên bản di trú trước đó đã tính lại `total_waste_m` của mọi phương án đã lưu theo định nghĩa này.

**`stick_count`: số phôi giống nhau (cùng độ dài nguồn, cùng pattern) được gộp vào 1 dòng.** Khớp với thực tế tồn kho vận hành theo số lượng thanh (`so_thanh` ở `inventory_batch`), không phải 1 dòng/1 thanh; cột mô tả cách cắt ở `requirements-functional.md` cũng tách riêng "bao nhiêu phôi" với cách chia đoạn trên mỗi phôi. Chỉ gộp khi các phôi đó có **cùng pattern, cùng `cut_level`, và cùng tập `CuttingPlanDetailItem` phân bổ** (ví dụ Mức 2 — cắt bội số: "15 thanh 6m cắt đôi" cùng phục vụ 1 đơn → 1 dòng, `stick_count = 15`); nếu các phôi cùng pattern nhưng phục vụ tập đơn khác nhau (ví dụ Mức 3 — ghép nối, mỗi thanh ghép các đơn khác nhau) thì mỗi phôi vẫn phải là 1 dòng riêng (`stick_count = 1`).

**Quyết định thiết kế đáng chú ý: không có khóa ngoại tới `inventory_batch`.** `source_length_mm` copy trực tiếp độ dài phôi tồn kho tại thời điểm cắt, không FK, vì `inventory_batch` là số liệu tổng hợp còn-bao-nhiêu-thanh luôn thay đổi theo thời gian (bị trừ dần trong lúc thuật toán chạy, được cộng thêm khi nhập lại kho phần dư > 3m ở Mức 4) — nếu giữ FK tới đúng dòng `inventory_batch`, lịch sử phương án cắt cũ sẽ bị ảnh hưởng khi dòng đó sau này thay đổi số liệu. Copy giá trị giữ lịch sử phương án cắt bất biến, đúng yêu cầu phi chức năng "kết quả tái lập được".

### `cutting_plan_detail_item`
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK |
| cutting_plan_detail_id | BIGINT | NOT NULL, FK → `cutting_plan_detail.id` |
| sales_order_id | BIGINT | NOT NULL, FK → `sales_order.id` |
| cut_length_mm | INT | NOT NULL |
| cut_quantity | INT | NOT NULL |
| is_original_order | BOOLEAN | NOT NULL |

UNIQUE (`cutting_plan_detail_id`, `sales_order_id`): một bộ cửa chỉ xuất hiện đúng 1 lần trên 1 phôi cụ thể (nhiều đoạn của cùng bộ cửa gộp vào `cut_quantity`, không tách nhiều dòng; vì một dòng `cutting_plan_detail` đại diện cho `stick_count` phôi giống hệt nhau, `cut_quantity` là tổng số đoạn trên cả `stick_count` phôi đó — mỗi phôi mang `cut_quantity / stick_count` đoạn). `INDEX (sales_order_id)` phục vụ truy vấn suy ra **kết quả đủ/thiếu vật tư** của một đơn đã duyệt (điểm 5, mục 3.3.1): kiểm tra tồn tại bản ghi tham chiếu tới `SalesOrder` đó. Bản thân việc đơn đã được duyệt hay chưa không đọc ở đây mà đọc thẳng từ `sales_order.approved_plan_id`.

### `shortage_record`
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK |
| cutting_plan_id | BIGINT | NOT NULL, FK → `cutting_plan.id` |
| sales_order_id | BIGINT | NOT NULL, FK → `sales_order.id` |
| slat_material_id | BIGINT | NOT NULL, FK → `slat_material.id` |
| missing_quantity | INT | NOT NULL |
| missing_length_m | DECIMAL(10,3) | NOT NULL |

UNIQUE (`cutting_plan_id`, `sales_order_id`, `slat_material_id`): trong 1 lần chạy, một bộ cửa chỉ thiếu đúng 1 lần cho 1 loại thanh nan cụ thể. `INDEX (sales_order_id)` dùng cho cùng mục đích suy ra kết quả đủ/thiếu vật tư như ở `cutting_plan_detail_item`.

`missing_length_m` lưu 3 chữ số thập phân, tức đúng tới milimet, khác các cột mét tổng hợp khác. Bảng chỉ lưu TỔNG độ dài thiếu, nên với một bộ cửa thiếu toàn bộ một loại thanh — không cắt được đoạn nào để giữ độ dài — báo cáo phải chia tổng cho `missing_quantity` để biết độ dài đoạn cần cắt bù. Lưu tới centimet thì milimet lẻ mất ngay lúc ghi (3 × 2345mm = 7,035m lưu thành 7,04m, chia ra 2347mm) và báo cáo ghi sai độ dài cần cắt; 3 chữ số thì phép chia luôn ra đúng độ dài gốc. Các dòng ghi trước khi cột được nới vẫn giữ tổng đã làm tròn tới centimet. Phép chia tổng cho số thanh rồi làm tròn tới milimet vẫn khôi phục đúng độ dài đoạn khi sai số của tổng (tối đa 5mm) chia cho số thanh còn dưới nửa milimet — luôn đúng khi thiếu từ 11 thanh trở lên, hoặc khi tổng vốn chẵn centimet; ngoài hai trường hợp đó, độ dài suy ra có thể lệch vài milimet. Màn báo thiếu vật tư, tab tổng quan và tab chi tiết theo đơn hàng không có sẵn độ dài đoạn của dòng thiếu nên luôn suy theo cách này; với dòng ghi từ khi cột đủ milimet, kết quả trùng đúng tổng đã lưu.

### `cutting_plan_stock_snapshot`
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK |
| cutting_plan_id | BIGINT | NOT NULL, FK → `cutting_plan.id` |
| slat_material_id | BIGINT | NOT NULL, FK → `slat_material.id` |
| do_dai_thanh_mm | INT | NOT NULL |
| so_thanh | INT | NOT NULL |

UNIQUE (`cutting_plan_id`, `slat_material_id`, `do_dai_thanh_mm`), `INDEX (cutting_plan_id, slat_material_id)`.

**Ảnh chụp tồn kho tại thời điểm bắt đầu một lần duyệt** — mỗi dòng ghi lại một lô tồn kho (loại thanh nan + độ dài) còn bao nhiêu thanh ngay trước khi thuật toán bắt đầu tiêu thụ. Báo cáo mức chi tiết theo đơn hàng có một cột liệt kê toàn bộ tồn kho của loại thanh nan đang xét theo từng độ dài; cột đó đọc từ bảng này.

Đây là bảng **duy nhất** trong hệ thống lưu dữ liệu chỉ để phục vụ báo cáo chứ không tham gia tính toán, nên lý do tồn tại cần rõ ràng: tồn kho là số liệu thay đổi hằng ngày, còn báo cáo đã phát hành xuống xưởng thì phải đọc lại được nguyên trạng. Không có bảng này, mở lại một phương án đã duyệt từ vài tuần trước sẽ hiển thị tồn kho của **hôm nay** bên cạnh phương án cắt của **hôm đó** — hai con số không cùng thời điểm đặt cạnh nhau, đúng kiểu sai lệch khó phát hiện nhất khi đối chiếu chứng từ. Đây cũng là lý do chấp nhận đánh đổi về dung lượng: mỗi lần duyệt ghi thêm số dòng bằng số lô tồn kho của các loại thanh nan có mặt trong lần chạy đó.

Chỉ chụp cho những `SlatMaterial` thực sự xuất hiện trong lần chạy, không chụp toàn bộ kho — các loại thanh nan không liên quan tới lần duyệt đó không bao giờ được hỏi tới ở báo cáo. Chức năng **tính** phương án cắt không ghi bảng này (không ghi gì cả); bản tính lấy thẳng tồn kho hiện hành vì nó đang mô tả đúng trạng thái tại thời điểm bấm.
