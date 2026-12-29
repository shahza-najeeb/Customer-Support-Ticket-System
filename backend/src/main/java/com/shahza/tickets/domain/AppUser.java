package com.shahza.tickets.domain;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name = "app_users")
public class AppUser {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  @Column(nullable = false) private String name;
  @Column(nullable = false, unique = true) private String email;
  @Column(nullable = false) private String passwordHash;
  @Enumerated(EnumType.STRING) @Column(nullable = false) private Enums.Role role;
  private Instant createdAt = Instant.now();
  public AppUser() {}
  public AppUser(String name, String email, String passwordHash, Enums.Role role) {
    this.name = name; this.email = email; this.passwordHash = passwordHash; this.role = role;
  }
  public Long getId() { return id; }
  public String getName() { return name; }
  public String getEmail() { return email; }
  public String getPasswordHash() { return passwordHash; }
  public Enums.Role getRole() { return role; }
  public Instant getCreatedAt() { return createdAt; }
}
