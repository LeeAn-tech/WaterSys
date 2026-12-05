package ceb.controller;

import ceb.model.User;
import ceb.model.WaterBill;
import ceb.service.BillService;
import ceb.service.UserService;
import ceb.util.UserExcelExporter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ceb.service.TicketService;

import java.io.ByteArrayOutputStream;
import java.security.Principal;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Controller
@RequestMapping("/admin")
public class AdminController {

    // CHUẨN HỌC THUẬT: Chỉ tiêm Service vào Controller, KHÔNG tiêm Repository
    @Autowired
    private BillService billService;

    @Autowired
    private UserService userService;

    @Autowired
    private TicketService ticketService;

    // =========================================================
    // 1. DASHBOARD & DANH SÁCH
    // =========================================================

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        // 1. Lấy toàn bộ danh sách Khách hàng
        List<User> users = userService.getAllUsers();
        
        // 2. Lấy toàn bộ danh sách Hóa đơn
        List<WaterBill> bills = billService.getAllBills();
        
        // 3. TÍNH TOÁN LOGIC: Doanh thu dự kiến (Tổng tiền tất cả hóa đơn)
        // Dùng .doubleValue() để ép kiểu an toàn từ BigDecimal sang double
        double totalRevenue = bills.stream()
                .mapToDouble(bill -> bill.getTotalMoney() != null ? bill.getTotalMoney().doubleValue() : 0.0)
                .sum();
                
        // 4. TỐI ƯU UI: Chỉ lấy 5 hóa đơn mới nhất cho phần "Hóa đơn vừa chốt"
        // Tránh truyền toàn bộ hàng ngàn hóa đơn làm vỡ và chậm giao diện
        List<WaterBill> recentBills = bills.stream()
                .sorted((b1, b2) -> Long.compare(b2.getId(), b1.getId())) // Sắp xếp ID giảm dần (mới nhất lên đầu)
                .limit(5) // Lấy đúng 5 dòng
                .collect(java.util.stream.Collectors.toList());

        // 5. Đẩy dữ liệu ra View (Model)
        model.addAttribute("users", users);
        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("bills", recentBills); // Trả về 5 hóa đơn mới nhất

