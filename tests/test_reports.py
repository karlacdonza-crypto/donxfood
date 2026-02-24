def test_sales_summary(client, sample_order):
    response = client.get(
        f"/reports/{sample_order['restaurant_id']}/sales-summary?days=30"
    )
    assert response.status_code == 200
    data = response.json()
    assert data["restaurant_id"] == sample_order["restaurant_id"]
    assert data["sales_summary"] is not None
    assert data["sales_summary"]["total_orders"] >= 1
    assert data["sales_summary"]["total_revenue"] > 0
    assert "pending" in data["sales_summary"]["orders_by_status"]


def test_sales_summary_restaurant_not_found(client):
    response = client.get("/reports/999/sales-summary")
    assert response.status_code == 404


def test_sales_summary_empty(client, sample_restaurant):
    response = client.get(f"/reports/{sample_restaurant['id']}/sales-summary")
    assert response.status_code == 200
    data = response.json()
    assert data["sales_summary"]["total_orders"] == 0
    assert data["sales_summary"]["total_revenue"] == 0


def test_popular_products(client, sample_order):
    response = client.get(
        f"/reports/{sample_order['restaurant_id']}/popular-products?days=30"
    )
    assert response.status_code == 200
    data = response.json()
    assert data["popular_products"] is not None
    assert len(data["popular_products"]) >= 1
    assert data["popular_products"][0]["total_quantity_sold"] > 0
    assert data["popular_products"][0]["total_revenue"] > 0


def test_popular_products_restaurant_not_found(client):
    response = client.get("/reports/999/popular-products")
    assert response.status_code == 404


def test_popular_products_empty(client, sample_restaurant):
    response = client.get(f"/reports/{sample_restaurant['id']}/popular-products")
    assert response.status_code == 200
    data = response.json()
    assert data["popular_products"] == []


def test_daily_revenue(client, sample_order):
    response = client.get(
        f"/reports/{sample_order['restaurant_id']}/daily-revenue?days=30"
    )
    assert response.status_code == 200
    data = response.json()
    assert data["daily_revenue"] is not None
    assert len(data["daily_revenue"]) >= 1
    assert data["daily_revenue"][0]["total_orders"] >= 1


def test_daily_revenue_restaurant_not_found(client):
    response = client.get("/reports/999/daily-revenue")
    assert response.status_code == 404


def test_daily_revenue_empty(client, sample_restaurant):
    response = client.get(f"/reports/{sample_restaurant['id']}/daily-revenue")
    assert response.status_code == 200
    data = response.json()
    assert data["daily_revenue"] == []


def test_sales_summary_excludes_cancelled(client, sample_product_with_stock):
    restaurant_id = sample_product_with_stock["restaurant_id"]

    # Create and cancel an order
    order_resp = client.post(
        "/orders/",
        json={
            "restaurant_id": restaurant_id,
            "customer_name": "Cancelado",
            "items": [
                {"product_id": sample_product_with_stock["id"], "quantity": 1},
            ],
        },
    )
    order_id = order_resp.json()["id"]
    client.patch(f"/orders/{order_id}/status", json={"status": "cancelled"})

    # Create a valid order
    client.post(
        "/orders/",
        json={
            "restaurant_id": restaurant_id,
            "customer_name": "Valido",
            "items": [
                {"product_id": sample_product_with_stock["id"], "quantity": 1},
            ],
        },
    )

    response = client.get(f"/reports/{restaurant_id}/sales-summary")
    data = response.json()
    # Revenue should only include non-cancelled orders
    expected_revenue = sample_product_with_stock["price"] * 1
    assert data["sales_summary"]["total_revenue"] == expected_revenue
    assert data["sales_summary"]["total_orders"] == 2  # Both orders counted


def test_popular_products_top_n(client, sample_restaurant, sample_category):
    # Create multiple products with stock
    products = []
    for i in range(5):
        prod = client.post(
            "/products/",
            json={
                "name": f"Produto {i}",
                "price": 10.00 + i,
                "restaurant_id": sample_restaurant["id"],
            },
        ).json()
        client.put(
            f"/inventory/{prod['id']}",
            json={"quantity": 100},
        )
        products.append(prod)

    # Create orders with different quantities
    for i, prod in enumerate(products):
        client.post(
            "/orders/",
            json={
                "restaurant_id": sample_restaurant["id"],
                "customer_name": f"Cliente {i}",
                "items": [
                    {"product_id": prod["id"], "quantity": (i + 1) * 2},
                ],
            },
        )

    response = client.get(
        f"/reports/{sample_restaurant['id']}/popular-products?top_n=3"
    )
    data = response.json()
    assert len(data["popular_products"]) == 3
    # Should be ordered by quantity descending
    quantities = [p["total_quantity_sold"] for p in data["popular_products"]]
    assert quantities == sorted(quantities, reverse=True)
