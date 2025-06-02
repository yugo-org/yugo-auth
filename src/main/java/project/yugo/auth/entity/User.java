package project.yugo.auth.entity;


import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

import project.yugo.auth.entity.enums.PassengerType;
import project.yugo.auth.entity.enums.Role;

@Entity
@Table(name= "users")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {
    @Id
    @GeneratedValue(strategy = jakarta.persistence.GenerationType.IDENTITY)
    private UUID id;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(unique = true, nullable = false)
    private Long phoneNumber;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, name = "password_hash")
    private String password;

    @Enumerated(EnumType.STRING)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(name = "user_type")
    private PassengerType passengerType;

    private boolean isVerified;



}
