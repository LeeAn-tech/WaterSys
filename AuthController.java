package ceb.controller;

import ceb.model.User;
import ceb.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    @Autowired 
    private UserService userService;

    // =========================================================
    // 1. HIỂN THỊ TRANG ĐĂNG NHẬP
    // =========================================================
    @GetMapping("/login")
    public String login() {
        // Chuẩn UX: Nếu người dùng đã đăng nhập rồi thì chặn không cho vào form login nữa
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            return "redirect:/"; // Đẩy về HomeController để phân luồng (Admin/User)
        }
        
        return "login";
    }

    // =========================================================
    // 2. HIỂN THỊ TRANG ĐĂNG KÝ
    // =========================================================
    @GetMapping("/register")
    public String registerForm(Model model) {
        // Chặn người dùng đã đăng nhập truy cập trang đăng ký
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            return "redirect:/";
        }
        
        // Khởi tạo đối tượng User rỗng để form HTML hứng dữ liệu
        model.addAttribute("user", new User());
        return "register";
    }

    // =========================================================
    // 3. XỬ LÝ DỮ LIỆU ĐĂNG KÝ (POST)
    // =========================================================
    @PostMapping("/register")
    public String registerSubmit(@ModelAttribute User user, RedirectAttributes redirectAttributes) {
        try {
            // Chuẩn học thuật: BẮT BUỘC phải kiểm tra username đã tồn tại chưa
            if (userService.getUserByUsername(user.getUsername()) != null) {
                // Sử dụng RedirectAttributes để gửi thông báo lỗi mà không bị lộ trên URL
                redirectAttributes.addFlashAttribute("error", "Tên đăng nhập này đã có người sử dụng. Vui lòng chọn tên khác!");
                return "redirect:/register";
            }

            // Gọi Service để xử lý: băm mật khẩu (BCrypt) và lưu DB (JDBC)
            userService.registerUser(user);
            
            // Đăng ký thành công, đẩy về trang đăng nhập kèm thông báo
            redirectAttributes.addFlashAttribute("success", "Đăng ký thành công! Vui lòng đăng nhập để tiếp tục.");
            return "redirect:/login";
            
        } catch (Exception e) {
            // Bắt lỗi hệ thống (rớt mạng DB, v.v.) tránh văng trang Whitelabel Error Page
            redirectAttributes.addFlashAttribute("error", "Hệ thống đang bận, không thể đăng ký lúc này. Lỗi: " + e.getMessage());
            return "redirect:/register";
        }
    }
    // =========================================================
    // 4. CHỨC NĂNG QUÊN MẬT KHẨU
    // =========================================================
    
    // Hiện form quên mật khẩu
    @GetMapping("/forgot-password")
    public String forgotPasswordForm() {
        return "forgot_password"; // Trả về file forgot_password.html
    }

    // Xử lý logic khi người dùng bấm nút Khôi phục
    @PostMapping("/forgot-password")
    public String processForgotPassword(
            @RequestParam("username") String username,
            @RequestParam("fullName") String fullName,
            @RequestParam("newPassword") String newPassword,
            @RequestParam("confirmPassword") String confirmPassword,
            RedirectAttributes redirectAttrs) {

        // 1. Kiểm tra mật khẩu nhập lại có khớp không
        if (!newPassword.equals(confirmPassword)) {
            redirectAttrs.addFlashAttribute("error", "Mật khẩu xác nhận không khớp!");
            return "redirect:/forgot-password";
        }

        // 2. Gọi Service để xử lý đổi mật khẩu
        try {
            userService.resetPassword(username, fullName, newPassword);
            // Đổi thành công thì đẩy về trang đăng nhập
            redirectAttrs.addFlashAttribute("success", "Khôi phục mật khẩu thành công! Vui lòng đăng nhập bằng mật khẩu mới.");
            return "redirect:/login";
        } catch (IllegalArgumentException e) {
            // Sai tên hoặc sai username thì báo lỗi tại trang hiện tại
            redirectAttrs.addFlashAttribute("error", e.getMessage());
            return "redirect:/forgot-password";
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("error", "Hệ thống đang bận, vui lòng thử lại sau.");
            return "redirect:/forgot-password";
        }
    }
    // =========================================================
    // 5. HIỂN THỊ TRANG ĐĂNG XUẤT THÀNH CÔNG
    // =========================================================
    @GetMapping("/logout-success")
    public String logoutSuccessPage() {
        // Trả về file templates/logout.html có hiệu ứng đếm ngược
        return "logout"; 
    }
}