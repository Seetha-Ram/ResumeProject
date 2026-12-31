package ResumeProject.BikeFinance.Service;


import ResumeProject.BikeFinance.Dto.CreateProductRequest;
import ResumeProject.BikeFinance.Dto.ProductResponse;
import ResumeProject.BikeFinance.Exception.ResourceNotFoundException;
import ResumeProject.BikeFinance.Model.InventoryStock;
import ResumeProject.BikeFinance.Model.Product;
import ResumeProject.BikeFinance.Repository.InventoryStockRepository;
import ResumeProject.BikeFinance.Repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final InventoryStockRepository stockRepository;
    private final RedisStockManager redisStockManager;

    public List<ProductResponse> getActiveProducts(String category) {
        List<Product> products = (category != null && !category.isBlank())
                ? productRepository.findByCategoryAndIsActiveTrue(category)
                : productRepository.findByIsActiveTrue();

        return products.stream()
                .map(this::toProductResponse)
                .toList();
    }

    public ProductResponse getProductById(UUID productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productId));
        return toProductResponse(product);
    }

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        Product product = Product.builder()
                .sku(request.sku())
                .name(request.name())
                .category(request.category())
                .price(request.price())
                .unit(request.unit())
                .isActive(true)
                .build();

        Product savedProduct = productRepository.save(product);

        InventoryStock stock = InventoryStock.builder()
                .productId(savedProduct.getId())
                .availableQty(request.initialStock())
                .reservedQty(0)
                .build();
        stockRepository.save(stock);

        // Warm up Redis cache immediately
        redisStockManager.setStockIfAbsent(savedProduct.getId(), request.initialStock());

        return new ProductResponse(
                savedProduct.getId(),
                savedProduct.getSku(),
                savedProduct.getName(),
                savedProduct.getCategory(),
                savedProduct.getPrice(),
                savedProduct.getUnit(),
                request.initialStock(),
                savedProduct.isActive()
        );
    }

    private ProductResponse toProductResponse(Product product) {
        int availableQty = stockRepository.findByProductId(product.getId())
                .map(InventoryStock::getAvailableQty)
                .orElse(0);

        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getCategory(),
                product.getPrice(),
                product.getUnit(),
                availableQty,
                product.isActive()
        );
    }
}
