package com.donxfood.api.service;

import com.donxfood.api.dto.request.StockMovementRequest;
import com.donxfood.api.dto.response.StockMovementResponse;
import com.donxfood.api.entity.Product;
import com.donxfood.api.entity.StockMovement;
import com.donxfood.api.enums.StockMovementType;
import com.donxfood.api.exception.InsufficientStockException;
import com.donxfood.api.exception.ResourceNotFoundException;
import com.donxfood.api.repository.ProductRepository;
import com.donxfood.api.repository.StockMovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class StockService {

    private final StockMovementRepository stockMovementRepository;
    private final ProductRepository productRepository;

    public StockService(StockMovementRepository stockMovementRepository, ProductRepository productRepository) {
        this.stockMovementRepository = stockMovementRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public StockMovementResponse addMovement(StockMovementRequest request) {
        // Pessimistic lock para concorrência segura
        Product product = productRepository.findByIdWithLock(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado com id: " + request.getProductId()));

        int newQuantity;
        if (request.getType() == StockMovementType.ENTRY) {
            newQuantity = product.getStockQuantity() + request.getQuantity();
        } else if (request.getType() == StockMovementType.EXIT) {
            if (product.getStockQuantity() < request.getQuantity()) {
                throw new InsufficientStockException(
                        "Estoque insuficiente para '" + product.getName() +
                        "'. Disponível: " + product.getStockQuantity() +
                        ", Solicitado: " + request.getQuantity());
            }
            newQuantity = product.getStockQuantity() - request.getQuantity();
        } else {
            // ADJUSTMENT - set to exact quantity
            newQuantity = request.getQuantity();
        }

        product.setStockQuantity(newQuantity);
        productRepository.save(product);

        StockMovement movement = StockMovement.builder()
                .product(product)
                .type(request.getType())
                .quantity(request.getQuantity())
                .reason(request.getReason())
                .build();

        movement = stockMovementRepository.save(movement);
        return toResponse(movement);
    }

    public List<StockMovementResponse> getMovementsByProduct(Long productId) {
        return stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private StockMovementResponse toResponse(StockMovement movement) {
        return StockMovementResponse.builder()
                .id(movement.getId())
                .productId(movement.getProduct().getId())
                .productName(movement.getProduct().getName())
                .type(movement.getType())
                .quantity(movement.getQuantity())
                .reason(movement.getReason())
                .createdAt(movement.getCreatedAt())
                .build();
    }
}
