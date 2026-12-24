package io.salad109.conjunctiondetector.satellite.internal;

import io.salad109.conjunctiondetector.satellite.OrbitPoint;
import io.salad109.conjunctiondetector.satellite.Satellite;
import io.salad109.conjunctiondetector.satellite.SatelliteBriefInfo;
import io.salad109.conjunctiondetector.satellite.SatelliteDetails;
import io.salad109.conjunctiondetector.satellite.SatelliteScanInfo;
import io.salad109.conjunctiondetector.satellite.SatelliteService.NameTokenCount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SatelliteRepository extends JpaRepository<Satellite, Integer> {

    String LEO = "s.apogeeKm <= 2000";
    String MEO = "s.apogeeKm > 2000 AND s.apogeeKm < 35000 AND s.perigeeKm > 2000";
    String GEO = "s.apogeeKm BETWEEN 35000 AND 37000 AND s.perigeeKm > 2000";

    String SEARCH = """
            WHERE (:name = ''
                OR s.objectName LIKE CONCAT('%', :name, '%')
                OR s.noradCatId = :noradId
                OR (:name LIKE '____-___%' AND s.objectId LIKE CONCAT(:name, '%')))
              AND (:type = '' OR s.objectType = :type)
              AND (:withConjunctions = false OR s.conjunctionCount > 0)
              AND (:orbit = ''
            """ +
            " OR (:orbit = 'LEO' AND " + LEO + ")" +
            " OR (:orbit = 'MEO' AND " + MEO + ")" +
            " OR (:orbit = 'GEO' AND " + GEO + "))";

    long countByObjectType(String objectType);

    @Query(value = """
            WITH tokens AS (
                SELECT regexp_split_to_table(upper(trim(object_name)), '[^A-Z0-9]+') AS fragment
                FROM satellite
                WHERE object_name IS NOT NULL
            )
            SELECT fragment, COUNT(*) AS count
            FROM tokens
            WHERE length(fragment) >= 3
              AND fragment ~ '[A-Z]'
              AND fragment NOT IN ('DEB', 'OBJECT', 'ASSIGNED', 'TBA')
            GROUP BY fragment
            ORDER BY count DESC
            LIMIT :limit
            """, nativeQuery = true)
    List<NameTokenCount> findTopNameTokens(int limit);

    @Query("SELECT COUNT(s) FROM Satellite s WHERE " + LEO)
    long countLeo();

    @Query("SELECT COUNT(s) FROM Satellite s WHERE " + GEO)
    long countGeo();

    @Query("SELECT COUNT(s) FROM Satellite s WHERE " + MEO)
    long countMeo();

    @Query("""
            SELECT s.noradCatId, s.objectName, ROUND(s.apogeeKm, 0), s.inclination
            FROM Satellite s
            """ + SEARCH + " AND s.apogeeKm IS NOT NULL AND s.inclination IS NOT NULL ORDER BY s.noradCatId")
    List<OrbitPoint> getOrbitPoints(String name, int noradId, String type, String orbit, boolean withConjunctions);

    int deleteSatellitesByNoradCatIdNotIn(Collection<Integer> id);

    Optional<SatelliteDetails> findSatelliteDetailsByNoradCatId(int noradCatId);

    @Query("""
            SELECT s.noradCatId, s.tleLine1, s.tleLine2, s.epoch, s.objectType
            FROM Satellite s
            """)
    List<SatelliteScanInfo> findAllSatelliteScanInfo();

    @Query("""
            SELECT s.noradCatId, s.objectName, s.objectType, s.countryCode, s.perigeeKm, s.apogeeKm,
                   s.inclination, s.period, s.conjunctionCount
            FROM Satellite s
            """ + SEARCH)
    Page<SatelliteBriefInfo> getSatelliteBriefInfos(String name, int noradId, String type, String orbit,
                                                    boolean withConjunctions, Pageable pageable);

    @SuppressWarnings("SqlWithoutWhere")
    @Modifying
    @Query(value = """
            UPDATE satellite s SET conjunction_count = (
                SELECT COUNT(*) FROM conjunction c
                WHERE c.object1_norad_id = s.norad_cat_id
                   OR c.object2_norad_id = s.norad_cat_id
            )
            """, nativeQuery = true)
    void updateConjunctionCounts();
}
