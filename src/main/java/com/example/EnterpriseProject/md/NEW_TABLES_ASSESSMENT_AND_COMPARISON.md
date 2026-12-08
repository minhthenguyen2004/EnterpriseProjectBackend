# ĐÁNH GIÁ & SO SÁNH CÁC BẢNG MỚI VỚI CƠ SỞ DỮ LIỆU HIỆN CÓ

> **Dự án:** Foxconn & NVIDIA Smart Factory Management System  
> **Phạm vi đối chiếu:** 6 bảng đề xuất (`line_name`, `group_name`, `machine`, `machine_stop_time`, `machine_work_time`, `quantity`) so với **hệ thống hiện có** (25 bảng `Automation Line Database` + `machine_configs` + `product_models` + `api_request_logs` + 3 bảng IAM `users`, `roles`, `user_roles`).  
> **Cập nhật phương án:** Gộp bảng `machine` vào `machine_configs` (chỉ thêm **5 bảng mới**).  
> **Ngày lập:** 02/12/2026

---

## 1. TỔNG QUAN & KẾT LUẬN NHANH

Qua kiểm tra cấu trúc các bảng đề xuất và đối chiếu trực tiếp với `MachineConfig` (`machine_configs`) cùng toàn bộ DB hiện tại:

1. **Bảng `machine` đề xuất trùng khớp 100% với bảng `machine_configs` đã có:**
   - `factory_name` $\leftrightarrow$ `machine_configs.factory`
   - `machine_name` $\leftrightarrow$ `machine_configs.machine_name`
   - `machine_type` $\leftrightarrow$ `machine_configs.product_type`
   - `line_name` $\leftrightarrow$ `machine_configs.line_name`
   - `group_name` $\leftrightarrow$ `machine_configs.group_name`
   - `station_name` $\leftrightarrow$ `machine_configs.station_ip`
   - $\Rightarrow$ **KHÔNG tạo thêm bảng `machine`**, giữ nguyên và dùng trực tiếp **`machine_configs`** làm bảng Master quản lý trạm máy. Bảng `quantity.id_machine` sẽ trỏ khóa ngoại về `machine_configs(id)`.
2. **5 bảng mới còn lại (`line_name`, `group_name`, `machine_stop_time`, `machine_work_time`, `quantity`) lấp đầy đúng 2 mảng nghiệp vụ còn thiếu:**
   - **Mảng 1 – Master Data Phân cấp Chuyền & Nhóm:** `line_name`, `group_name`.
   - **Mảng 2 – Tổng hợp Hiệu suất OEE, Downtime & Sản lượng theo Ca (Aggregation / Reporting):** `machine_stop_time`, `machine_work_time`, `quantity`.
3. **Kết luận:** **GIỮ NGUYÊN toàn bộ các bảng hiện có** (không xóa bảng nào), **BỔ SUNG 5 bảng mới**, và **KHÔNG thêm bảng `machine`** để tránh trùng lặp với `machine_configs`.

---

## 2. SƠ ĐỒ LIÊN KẾT 5 BẢNG MỚI TRONG HỆ THỐNG

```mermaid
erDiagram
    %% MASTER DATA & CAU HINH MAY
    line_name ||--o{ group_name : "id_line_name"
    machine_configs ||--o{ quantity : "id_machine"

    %% LIEN KET LOGIC VOI HE THONG HIEN CO
    line_name }o..o{ machine_configs : "line_name / product_name (Soft Link)"
    line_name }o..o{ step_configs : "line_name / product_name (Soft Link)"
    machine_configs }o..o{ machine_status : "machine_name / station_ip (Soft Link)"
    machine_configs }o..o{ machine_stop_time : "machine_name (Soft Link)"
    machine_configs }o..o{ machine_work_time : "line_name / group_name / station_ip (Soft Link)"
    quantity }o..o{ sn_details : "mo_number / work_date / work_section (Aggregate)"
```

---

## 3. PHÂN TÍCH CHI TIẾT TỪNG BẢNG ĐỀ XUẤT & SO SÁNH VỚI DB HIỆN CÓ

### 3.1. Nhóm Master Data (Danh mục Chuyền – Nhóm – Máy)

