def test_create_order(client, sample_product_with_stock):
    response = client.post(
        "/orders/",
        json={
            "restaurant_id": sample_product_with_stock["restaurant_id"],
            "customer_name": "Joao Pedro",
            "customer_phone": "11977777777",
            "notes": "Sem cebola",
            "items": [
                {"product_id": sample_product_with_stock["id"], "quantity": 2},
            ],
        },
    )
    assert response.status_code == 201
    data = response.json()
    assert data["customer_name"] == "Joao Pedro"
    assert data["status"] == "pending"
    assert data["total"] == sample_product_with_stock["price"] * 2
    assert len(data["items"]) == 1
    assert data["items"][0]["quantity"] == 2


def test_create_order_deducts_inventory(client, sample_product_with_stock):
    client.post(
        "/orders/",
        json={
            "restaurant_id": sample_product_with_stock["restaurant_id"],
            "customer_name": "Ana",
            "items": [
                {"product_id": sample_product_with_stock["id"], "quantity": 3},
            ],
        },
    )

    inv = client.get(f"/inventory/{sample_product_with_stock['id']}").json()
    assert inv["quantity"] == 47  # 50 - 3


def test_create_order_restaurant_not_found(client):
    response = client.post(
        "/orders/",
        json={
            "restaurant_id": 999,
            "customer_name": "Teste",
            "items": [{"product_id": 1, "quantity": 1}],
        },
    )
    assert response.status_code == 404


def test_create_order_product_not_found(client, sample_restaurant):
    response = client.post(
        "/orders/",
        json={
            "restaurant_id": sample_restaurant["id"],
            "customer_name": "Teste",
            "items": [{"product_id": 999, "quantity": 1}],
        },
    )
    assert response.status_code == 404


def test_create_order_product_unavailable(client, sample_restaurant, sample_category):
    prod = client.post(
        "/products/",
        json={
            "name": "Indisponivel",
            "price": 10.00,
            "is_available": False,
            "restaurant_id": sample_restaurant["id"],
        },
    ).json()

    response = client.post(
        "/orders/",
        json={
            "restaurant_id": sample_restaurant["id"],
            "customer_name": "Teste",
            "items": [{"product_id": prod["id"], "quantity": 1}],
        },
    )
    assert response.status_code == 400
    assert "disponivel" in response.json()["detail"].lower()


def test_create_order_insufficient_stock(client, sample_product_with_stock):
    response = client.post(
        "/orders/",
        json={
            "restaurant_id": sample_product_with_stock["restaurant_id"],
            "customer_name": "Teste",
            "items": [
                {"product_id": sample_product_with_stock["id"], "quantity": 100},
            ],
        },
    )
    assert response.status_code == 400
    assert "estoque" in response.json()["detail"].lower()


def test_create_order_empty_items(client, sample_restaurant):
    response = client.post(
        "/orders/",
        json={
            "restaurant_id": sample_restaurant["id"],
            "customer_name": "Teste",
            "items": [],
        },
    )
    assert response.status_code == 422


def test_create_order_invalid_quantity(client, sample_restaurant, sample_product_with_stock):
    response = client.post(
        "/orders/",
        json={
            "restaurant_id": sample_restaurant["id"],
            "customer_name": "Teste",
            "items": [
                {"product_id": sample_product_with_stock["id"], "quantity": 0},
            ],
        },
    )
    assert response.status_code == 422


def test_list_orders(client, sample_order):
    response = client.get("/orders/")
    assert response.status_code == 200
    data = response.json()
    assert len(data) >= 1


def test_list_orders_by_restaurant(client, sample_order):
    response = client.get(f"/orders/?restaurant_id={sample_order['restaurant_id']}")
    assert response.status_code == 200
    data = response.json()
    assert all(o["restaurant_id"] == sample_order["restaurant_id"] for o in data)


def test_list_orders_by_status(client, sample_order):
    response = client.get("/orders/?status=pending")
    assert response.status_code == 200
    data = response.json()
    assert all(o["status"] == "pending" for o in data)


def test_get_order(client, sample_order):
    response = client.get(f"/orders/{sample_order['id']}")
    assert response.status_code == 200
    data = response.json()
    assert data["customer_name"] == sample_order["customer_name"]
    assert len(data["items"]) >= 1


def test_get_order_not_found(client):
    response = client.get("/orders/999")
    assert response.status_code == 404


def test_update_order_status_flow(client, sample_order):
    order_id = sample_order["id"]

    # pending -> confirmed
    response = client.patch(f"/orders/{order_id}/status", json={"status": "confirmed"})
    assert response.status_code == 200
    assert response.json()["status"] == "confirmed"

    # confirmed -> preparing
    response = client.patch(f"/orders/{order_id}/status", json={"status": "preparing"})
    assert response.status_code == 200
    assert response.json()["status"] == "preparing"

    # preparing -> ready
    response = client.patch(f"/orders/{order_id}/status", json={"status": "ready"})
    assert response.status_code == 200
    assert response.json()["status"] == "ready"

    # ready -> delivered
    response = client.patch(f"/orders/{order_id}/status", json={"status": "delivered"})
    assert response.status_code == 200
    assert response.json()["status"] == "delivered"


def test_update_order_status_invalid_transition(client, sample_order):
    order_id = sample_order["id"]

    # pending -> delivered (invalid)
    response = client.patch(f"/orders/{order_id}/status", json={"status": "delivered"})
    assert response.status_code == 400
    assert "invalida" in response.json()["detail"].lower()


def test_update_order_status_cancel_restores_inventory(client, sample_product_with_stock):
    # Get initial inventory
    inv_before = client.get(f"/inventory/{sample_product_with_stock['id']}").json()

    # Create an order
    order_resp = client.post(
        "/orders/",
        json={
            "restaurant_id": sample_product_with_stock["restaurant_id"],
            "customer_name": "Cancelar Teste",
            "items": [
                {"product_id": sample_product_with_stock["id"], "quantity": 5},
            ],
        },
    )
    order_id = order_resp.json()["id"]

    # Verify inventory was deducted
    inv_after_order = client.get(f"/inventory/{sample_product_with_stock['id']}").json()
    assert inv_after_order["quantity"] == inv_before["quantity"] - 5

    # Cancel the order
    client.patch(f"/orders/{order_id}/status", json={"status": "cancelled"})

    # Verify inventory was restored
    inv_after_cancel = client.get(f"/inventory/{sample_product_with_stock['id']}").json()
    assert inv_after_cancel["quantity"] == inv_before["quantity"]


def test_update_order_status_not_found(client):
    response = client.patch("/orders/999/status", json={"status": "confirmed"})
    assert response.status_code == 404


def test_update_order_status_cannot_change_delivered(client, sample_order):
    order_id = sample_order["id"]
    client.patch(f"/orders/{order_id}/status", json={"status": "confirmed"})
    client.patch(f"/orders/{order_id}/status", json={"status": "preparing"})
    client.patch(f"/orders/{order_id}/status", json={"status": "ready"})
    client.patch(f"/orders/{order_id}/status", json={"status": "delivered"})

    response = client.patch(f"/orders/{order_id}/status", json={"status": "cancelled"})
    assert response.status_code == 400


def test_update_order_status_cannot_change_cancelled(client, sample_order):
    order_id = sample_order["id"]
    client.patch(f"/orders/{order_id}/status", json={"status": "cancelled"})

    response = client.patch(f"/orders/{order_id}/status", json={"status": "confirmed"})
    assert response.status_code == 400
