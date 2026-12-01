-- F2. Doanh thu theo phòng chiếu (xem đề). Viết MỘT câu SELECT bên dưới, kết thúc bằng dấu ;
use cinemabox;
select r.name as room_name,
       count(distinct s.id) as so_suat,
       coalesce(sum(case when b.status = 'CONFIRMED' then b.total_amount end), 0) as doanh_thu
from rooms r
left join showtimes s on s.room_id = r.id
left join bookings b on b.showtime_id = s.id
group by r.id, r.name
order by doanh_thu desc, r.name asc;
