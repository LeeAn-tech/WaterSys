-- ==============================================================================
-- 1. TẠO DATABASE
-- ==============================================================================
IF NOT EXISTS (SELECT * FROM sys.databases WHERE name = 'WaterManagementDB')
BEGIN
    CREATE DATABASE WaterManagementDB;
END
GO

USE WaterManagementDB;
GO

-- ==============================================================================
-- 2. TẠO BẢNG USERS (ĐÃ BỔ SUNG CỘT ĐỊNH MỨC - QUOTA)
-- ==============================================================================
IF OBJECT_ID('dbo.users', 'U') IS NOT NULL DROP TABLE dbo.users;

CREATE TABLE dbo.users (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    full_name NVARCHAR(100) NOT NULL, 
    address NVARCHAR(255),
    role VARCHAR(20) DEFAULT 'USER',
    
    -- BỔ SUNG: Cột lưu định mức nước sinh hoạt (Ví dụ: 16 m3)
    -- Nếu quota = 0 nghĩa là khách hàng KHÔNG đăng ký định mức (Áp dụng full giá 15.000đ)
    quota INT DEFAULT 0 
);
GO

-- Insert sẵn 1 Admin để test (Admin thường không cần định mức nên để = 0)
INSERT INTO users (username, password, full_name, address, role, quota)
VALUES ('admin', '123', N'Quản Trị Viên', N'TPHCM', 'ADMIN', 0);
GO

-- ==============================================================================
-- 3. TẠO BẢNG HÓA ĐƠN NƯỚC (ĐÃ CHUẨN HÓA VÀ GỘP CÁC CỘT THUẾ PHÍ)
-- ==============================================================================
IF OBJECT_ID('dbo.water_bills', 'U') IS NOT NULL DROP TABLE dbo.water_bills;

CREATE TABLE dbo.water_bills (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    user_id BIGINT NOT NULL,          -- Liên kết với bảng users
    month INT NOT NULL,               -- Tháng
    year INT NOT NULL,                -- Năm
    old_index FLOAT NOT NULL,         -- Chỉ số cũ
    new_index FLOAT NOT NULL,         -- Chỉ số mới
    
    -- Tự động tính số khối tiêu thụ (Computed Column giúp đảm bảo toàn vẹn dữ liệu)
    usage_m3 AS (new_index - old_index), 
    
    -- Các cột cấu thành giá (Lưu kiểu DECIMAL để không bị sai số thập phân khi tính tiền)
    sub_total DECIMAL(18,0) DEFAULT 0,   -- Tiền nước gốc (Chưa thuế)
    vat_fee DECIMAL(18,0) DEFAULT 0,     -- Thuế nước (5%)
    env_fee DECIMAL(18,0) DEFAULT 0,     -- Tổng Phí thoát nước (25%) & Thuế phí thoát nước (8%)
    total_money DECIMAL(18,0) NOT NULL,  -- Tổng tiền phải thanh toán
    
    payment_status VARCHAR(20) DEFAULT 'UNPAID', -- 'UNPAID' (Chưa nộp) hoặc 'PAID' (Đã nộp)
    created_at DATETIME DEFAULT GETDATE(),
    
    CONSTRAINT FK_Bills_Users FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
GO

-- LƯU Ý: 
-- Bảng water_tariffs (Biểu giá bậc thang) đã bị xóa bỏ ở phiên bản này vì 
-- giá tiền (7.000đ và 15.000đ) đã được xử lý logic trực tiếp tại tầng Java Service 
-- dựa vào cột 'quota' của khách hàng.

USE WaterManagementDB;
GO
DELETE FROM users WHERE username = 'admin';
GO

ALTER TABLE users DROP COLUMN has_quota;
ALTER TABLE users ADD COLUMN quota INT DEFAULT 0;

USE WaterManagementDB;
GO

IF OBJECT_ID('dbo.support_tickets', 'U') IS NOT NULL DROP TABLE dbo.support_tickets;

CREATE TABLE dbo.support_tickets (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    user_id BIGINT NOT NULL,              -- Người gửi yêu cầu
    subject NVARCHAR(255) NOT NULL,       -- Tiêu đề (VD: Báo hỏng đồng hồ)
    message NVARCHAR(MAX) NOT NULL,       -- Nội dung chi tiết
    admin_response NVARCHAR(MAX),         -- Câu trả lời của Admin
    status VARCHAR(20) DEFAULT 'PENDING', -- Trạng thái: PENDING (Chờ), RESOLVED (Đã xong)
    created_at DATETIME DEFAULT GETDATE(),
    
    CONSTRAINT FK_Tickets_Users FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
GO