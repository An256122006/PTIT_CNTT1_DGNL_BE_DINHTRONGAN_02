package vn.rikkei.cinemabox.customer;

/** Body của POST /api/customers. Kiểm tra quy tắc nằm ở CustomerService. */
public record CustomerRequest(
        String fullName,
        String email,
        String phone,
        String memberLevel) {
}
