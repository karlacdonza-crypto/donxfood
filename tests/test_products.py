def test_create_product(client, sample_restaurant, sample_category):
    response = client.post(
        "/products/",
        json={
            "name": "X-Tudo",
            "description": "Hamburguer completo",
            "price": 22.50,
            "restaurant_id": sample_restaurant["id"],
            "category_id": sample_category["id"],
        },
    )
    assert response.status_code == 201
    data = response.json()
    assert data["name"] == "X-Tudo"
    assert data["price"] == 22.50
    assert data["is_available"] is True
    assert data["restaurant_id"] == sample_restaurant["id"]
    assert data["category_id"] == sample_category["id"]


def test_create_product_auto_creates_inventory(client, sample_restaurant):
    response = client.post(
        "/products/",
        json={
            "name": "Suco Natural",
            "price": 8.00,
            "restaurant_id": sample_restaurant["id"],
        },
    )
    assert response.status_code == 201
    product_id = response.json()["id"]

    inv_response = client.get(f"/inventory/{product_id}")
    assert inv_response.status_code == 200
    assert inv_response.json()["quantity"] == 0
    assert inv_response.json()["min_quantity"] == 5


def test_create_product_without_category(client, sample_restaurant):
    response = client.post(
        "/products/",
        json={
            "name": "Agua",
            "price": 3.00,
            "restaurant_id": sample_restaurant["id"],
        },
    )
    assert response.status_code == 201
    assert response.json()["category_id"] is None


def test_create_product_restaurant_not_found(client):
    response = client.post(
        "/products/",
        json={"name": "Teste", "price": 10.00, "restaurant_id": 999},
    )
    assert response.status_code == 404


def test_create_product_category_not_found(client, sample_restaurant):
    response = client.post(
        "/products/",
        json={
            "name": "Teste",
            "price": 10.00,
            "restaurant_id": sample_restaurant["id"],
            "category_id": 999,
        },
    )
    assert response.status_code == 404


def test_create_product_invalid_price(client, sample_restaurant):
    response = client.post(
        "/products/",
        json={
            "name": "Teste",
            "price": -5.00,
            "restaurant_id": sample_restaurant["id"],
        },
    )
    assert response.status_code == 422


def test_create_product_zero_price(client, sample_restaurant):
    response = client.post(
        "/products/",
        json={
            "name": "Teste",
            "price": 0,
            "restaurant_id": sample_restaurant["id"],
        },
    )
    assert response.status_code == 422


def test_list_products(client, sample_product):
    response = client.get("/products/")
    assert response.status_code == 200
    data = response.json()
    assert len(data) >= 1


def test_list_products_by_restaurant(client, sample_product, sample_restaurant):
    response = client.get(f"/products/?restaurant_id={sample_restaurant['id']}")
    assert response.status_code == 200
    data = response.json()
    assert all(p["restaurant_id"] == sample_restaurant["id"] for p in data)


def test_list_products_by_category(client, sample_product, sample_category):
    response = client.get(f"/products/?category_id={sample_category['id']}")
    assert response.status_code == 200
    data = response.json()
    assert all(p["category_id"] == sample_category["id"] for p in data)


def test_list_products_available_only(client, sample_restaurant):
    resp1 = client.post(
        "/products/",
        json={
            "name": "Disponivel",
            "price": 10.00,
            "is_available": True,
            "restaurant_id": sample_restaurant["id"],
        },
    )
    resp2 = client.post(
        "/products/",
        json={
            "name": "Indisponivel",
            "price": 10.00,
            "is_available": False,
            "restaurant_id": sample_restaurant["id"],
        },
    )
    assert resp1.status_code == 201
    assert resp2.status_code == 201

    response = client.get("/products/?available_only=true")
    assert response.status_code == 200
    data = response.json()
    names = [p["name"] for p in data]
    assert "Disponivel" in names
    assert "Indisponivel" not in names


def test_get_product(client, sample_product):
    response = client.get(f"/products/{sample_product['id']}")
    assert response.status_code == 200
    assert response.json()["name"] == sample_product["name"]


def test_get_product_not_found(client):
    response = client.get("/products/999")
    assert response.status_code == 404


def test_update_product(client, sample_product):
    response = client.put(
        f"/products/{sample_product['id']}",
        json={"name": "X-Burguer Especial", "price": 19.90},
    )
    assert response.status_code == 200
    data = response.json()
    assert data["name"] == "X-Burguer Especial"
    assert data["price"] == 19.90


def test_update_product_not_found(client):
    response = client.put("/products/999", json={"name": "Nao existe"})
    assert response.status_code == 404


def test_update_product_availability(client, sample_product):
    response = client.put(
        f"/products/{sample_product['id']}",
        json={"is_available": False},
    )
    assert response.status_code == 200
    assert response.json()["is_available"] is False


def test_delete_product(client, sample_product):
    response = client.delete(f"/products/{sample_product['id']}")
    assert response.status_code == 204

    response = client.get(f"/products/{sample_product['id']}")
    assert response.status_code == 404


def test_delete_product_not_found(client):
    response = client.delete("/products/999")
    assert response.status_code == 404
