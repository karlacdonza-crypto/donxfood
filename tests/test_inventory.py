def test_create_inventory(client, sample_product):
    # Inventory is auto-created when product is created.
    # Creating a duplicate should fail.
    response = client.post(
        "/inventory/",
        json={"product_id": sample_product["id"], "quantity": 10},
    )
    assert response.status_code == 400
    assert "ja existe" in response.json()["detail"].lower()


def test_create_inventory_product_not_found(client):
    response = client.post(
        "/inventory/",
        json={"product_id": 999, "quantity": 10},
    )
    assert response.status_code == 404


def test_list_inventory(client, sample_product_with_stock):
    response = client.get("/inventory/")
    assert response.status_code == 200
    data = response.json()
    assert len(data) >= 1
    assert "product_name" in data[0]
    assert "is_low_stock" in data[0]


def test_list_inventory_by_restaurant(client, sample_product_with_stock):
    restaurant_id = sample_product_with_stock["restaurant_id"]
    response = client.get(f"/inventory/?restaurant_id={restaurant_id}")
    assert response.status_code == 200
    data = response.json()
    assert len(data) >= 1


def test_list_inventory_low_stock_only(client, sample_restaurant, sample_category):
    # Create a product with low stock
    prod = client.post(
        "/products/",
        json={
            "name": "Produto Baixo Estoque",
            "price": 5.00,
            "restaurant_id": sample_restaurant["id"],
        },
    ).json()
    client.put(
        f"/inventory/{prod['id']}",
        json={"quantity": 2, "min_quantity": 10},
    )

    # Create a product with plenty of stock
    prod2 = client.post(
        "/products/",
        json={
            "name": "Produto Com Estoque",
            "price": 5.00,
            "restaurant_id": sample_restaurant["id"],
        },
    ).json()
    client.put(
        f"/inventory/{prod2['id']}",
        json={"quantity": 100, "min_quantity": 5},
    )

    response = client.get("/inventory/?low_stock_only=true")
    assert response.status_code == 200
    data = response.json()
    for item in data:
        assert item["is_low_stock"] is True


def test_get_inventory(client, sample_product_with_stock):
    response = client.get(f"/inventory/{sample_product_with_stock['id']}")
    assert response.status_code == 200
    data = response.json()
    assert data["product_id"] == sample_product_with_stock["id"]
    assert data["product_name"] == sample_product_with_stock["name"]
    assert data["quantity"] == 50


def test_get_inventory_not_found(client):
    response = client.get("/inventory/999")
    assert response.status_code == 404


def test_update_inventory(client, sample_product_with_stock):
    response = client.put(
        f"/inventory/{sample_product_with_stock['id']}",
        json={"quantity": 100, "min_quantity": 10},
    )
    assert response.status_code == 200
    data = response.json()
    assert data["quantity"] == 100
    assert data["min_quantity"] == 10


def test_update_inventory_not_found(client):
    response = client.put("/inventory/999", json={"quantity": 10})
    assert response.status_code == 404


def test_adjust_inventory_add(client, sample_product_with_stock):
    response = client.patch(
        f"/inventory/{sample_product_with_stock['id']}/adjust",
        json={"adjustment": 20},
    )
    assert response.status_code == 200
    assert response.json()["quantity"] == 70  # 50 + 20


def test_adjust_inventory_subtract(client, sample_product_with_stock):
    response = client.patch(
        f"/inventory/{sample_product_with_stock['id']}/adjust",
        json={"adjustment": -10},
    )
    assert response.status_code == 200
    assert response.json()["quantity"] == 40  # 50 - 10


def test_adjust_inventory_insufficient(client, sample_product_with_stock):
    response = client.patch(
        f"/inventory/{sample_product_with_stock['id']}/adjust",
        json={"adjustment": -100},
    )
    assert response.status_code == 400
    assert "insuficiente" in response.json()["detail"].lower()


def test_adjust_inventory_not_found(client):
    response = client.patch("/inventory/999/adjust", json={"adjustment": 10})
    assert response.status_code == 404


def test_inventory_negative_quantity_rejected(client, sample_product):
    response = client.put(
        f"/inventory/{sample_product['id']}",
        json={"quantity": -5},
    )
    assert response.status_code == 422
