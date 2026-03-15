package com.isdox.back.event;

public record UserCreatedEvent(String email, String generatedPassword) {
}
