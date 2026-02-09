package ceb.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class WaterBill {
    private Long id;
    private Long userId;
    private String username;
    private String fullName;
    private int month;
    private int year;
    private double oldIndex; // Chỉ số cũ
    private double newIndex; // Chỉ số mới
    private BigDecimal totalMoney;
    private LocalDateTime createdAt;

    // --- GETTERS VÀ SETTERS THỦ CÔNG ---
    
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

    public BigDecimal getTotalMoney() { return totalMoney; }
    public void setTotalMoney(BigDecimal totalMoney) { this.totalMoney = totalMoney; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    // Hàm tính toán phụ trợ
    public double getConsumption() {
        return newIndex - oldIndex;
    }
}