package ceb.controller;

import ceb.model.User;
import ceb.service.TicketService;
import ceb.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/user/support")
public class UserSupportController {

    @Autowired
    private TicketService ticketService;

    @Autowired
    private UserService userService;

    @GetMapping
    public String listMyTickets(Model model, Principal principal) {
        User user = userService.getUserByUsername(principal.getName());
        model.addAttribute("tickets", ticketService.getUserTickets(user.getId()));
        model.addAttribute("activePage", "support");
        return "user/support_list";
    }

    @GetMapping("/create")
    public String showCreateForm(Model model) {
        model.addAttribute("activePage", "support");
        return "user/support_create";
    }

    @PostMapping("/create")
    public String createTicket(@RequestParam String subject, 
                               @RequestParam String message, 
                               Principal principal, 
                               RedirectAttributes redirectAttrs) {
        try {
            User user = userService.getUserByUsername(principal.getName());
            ticketService.createTicket(user.getId(), subject, message);
            redirectAttrs.addFlashAttribute("success", "Yêu cầu của bạn đã được gửi đi thành công!");
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/user/support";
    }
}