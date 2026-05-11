package ceb.repository;

import ceb.model.WaterUsage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class WaterUsageRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // =====================================================================
    // 1. MAPPER: Chuyển đổi dữ liệu từ SQL sang Object Java
    // =====================================================================
    private final RowMapper<WaterUsage> usageRowMapper = new RowMapper<WaterUsage>() {
        @Override
        public WaterUsage mapRow(ResultSet rs, int rowNum) throws SQLException {
            WaterUsage usage = new WaterUsage();
            usage.setId(rs.getLong("id"));
            usage.setUserId(rs.getLong("user_id"));
            usage.setMonth(rs.getInt("month"));
            usage.setYear(rs.getInt("year"));
            usage.setOldIndex(rs.getDouble("old_index"));
            usage.setNewIndex(rs.getDouble("new_index"));
            usage.setUsageM3(rs.getDouble("usage_m3")); // Từ Computed Column
            usage.setStatus(rs.getString("status"));
            
            // Xử lý an toàn cho ngày tháng
            if (rs.getDate("reading_date") != null) {
                usage.setReadingDate(rs.getDate("reading_date").toLocalDate());
            }

            // Lấy thông tin từ bảng users (Khi dùng lệnh JOIN)
            try {
                usage.setFullName(rs.getString("full_name"));
                usage.setUsername(rs.getString("username"));
                usage.setAddress(rs.getString("address"));
            } catch (SQLException e) {
                // An toàn bỏ qua nếu câu query không có JOIN bảng users
            }
            return usage;
        }
    };

    // =====================================================================
    // 2. CÁC PHƯƠNG THỨC CRUD (THÊM - SỬA - XÓA)
    // =====================================================================

    // Lưu chỉ số mới (Mặc định status là UNBILLED)
    public void save(WaterUsage usage) {
        String sql = "INSERT INTO water_usage (user_id, month, year, old_index, new_index, reading_date, status) " +
                     "VALUES (?, ?, ?, ?, ?, GETDATE(), ?)";
        jdbcTemplate.update(sql, 
            usage.getUserId(), 
            usage.getMonth(), 
            usage.getYear(), 
            usage.getOldIndex(), 
            usage.getNewIndex(),
            "UNBILLED"
        );
    }

    // Sửa chỉ số (Chỉ được sửa khi chưa xuất hóa đơn)
    public void update(WaterUsage usage) {
        String sql = "UPDATE water_usage SET old_index = ?, new_index = ? WHERE id = ?";
        jdbcTemplate.update(sql, 
            usage.getOldIndex(), 
            usage.getNewIndex(), 
            usage.getId()
        );
    }

    // Xóa phiếu ghi (Nếu nhập sai hoàn toàn)
    public void deleteById(Long id) {
        String sql = "DELETE FROM water_usage WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    // Cập nhật trạng thái (Dùng khi kế toán bấm "Tạo hóa đơn" -> chuyển thành BILLED)
    public void updateStatus(Long id, String status) {
        String sql = "UPDATE water_usage SET status = ? WHERE id = ?";
        jdbcTemplate.update(sql, status, id);
    }

    // =====================================================================
    // 3. CÁC PHƯƠNG THỨC TRUY VẤN (TÌM KIẾM)
    // =====================================================================

    // Tìm theo ID
    public WaterUsage findById(Long id) {
        String sql = "SELECT w.*, u.full_name, u.username, u.address FROM water_usage w " +
                     "JOIN users u ON w.user_id = u.id WHERE w.id = ?";
        List<WaterUsage> list = jdbcTemplate.query(sql, usageRowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    // Lấy danh sách tất cả phiếu ghi (Để Admin duyệt)
    public List<WaterUsage> findAll() {
        String sql = "SELECT w.*, u.full_name, u.username, u.address FROM water_usage w " +
                     "JOIN users u ON w.user_id = u.id ORDER BY w.year DESC, w.month DESC, w.id DESC";
        return jdbcTemplate.query(sql, usageRowMapper);
    }

    // Lấy danh sách theo khách hàng
    public List<WaterUsage> findByUserId(Long userId) {
        String sql = "SELECT w.*, u.full_name, u.username, u.address FROM water_usage w " +
                     "JOIN users u ON w.user_id = u.id WHERE w.user_id = ? ORDER BY w.year DESC, w.month DESC";
        return jdbcTemplate.query(sql, usageRowMapper, userId);
    }

    // =====================================================================
    // 4. KIỂM TRA LOGIC NGHIỆP VỤ (VALIDATION)
    // =====================================================================

    /**
     * BẢO MẬT DỮ LIỆU: Kiểm tra xem khách hàng này đã được ghi nước trong Tháng/Năm này chưa?
     * Tránh việc 1 tháng đè 2 phiếu ghi nước gây lỗi tính tiền.
     */
    public boolean existsByUserAndMonthYear(Long userId, int month, int year) {
        String sql = "SELECT COUNT(*) FROM water_usage WHERE user_id = ? AND month = ? AND year = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, userId, month, year);
        return count != null && count > 0;
    }
}