| Bảng đề xuất                                       | Các cột đề xuất                                                                                 | Đối chiếu với DB hiện có                                                                                                                                                                                                                                                                                            | Quyết định & Lý do                                                                                                                                                                       |
| :------------------------------------------------- | :---------------------------------------------------------------------------------------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | :--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **`machine`** _(Loại bỏ — Dùng `machine_configs`)_ | `id`, `factory_name`, `machine_name`, `machine_type`, `line_name`, `group_name`, `station_name` | **`machine_configs` đã có đủ 100% các cột tương ứng:**<br>- `factory` (`factory_name`)<br>- `machine_name`<br>- `product_type` (`machine_type`)<br>- `line_name`, `group_name`<br>- `station_ip` (`station_name`)<br>Ngoài ra còn có `host_name`, `floor`, `customer`, `product_name`, `step` và 5 cờ SFC/AutoLine. | **KHÔNG TẠO BẢNG `machine`.**<br>Dùng thẳng `machine_configs` làm nguồn sự thật duy nhất (Single Source of Truth). Bảng `quantity` trỏ `id_machine` $\rightarrow$ `machine_configs(id)`. |
| **`line_name`**                                    | `id` (PK, int, not null)<br>`line_name`<br>`factory`<br>`product_name`<br>`process`             | **Chưa có bảng tương ứng.**<br>Hiện tại `machine_configs`, `sn_details`, `step_configs`, `machine_status`, `uph_configs` chỉ lưu `line_name`, `factory`, `product_name` dạng chuỗi.                                                                                                                                 | **THÊM MỚI.** Làm bảng gốc quản lý danh sách Chuyền theo nhà máy (`factory`), sản phẩm (`product_name`) và quy trình (`process`: SMT, ASSY, PACKING...).                                 |
| **`group_name`**                                   | `id` (PK, int, not null)<br>`group_name`<br>`id_line_name`                                      | **Chưa có bảng tương ứng.**<br>Hiện tại `machine_configs`, `product_configs`, `uph_configs`, `sn_details` lưu `group_name` dạng chuỗi.                                                                                                                                                                              | **THÊM MỚI.** Tạo cấu trúc cha-con `line_name` (1) $\rightarrow$ `group_name` (N) qua khóa ngoại `id_line_name`.                                                                         |

---

### 3.2. Nhóm Thống kê Thời gian vận hành & Sản lượng (OEE / Downtime / Output)

| Bảng mới                | Các cột đề xuất                                                                                                                                                        | Đối chiếu với DB hiện có                                                                                                                                                                                             | Quyết định & Kiến nghị                                                                                                                                                                                                                               |
| :---------------------- | :--------------------------------------------------------------------------------------------------------------------------------------------------------------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | :--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **`machine_stop_time`** | `id` (PK, int, not null)<br>`machine_name`<br>`time_run`, `time_window`, `time_norun`, `time_lockfixture`<br>`pass`, `fail`<br>`date_now`, `time_now`                  | **Chưa có bảng tương ứng.**<br>`machine_status_history` hiện tại chỉ lưu từng mốc chuyển trạng thái (`RUN → STOP`), chưa cộng dồn tổng thời gian chạy/dừng hay thời gian khóa fixture.                               | **THÊM MỚI.** Phục vụ màn hình giám sát máy thời gian thực: biết ngay thời gian chạy, chờ window, không chạy, khóa fixture và sản lượng `pass`/`fail` trong ngày (`date_now`, `time_now`).                                                           |
| **`machine_work_time`** | `id`, `date_time`, `work_date`, `work_section`<br>`factory`, `floor`, `line_name`, `group_name`, `station_name`<br>`run_time`, `stop_time`, `windows_time`, `emc_time` | **Chưa có bảng tương ứng.**<br>`sn_details` có `work_date`, `work_section` nhưng chỉ lưu từng bản mạch, không lưu `emc_time` (Emergency Stop), `stop_time`, `run_time` của trạm.                                     | **THÊM MỚI.** Chốt số liệu thời gian vận hành **theo từng khung giờ/ca (`work_date` + `work_section`)** phục vụ vẽ biểu đồ lịch sử OEE/Downtime. _(Lưu ý: `station_name` có thể map tương ứng với `station_ip` hoặc tên trạm từ `machine_configs`)._ |
| **`quantity`**          | `id`, `id_machine`<br>`work_date`, `work_section`<br>`class`, `class_date`<br>`mo_number`, `model_name`<br>`wip`, `pass`, `fail`                                       | **Chưa có bảng tương ứng.**<br>Hiện tại muốn xem `pass`, `fail` theo `mo` phải `COUNT(*)` trên `sn_details` (rất nặng). Ngoài ra `sn_details` **không có** `class` (ca ngày/đêm), `class_date`, `wip`, `id_machine`. | **THÊM MỚI.** Bảng tổng hợp sản lượng theo ca & lệnh sản xuất (`mo_number`), liên kết `id_machine` $\rightarrow$ `machine_configs(id)`.                                                                                                              |

---

## 4. TỔNG HỢP: SẼ THÊM GÌ – GIỮ GÌ – BỎ / ĐIỀU CHỈNH GÌ?

### 4.1. Sẽ THÊM vào DB hiện có (5 bảng mới)

1. `line_name`
2. `group_name` (FK `id_line_name` $\rightarrow$ `line_name.id`)
3. `machine_stop_time`
4. `machine_work_time`
5. `quantity` (FK `id_machine` $\rightarrow$ `machine_configs.id`)

### 4.2. Sẽ BỎ không tạo thêm

- **Bỏ bảng `machine` đề xuất:** Vì toàn bộ thông tin (`factory_name`, `machine_name`, `machine_type`, `line_name`, `group_name`, `station_name`) đã được ánh xạ đầy đủ vào **`machine_configs`** (`factory`, `machine_name`, `product_type`, `line_name`, `group_name`, `station_ip`).

### 4.3. Sẽ GIỮ NGUYÊN ở DB hiện có

