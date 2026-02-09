package ceb.service;

import ceb.model.User;
import ceb.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService implements UserDetailsService { // <--- Quan trọng: Phải implements cái này

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // --- PHẦN 1: DÀNH CHO SPRING SECURITY (ĐĂNG NHẬP) ---
    // Hàm này sẽ được Spring Security tự động gọi khi người dùng bấm nút "Login"
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 1. Tìm user trong Database bằng JDBC Repository
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        // 2. Chuyển đổi từ User (Model của mình) sang UserDetails (Model của Spring Security)
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPassword()) // Mật khẩu này đã được mã hóa trong DB
                .authorities(user.getRole())  // Phân quyền (ADMIN hoặc USER)
                .build();
    }

    // --- PHẦN 2: LOGIC NGHIỆP VỤ (ĐĂNG KÝ) ---
    // Hàm này do AuthController gọi khi người dùng đăng ký tài khoản mới
    public void registerUser(User user) {
        // 1. Mã hóa mật khẩu trước khi lưu (Bắt buộc)
        String encodedPassword = passwordEncoder.encode(user.getPassword());
        user.setPassword(encodedPassword);

        // 2. Gán quyền mặc định là USER nếu chưa có
        if (user.getRole() == null || user.getRole().isEmpty()) {
            user.setRole("USER");
        }

        // 3. Gọi Repository để lưu vào SQL Server
        userRepository.save(user);
    }
}