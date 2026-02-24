def test_create_category(client, sample_restaurant):
    response = client.post(
        "/categories/",
        json={"name": "Bebidas", "restaurant_id": sample_restaurant["id"]},
    )
    assert response.status_code == 201
    data = response.json()
    assert data["name"] == "Bebidas"
    assert data["restaurant_id"] == sample_restaurant["id"]


def test_create_category_restaurant_not_found(client):
    response = client.post(
        "/categories/",
        json={"name": "Bebidas", "restaurant_id": 999},
    )
    assert response.status_code == 404


def test_create_category_empty_name(client, sample_restaurant):
    response = client.post(
        "/categories/",
        json={"name": "", "restaurant_id": sample_restaurant["id"]},
    )
    assert response.status_code == 422


def test_list_categories(client, sample_category, sample_restaurant):
    response = client.get("/categories/")
    assert response.status_code == 200
    data = response.json()
    assert len(data) >= 1


def test_list_categories_by_restaurant(client, sample_restaurant):
    client.post(
        "/categories/",
        json={"name": "Lanches", "restaurant_id": sample_restaurant["id"]},
    )
    resp2 = client.post("/restaurants/", json={"name": "Outro"})
    other_id = resp2.json()["id"]
    client.post(
        "/categories/",
        json={"name": "Pizzas", "restaurant_id": other_id},
    )

    response = client.get(f"/categories/?restaurant_id={sample_restaurant['id']}")
    assert response.status_code == 200
    data = response.json()
    assert all(c["restaurant_id"] == sample_restaurant["id"] for c in data)


def test_get_category(client, sample_category):
    response = client.get(f"/categories/{sample_category['id']}")
    assert response.status_code == 200
    assert response.json()["name"] == sample_category["name"]


def test_get_category_not_found(client):
    response = client.get("/categories/999")
    assert response.status_code == 404


def test_update_category(client, sample_category):
    response = client.put(
        f"/categories/{sample_category['id']}",
        json={"name": "Sobremesas"},
    )
    assert response.status_code == 200
    assert response.json()["name"] == "Sobremesas"


def test_update_category_not_found(client):
    response = client.put("/categories/999", json={"name": "Nao existe"})
    assert response.status_code == 404


def test_delete_category(client, sample_category):
    response = client.delete(f"/categories/{sample_category['id']}")
    assert response.status_code == 204

    response = client.get(f"/categories/{sample_category['id']}")
    assert response.status_code == 404


def test_delete_category_not_found(client):
    response = client.delete("/categories/999")
    assert response.status_code == 404
