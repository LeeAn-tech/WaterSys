package ceb.repository;

import ceb.model.SupportTicket;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class TicketRepository {

    @Autowired
    private DataSource dataSource;

    // Dành cho User: Tạo phiếu yêu cầu mới
    public void save(SupportTicket ticket) {
        String sql = "INSERT INTO support_tickets (user_id, subject, message, status) VALUES (?, ?, ?, 'PENDING')";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, ticket.getUserId());
            ps.setString(2, ticket.getSubject());
            ps.setString(3, ticket.getMessage());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Dành cho Admin: Cập nhật câu trả lời
    public void updateResponse(Long ticketId, String response) {
        String sql = "UPDATE support_tickets SET admin_response = ?, status = 'RESOLVED' WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, response);
            ps.setLong(2, ticketId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Dành cho User: Lấy danh sách lịch sử hỗ trợ của riêng mình
    public List<SupportTicket> findByUserId(Long userId) {
        List<SupportTicket> tickets = new ArrayList<>();
        String sql = "SELECT * FROM support_tickets WHERE user_id = ? ORDER BY created_at DESC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tickets.add(mapRowToTicket(rs, false));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return tickets;
    }

    // Dành cho Admin: Lấy TẤT CẢ yêu cầu của hệ thống (Kèm thông tin người gửi)
    public List<SupportTicket> findAll() {
        List<SupportTicket> tickets = new ArrayList<>();
        // Chuẩn học thuật: Dùng JOIN để lấy tên người gửi mà không cần Select nhiều lần
        String sql = "SELECT t.*, u.full_name, u.username FROM support_tickets t JOIN users u ON t.user_id = u.id ORDER BY t.created_at DESC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                tickets.add(mapRowToTicket(rs, true));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return tickets;
    }

    private SupportTicket mapRowToTicket(ResultSet rs, boolean includeUserInfo) throws SQLException {
        SupportTicket t = new SupportTicket();
        t.setId(rs.getLong("id"));
        t.setUserId(rs.getLong("user_id"));
        t.setSubject(rs.getString("subject"));
        t.setMessage(rs.getString("message"));
        t.setAdminResponse(rs.getString("admin_response"));
        t.setStatus(rs.getString("status"));
        
        Timestamp timestamp = rs.getTimestamp("created_at");
        if (timestamp != null) {
            t.setCreatedAt(timestamp.toLocalDateTime());
        }

        if (includeUserInfo) {
            t.setFullName(rs.getString("full_name"));
            t.setUsername(rs.getString("username"));
        }
        return t;
    }
}