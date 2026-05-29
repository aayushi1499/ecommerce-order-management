package com.ecommerce.service;

import com.ecommerce.dto.request.CreateProductRequest;
import com.ecommerce.dto.request.UpdateProductRequest;
import com.ecommerce.dto.response.ProductResponse;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.model.Product;
import com.ecommerce.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {

    private final ProductRepository productRepository;

    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public ProductResponse create(CreateProductRequest request) {
        if (productRepository.existsBySku(request.sku())) {
            throw new BadRequestException("SKU already exists: " + request.sku());
        }

        Product product = Product.builder()
            .name(request.name())
            .description(request.description())
            .sku(request.sku())
            .price(request.price())
            .stockQuantity(request.stockQuantity())
            .category(request.category())
            .imageUrl(request.imageUrl())
            .build();

        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "products", key = "#id")
    public ProductResponse findById(UUID id) {
        return productRepository.findById(id)
            .map(ProductResponse::from)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> findAll(String search, String category, Pageable pageable) {
        if (search != null && !search.isBlank()) {
            return productRepository.searchProducts(Product.Status.ACTIVE, search, pageable)
                .map(ProductResponse::from);
        }
        if (category != null && !category.isBlank()) {
            return productRepository.findByStatusAndCategoryContainingIgnoreCase(
                Product.Status.ACTIVE, category, pageable
            ).map(ProductResponse::from);
        }
        return productRepository.findByStatus(Product.Status.ACTIVE, pageable).map(ProductResponse::from);
    }

    @Transactional
    @CacheEvict(value = "products", key = "#id")
    public ProductResponse update(UUID id, UpdateProductRequest request) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));

        if (request.name() != null) product.setName(request.name());
        if (request.description() != null) product.setDescription(request.description());
        if (request.price() != null) product.setPrice(request.price());
        if (request.stockQuantity() != null) product.setStockQuantity(request.stockQuantity());
        if (request.category() != null) product.setCategory(request.category());
        if (request.imageUrl() != null) product.setImageUrl(request.imageUrl());
        if (request.status() != null) product.setStatus(request.status());

        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    @CacheEvict(value = "products", key = "#id")
    public void delete(UUID id) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
        product.setStatus(Product.Status.INACTIVE);
        productRepository.save(product);
    }
}
