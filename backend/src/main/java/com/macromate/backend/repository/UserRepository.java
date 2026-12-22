package com.macromate.backend.repository;

import com.macromate.backend.model.User;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

// MongoRepository<User, String> means:
//   - User  → the document type
//   - String → the type of the @Id field
// This gives us save(), findById(), findAll(), deleteById() etc. for free
public interface UserRepository extends MongoRepository<User, String> {

    // Spring Data reads the method name and generates the query automatically:
    // "find one User where email = ?"
    Optional<User> findByEmail(String email);

    // "does a User exist where email = ?"
    boolean existsByEmail(String email);
}
