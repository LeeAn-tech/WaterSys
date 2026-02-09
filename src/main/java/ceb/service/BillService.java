package ceb.service;

import ceb.model.WaterBill;
import ceb.repository.BillRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.List;

@Service
public class BillService {

    @Autowired
    private BillRepository billRepository;

    // CẤU HÌNH GIÁ NƯỚC (Ví dụ: 6,000 VNĐ / 1 khối)
    // Bạn có thể sửa số này tùy ý
    private final BigDecimal WATER_PRICE = new BigDecimal("6000");

    /**
     * Chức năng 1: Tạo hóa đơn mới (Dành cho Admin)
     * - Tự động tính lượng tiêu thụ (Mới - Cũ)
     * - Tự động tính thành tiền
     */
    public void createBill(WaterBill bill) {
        // 1. Tính lượng nước tiêu thụ
        double consumption = bill.getNewIndex() - bill.getOldIndex();
        
        // Kiểm tra logic: Số mới không được nhỏ hơn số cũ
        if (consumption < 0) {
            throw new IllegalArgumentException("Chỉ số mới phải lớn hơn hoặc bằng chỉ số cũ!");
        }

        // 2. Tính tiền = Tiêu thụ * Giá
        BigDecimal total = WATER_PRICE.multiply(BigDecimal.valueOf(consumption));
        bill.setTotalMoney(total);

        // 3. Gọi Repository để lưu vào SQL Server
        billRepository.save(bill);
    }

    /**
     * Chức năng 2: Lấy danh sách hóa đơn của 1 user cụ thể
     * (Dùng để hiển thị trang "Hóa đơn của tôi" cho khách hàng)
     */
    public List<WaterBill> getMyBills(Long userId) {
        return billRepository.findByUserId(userId);
    }

    /**
     * Chức năng 3: Lấy toàn bộ hóa đơn trong hệ thống
     * (Dùng cho Admin xem báo cáo)
     */
    public List<WaterBill> getAllBills() {
        return billRepository.findAll();
    }
}