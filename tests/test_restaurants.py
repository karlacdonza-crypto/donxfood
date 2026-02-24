def test_create_restaurant(client):
    response = client.post(
        "/restaurants/",
        json={"name": "Lanchonete do Ze", "address": "Rua A, 123", "phone": "11999999999"},
    )
    assert response.status_code == 201
    data = response.json()
    assert data["name"] == "Lanchonete do Ze"
    assert data["address"] == "Rua A, 123"
    assert data["phone"] == "11999999999"
    assert data["is_active"] is True
    assert "id" in data
    assert "created_at" in data
    assert "updated_at" in data


def test_create_restaurant_minimal(client):
    response = client.post(
        "/restaurants/",
        json={"name": "Restaurante Simples"},
    )
    assert response.status_code == 201
    data = response.json()
    assert data["name"] == "Restaurante Simples"
    assert data["address"] is None
    assert data["phone"] is None


def test_create_restaurant_empty_name(client):
    response = client.post(
        "/restaurants/",
        json={"name": ""},
    )
    assert response.status_code == 422


def test_list_restaurants(client, sample_restaurant):
    response = client.get("/restaurants/")
    assert response.status_code == 200
    data = response.json()
    assert len(data) >= 1
    assert data[0]["name"] == sample_restaurant["name"]


def test_list_restaurants_active_only(client):
    client.post("/restaurants/", json={"name": "Ativo", "is_active": True})
    resp2 = client.post("/restaurants/", json={"name": "Inativo", "is_active": False})
    inactive_id = resp2.json()["id"]
    client.put(f"/restaurants/{inactive_id}", json={"is_active": False})

    response = client.get("/restaurants/?active_only=true")
    assert response.status_code == 200
    data = response.json()
    names = [r["name"] for r in data]
    assert "Ativo" in names
    assert "Inativo" not in names


def test_list_restaurants_pagination(client):
    for i in range(5):
        client.post("/restaurants/", json={"name": f"Restaurante {i}"})

    response = client.get("/restaurants/?skip=2&limit=2")
    assert response.status_code == 200
    data = response.json()
    assert len(data) == 2


def test_get_restaurant(client, sample_restaurant):
    response = client.get(f"/restaurants/{sample_restaurant['id']}")
    assert response.status_code == 200
    assert response.json()["name"] == sample_restaurant["name"]


def test_get_restaurant_not_found(client):
    response = client.get("/restaurants/999")
    assert response.status_code == 404


def test_update_restaurant(client, sample_restaurant):
    response = client.put(
        f"/restaurants/{sample_restaurant['id']}",
        json={"name": "Novo Nome", "phone": "11888888888"},
    )
    assert response.status_code == 200
    data = response.json()
    assert data["name"] == "Novo Nome"
    assert data["phone"] == "11888888888"
    assert data["address"] == sample_restaurant["address"]


def test_update_restaurant_not_found(client):
    response = client.put("/restaurants/999", json={"name": "Nao existe"})
    assert response.status_code == 404


def test_update_restaurant_partial(client, sample_restaurant):
    response = client.put(
        f"/restaurants/{sample_restaurant['id']}",
        json={"is_active": False},
    )
    assert response.status_code == 200
    assert response.json()["is_active"] is False
    assert response.json()["name"] == sample_restaurant["name"]


def test_delete_restaurant(client, sample_restaurant):
    response = client.delete(f"/restaurants/{sample_restaurant['id']}")
    assert response.status_code == 204

    response = client.get(f"/restaurants/{sample_restaurant['id']}")
    assert response.status_code == 404


def test_delete_restaurant_not_found(client):
    response = client.delete("/restaurants/999")
    assert response.status_code == 404
