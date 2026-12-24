package io.salad109.conjunctiondetector.satellite;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record SatelliteDetails(
        int noradCatId,
        String objectName,
        String objectId,
        String objectType,
        String countryCode,
        LocalDate launchDate,
        String site,
        OffsetDateTime epoch,
        String tleLine1,
        String tleLine2,
        BigDecimal eccentricity,
        BigDecimal inclination,
        BigDecimal raan,
        BigDecimal argPerigee,
        String rcsSize,
        Double semiMajorAxisKm,
        Double period,
        Double perigeeKm,
        Double apogeeKm
) {
}