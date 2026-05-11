package ceb.model;

public class PaymentConfig {
    private Integer id;
    private String methodCode;    // VIETQR hoặc MOMO
    private String bankBin;       // Mã ngân hàng
    private String accountNumber; // Số tài khoản
    private String accountName;   // Tên chủ tài khoản
    private String logoUrl;       // Link ảnh logo

    // 1. Constructor rỗng (Bắt buộc)
    public PaymentConfig() {
    }

    // 2. Constructor đầy đủ (Tiện khi cần new)
    public PaymentConfig(Integer id, String methodCode, String bankBin, String accountNumber, String accountName, String logoUrl) {
        this.id = id;
        this.methodCode = methodCode;
        this.bankBin = bankBin;
        this.accountNumber = accountNumber;
        this.accountName = accountName;
        this.logoUrl = logoUrl;
    }

    // 3. Getter & Setter (Viết thường, không cần thư viện gì cả)
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getMethodCode() {
        return methodCode;
    }

    public void setMethodCode(String methodCode) {
        this.methodCode = methodCode;
    }

    public String getBankBin() {
        return bankBin;
    }

    public void setBankBin(String bankBin) {
        this.bankBin = bankBin;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public String getAccountName() {
        return accountName;
    }

    public void setAccountName(String accountName) {
        this.accountName = accountName;
    }

    public String getLogoUrl() {
        return logoUrl;
    }

    public void setLogoUrl(String logoUrl) {
        this.logoUrl = logoUrl;
    }
}