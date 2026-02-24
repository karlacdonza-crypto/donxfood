from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.database import create_tables
from app.routers import categories, inventory, orders, products, reports, restaurants

app = FastAPI(
    title="DonxFood API",
    description="API REST para gerenciamento de restaurantes, cardapios, pedidos e estoque",
    version="1.0.0",
)

# Disable CORS. Do not remove this for full-stack development.
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],  # Allows all origins
    allow_credentials=True,
    allow_methods=["*"],  # Allows all methods
    allow_headers=["*"],  # Allows all headers
)

app.include_router(restaurants.router)
app.include_router(categories.router)
app.include_router(products.router)
app.include_router(orders.router)
app.include_router(inventory.router)
app.include_router(reports.router)


@app.on_event("startup")
def on_startup():
    create_tables()


@app.get("/healthz")
async def healthz():
    return {"status": "ok"}
