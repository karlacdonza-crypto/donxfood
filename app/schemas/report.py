from typing import List, Optional

from pydantic import BaseModel


class SalesSummary(BaseModel):
    total_orders: int
    total_revenue: float
    average_order_value: float
    orders_by_status: dict[str, int]


class PopularProduct(BaseModel):
    product_id: int
    product_name: str
    total_quantity_sold: int
    total_revenue: float


class DailyRevenue(BaseModel):
    date: str
    total_orders: int
    total_revenue: float


class ReportResponse(BaseModel):
    restaurant_id: int
    restaurant_name: str
    period: Optional[str] = None
    sales_summary: Optional[SalesSummary] = None
    popular_products: Optional[List[PopularProduct]] = None
    daily_revenue: Optional[List[DailyRevenue]] = None
