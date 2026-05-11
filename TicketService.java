package ceb.service;

import ceb.model.SupportTicket;
import ceb.repository.TicketRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TicketService {

    @Autowired
    private TicketRepository ticketRepository;

    public void createTicket(Long userId, String subject, String message) {
        if (subject == null || subject.trim().isEmpty() || message == null || message.trim().isEmpty()) {
            throw new IllegalArgumentException("Tiêu đề và nội dung không được để trống!");
        }
        SupportTicket ticket = new SupportTicket();
        ticket.setUserId(userId);
        ticket.setSubject(subject);
        ticket.setMessage(message);
        ticketRepository.save(ticket);
    }

    public void replyTicket(Long ticketId, String response) {
        if (response == null || response.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập nội dung phản hồi!");
        }
        ticketRepository.updateResponse(ticketId, response);
    }

    public List<SupportTicket> getUserTickets(Long userId) {
        return ticketRepository.findByUserId(userId);
    }

    public List<SupportTicket> getAllTickets() {
        return ticketRepository.findAll();
    }
}