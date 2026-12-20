package com.antiguedades.catalog;

import com.antiguedades.catalog.dto.CatalogPiece;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/categories")
public class AdminCategoryController {
    private final CategoryService categoryService;

    public AdminCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @PostMapping("/types")
    @ResponseStatus(HttpStatus.CREATED)
    public void createType(@Valid @RequestBody NameRequest request) {
        categoryService.createType(request.label());
    }

    @PutMapping("/types/{type}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void renameType(@PathVariable String type, @Valid @RequestBody NameRequest request) {
        categoryService.renameType(type, request.label());
    }

    @DeleteMapping("/types/{type}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteType(@PathVariable String type) {
        categoryService.deleteType(type);
    }

    @PostMapping("/types/{type}/subcategories")
    @ResponseStatus(HttpStatus.CREATED)
    public void createSubcategory(@PathVariable String type, @Valid @RequestBody NameRequest request) {
        categoryService.createSubcategory(type, request.label());
    }

    @PutMapping("/types/{type}/subcategories")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void renameSubcategory(@PathVariable String type, @RequestParam String key,
                                  @Valid @RequestBody NameRequest request) {
        categoryService.renameSubcategory(type, key, request.label());
    }

    @DeleteMapping("/types/{type}/subcategories")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSubcategory(@PathVariable String type, @RequestParam String key) {
        categoryService.deleteSubcategory(type, key);
    }

    @PostMapping("/types/{type}/details")
    @ResponseStatus(HttpStatus.CREATED)
    public void createDetail(@PathVariable String type, @RequestParam String subcategory,
                             @Valid @RequestBody DetailRequest request) {
        categoryService.createDetail(type, subcategory, request.label(), request.description());
    }

    @PutMapping("/types/{type}/details")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void renameDetail(@PathVariable String type, @RequestParam String subcategory, @RequestParam String key,
                             @Valid @RequestBody DetailRequest request) {
        categoryService.renameDetail(type, subcategory, key, request.label(), request.description());
    }

    @DeleteMapping("/types/{type}/details")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDetail(@PathVariable String type, @RequestParam String subcategory, @RequestParam String key) {
        categoryService.deleteDetail(type, subcategory, key);
    }

    @GetMapping("/pieces/unclassified")
    public List<CatalogPiece> getUnclassifiedPieces() {
        return categoryService.getUnclassifiedPieces();
    }

    @GetMapping("/types/{type}/pieces")
    public List<CatalogPiece> getPiecesForClassification(@PathVariable String type,
                                                        @RequestParam(required = false) String subcategory,
                                                        @RequestParam(required = false) String detail) {
        return categoryService.getPiecesForClassification(type, subcategory, detail);
    }

    @PatchMapping("/pieces/{id}/classification")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assignPiece(@PathVariable UUID id, @Valid @RequestBody ClassificationRequest request) {
        categoryService.assignPiece(id, request.type(), request.subcategory(), request.detail());
    }

    public record ClassificationRequest(
        @NotBlank @Size(max = 40) String type,
        @NotBlank @Size(max = 255) String subcategory,
        @Size(max = 200) String detail
    ) {}

    public record NameRequest(
        @NotBlank(message = "Escribe un nombre.")
        @Size(max = 200, message = "El nombre admite hasta 200 caracteres.")
        String label
    ) {}

    public record DetailRequest(
        @NotBlank(message = "Escribe un nombre.")
        @Size(max = 200, message = "El nombre admite hasta 200 caracteres.")
        String label,
        @Size(max = 2000, message = "La descripción admite hasta 2000 caracteres.")
        String description
    ) {}
}
