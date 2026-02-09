package ceb.repository;

import ceb.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

@Repository
public class UserRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // Mapper: Chuyển dữ liệu từ bảng SQL sang Object Java
    private final RowMapper<User> userRowMapper = new RowMapper<User>() {
        @Override
        public User mapRow(ResultSet rs, int rowNum) throws SQLException {
            User user = new User();
            user.setId(rs.getLong("id"));
            user.setUsername(rs.getString("username"));
            user.setPassword(rs.getString("password"));
            user.setFullName(rs.getString("full_name"));
            user.setAddress(rs.getString("address"));
            user.setRole(rs.getString("role"));
            return user;
        }
    };

    public Optional<User> findByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        try {
            User user = jdbcTemplate.queryForObject(sql, userRowMapper, username);
            return Optional.ofNullable(user);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public void save(User user) {
        String sql = "INSERT INTO users (username, password, full_name, address, role) VALUES (?, ?, ?, ?, ?)";
        if (user.getRole() == null) user.setRole("USER");
        
        jdbcTemplate.update(sql, 
            user.getUsername(), 
            user.getPassword(), 
            user.getFullName(), 
            user.getAddress(), 
            user.getRole()
        );
    }
    public java.util.List<User> findAll() {
        String sql = "SELECT * FROM users WHERE role = 'USER'";
        return jdbcTemplate.query(sql, userRowMapper);
    }
}