- **Giữ nguyên 100%** `machine_configs`, `product_models`, `api_request_logs`, 3 bảng IAM (`users`, `roles`, `user_roles`) và toàn bộ 25 bảng `Automation Line Database`.
- **Giữ nguyên `machine_status` & `machine_status_history`:** Vẫn đóng vai trò lưu Snapshot trạng thái live (`RUN`/`IDLE`/`STOP`/`ERROR`) và log từng lần đổi trạng thái tức thời.

### 4.4. Lưu ý kỹ thuật khi triển khai Java JPA & MySQL

1. **Từ khóa trùng Java/SQL tại bảng `quantity`:**
   - Cột `class` trùng từ khóa `Class` trong Java. Khi viết Entity JPA phải đặt tên thuộc tính là `shiftClass` (hoặc `workClass`) với `@Column(name = "class", length = 20)`.
   - `application.properties` đã có `spring.jpa.properties.hibernate.auto_quote_keyword=true` nên Hibernate sẽ tự động quote `` `class` ``.
2. **Kiểu dữ liệu chuẩn hóa:**
   - Các cột thời gian đếm (`time_run`, `time_window`, `time_norun`, `time_lockfixture`, `run_time`, `stop_time`, `windows_time`, `emc_time`): Dùng `BIGINT DEFAULT 0` (giây) để dễ cộng dồn `SUM()`.
   - Các cột số lượng (`pass`, `fail`, `wip`, `work_section`): Dùng `INT DEFAULT 0`.
   - `machine_work_time.id` và `quantity.id`: Dùng `BIGINT AUTO_INCREMENT PRIMARY KEY`.
3. **Liên kết `quantity` với `machine_configs`:**
   - Trong `Quantity.java`, sử dụng `@ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "id_machine", nullable = false)` trỏ trực tiếp tới `MachineConfig` (hoặc giữ `Long idMachine` nếu muốn soft-link; đề xuất `@ManyToOne` kèm FK `fk_qty_machine_config` vì `machine_configs` là Master Data ổn định).

---

## 5. KỊCH BẢN MYSQL 8.0 ĐỀ XUẤT CHO 5 BẢNG MỚI

```sql
-- 1. Bảng danh mục chuyền sản xuất
CREATE TABLE IF NOT EXISTS line_name (
    id INT AUTO_INCREMENT PRIMARY KEY,
    line_name VARCHAR(100) NOT NULL,
    factory VARCHAR(50),
    product_name VARCHAR(100),
    process VARCHAR(100),
    UNIQUE KEY uk_line_factory_product (line_name, factory, product_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Bảng danh mục nhóm công đoạn thuộc chuyền
CREATE TABLE IF NOT EXISTS group_name (
    id INT AUTO_INCREMENT PRIMARY KEY,
    group_name VARCHAR(100) NOT NULL,
    id_line_name INT NOT NULL,
    CONSTRAINT fk_gn_line FOREIGN KEY (id_line_name) REFERENCES line_name (id) ON DELETE CASCADE,
    INDEX idx_gn_line (id_line_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Bảng thống kê thời gian chạy/dừng tức thời theo máy
CREATE TABLE IF NOT EXISTS machine_stop_time (
    id INT AUTO_INCREMENT PRIMARY KEY,
    machine_name VARCHAR(100) NOT NULL,
    time_run BIGINT DEFAULT 0,
    time_window BIGINT DEFAULT 0,
    time_norun BIGINT DEFAULT 0,
    time_lockfixture BIGINT DEFAULT 0,
    pass INT DEFAULT 0,
    fail INT DEFAULT 0,
    date_now VARCHAR(20),
    time_now VARCHAR(20),
    INDEX idx_mst_machine_date (machine_name, date_now)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Bảng thống kê thời gian vận hành máy theo ca / khung giờ
CREATE TABLE IF NOT EXISTS machine_work_time (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    date_time DATETIME(6),
    work_date VARCHAR(20),
    work_section INT,
    factory VARCHAR(50),
    floor VARCHAR(20),
    line_name VARCHAR(100),
    group_name VARCHAR(100),
    station_name VARCHAR(100),
    run_time BIGINT DEFAULT 0,
    stop_time BIGINT DEFAULT 0,
    windows_time BIGINT DEFAULT 0,
    emc_time BIGINT DEFAULT 0,
    INDEX idx_mwt_work (work_date, work_section),
    INDEX idx_mwt_line_station (line_name, station_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Bảng tổng hợp sản lượng theo trạm máy (machine_configs), ca và lệnh sản xuất (MO)
CREATE TABLE IF NOT EXISTS quantity (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_machine BIGINT NOT NULL,
    work_date VARCHAR(20),
    work_section INT,
    `class` VARCHAR(20),
    class_date VARCHAR(20),
    mo_number VARCHAR(100),
    model_name VARCHAR(100),
    wip INT DEFAULT 0,
    pass INT DEFAULT 0,
    fail INT DEFAULT 0,
    CONSTRAINT fk_qty_machine_config FOREIGN KEY (id_machine) REFERENCES machine_configs (id) ON DELETE CASCADE,
    INDEX idx_qty_work (work_date, work_section),
    INDEX idx_qty_mo (mo_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```
