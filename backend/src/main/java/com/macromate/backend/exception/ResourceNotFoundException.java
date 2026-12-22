package com.macromate.backend.exception;

// General-purpose exception for when a requested resource doesn't exist.
// You'll use this constantly in future features — e.g. "meal not found", "log entry not found".
//
// The `resourceName` and `id` parameters make the message self-documenting:
//   throw new ResourceNotFoundException("Meal", mealId)
//   → "Meal not found with id: abc123"
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resourceName, String id) {
        super(resourceName + " not found with id: " + id);
    }
}
