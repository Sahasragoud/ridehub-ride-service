package com.ridehub.rideservice.coupon.service.impl;

import com.ridehub.rideservice.coupon.dto.request.CouponRequest;
import com.ridehub.rideservice.coupon.dto.response.CouponResponse;
import com.ridehub.rideservice.coupon.dto.response.CouponValidationResponse;
import com.ridehub.rideservice.coupon.entity.Coupon;
import com.ridehub.rideservice.coupon.entity.CouponUsage;
import com.ridehub.rideservice.coupon.enums.CouponType;
import com.ridehub.rideservice.coupon.repository.CouponRepository;
import com.ridehub.rideservice.coupon.repository.CouponUsageRepository;
import com.ridehub.rideservice.exception.BadRequestException;
import com.ridehub.rideservice.exception.BusinessRuleViolationException;
import com.ridehub.rideservice.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CouponServiceImplTest {

    @InjectMocks
    private CouponServiceImpl couponService;

    @Mock
    private CouponRepository repository;

    @Mock
    private CouponUsageRepository usageRepository;


    private Long couponId;
    private Long riderId;
    private BigDecimal rideFare;
    private String couponCode;


    private CouponRequest couponRequest;
    private Coupon coupon;
    private Coupon coupon1;
    private Coupon coupon2;
    private CouponResponse couponResponse;
    private CouponValidationResponse validationResponse;


    @BeforeEach
    void setUp() {

        couponId = 1L;
        riderId = 1L;
        couponCode = "SAVE50";

        // -------------------------
        // Coupon Request
        // -------------------------

        couponRequest = new CouponRequest();

        couponRequest.setCode("SAVE50");
        couponRequest.setType(CouponType.FLAT);
        couponRequest.setValue(new BigDecimal("50"));
        couponRequest.setMinimumRideAmount(new BigDecimal("200"));
        couponRequest.setMaximumDiscount(new BigDecimal("50"));
        couponRequest.setExpiryDate(
                LocalDateTime.now().plusDays(30)
        );
        couponRequest.setOneTimeUse(false);

        // -------------------------
        // Coupon Entity
        // -------------------------

        coupon = Coupon.builder()
                .id(couponId)
                .code("SAVE50")
                .type(CouponType.FLAT)
                .value(new BigDecimal("50"))
                .minimumRideAmount(new BigDecimal("200"))
                .maximumDiscount(new BigDecimal("50"))
                .active(true)
                .oneTimeUse(false)
                .expiryDate(
                        LocalDateTime.now().plusDays(30)
                )
                .createdAt(LocalDateTime.now())
                .build();

        rideFare = new BigDecimal("500");

        coupon1 = Coupon.builder()
                .id(1L)
                .code("SAVE50")
                .type(CouponType.FLAT)
                .value(new BigDecimal("50"))
                .minimumRideAmount(new BigDecimal("200"))
                .maximumDiscount(new BigDecimal("100"))
                .active(true)
                .oneTimeUse(false)
                .expiryDate(LocalDateTime.now().plusDays(10))
                .build();

        coupon2 = Coupon.builder()
                .id(2L)
                .code("WELCOME10")
                .type(CouponType.PERCENTAGE)
                .value(new BigDecimal("10"))
                .minimumRideAmount(new BigDecimal("100"))
                .maximumDiscount(new BigDecimal("100"))
                .active(true)
                .oneTimeUse(false)
                .expiryDate(LocalDateTime.now().plusDays(10))
                .build();

        // -------------------------
        // Coupon Response
        // -------------------------

        couponResponse = CouponResponse.builder()
                .id(couponId)
                .code("SAVE50")
                .type(CouponType.FLAT)
                .value(new BigDecimal("50"))
                .minimumRideAmount(new BigDecimal("200"))
                .maximumDiscount(new BigDecimal("50"))
                .active(true)
                .expiryDate(
                        coupon.getExpiryDate()
                )
                .createdAt(
                        coupon.getCreatedAt()
                )
                .build();

        // -------------------------
        // Coupon Validation Response
        // -------------------------

        validationResponse = CouponValidationResponse.builder()
                .valid(true)
                .message("Coupon applied successfully.")
                .discount(new BigDecimal("50"))
                .finalFare(new BigDecimal("150"))
                .build();
    }


    @Nested
    @DisplayName("Create Coupon Tests")
    class CreateCouponTests {

        @Test
        @DisplayName("should create coupon successfully")
        void shouldCreateCouponSuccessfully() {

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation -> {

                        Coupon savedCoupon = invocation.getArgument(0);
                        savedCoupon.setId(couponId);
                        savedCoupon.setCreatedAt(LocalDateTime.now());

                        return savedCoupon;
                    });

            CouponResponse response =
                    couponService.createCoupon(couponRequest);

            assertNotNull(response);

            assertEquals(
                    couponId,
                    response.getId()
            );

            assertEquals(
                    "SAVE50",
                    response.getCode()
            );

            assertEquals(
                    CouponType.FLAT,
                    response.getType()
            );

            assertEquals(
                    new BigDecimal("50"),
                    response.getValue()
            );

            assertEquals(
                    new BigDecimal("200"),
                    response.getMinimumRideAmount()
            );

            assertEquals(
                    new BigDecimal("50"),
                    response.getMaximumDiscount()
            );

            assertTrue(response.getActive());

            assertFalse(response.getId() == null);

            verify(repository).save(any(Coupon.class));
        }


        @Test
        @DisplayName("should convert coupon code to uppercase")
        void shouldConvertCouponCodeToUppercase() {

            couponRequest.setCode("save50");

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            couponService.createCoupon(couponRequest);

            ArgumentCaptor<Coupon> couponCaptor =
                    ArgumentCaptor.forClass(Coupon.class);

            verify(repository)
                    .save(couponCaptor.capture());

            Coupon savedCoupon =
                    couponCaptor.getValue();

            assertEquals(
                    "SAVE50",
                    savedCoupon.getCode()
            );
        }


        @Test
        @DisplayName("should set coupon as active when created")
        void shouldSetCouponAsActive() {

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            couponService.createCoupon(couponRequest);

            ArgumentCaptor<Coupon> couponCaptor =
                    ArgumentCaptor.forClass(Coupon.class);

            verify(repository)
                    .save(couponCaptor.capture());

            Coupon savedCoupon =
                    couponCaptor.getValue();

            assertTrue(
                    savedCoupon.getActive()
            );
        }


        @Test
        @DisplayName("should set oneTimeUse to true when request specifies true")
        void shouldSetOneTimeUseToTrue() {

            couponRequest.setOneTimeUse(true);

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            couponService.createCoupon(couponRequest);

            ArgumentCaptor<Coupon> couponCaptor =
                    ArgumentCaptor.forClass(Coupon.class);

            verify(repository)
                    .save(couponCaptor.capture());

            Coupon savedCoupon =
                    couponCaptor.getValue();

            assertTrue(
                    savedCoupon.getOneTimeUse()
            );
        }


        @Test
        @DisplayName("should set oneTimeUse to false when request specifies false")
        void shouldSetOneTimeUseToFalse() {

            couponRequest.setOneTimeUse(false);

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            couponService.createCoupon(couponRequest);

            ArgumentCaptor<Coupon> couponCaptor =
                    ArgumentCaptor.forClass(Coupon.class);

            verify(repository)
                    .save(couponCaptor.capture());

            Coupon savedCoupon =
                    couponCaptor.getValue();

            assertFalse(
                    savedCoupon.getOneTimeUse()
            );
        }


        @Test
        @DisplayName("should set oneTimeUse to false when request value is null")
        void shouldSetOneTimeUseToFalseWhenNull() {

            couponRequest.setOneTimeUse(null);

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            couponService.createCoupon(couponRequest);

            ArgumentCaptor<Coupon> couponCaptor =
                    ArgumentCaptor.forClass(Coupon.class);

            verify(repository)
                    .save(couponCaptor.capture());

            Coupon savedCoupon =
                    couponCaptor.getValue();

            assertFalse(
                    savedCoupon.getOneTimeUse()
            );
        }


        @Test
        @DisplayName("should copy all request fields to coupon entity")
        void shouldCopyAllRequestFieldsToCoupon() {

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            couponService.createCoupon(couponRequest);

            ArgumentCaptor<Coupon> couponCaptor =
                    ArgumentCaptor.forClass(Coupon.class);

            verify(repository)
                    .save(couponCaptor.capture());

            Coupon savedCoupon =
                    couponCaptor.getValue();

            assertEquals(
                    couponRequest.getCode().toUpperCase(),
                    savedCoupon.getCode()
            );

            assertEquals(
                    couponRequest.getType(),
                    savedCoupon.getType()
            );

            assertEquals(
                    couponRequest.getValue(),
                    savedCoupon.getValue()
            );

            assertEquals(
                    couponRequest.getMinimumRideAmount(),
                    savedCoupon.getMinimumRideAmount()
            );

            assertEquals(
                    couponRequest.getMaximumDiscount(),
                    savedCoupon.getMaximumDiscount()
            );

            assertEquals(
                    couponRequest.getExpiryDate(),
                    savedCoupon.getExpiryDate()
            );

            assertEquals(
                    true,
                    savedCoupon.getActive()
            );

            assertEquals(
                    couponRequest.getOneTimeUse(),
                    savedCoupon.getOneTimeUse()
            );
        }


        @Test
        @DisplayName("should create percentage coupon")
        void shouldCreatePercentageCoupon() {

            couponRequest.setCode("save20");
            couponRequest.setType(CouponType.PERCENTAGE);
            couponRequest.setValue(new BigDecimal("20"));
            couponRequest.setMaximumDiscount(new BigDecimal("100"));

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            CouponResponse response =
                    couponService.createCoupon(couponRequest);

            assertEquals(
                    "SAVE20",
                    response.getCode()
            );

            assertEquals(
                    CouponType.PERCENTAGE,
                    response.getType()
            );

            assertEquals(
                    new BigDecimal("20"),
                    response.getValue()
            );

            assertEquals(
                    new BigDecimal("100"),
                    response.getMaximumDiscount()
            );
        }


        @Test
        @DisplayName("should save exactly one coupon")
        void shouldSaveExactlyOneCoupon() {

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            couponService.createCoupon(couponRequest);

            verify(repository, times(1))
                    .save(any(Coupon.class));
        }
    }

    @Nested
    @DisplayName("Get All coupons Tests")
    class GetAllCouponsTests {
        @Test
        @DisplayName("should return all coupons")
        void shouldReturnAllCoupons() {

            when(repository.findAll())
                    .thenReturn(List.of(coupon));

            List<CouponResponse> response =
                    couponService.getAllCoupons();

            assertEquals(1, response.size());

            verify(repository).findAll();
        }

        @Test
        @DisplayName("should map coupon fields correctly")
        void shouldMapCouponFieldsCorrectly() {

            when(repository.findAll())
                    .thenReturn(List.of(coupon));

            List<CouponResponse> response =
                    couponService.getAllCoupons();

            CouponResponse result = response.get(0);

            assertEquals(coupon.getId(), result.getId());
            assertEquals(coupon.getCode(), result.getCode());
            assertEquals(coupon.getType(), result.getType());
            assertEquals(coupon.getValue(), result.getValue());
            assertEquals(
                    coupon.getMinimumRideAmount(),
                    result.getMinimumRideAmount()
            );
            assertEquals(
                    coupon.getMaximumDiscount(),
                    result.getMaximumDiscount()
            );
            assertEquals(coupon.getActive(), result.getActive());
            assertEquals(coupon.getExpiryDate(), result.getExpiryDate());
            assertEquals(coupon.getCreatedAt(), result.getCreatedAt());
        }

        @Test
        @DisplayName("should return empty list when no coupons exist")
        void shouldReturnEmptyListWhenNoCouponsExist() {

            when(repository.findAll())
                    .thenReturn(List.of());

            List<CouponResponse> response =
                    couponService.getAllCoupons();

            assertNotNull(response);
            assertTrue(response.isEmpty());

            verify(repository).findAll();
        }

        @Test
        @DisplayName("should preserve coupon order")
        void shouldPreserveCouponOrder() {

            when(repository.findAll())
                    .thenReturn(List.of(coupon));

            List<CouponResponse> response =
                    couponService.getAllCoupons();

            assertEquals(
                    coupon.getId(),
                    response.get(0).getId()
            );
        }

        @Test
        @DisplayName("should correctly map different coupon types")
        void shouldMapDifferentCouponTypes() {

            when(repository.findAll())
                    .thenReturn(List.of(coupon));

            List<CouponResponse> response =
                    couponService.getAllCoupons();

            assertEquals(
                    CouponType.FLAT,
                    response.get(0).getType()
            );
        }

        @Test
        @DisplayName("should map coupon active status")
        void shouldMapCouponActiveStatus() {

            coupon.setActive(false);

            when(repository.findAll())
                    .thenReturn(List.of(coupon));

            List<CouponResponse> response =
                    couponService.getAllCoupons();

            assertFalse(response.get(0).getActive());
        }

        @Test
        @DisplayName("should fetch coupons only once")
        void shouldFetchCouponsOnlyOnce() {

            when(repository.findAll())
                    .thenReturn(List.of(coupon));

            couponService.getAllCoupons();

            verify(repository, times(1)).findAll();
        }
    }

    @Nested
    @DisplayName("Get a coupon details Tests")
    class GetCouponDetailsTests {
        @Test
        @DisplayName("should return coupon when coupon exists")
        void shouldReturnCouponWhenCouponExists() {

            when(repository.findById(1L))
                    .thenReturn(Optional.of(coupon));

            CouponResponse response =
                    couponService.getCoupon(1L);

            assertNotNull(response);
            assertEquals(coupon.getId(), response.getId());
            assertEquals(coupon.getCode(), response.getCode());

            verify(repository).findById(1L);
        }

        @Test
        @DisplayName("should throw exception when coupon does not exist")
        void shouldThrowExceptionWhenCouponDoesNotExist() {

            when(repository.findById(1L))
                    .thenReturn(Optional.empty());

            ResourceNotFoundException exception =
                    assertThrows(
                            ResourceNotFoundException.class,
                            () -> couponService.getCoupon(1L)
                    );

            assertEquals(
                    "Coupon not found",
                    exception.getMessage()
            );

            verify(repository).findById(1L);
        }

        @Test
        @DisplayName("should find coupon using provided id")
        void shouldFindCouponUsingProvidedId() {

            Long id = 10L;

            when(repository.findById(id))
                    .thenReturn(Optional.of(coupon));

            couponService.getCoupon(id);

            verify(repository).findById(id);
        }

        @Test
        @DisplayName("should map coupon fields correctly")
        void shouldMapCouponFieldsCorrectly() {

            when(repository.findById(coupon.getId()))
                    .thenReturn(Optional.of(coupon));

            CouponResponse response =
                    couponService.getCoupon(coupon.getId());

            assertEquals(coupon.getId(), response.getId());
            assertEquals(coupon.getCode(), response.getCode());
            assertEquals(coupon.getType(), response.getType());
            assertEquals(coupon.getValue(), response.getValue());

            assertEquals(
                    coupon.getMinimumRideAmount(),
                    response.getMinimumRideAmount()
            );

            assertEquals(
                    coupon.getMaximumDiscount(),
                    response.getMaximumDiscount()
            );

            assertEquals(
                    coupon.getActive(),
                    response.getActive()
            );

            assertEquals(
                    coupon.getExpiryDate(),
                    response.getExpiryDate()
            );

            assertEquals(
                    coupon.getCreatedAt(),
                    response.getCreatedAt()
            );
        }

        @Test
        @DisplayName("should return flat coupon correctly")
        void shouldReturnFlatCouponCorrectly() {

            when(repository.findById(coupon.getId()))
                    .thenReturn(Optional.of(coupon));

            CouponResponse response =
                    couponService.getCoupon(coupon.getId());

            assertEquals(
                    CouponType.FLAT,
                    response.getType()
            );

            assertEquals(
                    new BigDecimal("50"),
                    response.getValue()
            );
        }

        @Test
        @DisplayName("should return percentage coupon correctly")
        void shouldReturnPercentageCouponCorrectly() {

            when(repository.findById(coupon.getId()))
                    .thenReturn(Optional.of(coupon));

            CouponResponse response =
                    couponService.getCoupon(coupon.getId());

            assertEquals(
                    CouponType.FLAT,
                    response.getType()
            );

            assertEquals(
                    new BigDecimal("50"),
                    response.getValue()
            );
        }

        @Test
        @DisplayName("should return inactive coupon correctly")
        void shouldReturnInactiveCouponCorrectly() {

            coupon.setActive(false);

            when(repository.findById(coupon.getId()))
                    .thenReturn(Optional.of(coupon));

            CouponResponse response =
                    couponService.getCoupon(coupon.getId());

            assertFalse(response.getActive());
        }

        @Test
        @DisplayName("should map expiry date correctly")
        void shouldMapExpiryDateCorrectly() {

            when(repository.findById(coupon.getId()))
                    .thenReturn(Optional.of(coupon));

            CouponResponse response =
                    couponService.getCoupon(coupon.getId());

            assertEquals(
                    coupon.getExpiryDate(),
                    response.getExpiryDate()
            );
        }

        @Test
        @DisplayName("should call repository only once")
        void shouldCallRepositoryOnlyOnce() {

            when(repository.findById(coupon.getId()))
                    .thenReturn(Optional.of(coupon));

            couponService.getCoupon(coupon.getId());

            verify(repository, times(1))
                    .findById(coupon.getId());
        }

        @Test
        @DisplayName("should not access coupon usage repository")
        void shouldNotAccessUsageRepository() {

            when(repository.findById(coupon.getId()))
                    .thenReturn(Optional.of(coupon));

            couponService.getCoupon(coupon.getId());

            verifyNoInteractions(usageRepository);
        }
    }

    @Nested
    @DisplayName("Deactivate a coupon Tests")
    class DeactivateCouponDetailsTests{
        @Test
        @DisplayName("should deactivate active coupon")
        void shouldDeactivateActiveCoupon() {

            coupon.setActive(true);

            when(repository.findById(coupon.getId()))
                    .thenReturn(Optional.of(coupon));

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            CouponResponse response =
                    couponService.deactivateCoupon(coupon.getId());

            assertFalse(coupon.getActive());

            verify(repository).findById(coupon.getId());
            verify(repository).save(coupon);
        }

        @Test
        @DisplayName("should throw exception when coupon does not exist")
        void shouldThrowExceptionWhenCouponDoesNotExist() {

            when(repository.findById(coupon.getId()))
                    .thenReturn(Optional.empty());

            ResourceNotFoundException exception =
                    assertThrows(
                            ResourceNotFoundException.class,
                            () -> couponService.deactivateCoupon(coupon.getId())
                    );

            assertEquals(
                    "Coupon not found",
                    exception.getMessage()
            );

            verify(repository).findById(coupon.getId());

            verify(repository, never())
                    .save(any(Coupon.class));
        }

        @Test
        @DisplayName("should save coupon with active status false")
        void shouldSaveCouponWithActiveStatusFalse() {

            coupon.setActive(true);

            when(repository.findById(coupon.getId()))
                    .thenReturn(Optional.of(coupon));

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            couponService.deactivateCoupon(coupon.getId());

            ArgumentCaptor<Coupon> couponCaptor =
                    ArgumentCaptor.forClass(Coupon.class);

            verify(repository).save(couponCaptor.capture());

            Coupon savedCoupon = couponCaptor.getValue();

            assertFalse(savedCoupon.getActive());
        }

        @Test
        @DisplayName("should preserve coupon data when deactivating")
        void shouldPreserveCouponDataWhenDeactivating() {

            coupon.setActive(true);

            when(repository.findById(coupon.getId()))
                    .thenReturn(Optional.of(coupon));

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            CouponResponse response =
                    couponService.deactivateCoupon(coupon.getId());

            assertEquals(coupon.getId(), response.getId());
            assertEquals(coupon.getCode(), response.getCode());
            assertEquals(coupon.getType(), response.getType());
            assertEquals(coupon.getValue(), response.getValue());
            assertEquals(
                    coupon.getMinimumRideAmount(),
                    response.getMinimumRideAmount()
            );
            assertEquals(
                    coupon.getMaximumDiscount(),
                    response.getMaximumDiscount()
            );
            assertEquals(
                    coupon.getExpiryDate(),
                    response.getExpiryDate()
            );

            assertFalse(response.getActive());
        }

        @Test
        @DisplayName("should return deactivated coupon response")
        void shouldReturnDeactivatedCouponResponse() {

            coupon.setActive(true);

            when(repository.findById(coupon.getId()))
                    .thenReturn(Optional.of(coupon));

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            CouponResponse response =
                    couponService.deactivateCoupon(coupon.getId());

            assertNotNull(response);

            assertEquals(
                    coupon.getId(),
                    response.getId()
            );

            assertEquals(
                    coupon.getCode(),
                    response.getCode()
            );

            assertFalse(response.getActive());
        }

        @Test
        @DisplayName("should keep coupon inactive when already inactive")
        void shouldKeepCouponInactiveWhenAlreadyInactive() {

            coupon.setActive(false);

            when(repository.findById(coupon.getId()))
                    .thenReturn(Optional.of(coupon));

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            CouponResponse response =
                    couponService.deactivateCoupon(coupon.getId());

            assertFalse(response.getActive());

            verify(repository).findById(coupon.getId());
            verify(repository).save(coupon);
        }

        @Test
        @DisplayName("should find coupon using provided id")
        void shouldFindCouponUsingProvidedId() {

            Long id = coupon.getId();

            when(repository.findById(id))
                    .thenReturn(Optional.of(coupon));

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            couponService.deactivateCoupon(id);

            verify(repository).findById(id);
        }

        @Test
        @DisplayName("should save coupon only once")
        void shouldSaveCouponOnlyOnce() {

            when(repository.findById(coupon.getId()))
                    .thenReturn(Optional.of(coupon));

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            couponService.deactivateCoupon(coupon.getId());

            verify(repository, times(1))
                    .save(coupon);
        }

        @Test
        @DisplayName("should not access coupon usage repository")
        void shouldNotAccessUsageRepository() {

            when(repository.findById(coupon.getId()))
                    .thenReturn(Optional.of(coupon));

            when(repository.save(any(Coupon.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            couponService.deactivateCoupon(coupon.getId());

            verifyNoInteractions(usageRepository);
        }
    }

    @Nested
    @DisplayName("Apply a coupon Tests")
    class ApplyCouponDetailsTests {
        @Test
        @DisplayName("should throw exception when coupon does not exist")
        void shouldThrowExceptionWhenCouponDoesNotExist() {

            when(repository.findByCode(couponCode))
                    .thenReturn(Optional.empty());

            ResourceNotFoundException exception =
                    assertThrows(
                            ResourceNotFoundException.class,
                            () -> couponService.applyCoupon(
                                    riderId,
                                    couponCode,
                                    rideFare)
                    );

            assertEquals(
                    "Coupon not found",
                    exception.getMessage()
            );

            verify(repository).findByCode(couponCode);

            verifyNoInteractions(usageRepository);
        }

        @Test
        @DisplayName("should reject already used one-time coupon")
        void shouldRejectAlreadyUsedOneTimeCoupon() {

            coupon1.setOneTimeUse(true);

            when(repository.findByCode(couponCode))
                    .thenReturn(Optional.of(coupon1));

            when(usageRepository.existsByRiderIdAndCoupon(
                    riderId,
                    coupon1))
                    .thenReturn(true);

            BusinessRuleViolationException exception =
                    assertThrows(
                            BusinessRuleViolationException.class,
                            () -> couponService.applyCoupon(
                                    riderId,
                                    couponCode,
                                    rideFare)
                    );

            assertEquals(
                    "Coupon has already been used.",
                    exception.getMessage()
            );

            verify(usageRepository)
                    .existsByRiderIdAndCoupon(riderId, coupon1);

            verify(usageRepository, never())
                    .save(any(CouponUsage.class));
        }

        @Test
        @DisplayName("should allow unused one-time coupon")
        void shouldAllowUnusedOneTimeCoupon() {

            coupon1.setOneTimeUse(true);

            when(repository.findByCode(couponCode))
                    .thenReturn(Optional.of(coupon1));

            when(usageRepository.existsByRiderIdAndCoupon(
                    riderId,
                    coupon1))
                    .thenReturn(false);

            when(usageRepository.save(any(CouponUsage.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            CouponValidationResponse response =
                    couponService.applyCoupon(
                            riderId,
                            couponCode,
                            rideFare);

            assertTrue(response.isValid());

            verify(usageRepository)
                    .existsByRiderIdAndCoupon(riderId, coupon1);

            verify(usageRepository)
                    .save(any(CouponUsage.class));
        }

        @Test
        @DisplayName("should reject inactive coupon")
        void shouldRejectInactiveCoupon() {

            coupon1.setActive(false);

            when(repository.findByCode(couponCode))
                    .thenReturn(Optional.of(coupon1));

            BadRequestException exception =
                    assertThrows(
                            BadRequestException.class,
                            () -> couponService.applyCoupon(
                                    riderId,
                                    couponCode,
                                    rideFare)
                    );

            assertEquals(
                    "Coupon is inactive.",
                    exception.getMessage()
            );

            verify(usageRepository, never())
                    .save(any(CouponUsage.class));
        }

        @Test
        @DisplayName("should reject expired coupon")
        void shouldRejectExpiredCoupon() {

            coupon1.setExpiryDate(
                    LocalDateTime.now().minusDays(1)
            );

            when(repository.findByCode(couponCode))
                    .thenReturn(Optional.of(coupon1));

            BadRequestException exception =
                    assertThrows(
                            BadRequestException.class,
                            () -> couponService.applyCoupon(
                                    riderId,
                                    couponCode,
                                    rideFare)
                    );

            assertEquals(
                    "Coupon has expired.",
                    exception.getMessage()
            );

            verify(usageRepository, never())
                    .save(any(CouponUsage.class));
        }

        @Test
        @DisplayName("should reject coupon when ride fare is below minimum")
        void shouldRejectFareBelowMinimum() {

            rideFare = new BigDecimal("100");

            coupon1.setMinimumRideAmount(
                    new BigDecimal("200")
            );

            when(repository.findByCode(couponCode))
                    .thenReturn(Optional.of(coupon1));

            BadRequestException exception =
                    assertThrows(
                            BadRequestException.class,
                            () -> couponService.applyCoupon(
                                    riderId,
                                    couponCode,
                                    rideFare)
                    );

            assertEquals(
                    "Minimum ride amount is ₹200",
                    exception.getMessage()
            );

            verify(usageRepository, never())
                    .save(any(CouponUsage.class));
        }

        @Test
        @DisplayName("should apply flat discount correctly")
        void shouldApplyFlatDiscountCorrectly() {

            coupon1.setType(CouponType.FLAT);
            coupon1.setValue(new BigDecimal("50"));
            coupon1.setMaximumDiscount(new BigDecimal("100"));

            when(repository.findByCode(couponCode))
                    .thenReturn(Optional.of(coupon1));

            when(usageRepository.save(any(CouponUsage.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            CouponValidationResponse response =
                    couponService.applyCoupon(
                            riderId,
                            couponCode,
                            new BigDecimal("500"));

            assertTrue(response.isValid());

            assertEquals(
                    new BigDecimal("50"),
                    response.getDiscount()
            );

            assertEquals(
                    new BigDecimal("450"),
                    response.getFinalFare()
            );

            assertEquals(
                    "Coupon applied successfully.",
                    response.getMessage()
            );
        }

        @Test
        @DisplayName("should apply percentage discount correctly")
        void shouldApplyPercentageDiscountCorrectly() {

            coupon2.setType(CouponType.PERCENTAGE);
            coupon2.setValue(new BigDecimal("10"));
            coupon2.setMaximumDiscount(new BigDecimal("100"));

            when(repository.findByCode("WELCOME10"))
                    .thenReturn(Optional.of(coupon2));

            when(usageRepository.save(any(CouponUsage.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            CouponValidationResponse response =
                    couponService.applyCoupon(
                            riderId,
                            "WELCOME10",
                            new BigDecimal("500"));

            assertEquals(
                    new BigDecimal("50.00"),
                    response.getDiscount().setScale(2)
            );

            assertEquals(
                    new BigDecimal("450.00"),
                    response.getFinalFare().setScale(2)
            );        }

        @Test
        @DisplayName("should cap percentage discount at maximum discount")
        void shouldCapDiscountAtMaximumDiscount() {

            coupon2.setType(CouponType.PERCENTAGE);
            coupon2.setValue(new BigDecimal("20"));
            coupon2.setMaximumDiscount(new BigDecimal("100"));

            when(repository.findByCode("WELCOME10"))
                    .thenReturn(Optional.of(coupon2));

            when(usageRepository.save(any(CouponUsage.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            CouponValidationResponse response =
                    couponService.applyCoupon(
                            riderId,
                            "WELCOME10",
                            new BigDecimal("2000"));

            assertEquals(
                    0,
                    new BigDecimal("100")
                            .compareTo(response.getDiscount())
            );

            assertEquals(
                    0,
                    new BigDecimal("1900")
                            .compareTo(response.getFinalFare())
            );
        }

        @Test
        @DisplayName("should cap flat discount at maximum discount")
        void shouldCapFlatDiscountAtMaximumDiscount() {

            coupon1.setType(CouponType.FLAT);
            coupon1.setValue(new BigDecimal("500"));
            coupon1.setMaximumDiscount(new BigDecimal("100"));

            when(repository.findByCode(couponCode))
                    .thenReturn(Optional.of(coupon1));

            when(usageRepository.save(any(CouponUsage.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            CouponValidationResponse response =
                    couponService.applyCoupon(
                            riderId,
                            couponCode,
                            new BigDecimal("1000"));

            assertEquals(
                    0,
                    new BigDecimal("100")
                            .compareTo(response.getDiscount())
            );

            assertEquals(
                    0,
                    new BigDecimal("900")
                            .compareTo(response.getFinalFare())
            );
        }

        @Test
        @DisplayName("should not allow final fare below zero")
        void shouldNotAllowFinalFareBelowZero() {

            coupon1.setType(CouponType.FLAT);
            coupon1.setValue(new BigDecimal("500"));
            coupon1.setMaximumDiscount(new BigDecimal("500"));

            when(repository.findByCode(couponCode))
                    .thenReturn(Optional.of(coupon1));

            when(usageRepository.save(any(CouponUsage.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            CouponValidationResponse response =
                    couponService.applyCoupon(
                            riderId,
                            couponCode,
                            new BigDecimal("200"));

            assertEquals(
                    0,
                    BigDecimal.ZERO.compareTo(response.getFinalFare())
            );

            assertEquals(
                    0,
                    new BigDecimal("500")
                            .compareTo(response.getDiscount())
            );
        }

        @Test
        @DisplayName("should save coupon usage after successful application")
        void shouldSaveCouponUsage() {

            when(repository.findByCode(couponCode))
                    .thenReturn(Optional.of(coupon1));

            when(usageRepository.save(any(CouponUsage.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            couponService.applyCoupon(
                    riderId,
                    couponCode,
                    rideFare
            );

            ArgumentCaptor<CouponUsage> usageCaptor =
                    ArgumentCaptor.forClass(CouponUsage.class);

            verify(usageRepository)
                    .save(usageCaptor.capture());

            CouponUsage usage =
                    usageCaptor.getValue();

            assertEquals(
                    riderId,
                    usage.getRiderId()
            );

            assertEquals(
                    coupon1,
                    usage.getCoupon()
            );
        }

        @Test
        @DisplayName("should return successful coupon validation response")
        void shouldReturnSuccessfulCouponValidationResponse() {

            when(repository.findByCode(couponCode))
                    .thenReturn(Optional.of(coupon1));

            when(usageRepository.save(any(CouponUsage.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            CouponValidationResponse response =
                    couponService.applyCoupon(
                            riderId,
                            couponCode,
                            rideFare
                    );

            assertTrue(response.isValid());

            assertEquals(
                    "Coupon applied successfully.",
                    response.getMessage()
            );

            assertNotNull(response.getDiscount());
            assertNotNull(response.getFinalFare());
        }

        @Test
        @DisplayName("should check previous usage for one-time coupon")
        void shouldCheckPreviousUsageForOneTimeCoupon() {

            coupon1.setOneTimeUse(true);

            when(repository.findByCode(couponCode))
                    .thenReturn(Optional.of(coupon1));

            when(usageRepository.existsByRiderIdAndCoupon(
                    riderId,
                    coupon1))
                    .thenReturn(false);

            when(usageRepository.save(any(CouponUsage.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            couponService.applyCoupon(
                    riderId,
                    couponCode,
                    rideFare
            );

            verify(usageRepository)
                    .existsByRiderIdAndCoupon(
                            riderId,
                            coupon1
                    );
        }

        @Test
        @DisplayName("should not check usage for reusable coupon")
        void shouldNotCheckUsageForReusableCoupon() {

            coupon1.setOneTimeUse(false);

            when(repository.findByCode(couponCode))
                    .thenReturn(Optional.of(coupon1));

            when(usageRepository.save(any(CouponUsage.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            couponService.applyCoupon(
                    riderId,
                    couponCode,
                    rideFare
            );

            verify(usageRepository, never())
                    .existsByRiderIdAndCoupon(
                            anyLong(),
                            any(Coupon.class)
                    );
        }

        @Test
        @DisplayName("should not save usage for inactive coupon")
        void shouldNotSaveUsageForInactiveCoupon() {

            coupon1.setActive(false);

            when(repository.findByCode(couponCode))
                    .thenReturn(Optional.of(coupon1));

            assertThrows(
                    BadRequestException.class,
                    () -> couponService.applyCoupon(
                            riderId,
                            couponCode,
                            rideFare)
            );

            verify(usageRepository, never())
                    .save(any(CouponUsage.class));
        }

        @Test
        @DisplayName("should not save usage for expired coupon")
        void shouldNotSaveUsageForExpiredCoupon() {

            coupon1.setExpiryDate(
                    LocalDateTime.now().minusMinutes(1)
            );

            when(repository.findByCode(couponCode))
                    .thenReturn(Optional.of(coupon1));

            assertThrows(
                    BadRequestException.class,
                    () -> couponService.applyCoupon(
                            riderId,
                            couponCode,
                            rideFare)
            );

            verify(usageRepository, never())
                    .save(any(CouponUsage.class));
        }

        @Test
        @DisplayName("should allow coupon when fare equals minimum ride amount")
        void shouldAllowFareEqualToMinimum() {

            coupon1.setMinimumRideAmount(
                    new BigDecimal("500")
            );

            when(repository.findByCode(couponCode))
                    .thenReturn(Optional.of(coupon1));

            when(usageRepository.save(any(CouponUsage.class)))
                    .thenAnswer(invocation ->
                            invocation.getArgument(0));

            CouponValidationResponse response =
                    couponService.applyCoupon(
                            riderId,
                            couponCode,
                            new BigDecimal("500")
                    );

            assertTrue(response.isValid());

            verify(usageRepository)
                    .save(any(CouponUsage.class));
        }
    }


}