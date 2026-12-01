// Classe Java HealthResponse du backend S&E.
package com.ong.se.health;

import java.time.Instant;

public record HealthResponse(String status, String application, Instant serverTime) {
}
