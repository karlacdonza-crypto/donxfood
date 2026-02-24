import pytest
from fastapi.testclient import TestClient
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker
from sqlalchemy.pool import StaticPool

from app.database import Base, get_db
from app.main import app

SQLALCHEMY_DATABASE_URL = "sqlite://"

engine = create_engine(
    SQLALCHEMY_DATABASE_URL,
    connect_args={"check_same_thread": False},
    poolclass=StaticPool,
)
TestingSessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)


def override_get_db():
    db = TestingSessionLocal()
    try:
        yield db
    finally:
        db.close()


app.dependency_overrides[get_db] = override_get_db


@pytest.fixture(autouse=True)
def setup_database():
    Base.metadata.create_all(bind=engine)
    yield
    Base.metadata.drop_all(bind=engine)


@pytest.fixture
def client():
    return TestClient(app)


@pytest.fixture
def sample_restaurant(client):
    response = client.post(
        "/restaurants/",
        json={"name": "Lanchonete do Ze", "address": "Rua A, 123", "phone": "11999999999"},
    )
    return response.json()


@pytest.fixture
def sample_category(client, sample_restaurant):
    response = client.post(
        "/categories/",
        json={"name": "Lanches", "restaurant_id": sample_restaurant["id"]},
    )
    return response.json()


@pytest.fixture
def sample_product(client, sample_restaurant, sample_category):
    response = client.post(
        "/products/",
        json={
            "name": "X-Burguer",
            "description": "Hamburguer com queijo",
            "price": 15.50,
            "restaurant_id": sample_restaurant["id"],
            "category_id": sample_category["id"],
        },
    )
    return response.json()


@pytest.fixture
def sample_product_with_stock(client, sample_restaurant, sample_category):
    response = client.post(
        "/products/",
        json={
            "name": "X-Salada",
            "description": "Hamburguer com queijo e salada",
            "price": 18.00,
            "restaurant_id": sample_restaurant["id"],
            "category_id": sample_category["id"],
        },
    )
    product = response.json()
    # Add stock
    client.put(
        f"/inventory/{product['id']}",
        json={"quantity": 50, "min_quantity": 5},
    )
    return product


@pytest.fixture
def sample_order(client, sample_product_with_stock):
    response = client.post(
        "/orders/",
        json={
            "restaurant_id": sample_product_with_stock["restaurant_id"],
            "customer_name": "Maria Silva",
            "customer_phone": "11988888888",
            "items": [
                {"product_id": sample_product_with_stock["id"], "quantity": 2},
            ],
        },
    )
    return response.json()
