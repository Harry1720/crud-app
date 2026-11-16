export function formatCustomerPrice(price: number): string {
  return price === 0 ? 'Miễn phí' : `${new Intl.NumberFormat('vi-VN').format(price)}đ`;
}
