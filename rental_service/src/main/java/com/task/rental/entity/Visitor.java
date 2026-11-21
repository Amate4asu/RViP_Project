package com.task.rental.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "visitors")
public class Visitor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "middle_name", length = 100)
    private String middleName;

    @Column(nullable = false, length = 30)
    private String phone;

    @Column(length = 254)
    private String email;

    @Column(name = "registered_at", nullable = false)
    private LocalDateTime registeredAt;

    @Column(name = "terminated_at")
    private LocalDateTime terminatedAt;

    @Column(name = "has_disk", nullable = false)
    private boolean hasDisk;

    protected Visitor() {
    }

    public Visitor(
            String lastName,
            String firstName,
            String middleName,
            String phone,
            String email,
            LocalDateTime registeredAt
    ) {
        this.lastName = lastName;
        this.firstName = firstName;
        this.middleName = middleName;
        this.phone = phone;
        this.email = email;
        this.registeredAt = registeredAt;
        this.hasDisk = false;
    }

    public Long getId() {
        return id;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getMiddleName() {
        return middleName;
    }

    public void setMiddleName(String middleName) {
        this.middleName = middleName;
    }
    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public LocalDateTime getRegisteredAt() {
        return registeredAt;
    }

    public LocalDateTime getTerminatedAt() {
        return terminatedAt;
    }

    public boolean isHasDisk() {
        return hasDisk;
    }

    public boolean isActive() {
        return terminatedAt == null;
    }

    public void terminate(LocalDateTime terminatedAt) {
        this.terminatedAt = terminatedAt;
    }

    public void issueDisk() {
        this.hasDisk = true;
    }

    public void returnDisk() {
        this.hasDisk = false;
    }
}