package ceb.repository;

import ceb.model.PaymentConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;

@Repository
public class PaymentConfigRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // Định nghĩa cách map từ SQL sang Java Object
    private final RowMapper<PaymentConfig> rowMapper = new RowMapper<PaymentConfig>() {
        @Override
        public PaymentConfig mapRow(ResultSet rs, int rowNum) throws SQLException {
            PaymentConfig config = new PaymentConfig();
            config.setId(rs.getInt("id"));
            config.setMethodCode(rs.getString("method_code"));
            config.setBankBin(rs.getString("bank_bin"));
            config.setAccountNumber(rs.getString("account_number"));
            config.setAccountName(rs.getString("account_name"));
            config.setLogoUrl(rs.getString("logo_url"));
            return config;
        }
    };

    // Hàm tìm cấu hình theo mã (VIETQR hoặc MOMO)
    public PaymentConfig findByMethodCode(String methodCode) {
        String sql = "SELECT * FROM payment_config WHERE method_code = ?";
        try {
            // queryForObject dùng để lấy 1 dòng duy nhất
            return jdbcTemplate.queryForObject(sql, rowMapper, methodCode);
        } catch (EmptyResultDataAccessException e) {
            return null; // Không tìm thấy thì trả về null
        }
    }
}