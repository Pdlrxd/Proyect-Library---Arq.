/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.model;

import java.util.List;

/**
 * Generic paginated response container.
 *
 * @param items the elements in the current page
 * @param page  the zero-based page index
 * @param size  the maximum number of elements per page
 * @param total the total number of elements available
 * @param <T>   the element type
 */
public record Page<T>(List<T> items, int page, int size, long total) {
}