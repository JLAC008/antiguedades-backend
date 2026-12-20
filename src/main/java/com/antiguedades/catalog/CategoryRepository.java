package com.antiguedades.catalog;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class CategoryRepository {
    private final JdbcClient jdbc;

    public CategoryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<CategoryRow> findAll() {
        return jdbc.sql("""
            SELECT t.type_key, t.label AS type_label, s.subcategory_key, s.label AS subcategory_label,
                   d.detail_key, d.detail_label, d.detail_desc
            FROM catalog_types t
            LEFT JOIN catalog_subcategories s ON s.type_key = t.type_key
            LEFT JOIN categories d ON d.antique_type = s.type_key AND d.subcategory_key = s.subcategory_key
            ORDER BY CASE t.type_key WHEN 'antiguedad' THEN 0 WHEN 'papeleria' THEN 1 ELSE 2 END,
                     LOWER(t.label), t.type_key, LOWER(s.label), s.subcategory_key, LOWER(d.detail_label), d.detail_key
            """).query((row, number) -> new CategoryRow(
                row.getString("type_key"), row.getString("type_label"),
                row.getString("subcategory_key"), row.getString("subcategory_label"),
                row.getString("detail_key"), row.getString("detail_label"), row.getString("detail_desc")
            )).list();
    }

    public boolean lockSubcategory(String type, String key) {
        return jdbc.sql("""
            SELECT subcategory_key FROM catalog_subcategories
            WHERE type_key = :type AND subcategory_key = :key FOR UPDATE
            """).param("type", type).param("key", key).query(String.class).optional().isPresent();
    }

    public List<String> detailKeys(String type, String key) {
        return jdbc.sql("""
            SELECT detail_key FROM categories
            WHERE antique_type = :type AND subcategory_key = :key AND detail_key IS NOT NULL
            """).param("type", type).param("key", key).query(String.class).list();
    }

    public void insertType(String key, String label) {
        jdbc.sql("INSERT INTO catalog_types (type_key, label) VALUES (:key, :label)")
            .param("key", key).param("label", label).update();
    }

    public int renameType(String key, String label) {
        return jdbc.sql("UPDATE catalog_types SET label = :label WHERE type_key = :key")
            .param("key", key).param("label", label).update();
    }

    public int deleteType(String key) {
        return jdbc.sql("DELETE FROM catalog_types WHERE type_key = :key").param("key", key).update();
    }

    public boolean lockType(String key) {
        return jdbc.sql("SELECT type_key FROM catalog_types WHERE type_key = :key FOR UPDATE")
            .param("key", key).query(String.class).optional().isPresent();
    }

    public boolean subcategoryLabelExists(String type, String key, String label) {
        return jdbc.sql("""
            SELECT EXISTS (
                SELECT 1 FROM catalog_subcategories
                WHERE type_key = :type AND LOWER(label) = LOWER(:label) AND subcategory_key <> :key
            )
            """).param("type", type).param("key", key).param("label", label).query(Boolean.class).single();
    }

    public void insertSubcategory(String type, String key, String label) {
        jdbc.sql("""
            INSERT INTO catalog_subcategories (type_key, subcategory_key, label)
            VALUES (:type, :key, :label)
            """).param("type", type).param("key", key).param("label", label).update();
    }

    public int renameSubcategory(String type, String key, String label) {
        return jdbc.sql("""
            UPDATE catalog_subcategories SET label = :label WHERE type_key = :type AND subcategory_key = :key
            """).param("type", type).param("key", key).param("label", label).update();
    }

    public int deleteSubcategory(String type, String key) {
        return jdbc.sql("DELETE FROM catalog_subcategories WHERE type_key = :type AND subcategory_key = :key")
            .param("type", type).param("key", key).update();
    }

    public boolean detailLabelExists(String type, String subcategory, String key, String label) {
        return jdbc.sql("""
            SELECT EXISTS (
                SELECT 1 FROM categories
                WHERE antique_type = :type AND subcategory_key = :subcategory
                  AND detail_key <> :key AND LOWER(detail_label) = LOWER(:label)
            )
            """).param("type", type).param("subcategory", subcategory).param("key", key)
            .param("label", label).query(Boolean.class).single();
    }

    public void insertDetail(String type, String subcategory, String key, String label, String description) {
        jdbc.sql("""
            INSERT INTO categories (antique_type, subcategory_key, detail_key, detail_label, detail_desc)
            VALUES (:type, :subcategory, :key, :label, :description)
            """).param("type", type).param("subcategory", subcategory).param("key", key)
            .param("label", label).param("description", description).update();
    }

    public int renameDetail(String type, String subcategory, String key, String label, String description) {
        return jdbc.sql("""
            UPDATE categories SET detail_label = :label, detail_desc = :description
            WHERE antique_type = :type AND subcategory_key = :subcategory AND detail_key = :key
            """).param("type", type).param("subcategory", subcategory).param("key", key)
            .param("label", label).param("description", description).update();
    }

    public int deleteDetail(String type, String subcategory, String key) {
        return jdbc.sql("""
            DELETE FROM categories
            WHERE antique_type = :type AND subcategory_key = :subcategory AND detail_key = :key
            """).param("type", type).param("subcategory", subcategory).param("key", key).update();
    }

    public record CategoryRow(String type, String typeLabel, String subcategory, String subcategoryLabel,
                              String detail, String detailLabel, String detailDescription) {}
}
