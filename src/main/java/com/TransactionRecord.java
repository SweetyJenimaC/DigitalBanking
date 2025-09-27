package com;

package com.digitalbank.model;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
public class TransactionRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne
    private Account account;
    private String type;
    private BigDecimal amount;
    private LocalDateTime timestamp;
    private String remarks;

    // Getters and setters
}

