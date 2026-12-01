-- I2. Suất chiếu giá từ 90.000 đến 110.000 còn ghế (xem đề). Viết MỘT câu SELECT bên dưới, kết thúc bằng dấu ;
use cinemabox;
select m.title , r.name,s.start_time,s.price from showtimes s join cinemabox.movies m on m.id = s.movie_id join cinemabox.rooms r on s.room_id = r.id where s.price between 90000 and 100000 and s.available_seats > 1 order by s.price desc , s.start_time asc