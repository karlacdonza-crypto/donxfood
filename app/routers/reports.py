from datetime import datetime, timedelta
from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, Query
from sqlalchemy import func
from sqlalchemy.orm import Session

from app.database import get_db
from app.models.order import Order, OrderItem, OrderStatus
from app.models.product import Product
from app.models.restaurant import Restaurant
from app.schemas.report import (
    DailyRevenue,
    PopularProduct,
    ReportResponse,
    SalesSummary,
)

router = APIRouter(prefix="/reports", tags=["Relatorios"])


@router.get("/{restaurant_id}/sales-summary", response_model=ReportResponse)
def get_sales_summary(
    restaurant_id: int,
    days: Optional[int] = Query(30, ge=1, le=365),
    db: Session = Depends(get_db),
):
    restaurant = db.query(Restaurant).filter(Restaurant.id == restaurant_id).first()
    if not restaurant:
        raise HTTPException(status_code=404, detail="Restaurante nao encontrado")

    start_date = datetime.utcnow() - timedelta(days=days)

    orders = (
        db.query(Order)
        .filter(
            Order.restaurant_id == restaurant_id,
            Order.created_at >= start_date,
        )
        .all()
    )

    total_orders = len(orders)
    total_revenue = sum(
        o.total for o in orders if o.status != OrderStatus.CANCELLED
    )
    avg_value = total_revenue / total_orders if total_orders > 0 else 0.0

    status_counts: dict[str, int] = {}
    for order in orders:
        status_key = order.status.value
        status_counts[status_key] = status_counts.get(status_key, 0) + 1

    return ReportResponse(
        restaurant_id=restaurant_id,
        restaurant_name=restaurant.name,
        period=f"Ultimos {days} dias",
        sales_summary=SalesSummary(
            total_orders=total_orders,
            total_revenue=round(total_revenue, 2),
            average_order_value=round(avg_value, 2),
            orders_by_status=status_counts,
        ),
    )


@router.get("/{restaurant_id}/popular-products", response_model=ReportResponse)
def get_popular_products(
    restaurant_id: int,
    days: Optional[int] = Query(30, ge=1, le=365),
    top_n: int = Query(10, ge=1, le=50),
    db: Session = Depends(get_db),
):
    restaurant = db.query(Restaurant).filter(Restaurant.id == restaurant_id).first()
    if not restaurant:
        raise HTTPException(status_code=404, detail="Restaurante nao encontrado")

    start_date = datetime.utcnow() - timedelta(days=days)

    results = (
        db.query(
            Product.id,
            Product.name,
            func.sum(OrderItem.quantity).label("total_qty"),
            func.sum(OrderItem.subtotal).label("total_rev"),
        )
        .join(OrderItem, OrderItem.product_id == Product.id)
        .join(Order, Order.id == OrderItem.order_id)
        .filter(
            Order.restaurant_id == restaurant_id,
            Order.created_at >= start_date,
            Order.status != OrderStatus.CANCELLED,
        )
        .group_by(Product.id, Product.name)
        .order_by(func.sum(OrderItem.quantity).desc())
        .limit(top_n)
        .all()
    )

    popular = [
        PopularProduct(
            product_id=r[0],
            product_name=r[1],
            total_quantity_sold=int(r[2]),
            total_revenue=round(float(r[3]), 2),
        )
        for r in results
    ]

    return ReportResponse(
        restaurant_id=restaurant_id,
        restaurant_name=restaurant.name,
        period=f"Ultimos {days} dias",
        popular_products=popular,
    )


@router.get("/{restaurant_id}/daily-revenue", response_model=ReportResponse)
def get_daily_revenue(
    restaurant_id: int,
    days: Optional[int] = Query(30, ge=1, le=365),
    db: Session = Depends(get_db),
):
    restaurant = db.query(Restaurant).filter(Restaurant.id == restaurant_id).first()
    if not restaurant:
        raise HTTPException(status_code=404, detail="Restaurante nao encontrado")

    start_date = datetime.utcnow() - timedelta(days=days)

    orders = (
        db.query(Order)
        .filter(
            Order.restaurant_id == restaurant_id,
            Order.created_at >= start_date,
            Order.status != OrderStatus.CANCELLED,
        )
        .all()
    )

    daily_data: dict[str, dict] = {}
    for order in orders:
        date_key = order.created_at.strftime("%Y-%m-%d")
        if date_key not in daily_data:
            daily_data[date_key] = {"total_orders": 0, "total_revenue": 0.0}
        daily_data[date_key]["total_orders"] += 1
        daily_data[date_key]["total_revenue"] += order.total

    daily_revenue = [
        DailyRevenue(
            date=date,
            total_orders=data["total_orders"],
            total_revenue=round(data["total_revenue"], 2),
        )
        for date, data in sorted(daily_data.items())
    ]

    return ReportResponse(
        restaurant_id=restaurant_id,
        restaurant_name=restaurant.name,
        period=f"Ultimos {days} dias",
        daily_revenue=daily_revenue,
    )
