package io.github.bharathgopalswamy.accessgate.domain;

import jakarta.persistence.*;

/** A business application people request access to, with one accountable owner. */
@Entity
@Table(name = "app_system")
public class AppSystem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String name;

    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id")
    private AppUser owner;

    protected AppSystem() {
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public AppUser getOwner() { return owner; }
}
