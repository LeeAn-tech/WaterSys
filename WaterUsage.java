package ceb.model;

import java.time.LocalDate;

public class WaterUsage {
    private Long id;              // ID của bản ghi chỉ số nước
    private Long userId;          // ID Khách hàng (Liên kết với bảng users)
    
    // --- Các trường thông tin hiển thị thêm (Lấy từ bảng users khi JOIN) ---
    private String username;      // Mã khách hàng / Tên đăng nhập
    private String fullName;      // Tên khách hàng
    private String address;       // Địa chỉ ghi nước

    // --- Thông tin kỳ ghi chỉ số ---
    private int month;            // Tháng ghi (VD: 10)
    private int year;             // Năm ghi (VD: 2024)

    // --- Thông tin đồng hồ ---
    private double oldIndex;      // Chỉ số tháng trước
    private double newIndex;      // Chỉ số tháng này
    private double usageM3;       // Số khối tiêu thụ (Nên lấy từ Computed Column trong SQL)
    
    // --- Thông tin quản lý nghiệp vụ ---
    private LocalDate readingDate; // Ngày nhân viên thực tế đi ghi số
    private String status;         // Trạng thái: 'UNBILLED' (Chưa xuất hóa đơn) hoặc 'BILLED' (Đã lên hóa đơn)

    // ==========================================
    // --- GETTERS VÀ SETTERS THỦ CÔNG ---
    // ==========================================

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public int getMonth() { return month; }
    public void setMonth(int month) { this.month = month; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    public double getOldIndex() { return oldIndex; }
    public void setOldIndex(double oldIndex) { this.oldIndex = oldIndex; }

    public double getNewIndex() { return newIndex; }
    public void setNewIndex(double newIndex) { this.newIndex = newIndex; }

    public double getUsageM3() { return usageM3; }
    public void setUsageM3(double usageM3) { this.usageM3 = usageM3; }

    public LocalDate getReadingDate() { return readingDate; }
    public void setReadingDate(LocalDate readingDate) { this.readingDate = readingDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    // ==========================================
    // --- HÀM PHỤ TRỢ (HELPER METHODS) ---
    // ==========================================

    /**
     * Hàm kiểm tra xem lượng tiêu thụ có hợp lệ không (Số mới >= Số cũ)
     */
    public boolean isValidReading() {
        return this.newIndex >= this.oldIndex;
    }

    /**
     * Hàm kiểm tra xem chỉ số này đã được kế toán xuất thành Hóa Đơn chưa
     * Hữu ích khi dùng trong Thymeleaf: th:if="${usage.isBilled()}"
     */
    public boolean isBilled() {
        return "BILLED".equalsIgnoreCase(this.status);
    }
}