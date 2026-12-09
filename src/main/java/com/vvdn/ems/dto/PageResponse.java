package com.vvdn.ems.dto;

import org.springframework.data.domain.Page;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.function.Function;

@Schema(description = "Paginated response")
public record PageResponse<T>(
        @Schema(description = "Items on this page")
        List<T> content,
        @Schema(description = "Zero-based page number", example = "0") int page,
        @Schema(description = "Maximum number of items per page", example = "10") int size,
        @Schema(description = "Total number of items", example = "42") long totalElements,
        @Schema(description = "Total number of pages", example = "5") int totalPages,
        @Schema(description = "Whether this is the last page", example = "false") boolean last
) {
    public static <E,T> PageResponse<T> of(Page<E> p, Function<E,T> mapper){
        return new PageResponse<>(p.getContent().stream().map(mapper).toList(),p.getNumber(),p.getSize(),p.getTotalElements(),p.getTotalPages(),p.isLast());
    }
}
