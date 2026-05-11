package ceb.model;

import lombok.Data;

@Data
public class User {
    private Long id;
    private String username;
    private String password;
    private String fullName;
    private String address;
    private String role;
    private int quota; // Định mức nước (0 = Không định mức, 1 = Có định mức)
    
    // BỔ SUNG: Trạng thái đăng ký định mức nước
    private boolean hasQuota; // true = Có định mức (x7000), false = Không định mức (x15000)

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    // Getter và Setter cho trường định mức
    public boolean isHasQuota() {
        return hasQuota;
    }

    public void setHasQuota(boolean hasQuota) {
        this.hasQuota = hasQuota;
    }

    public int getQuota() {
        return quota;
    }

    public void setQuota(int quota) {
        this.quota = quota;
    }
}