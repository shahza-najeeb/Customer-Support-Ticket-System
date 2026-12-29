package com.shahza.tickets.config;
import com.shahza.tickets.domain.*;
import com.shahza.tickets.repository.UserRepository;
import com.shahza.tickets.service.TicketService;
import com.shahza.tickets.web.Dtos;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;
/** Demo accounts + sample tickets, created once. Disable with app.seed.enabled=false. */
@Configuration
public class DataSeeder {
  @Bean CommandLineRunner seed(UserRepository users, PasswordEncoder encoder, TicketService tickets,
      @Value("${app.seed.enabled:true}") boolean enabled) {
    return args -> {
      if (!enabled || users.existsByEmail("admin@demo.local")) return;
      users.save(new AppUser("Demo Admin", "admin@demo.local", encoder.encode("Admin123!"), Enums.Role.ADMIN));
      AppUser agent = users.save(new AppUser("Asha Agent", "agent@demo.local", encoder.encode("Agent123!"), Enums.Role.AGENT));
      AppUser customer = users.save(new AppUser("Demo Customer", "customer@demo.local", encoder.encode("Customer123!"), Enums.Role.CUSTOMER));
      Ticket t1 = tickets.create(customer, new Dtos.CreateTicketRequest(
          "Charged twice for subscription",
          "I was charged twice this month and need a refund for the duplicate payment. Invoice shows two payments.", null, null));
      tickets.update(agent, t1.getId(), new Dtos.UpdateTicketRequest(null, null, null, agent.getId()));
      tickets.create(customer, new Dtos.CreateTicketRequest(
          "App crashes on login",
          "The app shows an error and crashes every time I try to login. This is urgent, I cannot work.", null, null));
    };
  }
}
