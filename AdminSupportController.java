package ceb.controller;

import ceb.service.TicketService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/support")
public class AdminSupportController {

    @Autowired
    private TicketService ticketService;

    // Hiển thị danh sách tất cả các yêu cầu hỗ trợ
    @GetMapping
    public String listAllTickets(Model model) {
        model.addAttribute("tickets", ticketService.getAllTickets());
        model.addAttribute("activePage", "support"); // Sáng nút menu "Hỗ trợ"
        return "admin/support_list";
    }

    // Xử lý Gửi câu trả lời cho Khách hàng
    @PostMapping("/reply")
    public String replyTicket(@RequestParam Long ticketId, 
                              @RequestParam String response, 
                              RedirectAttributes redirectAttrs) {
        try {
            // Xác thực dữ liệu đầu vào chuẩn học thuật
            if (response == null || response.trim().isEmpty()) {
                throw new IllegalArgumentException("Vui lòng nhập nội dung phản hồi!");
            }
            if (ticketId == null) {
                throw new IllegalArgumentException("Không xác định được ID của phiếu hỗ trợ!");
            }

            // Gọi Service cập nhật Database
            ticketService.replyTicket(ticketId, response);
            redirectAttrs.addFlashAttribute("success", "Đã gửi phản hồi thành công và chuyển trạng thái thành Đã giải quyết!");
            
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("error", "Có lỗi xảy ra: " + e.getMessage());
        }
        
        // Luôn trả về danh sách sau khi thao tác
        return "redirect:/admin/support";
    }
}