package ceb.repository;

import ceb.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class UserRepository {

    @Autowired
    private DataSource dataSource;

    // =========================================================
    // 1. CÁC HÀM TRUY VẤN (SELECT)
    // =========================================================

    // Lấy danh sách tất cả người dùng
    public List<User> findAll() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                users.add(mapRowToUser(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return users;
    }

    // Tìm người dùng theo ID
    public User findById(Long id) {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setLong(1, id); 
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null; 
    }

    // Tìm người dùng theo Username
    public User findByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    // TÌM KIẾM THEO TỪ KHÓA
    public List<User> search(String keyword) {
        List<User> users = new ArrayList<>();
        // Tìm kiếm linh hoạt chứa từ khóa ở tên hoặc tài khoản
        String sql = "SELECT * FROM users WHERE full_name LIKE ? OR username LIKE ?";
        
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            String searchPattern = "%" + keyword + "%";
            ps.setString(1, searchPattern);
            ps.setString(2, searchPattern);
            
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(mapRowToUser(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return users;
    }

    // =========================================================
    // 2. CÁC HÀM THAO TÁC (INSERT, UPDATE, DELETE)
    // =========================================================

    public void save(User user) {
        if (user.getId() == null) {
            // FIX LỖI: Sửa 'has_quota' thành 'quota' và dùng ps.setInt()
            String sql = "INSERT INTO users (username, password, full_name, address, role, quota) VALUES (?, ?, ?, ?, ?, ?)";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                 
                ps.setString(1, user.getUsername());
                ps.setString(2, user.getPassword());
                ps.setString(3, user.getFullName());
                ps.setString(4, user.getAddress());
                ps.setString(5, user.getRole());
                ps.setInt(6, user.getQuota()); // Lưu số khối định mức
                ps.executeUpdate();
                
            } catch (SQLException e) {
                e.printStackTrace();
            }
        } else {
            // FIX LỖI: Sửa 'has_quota' thành 'quota' và dùng ps.setInt()
            String sql = "UPDATE users SET username=?, password=?, full_name=?, address=?, role=?, quota=? WHERE id=?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                 
                ps.setString(1, user.getUsername());
                ps.setString(2, user.getPassword());
                ps.setString(3, user.getFullName());
                ps.setString(4, user.getAddress());
                ps.setString(5, user.getRole());
                ps.setInt(6, user.getQuota()); // Cập nhật số khối định mức
                ps.setLong(7, user.getId());         
                ps.executeUpdate();
                
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public void deleteById(Long id) {
        String sql = "DELETE FROM users WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    // =========================================================
    // 3. CÁC HÀM KIỂM TRA & PHỤ TRỢ
    // =========================================================

    // Kiểm tra Tên đăng nhập tồn tại
    public boolean existsByUsername(String username) {
        String sql = "SELECT COUNT(*) FROM users WHERE username = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
             
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    // Mapper dữ liệu từ Database lên Java Object
    private User mapRowToUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setUsername(rs.getString("username"));
        user.setPassword(rs.getString("password"));
        user.setFullName(rs.getString("full_name")); 
        user.setAddress(rs.getString("address"));
        user.setRole(rs.getString("role"));
        
        // FIX LỖI: Ánh xạ cột quota từ SQL vào Object User
        user.setQuota(rs.getInt("quota")); 
        return user;
    }
}