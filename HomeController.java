package ceb.controller;

import ceb.model.WaterBill;
import ceb.service.BillService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HomeController {

    @Autowired
    private BillService billService; // Bơm BillService để truy vấn hóa đơn

    // =========================================================
    // TRẠM ĐIỀU PHỐI TRANG CHỦ (SMART ROUTER)
    // =========================================================
    
    @GetMapping("/")
    public String index(Model model) {
        // 1. Lấy thông tin phiên đăng nhập hiện tại từ Spring Security Context
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        // 2. Nếu người dùng ĐÃ ĐĂNG NHẬP hợp lệ
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            
            // 3. Phân luồng giao thông dựa trên Quyền (Role)
            for (GrantedAuthority authority : auth.getAuthorities()) {
                String role = authority.getAuthority();
                
                if (role.equals("ROLE_ADMIN") || role.equals("ADMIN")) {
                    return "redirect:/admin/dashboard"; 
                } else if (role.equals("ROLE_USER") || role.equals("USER")) {
                    return "redirect:/user/home";       
                }
            }
        }

        // 4. Nếu CHƯA ĐĂNG NHẬP, hiển thị trang giao diện giới thiệu chung
        return "index"; 
    }

    // =========================================================
    // CHUẨN HỌC THUẬT: API TRA CỨU NHANH HÓA ĐƠN
    // =========================================================
    @GetMapping("/search")
    public String searchBill(@RequestParam(name = "keyword", required = false) String keyword, Model model) {
        if (keyword != null && !keyword.trim().isEmpty()) {
            try {
                // Xử lý chuỗi an toàn: Bỏ khoảng trắng và dấu # nếu khách hàng gõ thừa (vd: #105)
                String cleanKeyword = keyword.trim().replace("#", "");
                Long billId = Long.parseLong(cleanKeyword);
                
                // Truy vấn Database
                WaterBill bill = billService.getBillById(billId);
                
                if (bill != null) {
                    model.addAttribute("searchResult", bill); // Đẩy dữ liệu ra view
                } else {
                    model.addAttribute("searchError", "Không tìm thấy dữ liệu cho mã hóa đơn: #" + cleanKeyword);
                }
            } catch (NumberFormatException e) {
                // Bắt lỗi rác: Nếu khách hàng nhập chữ thay vì nhập số ID
                model.addAttribute("searchError", "Mã hóa đơn không hợp lệ. Vui lòng chỉ nhập số ID (Ví dụ: 105).");
            }
        }
        
        // Vẫn giữ lại keyword trên ô tìm kiếm để user biết họ vừa gõ gì
        model.addAttribute("keyword", keyword);
        return "index"; // Trả thẳng về trang chủ (chứa sẵn code hiển thị khối searchResult)
    }
}