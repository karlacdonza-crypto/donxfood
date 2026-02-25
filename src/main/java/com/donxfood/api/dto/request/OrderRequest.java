package com.donxfood.api.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderRequest {

    @NotBlank(message = "Nome do cliente é obrigatório")
    private String customerName;

    private String customerPhone;

    @NotNull(message = "ID do restaurante é obrigatório")
    private Long restaurantId;

    @NotEmpty(message = "Pedido deve conter pelo menos um item")
    @Valid
    private List<OrderItemRequest> items;

    private String observations;
}
