
package com.tenarai.poc.product.repository;

import com.tenarai.poc.product.entity.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.config.import=",
        "spring.cloud.config.enabled=false",
        "spring.cloud.config.import-check.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:product-test-db;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ProductRepositoryTest {

    @Autowired
    private ProductRepository productRepository;

    @Test
    void shouldSaveAndRetrieveProduct() {
        Product product = createProduct(
                "Laptop", "Electronics", 10, true
        );

        Product savedProduct = productRepository.saveAndFlush(product);

        Product foundProduct = productRepository.findById(savedProduct.getId())
                .orElseThrow();

        assertThat(foundProduct.getName()).isEqualTo("Laptop");
        assertThat(foundProduct.getPrice()).isEqualByComparingTo("49999.00");
        assertThat(foundProduct.getStockQuantity()).isEqualTo(10);
        assertThat(foundProduct.getActive()).isTrue();
        assertThat(foundProduct.getCreatedAt()).isNotNull();
        assertThat(foundProduct.getUpdatedAt()).isNotNull();
    }

    @Test
    void shouldFindOnlyActiveProducts() {
        productRepository.save(createProduct("Laptop", "Electronics", 10, true));
        productRepository.save(createProduct("Old Phone", "Electronics", 5, false));
        productRepository.flush();

        Page<Product> result = productRepository.findByActiveTrue(
                PageRequest.of(0, 10)
        );

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getName()).isEqualTo("Laptop");
    }

    @Test
    void shouldFindActiveProductsByCategoryIgnoringCase() {
        productRepository.save(createProduct("Laptop", "Electronics", 10, true));
        productRepository.save(createProduct("Phone", "Electronics", 5, true));
        productRepository.save(createProduct("Chair", "Furniture", 8, true));
        productRepository.save(createProduct("Old Laptop", "Electronics", 2, false));
        productRepository.flush();

        Page<Product> result =
                productRepository.findByActiveTrueAndCategoryIgnoreCase(
                        "electronics",
                        PageRequest.of(0, 10)
                );

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent())
                .extracting(Product::getName)
                .containsExactlyInAnyOrder("Laptop", "Phone");
    }

    @Test
    void shouldSearchActiveProductsByNameIgnoringCase() {
        productRepository.save(createProduct("Gaming Laptop", "Electronics", 10, true));
        productRepository.save(createProduct("Office Laptop", "Electronics", 5, true));
        productRepository.save(createProduct("Gaming Chair", "Furniture", 8, true));
        productRepository.save(createProduct("Gaming Mouse", "Electronics", 2, false));
        productRepository.flush();

        Page<Product> result =
                productRepository.findByActiveTrueAndNameContainingIgnoreCase(
                        "GAMING",
                        PageRequest.of(0, 10)
                );

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent())
                .extracting(Product::getName)
                .containsExactlyInAnyOrder("Gaming Laptop", "Gaming Chair");
    }

    @Test
    void shouldReserveStockWhenSufficientStockExists() {
        Product product = productRepository.saveAndFlush(
                createProduct("Laptop", "Electronics", 10, true)
        );

        int updatedRows = productRepository.reserveStock(product.getId(), 3);

        assertThat(updatedRows).isEqualTo(1);

        Product updatedProduct = productRepository.findById(product.getId())
                .orElseThrow();

        assertThat(updatedProduct.getStockQuantity()).isEqualTo(7);
    }

    @Test
    void shouldNotReserveStockWhenInsufficientOrProductInactive() {
        Product product = productRepository.saveAndFlush(
                createProduct("Laptop", "Electronics", 2, true)
        );

        int insufficientStockResult =
                productRepository.reserveStock(product.getId(), 5);

        assertThat(insufficientStockResult).isZero();

        Product inactiveProduct = productRepository.saveAndFlush(
                createProduct("Old Phone", "Electronics", 10, false)
        );

        int inactiveProductResult =
                productRepository.reserveStock(inactiveProduct.getId(), 2);

        assertThat(inactiveProductResult).isZero();

        assertThat(productRepository.findById(product.getId())
                .orElseThrow().getStockQuantity()).isEqualTo(2);

        assertThat(productRepository.findById(inactiveProduct.getId())
                .orElseThrow().getStockQuantity()).isEqualTo(10);
    }

    @Test
    void shouldReleaseStock() {
        Product product = productRepository.saveAndFlush(
                createProduct("Laptop", "Electronics", 7, true)
        );

        int updatedRows = productRepository.releaseStock(product.getId(), 3);

        assertThat(updatedRows).isEqualTo(1);

        Product updatedProduct = productRepository.findById(product.getId())
                .orElseThrow();

        assertThat(updatedProduct.getStockQuantity()).isEqualTo(10);
    }

    private Product createProduct(
            String name,
            String category,
            int stockQuantity,
            boolean active
    ) {
        Product product = new Product();
        product.setName(name);
        product.setDescription("Test product description");
        product.setPrice(new BigDecimal("49999.00"));
        product.setStockQuantity(stockQuantity);
        product.setCategory(category);
        product.setActive(active);

        return product;
    }
}
