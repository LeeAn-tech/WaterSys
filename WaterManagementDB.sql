-- 1. Tạo Database
IF NOT EXISTS (SELECT * FROM sys.databases WHERE name = 'WaterManagementDB')
BEGIN
    CREATE DATABASE WaterManagementDB;
END
GO

USE WaterManagementDB;
GO

-- 2. Tạo bảng Users (Khớp với code Java JDBC)
IF OBJECT_ID('dbo.users', 'U') IS NOT NULL DROP TABLE dbo.users;

CREATE TABLE dbo.users (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    full_name NVARCHAR(100) NOT NULL, -- Tiếng Việt
    address NVARCHAR(255),
    role VARCHAR(20) DEFAULT 'USER'   -- 'USER' hoặc 'ADMIN'
);
GO

-- 3. Insert sẵn 1 Admin để test (Mật khẩu là: 123456)
INSERT INTO users (username, password, full_name, address, role)
VALUES ('admin', '12356789', N'Quản Trị Viên', N'TPHCM', 'ADMIN');
GO

USE WaterManagementDB;
GO

-- Tạo bảng Hóa đơn
IF OBJECT_ID('dbo.water_bills', 'U') IS NOT NULL DROP TABLE dbo.water_bills;
CREATE TABLE dbo.water_bills (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    user_id BIGINT NOT NULL,          -- Liên kết với bảng users
    month INT NOT NULL,               -- Tháng
    year INT NOT NULL,                -- Năm
    old_index FLOAT NOT NULL,         -- Chỉ số cũ
    new_index FLOAT NOT NULL,         -- Chỉ số mới
    total_money DECIMAL(18,0) NOT NULL, -- Thành tiền
    created_at DATETIME DEFAULT GETDATE(),
    CONSTRAINT FK_Bills_Users FOREIGN KEY (user_id) REFERENCES users(id)
);
GO