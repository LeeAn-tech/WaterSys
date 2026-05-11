package ceb.service;

import ceb.model.User;
import ceb.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // =========================================================
    // PHẦN 1: DÀNH CHO SPRING SECURITY (ĐĂNG NHẬP)
    // =========================================================
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username);
        
        if (user == null) {
            throw new UsernameNotFoundException("Không tìm thấy người dùng với tài khoản: " + username);
        }

        String role = user.getRole();
        if (role != null && !role.startsWith("ROLE_")) {
            role = "ROLE_" + role;
        }

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPassword())
                .authorities(role)
                .build();
    }

    // =========================================================
    // PHẦN 2: LOGIC NGHIỆP VỤ QUẢN LÝ NGƯỜI DÙNG (CRUD)
    // =========================================================

    @Transactional
    public void registerUser(User user) {
        String encodedPassword = passwordEncoder.encode(user.getPassword());
        user.setPassword(encodedPassword);

        if (user.getRole() == null || user.getRole().trim().isEmpty()) {
            user.setRole("USER");
        }

        userRepository.save(user);
    }

    @Transactional
    public void saveUser(User user) {
        if (user.getPassword() != null && !user.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        }
        
        if (user.getRole() == null || user.getRole().trim().isEmpty()) {
            user.setRole("USER");
        }
        
        userRepository.save(user);
    }

    @Transactional
    public void updateUser(User user) {
        User existingUser = userRepository.findById(user.getId());
        if (existingUser == null) {
            throw new IllegalArgumentException("Người dùng không tồn tại!");
        }

        // Cập nhật Tên và Địa chỉ
        existingUser.setFullName(user.getFullName());
        existingUser.setAddress(user.getAddress());
        
        // CHUẨN HỌC THUẬT: Cập nhật định mức bằng số khối (quota) thay vì boolean
        existingUser.setQuota(user.getQuota());
        
        if (user.getRole() != null && !user.getRole().isEmpty()) {
            existingUser.setRole(user.getRole());
        }

        userRepository.save(existingUser);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public List<User> searchUsers(String keyword) {
        return userRepository.search(keyword);
    }

    public User getUserById(Long id) {
        return userRepository.findById(id);
    }

    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    @Transactional
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    @Transactional
    public void changePassword(Long id, String newPassword) {
        User user = userRepository.findById(id);
        if (user == null) {
            throw new IllegalArgumentException("Người dùng không tồn tại!");
        }
        
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    @Transactional
    public void resetPassword(String username, String fullName, String newPassword) {
        User user = userRepository.findByUsername(username);
        if (user == null) {
            throw new IllegalArgumentException("Lỗi: Tài khoản này không tồn tại trong hệ thống!");
        }

        if (!user.getFullName().trim().equalsIgnoreCase(fullName.trim())) {
            throw new IllegalArgumentException("Lỗi: Thông tin xác minh (Họ và tên) không chính xác! Không thể cấp lại mật khẩu.");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user); 
    }
}