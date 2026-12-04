package io.github.bharathgopalswamy.accessgate.domain;

import io.github.bharathgopalswamy.accessgate.rules.Role;
import jakarta.persistence.*;

@Entity
@Table(name = "app_user")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "job_title")
    private String jobTitle;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manager_id")
    private AppUser manager;

    protected AppUser() {
    }

    public AppUser(String username, String displayName, String jobTitle, String passwordHash, Role role, AppUser manager) {
        this.username = username;
        this.displayName = displayName;
        this.jobTitle = jobTitle;
        this.passwordHash = passwordHash;
        this.role = role;
        this.manager = manager;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public String getJobTitle() { return jobTitle; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public AppUser getManager() { return manager; }

    /** The manager's id, or null for people without a manager. */
    public Long getManagerId() { return manager == null ? null : manager.getId(); }
}
