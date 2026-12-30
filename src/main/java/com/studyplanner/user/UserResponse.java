package com.studyplanner.user;

/** What the API returns about a user. The password hash is never included. */
public record UserResponse(String username) {
}
