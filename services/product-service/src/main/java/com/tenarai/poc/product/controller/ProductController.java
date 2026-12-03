
package com.tenarai.poc.product.controller;

import com.tenarai.poc.product.dto.request.ProductRequest;
import com.tenarai.poc.product.dto.response.ProductResponse;
import com.tenarai.poc.product.service.ProductService;
import com.tenarai.poc.product.dto.response.ProductPageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@Tag(
    name = "Product Management",
    description = "APIs for managing product catalog"
)
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // Create product
    @PostMapping
    @Operation(
            summary = "Create a product",
            description = "Creates a new product in the catalog"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Product created successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error or invalid request body"),
            @ApiResponse(responseCode = "409", description = "Database constraint violation")
    })
    public ResponseEntity<ProductResponse> createProduct(
            @Valid @RequestBody ProductRequest request) {

        ProductResponse response = productService.createProduct(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/page")
    @Operation(
            summary = "Get paginated products",
            description = "Returns paginated active products with sorting, name search, or category filter"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Paginated products retrieved"),
            @ApiResponse(responseCode = "400", description = "Invalid pagination or sort parameters")
    })
    public ResponseEntity<ProductPageResponse> getProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "ASC") String direction,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category
    ) {
        return ResponseEntity.ok(
                productService.getProducts(
                        page, size, sortBy, direction, search, category
                )
        );
    }

    // Get all products
    @GetMapping
    @Operation(
            summary = "Get all active products",
            description = "Returns all active products without pagination"
    )
    @ApiResponse(responseCode = "200", description = "Active products retrieved")
    public ResponseEntity<List<ProductResponse>> getAllProducts() {

        return ResponseEntity.ok(productService.getAllProducts());
    }

    // Get product by ID
    @GetMapping("/{id}")
    @Operation(
            summary = "Get product by ID",
            description = "Returns an active product matching the given ID"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Product found"),
            @ApiResponse(responseCode = "404", description = "Product not found or inactive")
    })
    public ResponseEntity<ProductResponse> getProductById(
            @PathVariable("id") Long id) {

        return ResponseEntity.ok(productService.getProductById(id));
    }

    // Get products by category
    @GetMapping("/category/{category}")
    @Operation(
            summary = "Get products by category",
            description = "Returns active products matching the given category (case-insensitive)"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Matching products retrieved"),
            @ApiResponse(responseCode = "400", description = "Blank category parameter")
    })
    public ResponseEntity<List<ProductResponse>> getProductsByCategory(
            @PathVariable("category") String category) {

        return ResponseEntity.ok(
                productService.getProductsByCategory(category));
    }

    // Update product
    @PutMapping("/{id}")
    @Operation(
            summary = "Update a product",
            description = "Updates an existing active product by ID"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Product updated"),
            @ApiResponse(responseCode = "400", description = "Validation error or invalid request body"),
            @ApiResponse(responseCode = "404", description = "Product not found or inactive")
    })
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable("id") Long id,
            @Valid @RequestBody ProductRequest request) {

        return ResponseEntity.ok(
                productService.updateProduct(id, request));
    }

    // Delete product (soft delete)
    @DeleteMapping("/{id}")
    @Operation(
            summary = "Soft-delete a product",
            description = "Marks an active product as inactive (active=false)"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Product soft-deleted"),
            @ApiResponse(responseCode = "404", description = "Product not found or already inactive")
    })
    public ResponseEntity<Void> deleteProduct(@PathVariable("id") Long id) {

        productService.deleteProduct(id);

        return ResponseEntity.noContent().build();
    }
}
