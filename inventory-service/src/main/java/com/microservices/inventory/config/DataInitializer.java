package com.microservices.inventory.config;

import com.microservices.inventory.entity.Product;
import com.microservices.inventory.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Profile("!test")
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final ProductRepository productRepository;

    public DataInitializer(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (productRepository.count() > 0) {
            return;
        }
        List<Product> products = List.of(
                Product.builder().name("Product 101").stock(100).build(),
                Product.builder().name("Product 102").stock(50).build(),
                Product.builder().name("Product 103").stock(200).build()
        );
        productRepository.saveAll(products);
        // Ensure product with id 101 exists for API example (productId: 101)
        for (int i = 4; i <= 101; i++) {
            productRepository.save(Product.builder().name("Product " + i).stock(100).build());
        }
        log.info("Initialized products including productId 101");
    }
}
