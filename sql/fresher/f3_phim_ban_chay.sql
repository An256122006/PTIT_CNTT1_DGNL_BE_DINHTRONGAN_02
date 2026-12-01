-- F3. Phim bán chạy (xem đề). Viết MỘT câu SELECT bên dưới, kết thúc bằng dấu ;
use cinemabox;
select m.title,
       count(b.id) as so_luot_dat,
       sum(b.quantity) as tong_ve
from bookings b
join showtimes s on s.id = b.showtime_id
join movies m on m.id = s.movie_id
where b.status = 'CONFIRMED'
group by m.id, m.title
having count(b.id) >= 2
order by tong_ve desc, m.title asc;
