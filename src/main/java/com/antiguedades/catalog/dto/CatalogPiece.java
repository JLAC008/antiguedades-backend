package com.antiguedades.catalog.dto;

import java.util.UUID;

public record CatalogPiece(UUID id, Long lotNumber, String name, String type) {}
