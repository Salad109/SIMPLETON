package io.salad109.conjunctiondetector.satellite;

import java.math.BigDecimal;

public record OrbitPoint(int id, String name, double apogeeKm, BigDecimal inclination) {
}