        // 6. SỐ LIỆU HIỂN THỊ CHO BẢNG ĐIỀU KHIỂN (chỉ đọc, không thay đổi dữ liệu)
        double paidRevenue = 0, totalUsage = 0;
        long paidCount = 0;
        // Gom theo kỳ (năm*100 + tháng) → [đã thu, chưa thu, m³]
        Map<Integer, double[]> byPeriod = new TreeMap<>();
        for (WaterBill b : bills) {
            double money = b.getTotalMoney() != null ? b.getTotalMoney().doubleValue() : 0.0;
            double usage = Math.max(0, b.getNewIndex() - b.getOldIndex());
            double[] slot = byPeriod.computeIfAbsent(b.getYear() * 100 + b.getMonth(), k -> new double[3]);
            if (b.isPaid()) { paidRevenue += money; paidCount++; slot[0] += money; }
            else { slot[1] += money; }
            slot[2] += usage;
            totalUsage += usage;
        }
        List<Map<String, Object>> revenueChart = new ArrayList<>();
        byPeriod.forEach((key, v) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("month", key % 100);
            row.put("year", key / 100);
            row.put("paid", Math.round(v[0]));
            row.put("unpaid", Math.round(v[1]));
            row.put("usage", Math.round(v[2] * 10) / 10.0);
            revenueChart.add(row);
        });
        // Chỉ giữ 12 kỳ gần nhất cho biểu đồ
        List<Map<String, Object>> recentPeriods = revenueChart.size() > 12
                ? revenueChart.subList(revenueChart.size() - 12, revenueChart.size())
                : revenueChart;
        long customerCount = users.stream().filter(u -> !"ADMIN".equalsIgnoreCase(u.getRole())).count();
        long pendingTickets = ticketService.getAllTickets().stream()
                .filter(t -> "PENDING".equalsIgnoreCase(t.getStatus()))
                .count();

        model.addAttribute("paidRevenue", paidRevenue);
        model.addAttribute("unpaidRevenue", totalRevenue - paidRevenue);
        model.addAttribute("paidCount", paidCount);
        model.addAttribute("unpaidCount", bills.size() - paidCount);
        model.addAttribute("billCount", bills.size());
        model.addAttribute("totalUsage", totalUsage);
        model.addAttribute("customerCount", customerCount);
        model.addAttribute("pendingTickets", pendingTickets);
        model.addAttribute("revenueChart", recentPeriods);
        model.addAttribute("collectionRate", totalRevenue > 0 ? Math.round(paidRevenue * 1000.0 / totalRevenue) / 10.0 : 0.0);

        return "admin/admin_dashboard";
    }

    // =========================================================
    // 2. CHỨC NĂNG GHI NƯỚC (TẠO HÓA ĐƠN)
    // =========================================================

    @GetMapping("/bills/create")
    public String showSelectUserForBill(Model model) {
        List<User> users = userService.getAllUsers(); 
        model.addAttribute("users", users);
        model.addAttribute("pageTitle", "Chọn khách hàng ghi nước");
        return "admin/select_user_bill"; 
    }

    @GetMapping("/create-bill/{userId}")
    public String createBillForm(@PathVariable Long userId, Model model, RedirectAttributes redirectAttrs) {
        User user = userService.getUserById(userId); // Chuẩn JDBC trả về Object hoặc null
        
        if (user == null) {
            redirectAttrs.addFlashAttribute("error", "Không tìm thấy khách hàng!");
            return "redirect:/admin/bills/create";
        }

        WaterBill bill = new WaterBill();
        bill.setUserId(userId);
        bill.setFullName(user.getFullName());
        bill.setUsername(user.getUsername());

        // GIAO DIỆN: Gợi ý sẵn kỳ thu hiện tại và chỉ số cũ = chỉ số mới của kỳ gần nhất (vẫn sửa được)
        LocalDate today = LocalDate.now();
        bill.setMonth(today.getMonthValue());
        bill.setYear(today.getYear());
        List<WaterBill> history = billService.getMyBills(userId); // Sắp xếp mới → cũ
        WaterBill lastBill = history.isEmpty() ? null : history.get(0);
        if (lastBill != null) {
            bill.setOldIndex(lastBill.getNewIndex());
            // Kỳ hiện tại đã có hóa đơn → gợi ý kỳ kế tiếp để tránh lập trùng kỳ
            if (lastBill.getYear() * 100 + lastBill.getMonth() >= today.getYear() * 100 + today.getMonthValue()) {
                LocalDate next = LocalDate.of(lastBill.getYear(), lastBill.getMonth(), 1).plusMonths(1);
                bill.setMonth(next.getMonthValue());
                bill.setYear(next.getYear());
            }
        }

        model.addAttribute("bill", bill);
        model.addAttribute("customer", user);
        model.addAttribute("lastBill", lastBill);
        return "admin/create_bill";
    }

    @PostMapping("/create-bill")
    public String createBillSubmit(@ModelAttribute WaterBill bill, RedirectAttributes redirectAttrs) {
        try {
            // Service sẽ tự động tính toán bậc thang, thuế phí và lưu DB
            billService.createBill(bill);
            redirectAttrs.addFlashAttribute("success", "Đã tạo hóa đơn thành công!");
        } catch (IllegalArgumentException e) {
            // Bắt lỗi nếu nhập số khối mới < số khối cũ
            redirectAttrs.addFlashAttribute("error", e.getMessage());
            return "redirect:/admin/create-bill/" + bill.getUserId();
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("error", "Có lỗi xảy ra: " + e.getMessage());
        }
        return "redirect:/admin/bills";
    }

    // =========================================================
    // 3. CHỨC NĂNG QUẢN LÝ USER (CRUD & EXCEL)
    // =========================================================

    // THÊM LẠI HÀM NÀY ĐỂ FIX LỖI 404: Đón request trả về trang danh sách Khách hàng
    @GetMapping("/users")
    public String listUsers(Model model, @RequestParam(value = "keyword", required = false) String keyword) {
        List<User> listUsers;
        
        if (keyword != null && !keyword.trim().isEmpty()) {
            // Lọc theo từ khóa (Gọi hàm searchUsers đã định nghĩa trong UserService)
            listUsers = userService.searchUsers(keyword); 
        } else {
            // Lấy toàn bộ nếu không có từ khóa
            listUsers = userService.getAllUsers();
        }
        
        model.addAttribute("users", listUsers);
        model.addAttribute("keyword", keyword);
        // Khai báo phân trang mặc định để không bị lỗi Thymeleaf ở file users.html
        model.addAttribute("currentPage", 1);
        model.addAttribute("totalPages", 1);
        
        return "admin/users"; 
    }

    // ---- TÍNH NĂNG MỚI BỔ SUNG: XUẤT EXCEL ----
    @GetMapping("/users/export")
    public ResponseEntity<byte[]> exportUsersToExcel() {
        try {
            List<User> listUsers = userService.getAllUsers();
            UserExcelExporter exporter = new UserExcelExporter(listUsers);
            
            // Ép file vào ByteArray để xuất ra HTTP chuẩn xác
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            exporter.export(out);
            byte[] bytes = out.toByteArray();
            
            // Định dạng tên file Excel đi kèm mốc thời gian thực
            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmm").format(new Date());
            String fileName = "Danh_Sach_Khach_Hang_" + timestamp + ".xlsx";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.add("Content-Disposition", "attachment; filename=" + fileName);
            
            return new ResponseEntity<>(bytes, headers, org.springframework.http.HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/users/add")
    public String showAddUserForm(Model model) {
        model.addAttribute("user", new User());
        model.addAttribute("pageTitle", "Thêm Khách Hàng Mới");
        return "admin/user_form"; 
    }

    @GetMapping("/users/edit/{id}")
    public String editUserForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttrs) {
        User user = userService.getUserById(id);
        
        if (user == null) {
            redirectAttrs.addFlashAttribute("error", "Không tìm thấy người dùng!");
            return "redirect:/admin/users";
        }
        
        model.addAttribute("user", user);
        return "admin/user_edit";
    }

    // CẬP NHẬT CHUẨN HỌC THUẬT: Đổi từ boolean sang int để nhận số khối định mức
    @PostMapping("/users/save")
    public String saveUser(@ModelAttribute User user, 
                           @RequestParam(value = "quota", defaultValue = "0") int formQuota,
                           RedirectAttributes redirectAttrs) {
        
        user.setQuota(formQuota); // Gán số khối trực tiếp vào user
        userService.saveUser(user);
        redirectAttrs.addFlashAttribute("success", "Lưu thông tin khách hàng thành công!");
        return "redirect:/admin/users"; 
    }

    // CẬP NHẬT CHUẨN HỌC THUẬT: Đổi từ boolean sang int để nhận số khối định mức
    @PostMapping("/users/update")
    public String updateUser(@ModelAttribute User user, 
                             @RequestParam(value = "quota", defaultValue = "0") int formQuota,
                             RedirectAttributes redirectAttrs) {
        
        user.setQuota(formQuota); // Ép cứng giá trị từ Form HTML để chống lỗi ngầm định của Spring
        userService.updateUser(user);
        redirectAttrs.addFlashAttribute("success", "Cập nhật thành công!");
        return "redirect:/admin/users";
    }

    @GetMapping("/users/delete/{id}")
    public String deleteUser(@PathVariable Long id, RedirectAttributes redirectAttrs) {
        try {
            userService.deleteUser(id);
            redirectAttrs.addFlashAttribute("success", "Đã xóa khách hàng!");
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("error", "Không thể xóa khách hàng đang có hóa đơn!");
        }
        return "redirect:/admin/users"; 
    }

    // =========================================================
    // 4. XỬ LÝ HÓA ĐƠN (THANH TOÁN - IN - XÓA)
    // =========================================================
    // THÊM MỚI HÀM NÀY ĐỂ FIX LỖI 404: Đón request và hiển thị danh sách Hóa Đơn
    @GetMapping("/bills")
    public String listBills(Model model, 
                            @RequestParam(value = "keyword", required = false) String keyword,
                            @RequestParam(value = "month", required = false) Integer month) {
        
        // 1. Lấy toàn bộ danh sách hóa đơn từ Database
        List<WaterBill> listBills = billService.getAllBills();
        
        // 2. CHUẨN HỌC THUẬT: Áp dụng thuật toán Stream API để lọc dữ liệu (Filter)
        // Lọc theo từ khóa (Tên khách hàng, username, hoặc Mã HĐ)
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.toLowerCase().trim();
            listBills = listBills.stream()
                    .filter(b -> (b.getFullName() != null && b.getFullName().toLowerCase().contains(kw)) ||
                                 (b.getUsername() != null && b.getUsername().toLowerCase().contains(kw)) ||
                                 (b.getId() != null && String.valueOf(b.getId()).equals(kw)))
                    .collect(java.util.stream.Collectors.toList());
        }

        // Lọc theo Tháng
        if (month != null) {
            listBills = listBills.stream()
                    .filter(b -> b.getMonth() == month)
                    .collect(java.util.stream.Collectors.toList());
        }

        // 3. Đẩy dữ liệu ra View (Tương thích với các biến trong file bills.html)
        model.addAttribute("bills", listBills);
        model.addAttribute("keyword", keyword);
        
        // Khai báo phân trang mặc định để không bị lỗi Thymeleaf ở file HTML
        model.addAttribute("currentPage", 1);
        model.addAttribute("totalPages", 1);
        
        return "admin/bills"; 
    }
    
    @GetMapping("/bills/pay/{id}")
    public String payBill(@PathVariable Long id, RedirectAttributes redirectAttrs) {
        try {
            billService.payBill(id); // Dùng hàm payBill bên Service đã viết ở bài trước
            redirectAttrs.addFlashAttribute("success", "Xác nhận thanh toán thành công!");
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/bills";
    }

    // CHUẨN BẢO MẬT: Đổi thành @PostMapping để hứng request từ thẻ <form> bên file HTML
    @PostMapping("/bills/delete/{id}")
    public String deleteBill(@PathVariable Long id, RedirectAttributes redirectAttrs) {
        try {
            // Cần có hàm deleteBill trong BillService
            billService.deleteBill(id); 
            redirectAttrs.addFlashAttribute("success", "Đã hủy hóa đơn thành công!");
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("error", "Lỗi khi xóa hóa đơn: " + e.getMessage());
        }
        return "redirect:/admin/bills";
    }

    @GetMapping("/bills/print/{id}")
    public String printBill(@PathVariable Long id, Model model, RedirectAttributes redirectAttrs) {
        WaterBill bill = billService.getBillById(id);
        if (bill == null) {
            redirectAttrs.addFlashAttribute("error", "Hóa đơn không tồn tại!");
            return "redirect:/admin/bills";
        }
        model.addAttribute("bill", bill);
        return "admin/bill_print"; 
    }

    // =========================================================
    // 5. TRANG CÁ NHÂN (PROFILE) CỦA ADMIN
    // =========================================================

    @GetMapping("/profile")
    public String viewProfile(Model model, Principal principal) {
        // CHUẨN BẢO MẬT: Lấy username của người đang đăng nhập
        String username = principal.getName();
        User user = userService.getUserByUsername(username); 
        
        model.addAttribute("user", user);
        return "admin/profile";
    }

    @PostMapping("/profile/update")
    public String updateProfile(@ModelAttribute User user, Principal principal, RedirectAttributes redirectAttrs) {
        User currentUser = userService.getUserByUsername(principal.getName());
        
        currentUser.setFullName(user.getFullName());
        currentUser.setAddress(user.getAddress());
        
        userService.updateUser(currentUser);
        redirectAttrs.addFlashAttribute("success", "Cập nhật hồ sơ thành công!");
        return "redirect:/admin/profile";
    }

    @PostMapping("/profile/change-password")
    public String changePassword(@RequestParam String newPassword, 
                                 @RequestParam String confirmPassword,
                                 Principal principal,
                                 RedirectAttributes redirectAttrs) {
        
        if (!newPassword.equals(confirmPassword)) {
            redirectAttrs.addFlashAttribute("error", "Mật khẩu xác nhận không khớp!");
            return "redirect:/admin/profile";
        }

        User user = userService.getUserByUsername(principal.getName());
        // Service sẽ đảm nhiệm việc băm mật khẩu (BCrypt)
        userService.changePassword(user.getId(), newPassword); 
        
        redirectAttrs.addFlashAttribute("success", "Đổi mật khẩu thành công!");
        return "redirect:/admin/profile";
    }
}