package com.jpmc.midascore.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@RequiredArgsConstructor
@NoArgsConstructor
public class TransactionRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NonNull
    @ManyToOne// A sender can have many transactions
    @JoinColumn(name = "sender_id")// This will be the foreign key
    private UserRecord sender;

    @NonNull
    @ManyToOne
    @JoinColumn(name = "recipient_id")
    private UserRecord recipient;

    @NonNull
    private Float amount;

    @NonNull
    private float incentive;

    private LocalDateTime timestamp;
}
