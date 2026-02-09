package ceb.repository;

import ceb.model.WaterBill;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class BillRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // Mapper nối bảng Bills và Users để lấy tên người dùng
    private final RowMapper<WaterBill> billRowMapper = new RowMapper<WaterBill>() {
        @Override
        public WaterBill mapRow(ResultSet rs, int rowNum) throws SQLException {
            WaterBill bill = new WaterBill();
            bill.setId(rs.getLong("id"));
            bill.setUserId(rs.getLong("user_id"));
            bill.setMonth(rs.getInt("month"));
            bill.setYear(rs.getInt("year"));
            bill.setOldIndex(rs.getDouble("old_index"));
            bill.setNewIndex(rs.getDouble("new_index"));
            bill.setTotalMoney(rs.getBigDecimal("total_money"));
            // Lấy thêm thông tin từ bảng user (do lệnh JOIN)
            try {
                bill.setFullName(rs.getString("full_name"));
                bill.setUsername(rs.getString("username"));
            } catch (SQLException e) { /* Bỏ qua nếu không join */ }
            return bill;
        }
    };

    // 1. Lưu hóa đơn mới
    public void save(WaterBill bill) {
        String sql = "INSERT INTO water_bills (user_id, month, year, old_index, new_index, total_money) VALUES (?, ?, ?, ?, ?, ?)";
        jdbcTemplate.update(sql, bill.getUserId(), bill.getMonth(), bill.getYear(), bill.getOldIndex(), bill.getNewIndex(), bill.getTotalMoney());
    }

    // 2. Lấy danh sách hóa đơn của 1 user cụ thể
    public List<WaterBill> findByUserId(Long userId) {
        String sql = "SELECT b.*, u.full_name, u.username FROM water_bills b " +
                     "JOIN users u ON b.user_id = u.id " +
                     "WHERE b.user_id = ? ORDER BY b.year DESC, b.month DESC";
        return jdbcTemplate.query(sql, billRowMapper, userId);
    }

    // 3. Lấy tất cả hóa đơn (Cho Admin xem)
    public List<WaterBill> findAll() {
        String sql = "SELECT b.*, u.full_name, u.username FROM water_bills b " +
                     "JOIN users u ON b.user_id = u.id " +
                     "ORDER BY b.created_at DESC";
        return jdbcTemplate.query(sql, billRowMapper);
    }
}