package vn.rikkei.cinemabox.customer;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.cinemabox.common.ApiError;
import vn.rikkei.cinemabox.common.BadRequestException;
import vn.rikkei.cinemabox.common.ConflictException;
import vn.rikkei.cinemabox.common.ResourceNotFoundException;
import vn.rikkei.cinemabox.common.ValidationException;

@Service
@Transactional(readOnly = true)
public class CustomerService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^0\\d{9}$");
    private static final List<String> MEMBER_LEVELS = List.of("STANDARD", "GOLD");

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional
    public CustomerResponse create(CustomerRequest req) {
        List<ApiError.FieldViolation> violations = validate(req);
        if (!violations.isEmpty()) {
            throw new ValidationException("Dữ liệu khách hàng không hợp lệ", violations);
        }
        String email = req.email().trim();
        if (customerRepository.existsByEmail(email)) {
            throw new ConflictException("Email đã tồn tại: " + email);
        }

        Customer customer = new Customer();
        customer.setFullName(req.fullName().trim());
        customer.setEmail(email);
        customer.setPhone(isBlank(req.phone()) ? null : req.phone().trim());
        customer.setMemberLevel(isBlank(req.memberLevel()) ? "STANDARD" : req.memberLevel().trim());
        return CustomerResponse.from(customerRepository.save(customer));
    }

    public CustomerResponse getById(Long id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng id=" + id));
        return CustomerResponse.from(customer);
    }

    public Page<CustomerResponse> list(int page, int size) {
        if (page < 0) {
            throw new BadRequestException("page phải >= 0");
        }
        if (size < 1 || size > 20) {
            throw new BadRequestException("size phải từ 1 đến 20");
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return customerRepository.findAll(pageable).map(CustomerResponse::from);
    }

    private List<ApiError.FieldViolation> validate(CustomerRequest req) {
        List<ApiError.FieldViolation> violations = new ArrayList<>();

        if (isBlank(req.fullName())) {
            violations.add(new ApiError.FieldViolation("fullName", "fullName không được để trống"));
        } else if (req.fullName().length() > 100) {
            violations.add(new ApiError.FieldViolation("fullName", "fullName tối đa 100 ký tự"));
        }

        if (isBlank(req.email())) {
            violations.add(new ApiError.FieldViolation("email", "email không được để trống"));
        } else if (req.email().length() > 150) {
            violations.add(new ApiError.FieldViolation("email", "email tối đa 150 ký tự"));
        } else if (!EMAIL_PATTERN.matcher(req.email().trim()).matches()) {
            violations.add(new ApiError.FieldViolation("email", "email không đúng định dạng"));
        }

        if (!isBlank(req.phone()) && !PHONE_PATTERN.matcher(req.phone().trim()).matches()) {
            violations.add(new ApiError.FieldViolation("phone", "phone phải gồm đúng 10 chữ số, bắt đầu bằng 0"));
        }

        if (!isBlank(req.memberLevel()) && !MEMBER_LEVELS.contains(req.memberLevel().trim())) {
            violations.add(new ApiError.FieldViolation("memberLevel", "memberLevel chỉ nhận STANDARD hoặc GOLD"));
        }

        return violations;
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
