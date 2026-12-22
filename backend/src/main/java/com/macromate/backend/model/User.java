package com.macromate.backend.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.Instant;

@Data                   // Lombok: generates getters, setters, equals, hashCode, toString
@NoArgsConstructor      // Lombok: generates no-arg constructor
@AllArgsConstructor     // Lombok: generates constructor with all fields
@Builder                // Lombok: enables User.builder().email("x").build() pattern
@Document(collection = "users")  // Maps this class to the "users" MongoDB collection
public class User {

    @Id  // Maps to MongoDB's _id field
    private String id;

    @Indexed(unique = true)  // Creates a unique index on this field in MongoDB
    private String email;

    private String password;  // stores BCrypt hashed password, never plaintext

    private String name;

    private Instant createdAt;

    private Instant updatedAt;
}
