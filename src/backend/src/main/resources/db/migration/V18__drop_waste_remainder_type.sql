-- Phần dư 30cm–3m là vùng cấm: thuật toán không cắt thanh nào để lại phần dư trong khoảng đó, nên
-- cột chỉ còn hai giá trị hợp lệ. Nếu CSDL còn dòng 'WASTE' (dữ liệu từ trước khi luật siết lại),
-- MySQL ở chế độ strict sẽ báo lỗi và Flyway dừng ở đây thay vì âm thầm sửa dữ liệu lịch sử.
ALTER TABLE cutting_plan_detail
    MODIFY remainder_type ENUM('DISCARDED', 'RESTOCK') NOT NULL;
