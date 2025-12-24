# Phần Mềm Quản Lý Nhân Sự (Human Resource Management)

Ứng dụng desktop quản lý nhân sự được xây dựng bằng ngôn ngữ Java (Swing) và cơ sở dữ liệu SQL.

## 1. Yêu cầu hệ thống (Prerequisites)

Để chạy được source code này, máy tính cần cài đặt:

*   **Java Development Kit (JDK):** Phiên bản 8 trở lên.
*   **IDE:** NetBeans (khuyên dùng vì giao diện được thiết kế bằng GUI Builder của NetBeans), IntelliJ IDEA, hoặc Eclipse.
*   **Cơ sở dữ liệu:** MySQL Server (hoặc SQL Server tùy cấu hình).
*   **Phần mềm quản lý DB:** phpMyAdmin, MySQL Workbench, hoặc HeidiSQL.

## 2. Hướng dẫn Cài đặt (Installation)

### Bước 1: Thiết lập Cơ sở dữ liệu

1.  Mở trình quản lý cơ sở dữ liệu của bạn.
2.  Tạo một cơ sở dữ liệu mới (ví dụ tên là: `quanly_nhansu`).
3.  Chạy đoạn script SQL dưới đây để tạo các bảng cần thiết (Dựa trên logic của chức năng Đăng ký):

```sql
-- Tạo bảng tài khoản
CREATE TABLE account (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    account_type INT DEFAULT 1 -- 1: Nhân viên, 0: Admin (ví dụ)
);

-- Tạo bảng nhân viên
CREATE TABLE employee (
    id INT AUTO_INCREMENT PRIMARY KEY,
    employee_code VARCHAR(20) NOT NULL UNIQUE, -- Ví dụ: NV001
    full_name VARCHAR(100),
    account_id INT,
    department_id INT,
    position_id INT,
    FOREIGN KEY (account_id) REFERENCES account(id)
);
```

### Bước 2: Cấu hình Kết nối Database

1.  Mở project trong IDE.
2.  Tìm đến file: `src/Controller/DatabaseConnection.java`.
3.  Kiểm tra và chỉnh sửa thông tin kết nối cho phù hợp với máy của bạn:
    *   **URL:** `jdbc:mysql://localhost:3306/quanly_nhansu` (đảm bảo port và tên DB đúng).
    *   **User:** `root` (hoặc tên đăng nhập DB của bạn).
    *   **Password:** Mật khẩu DB của bạn.

### Bước 3: Thêm Thư viện (Libraries)

*   Đảm bảo project đã được add thư viện JDBC Driver (ví dụ: `mysql-connector-java-x.x.x.jar`) vào phần **Libraries/Dependencies** của dự án.

## 3. Hướng dẫn Sử dụng (Usage)

1.  **Chạy ứng dụng:**
    *   Tìm file `src/View/Login.java` (hoặc `SignUp.java`) chuột phải và chọn **Run File**.

2.  **Đăng ký tài khoản mới:**
    *   Tại màn hình Đăng ký, nhập Username và Password.
    *   Hệ thống sẽ tự động tạo tài khoản và sinh mã nhân viên (ví dụ: NV001, NV002...) tăng dần.

3.  **Đăng nhập:**
    *   Sử dụng tài khoản vừa tạo để đăng nhập vào hệ thống chính.
    *   Tài khoản admin : tên tk : admin , mặt khẩu : admin123.
    *   Một vài tài khoản employees : tên tk : nv001;nv002 , mặt khẩu : nv001123;nv002123.