package com.donxfood.api.service;

import com.donxfood.api.dto.request.OrderItemRequest;
import com.donxfood.api.dto.request.OrderRequest;
import com.donxfood.api.dto.request.OrderStatusRequest;
import com.donxfood.api.dto.response.OrderItemResponse;
import com.donxfood.api.dto.response.OrderResponse;
import com.donxfood.api.entity.Order;
import com.donxfood.api.entity.OrderItem;
import com.donxfood.api.entity.Product;
import com.donxfood.api.entity.Restaurant;
import com.donxfood.api.entity.StockMovement;
import com.donxfood.api.enums.OrderStatus;
import com.donxfood.api.enums.StockMovementType;
import com.donxfood.api.exception.BusinessException;
import com.donxfood.api.exception.InsufficientStockException;
import com.donxfood.api.exception.ResourceNotFoundException;
import com.donxfood.api.repository.OrderRepository;
import com.donxfood.api.repository.ProductRepository;
import com.donxfood.api.repository.RestaurantRepository;
import com.donxfood.api.repository.StockMovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final RestaurantRepository restaurantRepository;
    private final StockMovementRepository stockMovementRepository;

    public OrderService(OrderRepository orderRepository, ProductRepository productRepository,
                        RestaurantRepository restaurantRepository, StockMovementRepository stockMovementRepository) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.restaurantRepository = restaurantRepository;
        this.stockMovementRepository = stockMovementRepository;
    }

    /**
     * Cria um pedido com controle de concorrência usando pessimistic locking.
     * Cada produto é travado individualmente para evitar dedução excessiva de estoque.
     */
    @Transactional
    public OrderResponse create(OrderRequest request) {
        Restaurant restaurant = restaurantRepository.findByIdAndActiveTrue(request.getRestaurantId())
                .orElseThrow(() -> new ResourceNotFoundException("Restaurante não encontrado com id: " + request.getRestaurantId()));

        Order order = Order.builder()
                .customerName(request.getCustomerName())
                .customerPhone(request.getCustomerPhone())
                .restaurant(restaurant)
                .observations(request.getObservations())
                .status(OrderStatus.PENDING)
                .build();

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (OrderItemRequest itemRequest : request.getItems()) {
            // Pessimistic lock para garantir concorrência segura
            Product product = productRepository.findByIdWithLock(itemRequest.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado com id: " + itemRequest.getProductId()));

            if (!product.getActive()) {
                throw new BusinessException("Produto '" + product.getName() + "' não está disponível");
            }

            if (product.getStockQuantity() < itemRequest.getQuantity()) {
                throw new InsufficientStockException(
                        "Estoque insuficiente para '" + product.getName() +
                        "'. Disponível: " + product.getStockQuantity() +
                        ", Solicitado: " + itemRequest.getQuantity());
            }

            // Deduz do estoque
            product.setStockQuantity(product.getStockQuantity() - itemRequest.getQuantity());
            productRepository.save(product);

            // Registra movimentação de estoque
            StockMovement movement = StockMovement.builder()
                    .product(product)
                    .type(StockMovementType.EXIT)
                    .quantity(itemRequest.getQuantity())
                    .reason("Pedido #" + (order.getId() != null ? order.getId() : "novo"))
                    .build();
            stockMovementRepository.save(movement);

            BigDecimal subtotal = product.getPrice().multiply(BigDecimal.valueOf(itemRequest.getQuantity()));

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(product)
                    .quantity(itemRequest.getQuantity())
                    .unitPrice(product.getPrice())
                    .subtotal(subtotal)
                    .build();

            orderItems.add(orderItem);
            totalAmount = totalAmount.add(subtotal);
        }

        order.setItems(orderItems);
        order.setTotalAmount(totalAmount);

        order = orderRepository.save(order);
        return toResponse(order);
    }

    public List<OrderResponse> findByRestaurant(Long restaurantId) {
        return orderRepository.findByRestaurantId(restaurantId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public List<OrderResponse> findByRestaurantAndStatus(Long restaurantId, OrderStatus status) {
        return orderRepository.findByRestaurantIdAndStatus(restaurantId, status)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public OrderResponse findById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado com id: " + id));
        return toResponse(order);
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatusRequest request) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado com id: " + id));

        validateStatusTransition(order.getStatus(), request.getStatus());

        // Se cancelar, devolver ao estoque
        if (request.getStatus() == OrderStatus.CANCELLED && order.getStatus() != OrderStatus.CANCELLED) {
            for (OrderItem item : order.getItems()) {
                Product product = productRepository.findByIdWithLock(item.getProduct().getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado"));

                product.setStockQuantity(product.getStockQuantity() + item.getQuantity());
                productRepository.save(product);

                StockMovement movement = StockMovement.builder()
                        .product(product)
                        .type(StockMovementType.ENTRY)
                        .quantity(item.getQuantity())
                        .reason("Cancelamento do pedido #" + order.getId())
                        .build();
                stockMovementRepository.save(movement);
            }
        }

        order.setStatus(request.getStatus());
        order.setUpdatedAt(LocalDateTime.now());
        order = orderRepository.save(order);

        return toResponse(order);
    }

    private void validateStatusTransition(OrderStatus current, OrderStatus next) {
        if (current == OrderStatus.CANCELLED) {
            throw new BusinessException("Pedido cancelado não pode ter o status alterado");
        }
        if (current == OrderStatus.DELIVERED) {
            throw new BusinessException("Pedido entregue não pode ter o status alterado");
        }
    }

    private OrderResponse toResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(item -> OrderItemResponse.builder()
                        .id(item.getId())
                        .productId(item.getProduct().getId())
                        .productName(item.getProduct().getName())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .subtotal(item.getSubtotal())
                        .build())
                .collect(Collectors.toList());

        return OrderResponse.builder()
                .id(order.getId())
                .customerName(order.getCustomerName())
                .customerPhone(order.getCustomerPhone())
                .restaurantId(order.getRestaurant().getId())
                .restaurantName(order.getRestaurant().getName())
                .items(itemResponses)
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .observations(order.getObservations())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}
