-- I3. Danh sách vé đã huỷ (xem đề). Viết MỘT câu SELECT bên dưới, kết thúc bằng dấu ;
use cinemabox;
select b.id as booking_id, c.full_name, c.email, m.title, b.created_at
from bookings b
join customers c on c.id = b.customer_id
join showtimes s on s.id = b.showtime_id
join movies m on m.id = s.movie_id
where b.status = 'CANCELLED'
order by b.created_at desc;
