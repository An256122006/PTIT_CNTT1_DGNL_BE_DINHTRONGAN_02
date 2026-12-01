package vn.rikkei.cinemabox.booking;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.cinemabox.common.ConflictException;
import vn.rikkei.cinemabox.common.ResourceNotFoundException;
import vn.rikkei.cinemabox.customer.Customer;
import vn.rikkei.cinemabox.customer.CustomerRepository;
import vn.rikkei.cinemabox.payment.PaymentFailedException;
import vn.rikkei.cinemabox.payment.PaymentGateway;
import vn.rikkei.cinemabox.showtime.Showtime;
import vn.rikkei.cinemabox.showtime.ShowtimeRepository;

@Service
@Transactional(readOnly = true)
public class BookingService {

    private static final String STATUS_CONFIRMED = "CONFIRMED";
    private static final String STATUS_CANCELLED = "CANCELLED";
    private static final long GOLD_DISCOUNT_PERCENT = 15;

    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;
    private final ShowtimeRepository showtimeRepository;
    private final PaymentGateway paymentGateway;

    public BookingService(BookingRepository bookingRepository,
                          CustomerRepository customerRepository,
                          ShowtimeRepository showtimeRepository,
                          PaymentGateway paymentGateway) {
        this.bookingRepository = bookingRepository;
        this.customerRepository = customerRepository;
        this.showtimeRepository = showtimeRepository;
        this.paymentGateway = paymentGateway;
    }

    @Transactional
    public BookingResponse create(BookingRequest req) {
        Customer customer = customerRepository.findById(req.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng id=" + req.customerId()));
        Showtime showtime = showtimeRepository.findById(req.showtimeId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy suất chiếu id=" + req.showtimeId()));

        int quantity = req.quantity();
        if (showtime.getAvailableSeats() < quantity) {
            throw new ConflictException("Suất chiếu không còn đủ ghế");
        }

        long totalAmount = calculateTotal(showtime.getPrice(), quantity, customer.getMemberLevel());

        int updated = showtimeRepository.decreaseSeats(showtime.getId(), quantity);
        if (updated == 0) {
            throw new ConflictException("Suất chiếu không còn đủ ghế");
        }

        String paymentRef;
        try {
            paymentRef = paymentGateway.charge(customer.getId(), totalAmount);
        } catch (PaymentFailedException e) {
            throw new PaymentFailedException(e.getMessage());
        }

        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setShowtime(showtime);
        booking.setQuantity(quantity);
        booking.setTotalAmount(totalAmount);
        booking.setStatus(STATUS_CONFIRMED);
        booking.setPaymentRef(paymentRef);

        return BookingResponse.from(bookingRepository.save(booking));
    }

    @Transactional
    public BookingResponse cancel(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vé id=" + id));

        if (!STATUS_CONFIRMED.equals(booking.getStatus())) {
            throw new ConflictException("Vé không ở trạng thái CONFIRMED");
        }

        booking.setStatus(STATUS_CANCELLED);
        booking.setPaymentRef(null);

        showtimeRepository.increaseSeats(booking.getShowtime().getId(), booking.getQuantity());

        return BookingResponse.from(bookingRepository.save(booking));
    }

    public BookingDetailResponse getById(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vé id=" + id));
        return BookingDetailResponse.from(booking);
    }

    private long calculateTotal(long price, int quantity, String memberLevel) {
        long base = price * quantity;
        if ("GOLD".equals(memberLevel)) {
            return base * (100 - GOLD_DISCOUNT_PERCENT) / 100;
        }
        return base;
    }
}
