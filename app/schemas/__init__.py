from app.schemas.restaurant import RestaurantCreate, RestaurantResponse, RestaurantUpdate
from app.schemas.category import CategoryCreate, CategoryResponse, CategoryUpdate
from app.schemas.product import ProductCreate, ProductResponse, ProductUpdate
from app.schemas.inventory import (
    InventoryCreate,
    InventoryResponse,
    InventoryUpdate,
    InventoryAdjust,
    InventoryWithProductResponse,
)
from app.schemas.order import (
    OrderCreate,
    OrderItemCreate,
    OrderItemResponse,
    OrderResponse,
    OrderStatusUpdate,
)
from app.schemas.report import (
    DailyRevenue,
    PopularProduct,
    ReportResponse,
    SalesSummary,
)
