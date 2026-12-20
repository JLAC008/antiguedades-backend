package com.antiguedades.antique;

import com.antiguedades.catalog.dto.CatalogPiece;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface AntiqueRepository extends JpaRepository<Antique, UUID> {
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);

    List<Antique> findByCatalogIdOrderByCreatedAtDesc(UUID catalogId);

    @Query("SELECT a FROM Antique a ORDER BY a.createdAt DESC")
    List<Antique> findAllOrderByCreatedAtDesc();

    List<Antique> findByStatusOrderByCreatedAtDesc(AntiqueStatus status);

    @Query("SELECT a FROM Antique a WHERE " +
           "(:search IS NULL OR LOWER(a.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(a.description) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(a.country) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(a.author) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:type IS NULL OR a.type = :type) " +
           "AND (:subcategory IS NULL OR a.subcategory = :subcategory) " +
           "AND (:detail IS NULL OR a.detail = :detail) " +
           "AND (:condition IS NULL OR a.condition = :condition) " +
           "AND (:status IS NULL OR a.status = :status) " +
           "ORDER BY a.createdAt DESC")
    List<Antique> search(@Param("search") String search,
                         @Param("type") String type,
                         @Param("subcategory") String subcategory,
                         @Param("detail") String detail,
                         @Param("condition") String condition,
                         @Param("status") AntiqueStatus status);

    @Query(value = "SELECT nextval('antique_lot_number_seq')", nativeQuery = true)
    Long nextLotNumber();

    long countByType(String type);
    long countByCatalogId(UUID catalogId);

    @Query("""
        SELECT new com.antiguedades.catalog.dto.CatalogPiece(a.id, a.lotNumber, a.name, a.type)
        FROM Antique a WHERE a.subcategory IS NULL ORDER BY a.lotNumber
        """)
    List<CatalogPiece> findUnclassified();

    @Query("""
        SELECT new com.antiguedades.catalog.dto.CatalogPiece(a.id, a.lotNumber, a.name, a.type)
        FROM Antique a WHERE a.type = :type AND (:subcategory IS NULL OR a.subcategory = :subcategory)
        AND (:detail IS NULL OR a.detail = :detail)
        ORDER BY a.lotNumber
        """)
    List<CatalogPiece> findByClassification(@Param("type") String type, @Param("subcategory") String subcategory,
                                            @Param("detail") String detail);

    @Modifying
    @Query("""
        UPDATE Antique a SET a.detail = ''
        WHERE a.type = :type AND a.subcategory = :subcategory AND a.detail = :detail
        """)
    void clearDetail(@Param("type") String type, @Param("subcategory") String subcategory, @Param("detail") String detail);

    @Modifying
    @Query("""
        UPDATE Antique a SET a.type = :type, a.subcategory = :subcategory, a.detail = :detail
        WHERE a.id = :id AND a.subcategory IS NULL
        """)
    int assignClassification(@Param("id") UUID id, @Param("type") String type,
                             @Param("subcategory") String subcategory, @Param("detail") String detail);
}
