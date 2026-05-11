package ceb.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class WaterBill {
    private Long id;
    private Long userId;
    
    // Thông tin hiển thị thêm (Lấy từ bảng Users khi JOIN)
    private String username;
    private String fullName;
    
    // Kỳ hóa đơn
    private int month;
    private int year;
    
    // Chỉ số đồng hồ
    private double oldIndex; 
    private double newIndex; 
    private double usageM3; // Lấy từ cột Computed Column (new_index - old_index) dưới SQL

    // Các thành phần cấu tạo nên hóa đơn (Chuẩn minh bạch tài chính)
    private BigDecimal subTotal;   // Tiền nước gốc (Chưa thuế)
    private BigDecimal envFee;     // Phí bảo vệ môi trường
    private BigDecimal vatFee;     // Thuế Giá trị gia tăng (VAT)
    private BigDecimal totalMoney; // Tổng tiền phải thanh toán (subTotal + envFee + vatFee)

    // Trạng thái hóa đơn
    private String paymentStatus;  // 'UNPAID' (Chưa thanh toán) hoặc 'PAID' (Đã thanh toán)
    
    private LocalDateTime createdAt;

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

    public BigDecimal getSubTotal() { return subTotal; }
    public void setSubTotal(BigDecimal subTotal) { this.subTotal = subTotal; }

    public BigDecimal getEnvFee() { return envFee; }
    public void setEnvFee(BigDecimal envFee) { this.envFee = envFee; }

    public BigDecimal getVatFee() { return vatFee; }
    public void setVatFee(BigDecimal vatFee) { this.vatFee = vatFee; }

    public BigDecimal getTotalMoney() { return totalMoney; }
    public void setTotalMoney(BigDecimal totalMoney) { this.totalMoney = totalMoney; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    // ==========================================
    // --- HÀM PHỤ TRỢ (HELPER METHODS) ---
    // ==========================================
    
    /**
     * Hàm kiểm tra nhanh xem hóa đơn này đã được thanh toán chưa.
     * Rất hữu ích khi viết logic trên giao diện Thymeleaf (VD: th:if="${bill.isPaid()}")
     */
    public boolean isPaid() {
        return "PAID".equalsIgnoreCase(this.paymentStatus);
    }
}