package com.shahza.tickets.web;
import com.shahza.tickets.domain.*;
import com.shahza.tickets.repository.UserRepository;
import com.shahza.tickets.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
@RestController @RequestMapping("/api/auth")
public class AuthController {
  private final UserRepository users;
  private final PasswordEncoder encoder;
  private final JwtService jwt;
  public AuthController(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
    this.users = users; this.encoder = encoder; this.jwt = jwt;
  }
  /** Public registration always creates a CUSTOMER. Agents/admins are seeded or created by an admin. */
  @PostMapping("/register")
  public ResponseEntity<Dtos.AuthResponse> register(@Valid @RequestBody Dtos.RegisterRequest req) {
    String email = req.email().strip().toLowerCase();
    if (users.existsByEmail(email)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
    }
    AppUser saved = users.save(new AppUser(req.name().strip(), email,
        encoder.encode(req.password()), Enums.Role.CUSTOMER));
    return ResponseEntity.status(HttpStatus.CREATED).body(response(saved));
  }
  @PostMapping("/login")
  public Dtos.AuthResponse login(@Valid @RequestBody Dtos.LoginRequest req) {
    AppUser user = users.findByEmail(req.email().strip().toLowerCase())
        .filter(u -> encoder.matches(req.password(), u.getPasswordHash()))
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
    return response(user);
  }
  private Dtos.AuthResponse response(AppUser u) {
    return new Dtos.AuthResponse(jwt.issue(u), u.getName(), u.getEmail(), u.getRole());
  }
}
