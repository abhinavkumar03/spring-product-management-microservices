
package com.tenarai.poc.product.service;

import com.tenarai.poc.product.dto.request.ProductRequest;
import com.tenarai.poc.product.dto.response.ProductResponse;
import com.tenarai.poc.product.entity.Product;
import com.tenarai.poc.product.exception.ProductNotFoundException;
import com.tenarai.poc.product.exception.StockReservationException;
import com.tenarai.poc.product.repository.ProductRepository;
import com.tenarai.poc.product.dto.response.ProductPageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    // Create product
    public ProductResponse createProduct(ProductRequest request) {

        Product product = new Product();

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStockQuantity(request.getStockQuantity());
        product.setCategory(request.getCategory());
        product.setActive(true);

        Product savedProduct = productRepository.save(product);

        return mapToResponse(savedProduct);
    }

    @Transactional(readOnly = true)
    public ProductPageResponse getProducts(
            int page,
            int size,
            String sortBy,
            String direction,
            String search,
            String category
    ) {

        if (page < 0) {
            throw new IllegalArgumentException("Page number cannot be negative");
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100"
            );
        }

        // Allow only known entity fields for sorting.
        List<String> allowedSortFields = List.of(
                "id", "name", "price", "createdAt", "updatedAt"
        );

        if (!allowedSortFields.contains(sortBy)) {
            throw new IllegalArgumentException("Invalid sort field: " + sortBy);
        }

        Sort.Direction sortDirection;

        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Sort direction must be ASC or DESC"
            );
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(sortDirection, sortBy)
        );

        Page<Product> productPage;

        if (search != null && !search.isBlank()) {
            productPage = productRepository
                    .findByActiveTrueAndNameContainingIgnoreCase(
                            search.trim(), pageable
                    );
        } else if (category != null && !category.isBlank()) {
            productPage = productRepository
                    .findByActiveTrueAndCategoryIgnoreCase(
                            category.trim(), pageable
                    );
        } else {
            productPage = productRepository.findByActiveTrue(pageable);
        }

        List<ProductResponse> products = productPage.getContent()
                .stream()
                .map(this::mapToResponse)
                .toList();

        return new ProductPageResponse(
                products,
                productPage.getNumber(),
                productPage.getSize(),
                productPage.getTotalElements(),
                productPage.getTotalPages(),
                productPage.isFirst(),
                productPage.isLast()
        );
    }

    // Get all active products
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {

        return productRepository.findByActiveTrue(Pageable.unpaged())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get product by ID
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {

        Product product = productRepository.findById(id)
                .filter(p -> Boolean.TRUE.equals(p.getActive()))
                .orElseThrow(() ->
                        new ProductNotFoundException(
                                "Product not found with ID: " + id
                        ));

        return mapToResponse(product);
    }

    // Get products by category
    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsByCategory(String category) {

        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Category cannot be blank");
        }

        return productRepository
                .findByActiveTrueAndCategoryIgnoreCase(category.trim(), Pageable.unpaged())
                .getContent()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Update product
    public ProductResponse updateProduct(Long id, ProductRequest request) {

        Product product = productRepository.findById(id)
                .filter(p -> Boolean.TRUE.equals(p.getActive()))
                .orElseThrow(() ->
                        new ProductNotFoundException(
                                "Product not found with ID: " + id
                        ));

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStockQuantity(request.getStockQuantity());
        product.setCategory(request.getCategory());

        Product updatedProduct = productRepository.save(product);

        return mapToResponse(updatedProduct);
    }

    // Delete product
    public void deleteProduct(Long id) {

        Product product = productRepository.findById(id)
                .filter(p -> Boolean.TRUE.equals(p.getActive()))
                .orElseThrow(() ->
                        new ProductNotFoundException(
                                "Product not found with ID: " + id
                        ));

        product.setActive(false);

        productRepository.save(product);
    }

    @Transactional
    public void reserveStock(Long productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero"
            );
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new ProductNotFoundException(
                                "Product not found with ID: " + productId
                        ));

        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new StockReservationException(
                    "PRODUCT_INACTIVE",
                    "Cannot reserve stock for inactive product ID: " + productId,
                    product.getStockQuantity(),
                    quantity
            );
        }

        int updatedRows = productRepository.reserveStock(productId, quantity);
        if (updatedRows == 0) {
            int currentStock = productRepository.findById(productId)
                    .map(Product::getStockQuantity)
                    .orElse(0);
            throw new StockReservationException(
                    "INSUFFICIENT_STOCK",
                    "Insufficient stock for product ID: " + productId
                            + " (available: " + currentStock + ", requested: " + quantity + ")",
                    currentStock,
                    quantity
            );
        }
    }

    @Transactional
    public boolean releaseStock(Long productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero"
            );
        }

        return productRepository.releaseStock(productId, quantity) == 1;
    }

    // Entity to Response DTO conversion
    private ProductResponse mapToResponse(Product product) {

        ProductResponse response = new ProductResponse();

        response.setId(product.getId());
        response.setName(product.getName());
        response.setDescription(product.getDescription());
        response.setPrice(product.getPrice());
        response.setStockQuantity(product.getStockQuantity());
        response.setCategory(product.getCategory());
        response.setActive(product.getActive());
        response.setCreatedAt(product.getCreatedAt());
        response.setUpdatedAt(product.getUpdatedAt());

        return response;
    }
}
