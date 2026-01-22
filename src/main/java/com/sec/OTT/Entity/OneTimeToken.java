package com.sec.OTT.Entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

@Entity
public class OneTimeToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String token; // The UUID
    private String email;
    private LocalDateTime expiryDate;

    // Getters, Setters, Constructors
    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiryDate);
    }
}