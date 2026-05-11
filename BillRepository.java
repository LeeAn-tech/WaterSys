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

    // =====================================================================
    // MAPPER: Chuyển đổi dữ liệu từ Database (ResultSet) sang Object (Java)
    // =====================================================================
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

            // Hứng dữ liệu từ các cột cấu thành giá
            bill.setUsageM3(rs.getDouble("usage_m3")); 
            bill.setSubTotal(rs.getBigDecimal("sub_total"));
            bill.setEnvFee(rs.getBigDecimal("env_fee"));
            bill.setVatFee(rs.getBigDecimal("vat_fee"));
            bill.setTotalMoney(rs.getBigDecimal("total_money"));
            bill.setPaymentStatus(rs.getString("payment_status"));

            // Xử lý an toàn cho kiểu DateTime
            if (rs.getTimestamp("created_at") != null) {
                bill.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
            }

            // Lấy thêm thông tin từ bảng user (do lệnh JOIN)
            try {
                bill.setFullName(rs.getString("full_name"));
                bill.setUsername(rs.getString("username"));
            } catch (SQLException e) { 
                /* Bỏ qua một cách an toàn nếu câu truy vấn không có JOIN bảng users */ 
            }
            
            return bill;
        }
    };

    // =====================================================================
    // CÁC PHƯƠNG THỨC CRUD VÀ NGHIỆP VỤ (CHUẨN JDBC TEMPLATE)
    // =====================================================================

    // 1. Lưu hóa đơn mới
    public void save(WaterBill bill) {
        String sql = "INSERT INTO water_bills (user_id, month, year, old_index, new_index, sub_total, env_fee, vat_fee, total_money, payment_status) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        jdbcTemplate.update(sql, 
            bill.getUserId(), 
            bill.getMonth(), 
            bill.getYear(), 
            bill.getOldIndex(), 
            bill.getNewIndex(),
            bill.getSubTotal(),
            bill.getEnvFee(),
            bill.getVatFee(),
            bill.getTotalMoney(),
            bill.getPaymentStatus() != null ? bill.getPaymentStatus() : "UNPAID"
        );
    }

    // 2. Sửa hóa đơn (Cập nhật lại các chỉ số và tiền)
    public void update(WaterBill bill) {
        String sql = "UPDATE water_bills SET old_index=?, new_index=?, sub_total=?, env_fee=?, vat_fee=?, total_money=? WHERE id=?";
        jdbcTemplate.update(sql, 
            bill.getOldIndex(), 
            bill.getNewIndex(), 
            bill.getSubTotal(),
            bill.getEnvFee(),
            bill.getVatFee(),
            bill.getTotalMoney(),
            bill.getId()
        );
    }

    // 3. Tìm 1 hóa đơn theo ID
    public WaterBill findById(Long id) {
        String sql = "SELECT b.*, u.full_name, u.username FROM water_bills b " +
                     "JOIN users u ON b.user_id = u.id WHERE b.id = ?";
        List<WaterBill> bills = jdbcTemplate.query(sql, billRowMapper, id);
        return bills.isEmpty() ? null : bills.get(0);
    }

    // 4. Lấy danh sách hóa đơn của 1 user cụ thể
    public List<WaterBill> findByUserId(Long userId) {
        String sql = "SELECT b.*, u.full_name, u.username FROM water_bills b " +
                     "JOIN users u ON b.user_id = u.id " +
                     "WHERE b.user_id = ? ORDER BY b.year DESC, b.month DESC";
        return jdbcTemplate.query(sql, billRowMapper, userId);
    }

    // 5. Lấy tất cả hóa đơn (Cho Admin xem)
    public List<WaterBill> findAll() {
        String sql = "SELECT b.*, u.full_name, u.username FROM water_bills b " +
                     "JOIN users u ON b.user_id = u.id " +
                     "ORDER BY b.created_at DESC";
        return jdbcTemplate.query(sql, billRowMapper);
    }

    // 6. Đổi trạng thái thanh toán (PAID / UNPAID)
    public void updatePaymentStatus(Long id, String status) {
        String sql = "UPDATE water_bills SET payment_status = ? WHERE id = ?";
        jdbcTemplate.update(sql, status, id);
    }

    // 7. Xóa hóa đơn theo ID (HÀM BỔ SUNG ĐỂ SỬA LỖI)
    public void deleteById(Long id) {
        String sql = "DELETE FROM water_bills WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }
}