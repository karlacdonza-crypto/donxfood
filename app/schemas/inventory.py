from datetime import datetime
from typing import Optional

from pydantic import BaseModel, Field


class InventoryCreate(BaseModel):
    product_id: int
    quantity: int = Field(0, ge=0)
    min_quantity: int = Field(5, ge=0)


class InventoryUpdate(BaseModel):
    quantity: Optional[int] = Field(None, ge=0)
    min_quantity: Optional[int] = Field(None, ge=0)


class InventoryAdjust(BaseModel):
    adjustment: int = Field(..., description="Positive to add, negative to subtract")


class InventoryResponse(BaseModel):
    id: int
    product_id: int
    quantity: int
    min_quantity: int
    updated_at: datetime

    model_config = {"from_attributes": True}


class InventoryWithProductResponse(BaseModel):
    id: int
    product_id: int
    product_name: str
    quantity: int
    min_quantity: int
    is_low_stock: bool
    updated_at: datetime
