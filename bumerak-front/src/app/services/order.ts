export interface OrderResponse {
  id: number;
  userId: number | null;
  guestEmail: string | null;
  storeId: number;
  status: string;
  total: number;
  currencyCode: string;
  destinationCountryCode: string;
  createdAt: string;
  items: OrderItemResponse[];
}

interface OrderItemResponse {
  id: number;
  productId: number;
  productName: string;
  storeId: number;
  cantidad: number;
  unitPrice: number;
  subtotal: number;
}
