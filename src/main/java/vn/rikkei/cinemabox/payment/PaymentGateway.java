package vn.rikkei.cinemabox.payment;

public interface PaymentGateway {
    String charge(Long customerId, long amount);
}
