package com.example.EnterpriseProject.payload.dto.autoline;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AutolineFilterOptionsDto {
    private List<LineOptionDto> lines;
    private List<ProductTypeOptionDto> productTypes;
    private List<String> productSuggestions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LineOptionDto {
        private String id;
        private String name;
        private String factory;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductTypeOptionDto {
        private String id;
        private String name;
    }
}

