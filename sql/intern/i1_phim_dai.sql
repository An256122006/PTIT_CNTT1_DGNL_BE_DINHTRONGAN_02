-- I1. Phim chính kịch, hài dài từ 100 phút (xem đề). Viết MỘT câu SELECT bên dưới, kết thúc bằng dấu ;
use cinemabox;
select m.title , m.genre,m.duration_min from movies m where m.genre = 'DRAMA' || m.genre='COMEDY' && m.duration_min >= 100 order by m.duration_min desc ,m.title asc