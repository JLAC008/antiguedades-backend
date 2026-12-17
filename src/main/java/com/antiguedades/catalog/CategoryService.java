package com.antiguedades.catalog;

import com.antiguedades.antique.AntiqueRepository;
import com.antiguedades.catalog.CategoryRepository.CategoryRow;
import com.antiguedades.catalog.dto.CatalogPiece;
import com.antiguedades.catalog.dto.CategoryResponse;
import com.antiguedades.catalog.dto.CategoryResponse.DetailItem;
import com.antiguedades.catalog.dto.CategoryResponse.SubcategoryGroup;
import com.antiguedades.exception.BusinessException;
import com.antiguedades.exception.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class CategoryService {
    private final CategoryRepository categoryRepository;
    private final AntiqueRepository antiqueRepository;

    public CategoryService(CategoryRepository categoryRepository, AntiqueRepository antiqueRepository) {
        this.categoryRepository = categoryRepository;
        this.antiqueRepository = antiqueRepository;
    }

    public List<CategoryResponse> getAll() {
        return categoryRepository.findAll().stream()
            .collect(Collectors.groupingBy(CategoryRow::type, LinkedHashMap::new, Collectors.toList()))
            .values().stream()
            .map(this::toGroup)
            .toList();
    }

    private CategoryResponse toGroup(List<CategoryRow> rows) {
        CategoryRow first = rows.getFirst();
        Map<String, SubcategoryGroup> groups = new LinkedHashMap<>();
        for (CategoryRow row : rows) {
            if (row.subcategory() != null) {
                SubcategoryGroup group = groups.computeIfAbsent(row.subcategory(),
                    key -> new SubcategoryGroup(key, row.subcategoryLabel(), new ArrayList<>()));
                if (row.detail() != null) {
                    group.details().add(new DetailItem(row.detail(), row.detailLabel(), row.detailDescription()));
                }
            }
        }
        return new CategoryResponse(first.type(), first.typeLabel(), List.copyOf(groups.values()));
    }

    public void validateClassification(String type, String subcategory) {
        if (!categoryRepository.subcategoryExists(type, subcategory)) {
            throw new BusinessException("Selecciona una subcategoría que pertenezca al tipo de pieza.");
        }
    }

    @Transactional
    public void createType(String label) {
        try {
            categoryRepository.insertType(UUID.randomUUID().toString(), label.strip());
        } catch (DuplicateKeyException e) {
            throw new BusinessException("Ya existe un tipo con ese nombre.");
        }
    }

    @Transactional
    public void renameType(String type, String label) {
        try {
            if (categoryRepository.renameType(type, label.strip()) == 0) {
                throw new ResourceNotFoundException("Tipo no encontrado.");
            }
        } catch (DuplicateKeyException e) {
            throw new BusinessException("Ya existe un tipo con ese nombre.");
        }
    }

    @Transactional
    public void deleteType(String type) {
        try {
            if (categoryRepository.deleteType(type) == 0) {
                throw new ResourceNotFoundException("Tipo no encontrado.");
            }
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("Elimina primero las subcategorías de este tipo.");
        }
    }

    @Transactional
    public void createSubcategory(String type, String label) {
        String key = UUID.randomUUID().toString();
        String name = label.strip();
        validateSubcategoryName(type, key, name);
        categoryRepository.insertSubcategory(type, key, name);
    }

    @Transactional
    public void renameSubcategory(String type, String key, String label) {
        String name = label.strip();
        validateSubcategoryName(type, key, name);
        if (categoryRepository.renameSubcategory(type, key, name) == 0) {
            throw new ResourceNotFoundException("Subcategoría no encontrada.");
        }
    }

    @Transactional
    public void deleteSubcategory(String type, String key) {
        if (categoryRepository.deleteSubcategory(type, key) == 0) {
            throw new ResourceNotFoundException("Subcategoría no encontrada.");
        }
    }

    public List<CatalogPiece> getUnclassifiedPieces() {
        return antiqueRepository.findUnclassified();
    }

    public List<CatalogPiece> getPiecesForClassification(String type, String subcategory) {
        return antiqueRepository.findByClassification(type, subcategory);
    }

    @Transactional
    public void assignPiece(UUID id, String type, String subcategory, String detail) {
        validateClassification(type, subcategory);
        List<String> allowedDetails = categoryRepository.detailKeys(type, subcategory);
        String selectedDetail = detail == null ? "" : detail;
        if (allowedDetails.isEmpty() ? !selectedDetail.isEmpty() : !allowedDetails.contains(selectedDetail)) {
            throw new BusinessException("Selecciona un detalle válido para esta subcategoría.");
        }
        if (antiqueRepository.assignClassification(id, type, subcategory, selectedDetail) == 0) {
            if (!antiqueRepository.existsById(id)) {
                throw new ResourceNotFoundException("Pieza no encontrada.");
            }
            throw new BusinessException("Esta pieza ya tiene una categoría.");
        }
    }

    private void validateSubcategoryName(String type, String key, String label) {
        // Serialize name changes within a type while preserving any duplicate historical labels.
        if (!categoryRepository.lockType(type)) {
            throw new ResourceNotFoundException("Tipo no encontrado.");
        }
        if (categoryRepository.subcategoryLabelExists(type, key, label)) {
            throw new BusinessException("Ya existe una subcategoría con ese nombre en este tipo.");
        }
    }
}
