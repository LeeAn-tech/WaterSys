package ceb.service;

import ceb.model.WaterUsage;
import ceb.repository.WaterUsageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WaterUsageService {

    @Autowired
    private WaterUsageRepository waterUsageRepository;

    // =========================================================
    // 1. NGHIỆP VỤ THÊM MỚI (GHI CHỈ SỐ)
    // =========================================================
    
    @Transactional
    public void recordWaterUsage(WaterUsage usage) {
        // Quy tắc 1: Số mới không được nhỏ hơn số cũ
        if (usage.getNewIndex() < usage.getOldIndex()) {
            throw new IllegalArgumentException("Lỗi: Chỉ số mới (" + usage.getNewIndex() + ") không được nhỏ hơn chỉ số cũ (" + usage.getOldIndex() + ")!");
        }

        // Quy tắc 2: Chống ghi trùng (1 Khách hàng - 1 Tháng - 1 Phiếu ghi)
        boolean isExist = waterUsageRepository.existsByUserAndMonthYear(usage.getUserId(), usage.getMonth(), usage.getYear());
        if (isExist) {
            throw new IllegalStateException("Lỗi: Khách hàng này đã được ghi chỉ số nước trong tháng " + usage.getMonth() + "/" + usage.getYear() + " rồi!");
        }

        // Vượt qua kiểm tra -> Lưu xuống DB
        waterUsageRepository.save(usage);
    }

    // =========================================================
    // 2. NGHIỆP VỤ CẬP NHẬT (SỬA CHỈ SỐ SAI)
    // =========================================================

    @Transactional
    public void updateWaterUsage(WaterUsage usage) {
        // 1. Lấy dữ liệu gốc từ DB lên để đối chiếu
        WaterUsage existingUsage = waterUsageRepository.findById(usage.getId());
        if (existingUsage == null) {
            throw new IllegalArgumentException("Không tìm thấy phiếu ghi nước cần sửa!");
        }

        // Quy tắc 3: Nếu Kế toán đã xuất hóa đơn (BILLED) thì CẤM sửa chỉ số nước
        if ("BILLED".equals(existingUsage.getStatus())) {
            throw new IllegalStateException("Không thể sửa! Phiếu ghi này đã được xuất thành hóa đơn. Hãy hủy hóa đơn trước khi sửa số nước.");
        }

        // Quy tắc 4: Kiểm tra lại tính hợp lệ của số mới/số cũ
        if (usage.getNewIndex() < usage.getOldIndex()) {
            throw new IllegalArgumentException("Lỗi: Chỉ số mới không được nhỏ hơn chỉ số cũ!");
        }

        waterUsageRepository.update(usage);
    }

    // =========================================================
    // 3. NGHIỆP VỤ XÓA PHIẾU GHI
    // =========================================================

    @Transactional
    public void deleteWaterUsage(Long id) {
        WaterUsage existingUsage = waterUsageRepository.findById(id);
        if (existingUsage == null) {
            throw new IllegalArgumentException("Không tìm thấy phiếu ghi nước cần xóa!");
        }

        // Quy tắc 5: Cấm xóa phiếu ghi nếu đã lên hóa đơn
        if ("BILLED".equals(existingUsage.getStatus())) {
            throw new IllegalStateException("Không thể xóa! Dữ liệu này đang bị ràng buộc bởi một hóa đơn hợp lệ.");
        }

        waterUsageRepository.deleteById(id);
    }

    // =========================================================
    // 4. CÁC NGHIỆP VỤ TRUY XUẤT VÀ LIÊN KẾT HÓA ĐƠN
    // =========================================================

    public List<WaterUsage> getAllUsages() {
        return waterUsageRepository.findAll();
    }

    public List<WaterUsage> getUsagesByUserId(Long userId) {
        return waterUsageRepository.findByUserId(userId);
    }

    public WaterUsage getUsageById(Long id) {
        return waterUsageRepository.findById(id);
    }

    /**
     * Hàm này được gọi bởi BillService khi kế toán bấm nút "Tạo Hóa Đơn"
     * Nó sẽ khóa phiếu ghi lại (Đổi trạng thái thành BILLED)
     */
    @Transactional
    public void markAsBilled(Long usageId) {
        waterUsageRepository.updateStatus(usageId, "BILLED");
    }
}
