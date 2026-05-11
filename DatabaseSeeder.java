package ceb.config; 

import ceb.model.User;
import ceb.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DatabaseSeeder implements CommandLineRunner {

    @Autowired
    private UserService userService;

    @Override
    public void run(String... args) throws Exception {
        // Kiểm tra xem tài khoản admin đã tồn tại trong Database chưa
        if (userService.getUserByUsername("admin") == null) {
            
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword("123"); // Cứ truyền mật khẩu thô vào đây
            admin.setFullName("Quản Trị Viên");
            admin.setAddress("TPHCM");
            admin.setRole("ADMIN");
            admin.setQuota(0); 
            
            // CHUẨN LOGIC: Gọi hàm saveUser trong Service. 
            // Hàm này sẽ tự động gọi PasswordEncoder để băm "12356789" thành BCrypt rồi mới lưu xuống DB
            userService.saveUser(admin); 
            
            System.out.println("=================================================");
            System.out.println("ĐÃ TẠO TÀI KHOẢN ADMIN MẶC ĐỊNH THÀNH CÔNG!");
            System.out.println("Tài khoản: admin");
            System.out.println("Mật khẩu: 123");
            System.out.println("=================================================");
        }
    }
}