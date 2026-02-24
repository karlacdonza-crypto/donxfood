from typing import List, Optional

from fastapi import APIRouter, Depends, HTTPException, Query
from sqlalchemy.orm import Session

from app.database import get_db
from app.models.inventory import Inventory
from app.models.product import Product
from app.schemas.inventory import (
    InventoryAdjust,
    InventoryCreate,
    InventoryResponse,
    InventoryUpdate,
    InventoryWithProductResponse,
)

router = APIRouter(prefix="/inventory", tags=["Estoque"])


@router.post("/", response_model=InventoryResponse, status_code=201)
def create_inventory(data: InventoryCreate, db: Session = Depends(get_db)):
    product = db.query(Product).filter(Product.id == data.product_id).first()
    if not product:
        raise HTTPException(status_code=404, detail="Produto nao encontrado")

    existing = db.query(Inventory).filter(Inventory.product_id == data.product_id).first()
    if existing:
        raise HTTPException(
            status_code=400, detail="Registro de estoque ja existe para este produto"
        )

    inventory = Inventory(**data.model_dump())
    db.add(inventory)
    db.commit()
    db.refresh(inventory)
    return inventory


@router.get("/", response_model=List[InventoryWithProductResponse])
def list_inventory(
    restaurant_id: Optional[int] = Query(None),
    low_stock_only: bool = False,
    skip: int = 0,
    limit: int = 100,
    db: Session = Depends(get_db),
):
    query = db.query(Inventory).join(Product)
    if restaurant_id is not None:
        query = query.filter(Product.restaurant_id == restaurant_id)
    if low_stock_only:
        query = query.filter(Inventory.quantity <= Inventory.min_quantity)

    items = query.offset(skip).limit(limit).all()
    result = []
    for item in items:
        result.append(
            InventoryWithProductResponse(
                id=item.id,
                product_id=item.product_id,
                product_name=item.product.name,
                quantity=item.quantity,
                min_quantity=item.min_quantity,
                is_low_stock=item.quantity <= item.min_quantity,
                updated_at=item.updated_at,
            )
        )
    return result


@router.get("/{product_id}", response_model=InventoryWithProductResponse)
def get_inventory(product_id: int, db: Session = Depends(get_db)):
    inventory = db.query(Inventory).filter(Inventory.product_id == product_id).first()
    if not inventory:
        raise HTTPException(status_code=404, detail="Registro de estoque nao encontrado")
    return InventoryWithProductResponse(
        id=inventory.id,
        product_id=inventory.product_id,
        product_name=inventory.product.name,
        quantity=inventory.quantity,
        min_quantity=inventory.min_quantity,
        is_low_stock=inventory.quantity <= inventory.min_quantity,
        updated_at=inventory.updated_at,
    )


@router.put("/{product_id}", response_model=InventoryResponse)
def update_inventory(
    product_id: int, data: InventoryUpdate, db: Session = Depends(get_db)
):
    inventory = db.query(Inventory).filter(Inventory.product_id == product_id).first()
    if not inventory:
        raise HTTPException(status_code=404, detail="Registro de estoque nao encontrado")

    update_data = data.model_dump(exclude_unset=True)
    for key, value in update_data.items():
        setattr(inventory, key, value)

    db.commit()
    db.refresh(inventory)
    return inventory


@router.patch("/{product_id}/adjust", response_model=InventoryResponse)
def adjust_inventory(
    product_id: int, data: InventoryAdjust, db: Session = Depends(get_db)
):
    inventory = db.query(Inventory).filter(Inventory.product_id == product_id).first()
    if not inventory:
        raise HTTPException(status_code=404, detail="Registro de estoque nao encontrado")

    new_quantity = inventory.quantity + data.adjustment
    if new_quantity < 0:
        raise HTTPException(
            status_code=400,
            detail=f"Estoque insuficiente. Disponivel: {inventory.quantity}",
        )

    inventory.quantity = new_quantity
    db.commit()
    db.refresh(inventory)
    return inventory
