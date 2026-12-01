# Bài làm CinemaBox – Database + Backend

Họ tên:Đinh Trọng An
Mã sinh viên:PTIT_HN_037
Lớp:CNTT1

## Pha 1 (không dùng AI)

Tự đánh dấu phần đã xong trước mốc 1 (chỉ để GV tham khảo, không thay cho kết quả chấm):

- [x] I1  - [x] I2  - [x] I3  - [x] Endpoint GET /api/bookings/{id}
- [x] F1  - [x] F2  - [x] F3  - [x] API khách hàng (tạo, xem, danh sách, validate, lỗi)

Ghi chú (nếu có):

## Pha 2 (được dùng AI)

### Cách bạn chống bán vượt số ghế khi nhiều người đặt cùng lúc

Dùng câu lệnh UPDATE nguyên tử có điều kiện WHERE available_seats >= quantity trong ShowtimeRepository.decreaseSeats(). Trước khi trừ ghế, kiểm tra nhanh availableSeats từ entity để fail-fast trả 409; sau đó gọi decreaseSeats() — nếu trả về 0 nghĩa là không đủ ghế do race condition, ném ConflictException. Cách này đảm bảo không bao giờ bán vượt ghế vì database tự serialize các UPDATE trên cùng một row, và available_seats không bao giờ âm (có thêm CHECK constraint trong schema.sql). Đã kiểm chứng bằng test datVeDongThoiKhongVuotGhe với 10 thread đồng thời đặt 1 suất chiếu 5 ghế: đúng 5 thành công, 5 bị 409.

### Cách bạn hoàn tác khi thanh toán lỗi

Trừ ghế trước (decreaseSeats), sau đó gọi PaymentGateway.charge(). Nếu charge ném PaymentFailedException, transaction rollback tự động khôi phục available_seats về giá trị cũ và không lưu booking nào. GlobalExceptionHandler bắt PaymentFailedException trả về 402 PAYMENT_FAILED. Đã kiểm chứng bằng test thanhToanThatBaiThiHoanTac: sau khi thanh toán thất bại, available_seats giữ nguyên và không có booking CONFIRMED nào.

### Test bạn đã viết (tên lớp, tên test, mỗi test kiểm tra điều gì)

Lớp: BookingApiTest (src/test/java/vn/rikkei/cinemabox/BookingApiTest.java)

- datVeThanhCongGiuGiamGiaGold: đặt vé khách GOLD, kiểm tra totalAmount giảm 15% (120000×2×0.85=204000), status CONFIRMED, paymentRef có giá trị, available_seats giảm từ 10 còn 8
- thanhToanThatBaiThiHoanTac: tổng tiền 1.200.000đ > hạn mức 1.000.000đ → 402 PAYMENT_FAILED, available_seats giữ nguyên 10, không có booking CONFIRMED nào
- khongDuGheTraVe409: suất chiếu chỉ còn 2 ghế, đặt 3 vé → 409 CONFLICT, available_seats vẫn 2, không có booking
- thieuTruongBatBuocTraVe400: request thiếu showtimeId và quantity → 400 VALIDATION_FAILED
- datVeDongThoiKhongVuotGhe: 10 thread đồng thời đặt 1 suất chiếu 5 ghế → đúng 5 thành công (201), 5 bị 409, available_seats=0, mọi vé CONFIRMED đều có payment_ref

### Nhật ký dùng AI

| # | Bạn hỏi AI điều gì | AI gợi ý gì | Bạn giữ / sửa / bỏ, vì sao |
|---|---|---|---|
| 1 | Cách chống bán vượt ghế khi concurrent | Dùng UPDATE nguyên tử WHERE available_seats >= qty | Giữ — đảm bảo atomic ở tầng database, không cần pessimistic lock |
| 2 | Thứ tự trừ ghế và thanh toán | Trừ ghế trước, thanh toán sau để rollback khôi phục ghế khi payment fail | Giữ — tránh charge tiền khi không còn ghế |
| 3 | Validate request thủ công hay dùng @Valid | Dùng @Valid + Bean Validation annotations | Giữ — ngắn gọn hơn, tận dụng Spring validation |
| 4 | Xử lý PaymentFailedException | Thêm @ExceptionHandler trong GlobalExceptionHandler trả 402 | Giữ — nhất quán với pattern xử lý lỗi tập trung |
