package ceb.service;

import ceb.model.User;
import ceb.model.WaterBill;
import ceb.repository.BillRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class BillService {

    @Autowired
    private BillRepository billRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate; 

    // Bổ sung UserService để lấy thông tin khách hàng (kiểm tra định mức)
    @Autowired
    private UserService userService;

    // =========================================================
    // 1. NGHIỆP VỤ TẠO HÓA ĐƠN
    // =========================================================

    @Transactional
    public void createBill(WaterBill bill) {
        double consumption = bill.getNewIndex() - bill.getOldIndex();
        
        if (consumption < 0) {
            throw new IllegalArgumentException("Chỉ số mới không được nhỏ hơn chỉ số cũ!");
        }

        // 1. LẤY THÔNG TIN NGƯỜI DÙNG KIỂM TRA ĐỊNH MỨC
        User user = userService.getUserById(bill.getUserId());
        int quota = (user != null) ? user.getQuota() : 0;

        // 2. TÍNH TOÁN TIỀN NƯỚC GỐC (ÁP DỤNG LOGIC VƯỢT ĐỊNH MỨC)
        BigDecimal waterCost = BigDecimal.ZERO;

        if (quota > 0) {
            // Trường hợp 1: Có định mức
            // Chuẩn học thuật: Dùng Math.min và Math.max để tránh sai số âm
            double quotaUsage = Math.min(consumption, quota); // Lấy phần trong định mức (Tối đa bằng quota)
            double excessUsage = Math.max(0, consumption - quota); // Lấy phần dư ra
            
            BigDecimal quotaCost = BigDecimal.valueOf(quotaUsage).multiply(BigDecimal.valueOf(7000));
            BigDecimal excessCost = BigDecimal.valueOf(excessUsage).multiply(BigDecimal.valueOf(15000));
            
            waterCost = quotaCost.add(excessCost); 
        } else {
            // Trường hợp 2: Không có định mức (quota = 0) -> Nhân full giá 15.000đ
            waterCost = BigDecimal.valueOf(consumption).multiply(BigDecimal.valueOf(15000));
        }

        // 3. THỰC HIỆN TÍNH TOÁN THUẾ PHÍ BẰNG BIGDECIMAL (Chống sai số thập phân)
        
        // Thuế nước = 5% của Tiền nước gốc
        BigDecimal waterTax = waterCost.multiply(new BigDecimal("0.05"));

        // Dịch vụ thoát nước = 25% của Tiền nước gốc
        BigDecimal drainageService = waterCost.multiply(new BigDecimal("0.25"));

        // Thuế dịch vụ thoát nước = 8% CỦA PHÍ THOÁT NƯỚC (Quy tắc thuế chồng)
        BigDecimal drainageTax = drainageService.multiply(new BigDecimal("0.08"));

        // Tổng phí môi trường & thoát nước (Gộp lại lưu vào cột envFee của Entity)
        BigDecimal totalEnvAndDrainageFee = drainageService.add(drainageTax);

        // Tổng tiền = Tiền nước gốc + Thuế nước + (Phí thoát nước + Thuế thoát nước)
        BigDecimal totalMoney = waterCost.add(waterTax).add(totalEnvAndDrainageFee)
                                         .setScale(0, RoundingMode.HALF_UP); // Làm chẵn về 0 số thập phân

        // 4. GÁN DỮ LIỆU ĐỂ LƯU XUỐNG DATABASE
        bill.setSubTotal(waterCost.setScale(0, RoundingMode.HALF_UP));
        bill.setVatFee(waterTax.setScale(0, RoundingMode.HALF_UP));
        bill.setEnvFee(totalEnvAndDrainageFee.setScale(0, RoundingMode.HALF_UP));
        bill.setTotalMoney(totalMoney);
        bill.setPaymentStatus("UNPAID"); 

        billRepository.save(bill);
    }

    // =========================================================
    // 2. CÁC CHỨC NĂNG TRUY XUẤT
    // =========================================================

    public WaterBill getBillById(Long id) {
        return billRepository.findById(id);
    }

    public List<WaterBill> getMyBills(Long userId) {
        return billRepository.findByUserId(userId);
    }

    public List<WaterBill> getAllBills() {
        return billRepository.findAll();
    }

    // =========================================================
    // 3. NGHIỆP VỤ THANH TOÁN VÀ XÓA 
    // =========================================================

    @Transactional
    public void payBill(Long billId) {
        WaterBill bill = billRepository.findById(billId);
        if (bill == null) {
            throw new IllegalArgumentException("Không tìm thấy hóa đơn!");
        }
        if ("PAID".equals(bill.getPaymentStatus())) {
            throw new IllegalStateException("Hóa đơn này đã được thanh toán rồi!");
        }
        
        billRepository.updatePaymentStatus(billId, "PAID");
    }

    @Transactional
    public void deleteBill(Long billId) {
        WaterBill bill = billRepository.findById(billId);
        if (bill == null) {
            throw new IllegalArgumentException("Không tìm thấy hóa đơn cần xóa!");
        }
        
        // Chuẩn học thuật: Không được xóa hóa đơn đã thu tiền
        if ("PAID".equals(bill.getPaymentStatus())) {
            throw new IllegalStateException("Không thể xóa hóa đơn đã thanh toán để đảm bảo lưu vết tài chính. Hãy tạo yêu cầu hoàn tiền nếu cần!");
        }

        billRepository.deleteById(billId);
    }
}