package com.tenarai.poc.product.service;

import com.tenarai.poc.product.dto.request.ProductRequest;
import com.tenarai.poc.product.dto.response.ProductResponse;
import com.tenarai.poc.product.entity.Product;
import com.tenarai.poc.product.exception.ProductNotFoundException;
import com.tenarai.poc.product.exception.StockReservationException;
import com.tenarai.poc.product.repository.ProductRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private Product product;

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setId(1L);
        product.setName("iPhone 17");
        product.setDescription("Apple smartphone");
        product.setPrice(new BigDecimal("79999.00"));
        product.setStockQuantity(25);
        product.setCategory("Electronics");
        product.setActive(true);
    }

    @Test
    void shouldCreateProductSuccessfully() {

        ProductRequest request = new ProductRequest();
        request.setName("iPhone 17");
        request.setDescription("Apple smartphone");
        request.setPrice(new BigDecimal("79999.00"));
        request.setStockQuantity(25);
        request.setCategory("Electronics");

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> {
                    Product saved = invocation.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });

        ProductResponse response =
                productService.createProduct(request);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("iPhone 17", response.getName());
        assertEquals(
                new BigDecimal("79999.00"),
                response.getPrice()
        );

        verify(productRepository, times(1))
                .save(any(Product.class));
    }

    @Test
    void shouldReturnAllActiveProducts() {
        Page<Product> activePage = new PageImpl<>(List.of(product));

        when(productRepository.findByActiveTrue(Pageable.unpaged()))
                .thenReturn(activePage);

        List<ProductResponse> response = productService.getAllProducts();

        assertEquals(1, response.size());
        assertEquals("iPhone 17", response.get(0).getName());

        verify(productRepository).findByActiveTrue(Pageable.unpaged());
    }

    @Test
    void shouldReturnProductById() {

        when(productRepository.findById(1L))
                .thenReturn(Optional.of(product));

        ProductResponse response =
                productService.getProductById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("iPhone 17", response.getName());

        verify(productRepository).findById(1L);
    }

    @Test
    void shouldThrowExceptionWhenProductDoesNotExist() {

        when(productRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ProductNotFoundException.class,
                () -> productService.getProductById(999L)
        );

        verify(productRepository).findById(999L);
    }

    @Test
    void shouldReturnPaginatedProducts() {

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(Sort.Direction.ASC, "id")
        );

        Page<Product> productPage = new PageImpl<>(
                List.of(product),
                pageable,
                1
        );

        when(productRepository.findByActiveTrue(any(Pageable.class)))
                .thenReturn(productPage);

        var response = productService.getProducts(
                0, 10, "id", "ASC", null, null
        );

        assertEquals(1, response.getProducts().size());
        assertEquals(0, response.getCurrentPage());
        assertEquals(10, response.getPageSize());
        assertEquals(1, response.getTotalElements());
        assertEquals(1, response.getTotalPages());
        assertTrue(response.isFirst());
        assertTrue(response.isLast());

        verify(productRepository)
                .findByActiveTrue(any(Pageable.class));
    }

    @Test
    void shouldRejectInvalidPageSize() {

        assertThrows(
                IllegalArgumentException.class,
                () -> productService.getProducts(
                        0, 200, "id", "ASC", null, null
                )
        );

        verifyNoInteractions(productRepository);
    }

    @Test
    void shouldUpdateProductSuccessfully() {

        ProductRequest request = new ProductRequest();
        request.setName("iPhone 17 Pro");
        request.setDescription("Updated smartphone");
        request.setPrice(new BigDecimal("99999.00"));
        request.setStockQuantity(15);
        request.setCategory("Electronics");

        when(productRepository.findById(1L))
                .thenReturn(Optional.of(product));

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response =
                productService.updateProduct(1L, request);

        assertEquals("iPhone 17 Pro", response.getName());
        assertEquals(
                new BigDecimal("99999.00"),
                response.getPrice()
        );
        assertEquals(15, response.getStockQuantity());

        verify(productRepository).findById(1L);
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void shouldSoftDeleteProductSuccessfully() {

        when(productRepository.findById(1L))
                .thenReturn(Optional.of(product));

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        productService.deleteProduct(1L);

        assertFalse(product.getActive());

        verify(productRepository).findById(1L);
        verify(productRepository).save(product);
    }

    @Test
    void shouldThrowExceptionWhenUpdatingNonExistingProduct() {

        ProductRequest request = new ProductRequest();

        when(productRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ProductNotFoundException.class,
                () -> productService.updateProduct(999L, request)
        );

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void shouldThrowExceptionWhenDeletingNonExistingProduct() {

        when(productRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ProductNotFoundException.class,
                () -> productService.deleteProduct(999L)
        );

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void shouldReserveStockWhenActiveAndSufficientStockExists() {
        when(productRepository.findById(1L))
                .thenReturn(Optional.of(product));
        when(productRepository.reserveStock(1L, 5))
                .thenReturn(1);

        assertDoesNotThrow(() -> productService.reserveStock(1L, 5));

        verify(productRepository).findById(1L);
        verify(productRepository).reserveStock(1L, 5);
    }

    @Test
    void shouldThrowNotFoundWhenReservingStockForMissingProduct() {
        when(productRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ProductNotFoundException.class,
                () -> productService.reserveStock(999L, 2)
        );

        verify(productRepository).findById(999L);
        verify(productRepository, never()).reserveStock(anyLong(), anyInt());
    }

    @Test
    void shouldThrowConflictWhenReservingStockForInactiveProduct() {
        product.setActive(false);
        when(productRepository.findById(1L))
                .thenReturn(Optional.of(product));

        StockReservationException ex = assertThrows(
                StockReservationException.class,
                () -> productService.reserveStock(1L, 2)
        );

        assertEquals("PRODUCT_INACTIVE", ex.getCode());
        assertEquals(25, ex.getAvailableStock());
        assertEquals(2, ex.getRequestedQuantity());
        verify(productRepository, never()).reserveStock(anyLong(), anyInt());
    }

    @Test
    void shouldThrowConflictWhenReservingMoreThanAvailableStock() {
        when(productRepository.findById(1L))
                .thenReturn(Optional.of(product));
        when(productRepository.reserveStock(1L, 50))
                .thenReturn(0);

        StockReservationException ex = assertThrows(
                StockReservationException.class,
                () -> productService.reserveStock(1L, 50)
        );

        assertEquals("INSUFFICIENT_STOCK", ex.getCode());
        assertEquals(25, ex.getAvailableStock());
        assertEquals(50, ex.getRequestedQuantity());
        verify(productRepository).reserveStock(1L, 50);
    }
}