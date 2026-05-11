package ceb.controller;

import ceb.model.User;
import ceb.model.WaterBill;
import ceb.service.BillService;
import ceb.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/user") // Đổi thành số ít, khớp với thư mục templates/user
public class UserController {

    // CHUẨN HỌC THUẬT: Chỉ gọi Service, tuyệt đối không gọi Repository ở đây
    @Autowired
    private UserService userService;

    @Autowired
    private BillService billService;

    /**
     * HÀM PHỤ TRỢ: Lấy thông tin khách hàng đang đăng nhập hiện tại
     * Đảm bảo khách hàng A không thể xem dữ liệu của khách hàng B
     */
    private User getCurrentUser(Principal principal) {
        String username = principal.getName();
        return userService.getUserByUsername(username);
    }

    // =========================================================
    // 1. TRANG CHỦ KHÁCH HÀNG (DASHBOARD)
    // =========================================================
    @GetMapping("/home")
    public String userHome(Model model, Principal principal) {
        User currentUser = getCurrentUser(principal);
        
        // Lấy tất cả hóa đơn của user này
        List<WaterBill> myBills = billService.getMyBills(currentUser.getId());
        
        // 1. CHUẨN HỌC THUẬT: Ép kiểu về String để bắt an toàn mọi trường hợp chưa thanh toán
        List<WaterBill> unpaidBills = myBills.stream()
                .filter(bill -> {
                    String st = String.valueOf(bill.getPaymentStatus());
                    return "0".equals(st) || "UNPAID".equalsIgnoreCase(st) || "false".equalsIgnoreCase(st) || "null".equals(st);
                })
                .collect(Collectors.toList());

        // 2. XỬ LÝ LOGIC: Tính tổng dư nợ ngay tại Backend để tối ưu hiệu suất
        // ĐÃ FIX LỖI ÉP KIỂU: Chuyển BigDecimal sang double bằng .doubleValue() và bọc an toàn chống NullPointerException
        double totalDebt = unpaidBills.stream()
                .mapToDouble(bill -> bill.getTotalMoney() != null ? bill.getTotalMoney().doubleValue() : 0.0)
                .sum();

        model.addAttribute("user", currentUser);
        model.addAttribute("unpaidCount", unpaidBills.size());
        model.addAttribute("unpaidBills", unpaidBills);
        model.addAttribute("totalDebt", totalDebt); // Đẩy tổng tiền ra View
        
        return "user/home"; // Trả về templates/user/home.html
    }

    // =========================================================
    // 2. QUẢN LÝ HÓA ĐƠN CỦA TÔI
    // =========================================================
    
    // Xem danh sách tất cả hóa đơn
    @GetMapping("/bills")
    public String myBills(Model model, Principal principal) {
        User currentUser = getCurrentUser(principal);
        List<WaterBill> bills = billService.getMyBills(currentUser.getId());
        
        model.addAttribute("bills", bills);
        return "user/my-bills"; // Trả về templates/user/my-bills.html
    }

    // Lịch sử thanh toán (Chỉ hiển thị các hóa đơn ĐÃ THANH TOÁN)
    @GetMapping("/history")
    public String paymentHistory(Model model, Principal principal) {
        User currentUser = getCurrentUser(principal);
        List<WaterBill> historyBills = billService.getMyBills(currentUser.getId()).stream()
                .filter(bill -> "PAID".equals(bill.getPaymentStatus()))
                .collect(Collectors.toList());
        
        model.addAttribute("historyBills", historyBills);
        return "user/history"; // Trả về templates/user/history.html
    }

   // =========================================================
    // 3. XỬ LÝ GIAO DIỆN KHÁCH HÀNG (NGƯỜI DÙNG)
    // =========================================================

    // 1. Hiển thị trang Thanh toán (Mã QR)
    @GetMapping("/pay-bill/{id}")
    public String showPayBillPage(@PathVariable Long id, Model model, RedirectAttributes redirectAttrs) {
        WaterBill bill = billService.getBillById(id); // Gọi hàm lấy hóa đơn từ Service
        
        if (bill == null) {
            redirectAttrs.addFlashAttribute("error", "Không tìm thấy hóa đơn!");
            return "redirect:/user/bills";
        }
        
        model.addAttribute("bill", bill);
        return "user/pay-bill"; // Trả về file pay-bill.html
    }

    // 2. Xử lý khi khách bấm nút "Tôi đã chuyển khoản xong"
    @PostMapping("/bills/pay/confirm")
    public String confirmPayment(@RequestParam("billId") Long billId, RedirectAttributes redirectAttrs) {
        try {
            // Gọi hàm cập nhật trạng thái hóa đơn thành PAID bên Service
            billService.payBill(billId); 
            redirectAttrs.addFlashAttribute("success", "Thanh toán thành công! Cảm ơn bạn đã sử dụng dịch vụ.");
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("error", "Lỗi xử lý thanh toán: " + e.getMessage());
        }
        return "redirect:/user/bills";
    }

    // 3. Hiển thị trang Chi tiết hóa đơn (Biên lai điện tử)
    @GetMapping("/bill-detail/{id}")
    public String showBillDetail(@PathVariable Long id, Model model, RedirectAttributes redirectAttrs) {
        WaterBill bill = billService.getBillById(id);
        
        if (bill == null) {
            redirectAttrs.addFlashAttribute("error", "Hóa đơn không tồn tại!");
            return "redirect:/user/bills";
        }
        
        model.addAttribute("bill", bill);
        return "user/bill-detail"; // Trả về file bill-detail.html
    }

    // =========================================================
    // 4. QUẢN LÝ HỒ SƠ CÁ NHÂN (PROFILE)
    // =========================================================

    @GetMapping("/profile")
    public String viewProfile(Model model, Principal principal) {
        User currentUser = getCurrentUser(principal);
        model.addAttribute("user", currentUser);
        return "user/profile";
    }

    // CẬP NHẬT CHUẨN HỌC THUẬT: Đổi tham số nhận kiểu số nguyên (quota)
    @PostMapping("/profile/update")
    public String updateProfile(@ModelAttribute User user, 
                                @RequestParam(value = "quota", defaultValue = "0") int formQuota,
                                Principal principal, RedirectAttributes redirectAttrs) {
        User currentUser = getCurrentUser(principal);
        
        currentUser.setFullName(user.getFullName());
        currentUser.setAddress(user.getAddress());
        
        // CHUẨN HỌC THUẬT: Cập nhật định mức số khối m³
        currentUser.setQuota(formQuota); 
        
        userService.updateUser(currentUser);
        redirectAttrs.addFlashAttribute("success", "Cập nhật thông tin cá nhân thành công!");
        return "redirect:/user/profile";
    }

    @PostMapping("/profile/change-password")
    public String changePassword(@RequestParam String newPassword, 
                                 @RequestParam String confirmPassword,
                                 Principal principal,
                                 RedirectAttributes redirectAttrs) {
        
        if (!newPassword.equals(confirmPassword)) {
            redirectAttrs.addFlashAttribute("error", "Mật khẩu xác nhận không khớp!");
            return "redirect:/user/profile";
        }

        User currentUser = getCurrentUser(principal);
        userService.changePassword(currentUser.getId(), newPassword); 
        
        redirectAttrs.addFlashAttribute("success", "Đổi mật khẩu thành công!");
        return "redirect:/user/profile";
    }
}