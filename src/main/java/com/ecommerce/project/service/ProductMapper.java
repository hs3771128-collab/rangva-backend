package com.ecommerce.project.service;

import com.ecommerce.project.model.Product;
import com.ecommerce.project.model.ProductVariant;
import com.ecommerce.project.payload.ProductDTO;
import com.ecommerce.project.payload.ProductVariantDTO;
import com.ecommerce.project.repository.ProductVariantRepository;
import com.ecommerce.project.repository.ReviewRepository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Single place that turns a Product entity into the DTO the storefront uses.
 * Keeps image URLs, variants and rating info consistent everywhere.
 */
@Component
public class ProductMapper {

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private ProductVariantRepository variantRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Value("${image.base.url}")
    private String imageBaseUrl;

    public ProductDTO toDTO(Product product) {
        ProductDTO dto = baseDTO(product);

        List<ProductVariant> variants =
                variantRepository.findByProduct_ProductIdOrderBySortOrderAsc(product.getProductId());
        dto.setVariants(toVariantDTOs(variants));

        Double average = reviewRepository.averageRating(product.getProductId());
        dto.setAvgRating(average == null ? 0.0 : Math.round(average * 10.0) / 10.0);
        dto.setReviewCount(reviewRepository.countByProduct(product.getProductId()));

        return dto;
    }

    /**
     * Bulk version of {@link #toDTO(Product)} for list endpoints. Variants and
     * rating summaries are fetched for the whole page in two queries instead of
     * three per product, which keeps storefront pages fast against a remote DB.
     */
    public List<ProductDTO> toDTOs(List<Product> products) {
        if (products == null || products.isEmpty()) {
            return new ArrayList<>();
        }

        List<Long> productIds = products.stream()
                .map(Product::getProductId)
                .filter(id -> id != null)
                .toList();

        Map<Long, List<ProductVariantDTO>> variantsByProduct = new HashMap<>();
        if (!productIds.isEmpty()) {
            Map<Long, List<ProductVariant>> grouped = variantRepository
                    .findByProduct_ProductIdInOrderBySortOrderAsc(productIds)
                    .stream()
                    .collect(Collectors.groupingBy(
                            variant -> variant.getProduct().getProductId(),
                            LinkedHashMap::new,
                            Collectors.toList()));
            grouped.forEach((productId, variants) ->
                    variantsByProduct.put(productId, toVariantDTOs(variants)));
        }

        Map<Long, double[]> ratings = new HashMap<>();
        if (!productIds.isEmpty()) {
            for (Object[] row : reviewRepository.ratingSummary(productIds)) {
                Long productId = ((Number) row[0]).longValue();
                double average = row[1] == null ? 0.0 : ((Number) row[1]).doubleValue();
                long count = row[2] == null ? 0L : ((Number) row[2]).longValue();
                ratings.put(productId, new double[]{average, count});
            }
        }

        List<ProductDTO> result = new ArrayList<>(products.size());
        for (Product product : products) {
            ProductDTO dto = baseDTO(product);
            dto.setVariants(variantsByProduct.getOrDefault(product.getProductId(), new ArrayList<>()));

            double[] rating = ratings.getOrDefault(product.getProductId(), new double[]{0.0, 0.0});
            dto.setAvgRating(Math.round(rating[0] * 10.0) / 10.0);
            dto.setReviewCount((long) rating[1]);
            result.add(dto);
        }
        return result;
    }

    private ProductDTO baseDTO(Product product) {
        ProductDTO dto = modelMapper.map(product, ProductDTO.class);
        dto.setImage(constructImageUrl(product.getImage()));

        if (product.getCategory() != null) {
            dto.setCategoryId(product.getCategory().getCategoryId());
            dto.setCategoryName(product.getCategory().getCategoryName());
        }
        return dto;
    }

    private List<ProductVariantDTO> toVariantDTOs(List<ProductVariant> variants) {
        return variants.stream()
                .map(v -> new ProductVariantDTO(v.getVariantId(), v.getLabel(), v.getVariantType(),
                        v.getStock(), v.getExtraPrice(), v.getSortOrder()))
                .toList();
    }

    public String constructImageUrl(String imageName) {
        if (imageName == null || imageName.isBlank()) {
            return imageName;
        }
        if (imageName.startsWith("http://") || imageName.startsWith("https://")) {
            return imageName;
        }
        return imageBaseUrl.endsWith("/") ? imageBaseUrl + imageName : imageBaseUrl + "/" + imageName;
    }
}
