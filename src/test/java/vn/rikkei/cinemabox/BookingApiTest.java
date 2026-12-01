package vn.rikkei.cinemabox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import vn.rikkei.cinemabox.booking.Booking;
import vn.rikkei.cinemabox.booking.BookingRepository;
import vn.rikkei.cinemabox.movie.Movie;
import vn.rikkei.cinemabox.movie.MovieRepository;
import vn.rikkei.cinemabox.showtime.Room;
import vn.rikkei.cinemabox.showtime.RoomRepository;
import vn.rikkei.cinemabox.showtime.Showtime;
import vn.rikkei.cinemabox.showtime.ShowtimeRepository;

@SpringBootTest
@AutoConfigureMockMvc
class BookingApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private ShowtimeRepository showtimeRepository;

    @Autowired
    private BookingRepository bookingRepository;

    private Movie movie;
    private Room room;

    @BeforeEach
    void setUp() {
        movie = movieRepository.findById(1L).orElseThrow();
        room = roomRepository.findById(1L).orElseThrow();
    }

    private Showtime createShowtime(long price, int availableSeats) {
        Showtime s = new Showtime();
        s.setMovie(movie);
        s.setRoom(room);
        s.setStartTime(LocalDateTime.now().plusDays(1));
        s.setPrice(price);
        s.setAvailableSeats(availableSeats);
        return showtimeRepository.save(s);
    }

    private MockHttpServletRequestBuilder bookingRequest(Long customerId, Long showtimeId, Integer quantity) {
        String body = "{\"customerId\":" + customerId
                + ",\"showtimeId\":" + showtimeId
                + ",\"quantity\":" + quantity + "}";
        return post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private long countConfirmed(Long showtimeId) {
        return bookingRepository.findAll().stream()
                .filter(b -> b.getShowtime().getId().equals(showtimeId))
                .filter(b -> "CONFIRMED".equals(b.getStatus()))
                .count();
    }

    @Test
    void datVeThanhCongGiuGiamGiaGold() throws Exception {
        Showtime showtime = createShowtime(120000, 10);

        mvc.perform(bookingRequest(1L, showtime.getId(), 2))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.showtimeId").value(showtime.getId()))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.totalAmount").value(204000))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.paymentRef").isNotEmpty())
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        Showtime updated = showtimeRepository.findById(showtime.getId()).orElseThrow();
        assertEquals(8, updated.getAvailableSeats());
        assertEquals(1, countConfirmed(showtime.getId()));
    }

    @Test
    void thanhToanThatBaiThiHoanTac() throws Exception {
        Showtime showtime = createShowtime(200000, 10);

        mvc.perform(bookingRequest(2L, showtime.getId(), 6))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.error").value("PAYMENT_FAILED"));

        Showtime updated = showtimeRepository.findById(showtime.getId()).orElseThrow();
        assertEquals(10, updated.getAvailableSeats());
        assertEquals(0, countConfirmed(showtime.getId()));
    }

    @Test
    void khongDuGheTraVe409() throws Exception {
        Showtime showtime = createShowtime(50000, 2);

        mvc.perform(bookingRequest(1L, showtime.getId(), 3))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"));

        Showtime updated = showtimeRepository.findById(showtime.getId()).orElseThrow();
        assertEquals(2, updated.getAvailableSeats());
        assertEquals(0, countConfirmed(showtime.getId()));
    }

    @Test
    void thieuTruongBatBuocTraVe400() throws Exception {
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));
    }

    @Test
    void datVeDongThoiKhongVuotGhe() throws Exception {
        int availableSeats = 5;
        int threadCount = 10;
        Showtime showtime = createShowtime(50000, availableSeats);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        List<Future<MvcResult>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            final int customerId = (i % 8) + 1;
            Callable<MvcResult> task = () -> mvc.perform(bookingRequest((long) customerId, showtime.getId(), 1))
                    .andReturn();
            futures.add(executor.submit(task));
        }

        executor.shutdown();
        executor.awaitTermination(30, java.util.concurrent.TimeUnit.SECONDS);

        int successCount = 0;
        int conflictCount = 0;
        for (Future<MvcResult> future : futures) {
            MvcResult result = future.get();
            int status = result.getResponse().getStatus();
            if (status == 201) {
                successCount++;
            } else if (status == 409) {
                conflictCount++;
            }
        }

        assertEquals(availableSeats, successCount, "So ve thanh cong phai bang so ghe");
        assertEquals(threadCount - availableSeats, conflictCount, "So request that bai phai bang phan con lai");

        Showtime updated = showtimeRepository.findById(showtime.getId()).orElseThrow();
        assertEquals(0, updated.getAvailableSeats());
        assertEquals(availableSeats, countConfirmed(showtime.getId()));

        for (Booking booking : bookingRepository.findAll()) {
            if (booking.getShowtime().getId().equals(showtime.getId())) {
                assertNotNull(booking.getPaymentRef(), "Ve CONFIRMED phai co payment_ref");
            }
        }
    }
}
