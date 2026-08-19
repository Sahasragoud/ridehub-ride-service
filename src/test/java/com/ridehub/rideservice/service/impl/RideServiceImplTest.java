package com.ridehub.rideservice.service.impl;

import com.ridehub.rideservice.coupon.dto.response.CouponValidationResponse;
import com.ridehub.rideservice.coupon.service.CouponService;
import com.ridehub.rideservice.driverClient.DriverClient;
import com.ridehub.rideservice.driverClient.dto.DriverResponse;
import com.ridehub.rideservice.driverClient.enums.AvailabilityStatus;
import com.ridehub.rideservice.driverClient.enums.DriverStatus;
import com.ridehub.rideservice.dto.request.RideRequest;
import com.ridehub.rideservice.dto.response.RideResponse;
import com.ridehub.rideservice.entity.Ride;
import com.ridehub.rideservice.enums.PaymentStatus;
import com.ridehub.rideservice.enums.RideStatus;
import com.ridehub.rideservice.enums.RideType;
import com.ridehub.rideservice.exception.BadRequestException;
import com.ridehub.rideservice.exception.BusinessRuleViolationException;
import com.ridehub.rideservice.exception.ResourceNotFoundException;
import com.ridehub.rideservice.fare.constant.FareBreakdown;
import com.ridehub.rideservice.fare.service.FareService;
import com.ridehub.rideservice.kafka.dto.RideCancelledEvent;
import com.ridehub.rideservice.kafka.dto.RideCompletedEvent;
import com.ridehub.rideservice.kafka.dto.RideCreatedEvent;
import com.ridehub.rideservice.kafka.dto.RideStartedEvent;
import com.ridehub.rideservice.kafka.publisher.RideEventPublisher;
import com.ridehub.rideservice.repository.RideRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
@DisplayName("Ride Service Impl Tests")
class RideServiceImplTest {

    @Mock
    private RideRepository rideRepository;

    @Mock
    private DriverClient driverClient;

    @Mock
    private FareService fareService;

    @Mock
    private CouponService couponService;

    @Mock
    private RideEventPublisher rideEventPublisher;

    @InjectMocks
    private RideServiceImpl rideService;

    private RideRequest rideRequest;
    private FareBreakdown fare;
    private DriverResponse driverResponse;

    private Long rideId;
    private Ride ride;
    private Long riderId;
    private Long driverId;
    private String token;

    @BeforeEach
    void setUp(){

        rideId = 1L;
        riderId = 1L;
        token = "valid-token";

        ride = Ride.builder()
                    .id(rideId)
                    .riderId(riderId)
                    .pickupLatitude(17.385)
                    .pickupLongitude(78.486)
                    .dropLatitude(17.450)
                    .dropLongitude(78.390)
                    .rideType(RideType.PREMIUM)
                    .dropAddress("Hitech City")
                    .pickupAddress("Ameerpet")
                    .build();

        rideRequest = RideRequest.builder()
                .pickupLatitude(17.385)
                .pickupLongitude(78.486)
                .dropLatitude(17.450)
                .dropLongitude(78.390)
                .rideType(RideType.PREMIUM)
                .dropAddress("Hitech City")
                .pickupAddress("Ameerpet")
                .build();

        fare = FareBreakdown.builder()
                .baseFare(new BigDecimal("50"))
                .distanceFare(new BigDecimal("100"))
                .bookingFee(new BigDecimal("10"))
                .gst(new BigDecimal("16"))
                .totalFare(new BigDecimal("176"))
                .build();

        driverResponse = DriverResponse.builder()
                .userId(2L)
                .status(DriverStatus.APPROVED)
                .availability(AvailabilityStatus.ONLINE)
                .build();
    }

    @Nested
    @DisplayName("Request Ride Tests")
    class RequestRideTest{

        @Test
        @DisplayName("create ride for valid ride request")
        void requestRideSuccessful() {

            rideRequest.setCouponCode(null);

            when(fareService.calculateEstimatedFare(
                    anyDouble(),
                    eq(rideRequest.getRideType())
            )).thenReturn(fare);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            RideResponse response =
                    rideService.requestRide(riderId, rideRequest);

            ArgumentCaptor<Ride> rideCaptor =
                    ArgumentCaptor.forClass(Ride.class);

            verify(rideRepository).save(rideCaptor.capture());

            Ride savedRide = rideCaptor.getValue();

            assertEquals(new BigDecimal("176"),
                    savedRide.getEstimatedFare());

            assertEquals(new BigDecimal("176"),
                    savedRide.getActualFare());

            assertEquals(new BigDecimal("176"),
                    response.getActualFare());

            assertEquals(new BigDecimal("176"),
                    response.getEstimatedFare());

            verify(couponService, never())
                    .applyCoupon(any(), anyString(), any());

            verify(fareService)
                    .calculateEstimatedFare(
                            anyDouble(),
                            eq(rideRequest.getRideType()));

            verify(rideEventPublisher)
                    .publishRideCreated(any(RideCreatedEvent.class));
        }

        @Test
        @DisplayName("Should create ride successfully without coupon")
        void requestRideSuccessfullyWithoutCoupon() {

            rideRequest.setCouponCode(null);

            when(fareService.calculateEstimatedFare(
                    anyDouble(),
                    eq(rideRequest.getRideType())
            )).thenReturn(fare);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            RideResponse response =
                    rideService.requestRide(riderId, rideRequest);

            ArgumentCaptor<Ride> captor =
                    ArgumentCaptor.forClass(Ride.class);

            verify(rideRepository).save(captor.capture());

            Ride savedRide = captor.getValue();

            assertEquals(riderId, savedRide.getRiderId());
            assertEquals(RideStatus.REQUESTED, savedRide.getRideStatus());
            assertEquals(PaymentStatus.PENDING, savedRide.getPaymentStatus());

            assertEquals(new BigDecimal("176"),
                    savedRide.getEstimatedFare());

            assertEquals(new BigDecimal("176"),
                    savedRide.getActualFare());

            assertEquals(BigDecimal.ZERO,
                    savedRide.getDiscountApplied());

            assertEquals(new BigDecimal("176"),
                    response.getEstimatedFare());

            assertEquals(new BigDecimal("176"),
                    response.getActualFare());

            verify(fareService).calculateEstimatedFare(
                    anyDouble(),
                    eq(rideRequest.getRideType()));

            verify(couponService, never())
                    .applyCoupon(any(), anyString(), any());

            verify(rideEventPublisher)
                    .publishRideCreated(any(RideCreatedEvent.class));
        }

        @Test
        @DisplayName("Should create ride successfully with valid coupon")
        void requestRideSuccessfullyWithCoupon() {

            rideRequest.setCouponCode("SAVE20");

            CouponValidationResponse couponResponse =
                    CouponValidationResponse.builder()
                            .finalFare(new BigDecimal("156"))
                            .discount(new BigDecimal("20"))
                            .build();

            when(fareService.calculateEstimatedFare(
                    anyDouble(),
                    eq(rideRequest.getRideType())
            )).thenReturn(fare);

            when(couponService.applyCoupon(
                    riderId,
                    "SAVE20",
                    new BigDecimal("176")
            )).thenReturn(couponResponse);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            RideResponse response =
                    rideService.requestRide(riderId, rideRequest);

            ArgumentCaptor<Ride> captor =
                    ArgumentCaptor.forClass(Ride.class);

            verify(rideRepository).save(captor.capture());

            Ride savedRide = captor.getValue();

            assertEquals(new BigDecimal("156"),
                    savedRide.getEstimatedFare());

            assertEquals(new BigDecimal("156"),
                    savedRide.getActualFare());

            assertEquals(new BigDecimal("20"),
                    savedRide.getDiscountApplied());

            assertEquals("SAVE20",
                    savedRide.getCouponCode());

            assertEquals(new BigDecimal("156"),
                    response.getActualFare());

            assertEquals(new BigDecimal("156"),
                    response.getEstimatedFare());

            verify(couponService).applyCoupon(
                    riderId,
                    "SAVE20",
                    new BigDecimal("176"));

            verify(rideEventPublisher)
                    .publishRideCreated(any(RideCreatedEvent.class));
        }

        @Test
        @DisplayName("Should ignore blank coupon code")
        void requestRideWithBlankCoupon() {

            rideRequest.setCouponCode("   ");

            when(fareService.calculateEstimatedFare(
                    anyDouble(),
                    eq(rideRequest.getRideType())
            )).thenReturn(fare);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            RideResponse response =
                    rideService.requestRide(riderId, rideRequest);

            assertEquals(
                    new BigDecimal("176"),
                    response.getActualFare()
            );

            verify(couponService, never())
                    .applyCoupon(any(), anyString(), any());

            verify(rideRepository)
                    .save(any(Ride.class));
        }

        @Test
        @DisplayName("Should not create ride when coupon validation fails")
        void requestRideFailsWhenCouponIsInvalid() {

            rideRequest.setCouponCode("INVALID");

            when(fareService.calculateEstimatedFare(
                    anyDouble(),
                    eq(rideRequest.getRideType())
            )).thenReturn(fare);

            when(couponService.applyCoupon(
                    eq(riderId),
                    eq("INVALID"),
                    eq(new BigDecimal("176"))
            )).thenThrow(
                    new BadRequestException("Invalid coupon")
            );

            assertThrows(
                    BadRequestException.class,
                    () -> rideService.requestRide(
                            riderId,
                            rideRequest)
            );

            verify(rideRepository, never())
                    .save(any(Ride.class));

            verify(rideEventPublisher, never())
                    .publishRideCreated(any(RideCreatedEvent.class));
        }

        @Test
        @DisplayName("Should create ride with REQUESTED status")
        void requestRideSetsRequestedStatus() {

            when(fareService.calculateEstimatedFare(
                    anyDouble(),
                    eq(rideRequest.getRideType())
            )).thenReturn(fare);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.requestRide(riderId, rideRequest);

            ArgumentCaptor<Ride> captor =
                    ArgumentCaptor.forClass(Ride.class);

            verify(rideRepository).save(captor.capture());

            Ride savedRide = captor.getValue();

            assertEquals(
                    RideStatus.REQUESTED,
                    savedRide.getRideStatus()
            );
        }

        @Test
        @DisplayName("Should create ride with PENDING payment status")
        void requestRideSetsPaymentPending() {

            when(fareService.calculateEstimatedFare(
                    anyDouble(),
                    eq(rideRequest.getRideType())
            )).thenReturn(fare);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.requestRide(riderId, rideRequest);

            ArgumentCaptor<Ride> captor =
                    ArgumentCaptor.forClass(Ride.class);

            verify(rideRepository).save(captor.capture());

            assertEquals(
                    PaymentStatus.PENDING,
                    captor.getValue().getPaymentStatus()
            );
        }

        @Test
        @DisplayName("Should associate ride with requesting rider")
        void requestRideSetsRiderId() {

            when(fareService.calculateEstimatedFare(
                    anyDouble(),
                    eq(rideRequest.getRideType())
            )).thenReturn(fare);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.requestRide(riderId, rideRequest);

            ArgumentCaptor<Ride> captor =
                    ArgumentCaptor.forClass(Ride.class);

            verify(rideRepository).save(captor.capture());

            assertEquals(
                    riderId,
                    captor.getValue().getRiderId()
            );
        }

        @Test
        @DisplayName("Should publish ride created event after saving ride")
        void shouldPublishRideCreatedEvent() {

            when(fareService.calculateEstimatedFare(
                    anyDouble(),
                    eq(rideRequest.getRideType())
            )).thenReturn(fare);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> {

                        Ride saved = invocation.getArgument(0);
                        saved.setId(1L);
                        return saved;
                    });

            rideService.requestRide(riderId, rideRequest);

            ArgumentCaptor<RideCreatedEvent> eventCaptor =
                    ArgumentCaptor.forClass(RideCreatedEvent.class);

            verify(rideEventPublisher)
                    .publishRideCreated(eventCaptor.capture());

            RideCreatedEvent event =
                    eventCaptor.getValue();

            assertEquals(1L, event.getRideId());
            assertEquals(riderId, event.getRiderId());
            assertEquals("Ameerpet", event.getPickupLocation());
            assertEquals("Hitech City", event.getDropLocation());
        }
    }

    @Nested
    @DisplayName("Get Ride Tests")
    class GetRideTests {

        @Test
        @DisplayName("Fetch ride details of a ride by Id")
        void fetchRideDetailsSuccessfully() {
            when(rideRepository.findById(rideId)).thenReturn(Optional.of(ride));

            RideResponse response = rideService.getRideById(rideId);

            assertEquals(ride.getId(), response.getId());
            verify(rideRepository).findById(rideId);
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException for ride id not found")
        void shouldThrowResourceNotFoundExceptionWhenRideNotFound() {
            when(rideRepository.findById(rideId)).thenReturn(Optional.empty());
            assertThrows(ResourceNotFoundException.class, () -> rideService.getRideById(rideId));
            verify(rideRepository).findById(rideId);
        }
    }

    @Nested
    @DisplayName("Get Ride Details Tests")
    class GetRideHistoryByRiderTests{

        @Test
        @DisplayName("Fetch ride history of rides by riderId")
        void fetchRideDetailsSuccessfully(){
            when(rideRepository.findByRiderId(riderId)).thenReturn(List.of(ride));
            List<RideResponse> response = rideService.getMyRides(riderId);

            assertEquals(ride.getRiderId(), response.get(0).getId());
            verify(rideRepository).findByRiderId(riderId);
        }

        @Test
        @DisplayName("return empty list when rider has no rides")
        void shouldReturnEmptyListWhenNoRides(){
            when(rideRepository.findByRiderId(riderId)).thenReturn(List.of());
            List<RideResponse> response = rideService.getMyRides(riderId);

            assertTrue(response.isEmpty());
            verify(rideRepository).findByRiderId(riderId);
        }
    }

    @Nested
    @DisplayName("Cancel Ride Tests")
    class CancelRideTests{
        @Test
        @DisplayName("Should cancel ride successfully")
        void cancelRideSuccessfully() {

            ride.setId(rideId);
            ride.setRiderId(riderId);
            ride.setRideStatus(RideStatus.REQUESTED);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            RideResponse response =
                    rideService.cancelRide(riderId, rideId);

            assertEquals(
                    RideStatus.CANCELLED,
                    ride.getRideStatus()
            );

            assertEquals(
                    RideStatus.CANCELLED,
                    response.getRideStatus()
            );

            verify(rideRepository).save(ride);

            verify(rideEventPublisher)
                    .publishRideCancelled(any(RideCancelledEvent.class));
        }

        @Test
        @DisplayName("Should throw ResourceNotFoundException when ride does not exist")
        void shouldThrowResourceNotFoundExceptionWhenRideNotFound() {

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.empty());

            assertThrows(
                    ResourceNotFoundException.class,
                    () -> rideService.cancelRide(riderId, rideId)
            );

            verify(rideRepository, never())
                    .save(any(Ride.class));

            verify(rideEventPublisher, never())
                    .publishRideCancelled(any(RideCancelledEvent.class));
        }

        @Test
        @DisplayName("Should reject cancellation when rider does not own the ride")
        void shouldThrowExceptionWhenRiderDoesNotOwnRide() {

            ride.setId(rideId);
            ride.setRiderId(99L);
            ride.setRideStatus(RideStatus.REQUESTED);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            assertThrows(
                    BadRequestException.class,
                    () -> rideService.cancelRide(riderId, rideId)
            );

            verify(rideRepository, never())
                    .save(any(Ride.class));

            verify(rideEventPublisher, never())
                    .publishRideCancelled(any(RideCancelledEvent.class));
        }

        @Test
        @DisplayName("Should reject cancellation when ride is in progress")
        void shouldNotCancelRideWhenInProgress() {

            ride.setId(rideId);
            ride.setRiderId(riderId);
            ride.setRideStatus(RideStatus.IN_PROGRESS);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            assertThrows(
                    BadRequestException.class,
                    () -> rideService.cancelRide(riderId, rideId)
            );

            verify(rideRepository, never())
                    .save(any(Ride.class));

            verify(rideEventPublisher, never())
                    .publishRideCancelled(any(RideCancelledEvent.class));
        }

        @Test
        @DisplayName("Should reject cancellation when ride is completed")
        void shouldNotCancelCompletedRide() {

            ride.setId(rideId);
            ride.setRiderId(riderId);
            ride.setRideStatus(RideStatus.COMPLETED);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            assertThrows(
                    BadRequestException.class,
                    () -> rideService.cancelRide(riderId, rideId)
            );

            verify(rideRepository, never())
                    .save(any(Ride.class));

            verify(rideEventPublisher, never())
                    .publishRideCancelled(any(RideCancelledEvent.class));
        }

        @Test
        @DisplayName("Should reject cancellation when ride is already cancelled")
        void shouldNotCancelAlreadyCancelledRide() {

            ride.setId(rideId);
            ride.setRiderId(riderId);
            ride.setRideStatus(RideStatus.CANCELLED);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            assertThrows(
                    BadRequestException.class,
                    () -> rideService.cancelRide(riderId, rideId)
            );

            verify(rideRepository, never())
                    .save(any(Ride.class));

            verify(rideEventPublisher, never())
                    .publishRideCancelled(any(RideCancelledEvent.class));
        }

        @Test
        @DisplayName("Should publish correct ride cancellation event")
        void shouldPublishCorrectCancellationEvent() {

            ride.setId(rideId);
            ride.setRiderId(riderId);
            ride.setDriverId(10L);
            ride.setRideStatus(RideStatus.REQUESTED);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.cancelRide(riderId, rideId);

            ArgumentCaptor<RideCancelledEvent> eventCaptor =
                    ArgumentCaptor.forClass(RideCancelledEvent.class);

            verify(rideEventPublisher)
                    .publishRideCancelled(eventCaptor.capture());

            RideCancelledEvent event =
                    eventCaptor.getValue();

            assertEquals(rideId, event.getRideId());
            assertEquals(riderId, event.getRiderId());
            assertEquals(10L, event.getDriverId());
            assertEquals("Cancelled by rider", event.getReason());
        }

        @Test
        @DisplayName("Should save cancelled ride exactly once")
        void shouldSaveCancelledRideOnce() {

            ride.setId(rideId);
            ride.setRiderId(riderId);
            ride.setRideStatus(RideStatus.REQUESTED);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.cancelRide(riderId, rideId);

            verify(rideRepository, times(1))
                    .save(ride);
        }

        @Test
        @DisplayName("Should fetch ride using provided ride ID")
        void shouldFetchRideById() {

            ride.setId(rideId);
            ride.setRiderId(riderId);
            ride.setRideStatus(RideStatus.REQUESTED);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.cancelRide(riderId, rideId);

            verify(rideRepository)
                    .findById(rideId);
        }
    }

    @Nested
    @DisplayName("Accept Ride Tests")
    class AcceptRideTests{
        @Test
        @DisplayName("should successfully accept requested ride")
        void acceptRideSuccessfully() {

            ride.setId(rideId);
            ride.setRiderId(10L);
            ride.setRideStatus(RideStatus.REQUESTED);

            driverResponse.setUserId(20L);
            driverResponse.setStatus(DriverStatus.APPROVED);
            driverResponse.setAvailability(AvailabilityStatus.ONLINE);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            RideResponse response =
                    rideService.acceptRide(rideId, token);

            assertEquals(20L, ride.getDriverId());
            assertEquals(RideStatus.DRIVER_ASSIGNED,
                    ride.getRideStatus());

            assertNotNull(ride.getAcceptedAt());

            assertEquals(20L, response.getDriverId());
            assertEquals(RideStatus.DRIVER_ASSIGNED,
                    response.getRideStatus());

            verify(rideRepository).save(ride);

            verify(driverClient).getDriverProfile(token);

            verify(rideEventPublisher)
                    .publishRideCancelled(any(RideCancelledEvent.class));
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when ride does not exist")
        void shouldThrowResourceNotFoundExceptionWhenRideNotFound() {

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.empty());

            assertThrows(
                    ResourceNotFoundException.class,
                    () -> rideService.acceptRide(rideId, token)
            );

            verify(driverClient, never())
                    .getDriverProfile(anyString());

            verify(rideRepository, never())
                    .save(any(Ride.class));

            verify(rideEventPublisher, never())
                    .publishRideCancelled(any(RideCancelledEvent.class));
        }

        @Test
        @DisplayName("should throw BadRequestException when ride is not requested")
        void shouldThrowBadRequestExceptionWhenRideIsNotRequested() {

            ride.setRideStatus(RideStatus.DRIVER_ASSIGNED);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            assertThrows(
                    BadRequestException.class,
                    () -> rideService.acceptRide(rideId, token)
            );

            verify(driverClient, never())
                    .getDriverProfile(anyString());

            verify(rideRepository, never())
                    .save(any(Ride.class));

            verify(rideEventPublisher, never())
                    .publishRideCancelled(any(RideCancelledEvent.class));
        }

        @ParameterizedTest
        @EnumSource(
                value = RideStatus.class,
                names = {
                        "DRIVER_ASSIGNED",
                        "DRIVER_ARRIVED",
                        "IN_PROGRESS",
                        "COMPLETED",
                        "CANCELLED"
                }
        )
        @DisplayName("should reject ride when status is not REQUESTED")
        void shouldRejectRideWhenStatusIsNotRequested(
                RideStatus status) {

            ride.setRideStatus(status);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            assertThrows(
                    BadRequestException.class,
                    () -> rideService.acceptRide(rideId, token)
            );

            verify(driverClient, never())
                    .getDriverProfile(anyString());

            verify(rideRepository, never())
                    .save(any(Ride.class));
        }

        @Test
        @DisplayName("should throw BadRequestException when driver is not approved")
        void shouldThrowBadRequestExceptionWhenDriverNotApproved() {

            ride.setRideStatus(RideStatus.REQUESTED);

            driverResponse.setStatus(DriverStatus.PENDING);
            driverResponse.setAvailability(AvailabilityStatus.ONLINE);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            assertThrows(
                    BadRequestException.class,
                    () -> rideService.acceptRide(rideId, token)
            );

            verify(driverClient)
                    .getDriverProfile(token);

            verify(rideRepository, never())
                    .save(any(Ride.class));

            verify(rideEventPublisher, never())
                    .publishRideCancelled(any(RideCancelledEvent.class));
        }

        @Test
        @DisplayName("should throw BadRequestException when driver is not online")
        void shouldThrowBadRequestExceptionWhenDriverNotOnline() {

            ride.setRideStatus(RideStatus.REQUESTED);

            driverResponse.setStatus(DriverStatus.APPROVED);
            driverResponse.setAvailability(AvailabilityStatus.OFFLINE);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            assertThrows(
                    BadRequestException.class,
                    () -> rideService.acceptRide(rideId, token)
            );

            verify(driverClient)
                    .getDriverProfile(token);

            verify(rideRepository, never())
                    .save(any(Ride.class));

            verify(rideEventPublisher, never())
                    .publishRideCancelled(any(RideCancelledEvent.class));
        }
    }

    @Nested
    @DisplayName("Arrive Ride Tests")
    class ArriveRideTests{
        @Test
        @DisplayName("should successfully mark driver as arrived")
        void arriveAtPickupSuccessfully() {

            ride.setId(rideId);
            ride.setDriverId(driverResponse.getUserId());
            ride.setRideStatus(RideStatus.DRIVER_ASSIGNED);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            RideResponse response =
                    rideService.arriveAtPickup(rideId, token);

            assertEquals(
                    RideStatus.DRIVER_ARRIVED,
                    ride.getRideStatus()
            );

            assertEquals(
                    RideStatus.DRIVER_ARRIVED,
                    response.getRideStatus()
            );

            verify(rideRepository).save(ride);

            verify(driverClient)
                    .getDriverProfile(token);
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when ride is not found")
        void shouldThrowResourceNotFoundExceptionWhenRideNotFound() {

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.empty());

            assertThrows(
                    ResourceNotFoundException.class,
                    () -> rideService.arriveAtPickup(rideId, token)
            );

            verify(driverClient, never())
                    .getDriverProfile(anyString());

            verify(rideRepository, never())
                    .save(any(Ride.class));
        }

        @Test
        @DisplayName("should throw BadRequestException when driver is not assigned")
        void shouldThrowBadRequestExceptionWhenDriverIsNotAssigned() {

            ride.setRideStatus(RideStatus.REQUESTED);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            assertThrows(
                    BadRequestException.class,
                    () -> rideService.arriveAtPickup(rideId, token)
            );

            verify(driverClient, never())
                    .getDriverProfile(anyString());

            verify(rideRepository, never())
                    .save(any(Ride.class));
        }

        @ParameterizedTest
        @EnumSource(
                value = RideStatus.class,
                names = {
                        "REQUESTED",
                        "DRIVER_ARRIVED",
                        "IN_PROGRESS",
                        "COMPLETED",
                        "CANCELLED"
                }
        )
        @DisplayName("should reject arrival when ride is not DRIVER_ASSIGNED")
        void shouldRejectArrivalForInvalidRideStatus(
                RideStatus status) {

            ride.setRideStatus(status);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            assertThrows(
                    BadRequestException.class,
                    () -> rideService.arriveAtPickup(rideId, token)
            );

            verify(driverClient, never())
                    .getDriverProfile(anyString());

            verify(rideRepository, never())
                    .save(any(Ride.class));
        }

        @Test
        @DisplayName("should throw BusinessRuleViolationException when driver is not assigned to ride")
        void shouldThrowBusinessRuleViolationExceptionWhenDriverIsNotAssignedToRide() {

            ride.setRideStatus(RideStatus.DRIVER_ASSIGNED);
            ride.setDriverId(99L);

            driverResponse.setUserId(2L);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            assertThrows(
                    BusinessRuleViolationException.class,
                    () -> rideService.arriveAtPickup(rideId, token)
            );

            verify(driverClient)
                    .getDriverProfile(token);

            verify(rideRepository, never())
                    .save(any(Ride.class));
        }

        @Test
        @DisplayName("should change ride status to DRIVER_ARRIVED")
        void shouldChangeRideStatusToDriverArrived() {

            ride.setRideStatus(RideStatus.DRIVER_ASSIGNED);
            ride.setDriverId(driverResponse.getUserId());

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.arriveAtPickup(rideId, token);

            assertEquals(
                    RideStatus.DRIVER_ARRIVED,
                    ride.getRideStatus()
            );

            verify(rideRepository).save(ride);
        }

        @Test
        @DisplayName("should save ride with DRIVER_ARRIVED status")
        void shouldSaveRideWithDriverArrivedStatus() {

            ride.setRideStatus(RideStatus.DRIVER_ASSIGNED);
            ride.setDriverId(driverResponse.getUserId());

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.arriveAtPickup(rideId, token);

            ArgumentCaptor<Ride> rideCaptor =
                    ArgumentCaptor.forClass(Ride.class);

            verify(rideRepository).save(rideCaptor.capture());

            Ride savedRide = rideCaptor.getValue();

            assertEquals(
                    rideId,
                    savedRide.getId()
            );

            assertEquals(
                    driverResponse.getUserId(),
                    savedRide.getDriverId()
            );

            assertEquals(
                    RideStatus.DRIVER_ARRIVED,
                    savedRide.getRideStatus()
            );
        }
    }

    @Nested
    @DisplayName("Start Ride Tests")
    class StartRideTests{
        @Test
        @DisplayName("should successfully start ride")
        void startRideSuccessfully() {

            ride.setId(rideId);
            ride.setDriverId(driverResponse.getUserId());
            ride.setRideStatus(RideStatus.DRIVER_ARRIVED);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            RideResponse response =
                    rideService.startRide(rideId, token);

            assertEquals(
                    RideStatus.IN_PROGRESS,
                    ride.getRideStatus()
            );

            assertNotNull(ride.getStartedAt());

            assertEquals(
                    RideStatus.IN_PROGRESS,
                    response.getRideStatus()
            );

            assertNotNull(response.getStartedAt());

            verify(rideRepository).save(ride);

            verify(driverClient)
                    .getDriverProfile(token);

            verify(rideEventPublisher)
                    .publishRideStarted(any(RideStartedEvent.class));
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when ride is not found")
        void shouldThrowResourceNotFoundExceptionWhenRideNotFound() {

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.empty());

            assertThrows(
                    ResourceNotFoundException.class,
                    () -> rideService.startRide(rideId, token)
            );

            verify(driverClient, never())
                    .getDriverProfile(anyString());

            verify(rideRepository, never())
                    .save(any(Ride.class));

            verify(rideEventPublisher, never())
                    .publishRideStarted(any(RideStartedEvent.class));
        }

        @Test
        @DisplayName("should throw BadRequestException when driver has not arrived")
        void shouldThrowBadRequestExceptionWhenDriverHasNotArrived() {

            ride.setRideStatus(RideStatus.DRIVER_ASSIGNED);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            assertThrows(
                    BadRequestException.class,
                    () -> rideService.startRide(rideId, token)
            );

            verify(driverClient, never())
                    .getDriverProfile(anyString());

            verify(rideRepository, never())
                    .save(any(Ride.class));

            verify(rideEventPublisher, never())
                    .publishRideStarted(any(RideStartedEvent.class));
        }

        @ParameterizedTest
        @EnumSource(
                value = RideStatus.class,
                names = {
                        "REQUESTED",
                        "DRIVER_ASSIGNED",
                        "IN_PROGRESS",
                        "COMPLETED",
                        "CANCELLED"
                }
        )
        @DisplayName("should reject starting ride when driver has not arrived")
        void shouldRejectStartForInvalidRideStatus(RideStatus status) {

            ride.setRideStatus(status);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            assertThrows(
                    BadRequestException.class,
                    () -> rideService.startRide(rideId, token)
            );

            verify(driverClient, never())
                    .getDriverProfile(anyString());

            verify(rideRepository, never())
                    .save(any(Ride.class));
        }

        @Test
        @DisplayName("should throw BusinessRuleViolationException when driver is not assigned")
        void shouldThrowBusinessRuleViolationExceptionWhenDriverIsNotAssigned() {

            ride.setRideStatus(RideStatus.DRIVER_ARRIVED);
            ride.setDriverId(99L);

            driverResponse.setUserId(2L);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            assertThrows(
                    BusinessRuleViolationException.class,
                    () -> rideService.startRide(rideId, token)
            );

            verify(driverClient)
                    .getDriverProfile(token);

            verify(rideRepository, never())
                    .save(any(Ride.class));

            verify(rideEventPublisher, never())
                    .publishRideStarted(any(RideStartedEvent.class));
        }

        @Test
        @DisplayName("should save ride with IN_PROGRESS status and startedAt")
        void shouldSaveRideWithInProgressStatus() {

            ride.setId(rideId);
            ride.setDriverId(driverResponse.getUserId());
            ride.setRideStatus(RideStatus.DRIVER_ARRIVED);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.startRide(rideId, token);

            ArgumentCaptor<Ride> rideCaptor =
                    ArgumentCaptor.forClass(Ride.class);

            verify(rideRepository).save(rideCaptor.capture());

            Ride savedRide = rideCaptor.getValue();

            assertEquals(
                    rideId,
                    savedRide.getId()
            );

            assertEquals(
                    driverResponse.getUserId(),
                    savedRide.getDriverId()
            );

            assertEquals(
                    RideStatus.IN_PROGRESS,
                    savedRide.getRideStatus()
            );

            assertNotNull(
                    savedRide.getStartedAt()
            );
        }

        @Test
        @DisplayName("should publish RideStartedEvent with correct ride details")
        void shouldPublishRideStartedEvent() {

            ride.setId(rideId);
            ride.setDriverId(driverResponse.getUserId());
            ride.setRideStatus(RideStatus.DRIVER_ARRIVED);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.startRide(rideId, token);

            ArgumentCaptor<RideStartedEvent> eventCaptor =
                    ArgumentCaptor.forClass(RideStartedEvent.class);

            verify(rideEventPublisher)
                    .publishRideStarted(eventCaptor.capture());

            RideStartedEvent event = eventCaptor.getValue();

            assertEquals(
                    rideId,
                    event.getRideId()
            );

            assertEquals(
                    driverResponse.getUserId(),
                    event.getDriverId()
            );

            assertNotNull(
                    event.getStartedAt()
            );
        }
    }

    @Nested
    @DisplayName("Complete Ride Tests")
    class CompleteRideTests {

        @Test
        @DisplayName("should complete ride successfully")
        void shouldCompleteRideSuccessfully() {

            ride.setId(rideId);
            ride.setRiderId(riderId);
            ride.setDriverId(driverResponse.getUserId());
            ride.setRideStatus(RideStatus.IN_PROGRESS);
            ride.setActualFare(new BigDecimal("176"));

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            RideResponse response =
                    rideService.completeRide(rideId, token);

            assertEquals(
                    RideStatus.COMPLETED,
                    response.getRideStatus()
            );

            assertNotNull(response.getCompletedAt());

            verify(rideRepository).save(any(Ride.class));

            verify(driverClient)
                    .getDriverProfile(token);

            verify(rideEventPublisher)
                    .publishRideCompleted(any(RideCompletedEvent.class));
        }


        @Test
        @DisplayName("should throw ResourceNotFoundException when ride does not exist")
        void shouldThrowExceptionWhenRideNotFound() {

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.empty());

            assertThrows(
                    ResourceNotFoundException.class,
                    () -> rideService.completeRide(rideId, token)
            );

            verify(rideRepository, never())
                    .save(any(Ride.class));

            verify(driverClient, never())
                    .getDriverProfile(anyString());

            verify(rideEventPublisher, never())
                    .publishRideCompleted(any(RideCompletedEvent.class));
        }


        @Test
        @DisplayName("should throw BadRequestException when ride has not started")
        void shouldThrowExceptionWhenRideNotInProgress() {

            ride.setId(rideId);
            ride.setRideStatus(RideStatus.DRIVER_ARRIVED);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            assertThrows(
                    BadRequestException.class,
                    () -> rideService.completeRide(rideId, token)
            );

            verify(driverClient, never())
                    .getDriverProfile(anyString());

            verify(rideRepository, never())
                    .save(any(Ride.class));

            verify(rideEventPublisher, never())
                    .publishRideCompleted(any(RideCompletedEvent.class));
        }


        @Test
        @DisplayName("should throw BadRequestException when ride is REQUESTED")
        void shouldThrowExceptionWhenRideIsRequested() {

            ride.setId(rideId);
            ride.setRideStatus(RideStatus.REQUESTED);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            assertThrows(
                    BadRequestException.class,
                    () -> rideService.completeRide(rideId, token)
            );

            verify(driverClient, never())
                    .getDriverProfile(anyString());

            verify(rideRepository, never())
                    .save(any(Ride.class));
        }


        @Test
        @DisplayName("should throw BusinessRuleViolationException when driver is not assigned")
        void shouldThrowExceptionWhenDriverIsNotAssigned() {

            ride.setId(rideId);
            ride.setDriverId(999L);
            ride.setRideStatus(RideStatus.IN_PROGRESS);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            assertThrows(
                    BusinessRuleViolationException.class,
                    () -> rideService.completeRide(rideId, token)
            );

            verify(driverClient)
                    .getDriverProfile(token);

            verify(rideRepository, never())
                    .save(any(Ride.class));

            verify(rideEventPublisher, never())
                    .publishRideCompleted(any(RideCompletedEvent.class));
        }


        @Test
        @DisplayName("should save ride with COMPLETED status")
        void shouldSaveRideWithCompletedStatus() {

            ride.setId(rideId);
            ride.setRiderId(riderId);
            ride.setDriverId(driverResponse.getUserId());
            ride.setRideStatus(RideStatus.IN_PROGRESS);
            ride.setActualFare(new BigDecimal("176"));

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.completeRide(rideId, token);

            ArgumentCaptor<Ride> rideCaptor =
                    ArgumentCaptor.forClass(Ride.class);

            verify(rideRepository)
                    .save(rideCaptor.capture());

            Ride savedRide = rideCaptor.getValue();

            assertEquals(
                    RideStatus.COMPLETED,
                    savedRide.getRideStatus()
            );

            assertNotNull(
                    savedRide.getCompletedAt()
            );
        }


        @Test
        @DisplayName("should preserve actual fare when completing ride")
        void shouldPreserveActualFareWhenCompletingRide() {

            BigDecimal fare = new BigDecimal("176");

            ride.setId(rideId);
            ride.setDriverId(driverResponse.getUserId());
            ride.setRideStatus(RideStatus.IN_PROGRESS);
            ride.setActualFare(fare);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.completeRide(rideId, token);

            assertEquals(
                    fare,
                    ride.getActualFare()
            );
        }


        @Test
        @DisplayName("should publish ride completed event")
        void shouldPublishRideCompletedEvent() {

            ride.setId(rideId);
            ride.setRiderId(riderId);
            ride.setDriverId(driverResponse.getUserId());
            ride.setRideStatus(RideStatus.IN_PROGRESS);
            ride.setActualFare(new BigDecimal("176"));

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.completeRide(rideId, token);

            verify(rideEventPublisher)
                    .publishRideCompleted(any(RideCompletedEvent.class));
        }


        @Test
        @DisplayName("should publish completed event with correct ride details")
        void shouldPublishCompletedEventWithCorrectDetails() {

            ride.setId(rideId);
            ride.setRiderId(riderId);
            ride.setDriverId(driverResponse.getUserId());
            ride.setRideStatus(RideStatus.IN_PROGRESS);
            ride.setActualFare(new BigDecimal("176"));

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(driverClient.getDriverProfile(token))
                    .thenReturn(driverResponse);

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.completeRide(rideId, token);

            ArgumentCaptor<RideCompletedEvent> eventCaptor =
                    ArgumentCaptor.forClass(RideCompletedEvent.class);

            verify(rideEventPublisher)
                    .publishRideCompleted(eventCaptor.capture());

            RideCompletedEvent event =
                    eventCaptor.getValue();

            assertEquals(
                    rideId,
                    event.getRideId()
            );

            assertEquals(
                    riderId,
                    event.getRiderId()
            );

            assertEquals(
                    driverResponse.getUserId(),
                    event.getDriverId()
            );

            assertEquals(
                    new BigDecimal("176"),
                    event.getFare()
            );

            assertNotNull(
                    event.getCompletedAt()
            );
        }
    }

    @Nested
    @DisplayName("Update Payment Status Tests")
    class UpdatePaymentStatusTests {

        @Test
        @DisplayName("should update payment status successfully")
        void shouldUpdatePaymentStatusSuccessfully() {

            ride.setId(rideId);
            ride.setPaymentStatus(PaymentStatus.PENDING);

            Long paymentId = 101L;
            String transactionId = "TXN12345";

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            RideResponse response =
                    rideService.updatePaymentStatus(
                            rideId,
                            PaymentStatus.SUCCESS,
                            paymentId,
                            transactionId
                    );

            assertEquals(
                    PaymentStatus.SUCCESS,
                    response.getPaymentStatus()
            );

            assertEquals(
                    paymentId,
                    ride.getPaymentId()
            );

            assertEquals(
                    transactionId,
                    ride.getTransactionId()
            );

            verify(rideRepository).findById(rideId);
            verify(rideRepository).save(ride);
        }


        @Test
        @DisplayName("should throw ResourceNotFoundException when ride does not exist")
        void shouldThrowExceptionWhenRideNotFound() {

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.empty());

            assertThrows(
                    ResourceNotFoundException.class,
                    () -> rideService.updatePaymentStatus(
                            rideId,
                            PaymentStatus.SUCCESS,
                            101L,
                            "TXN12345"
                    )
            );

            verify(rideRepository).findById(rideId);

            verify(rideRepository, never())
                    .save(any(Ride.class));
        }


        @Test
        @DisplayName("should save updated payment status")
        void shouldSaveUpdatedPaymentStatus() {

            ride.setId(rideId);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.updatePaymentStatus(
                    rideId,
                    PaymentStatus.SUCCESS,
                    101L,
                    "TXN12345"
            );

            ArgumentCaptor<Ride> rideCaptor =
                    ArgumentCaptor.forClass(Ride.class);

            verify(rideRepository)
                    .save(rideCaptor.capture());

            Ride savedRide = rideCaptor.getValue();

            assertEquals(
                    PaymentStatus.SUCCESS,
                    savedRide.getPaymentStatus()
            );

            assertEquals(
                    101L,
                    savedRide.getPaymentId()
            );

            assertEquals(
                    "TXN12345",
                    savedRide.getTransactionId()
            );
        }


        @Test
        @DisplayName("should update payment status to FAILED")
        void shouldUpdatePaymentStatusToFailed() {

            ride.setId(rideId);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            RideResponse response =
                    rideService.updatePaymentStatus(
                            rideId,
                            PaymentStatus.FAILED,
                            101L,
                            "TXN_FAILED"
                    );

            assertEquals(
                    PaymentStatus.FAILED,
                    response.getPaymentStatus()
            );

            assertEquals(
                    101L,
                    ride.getPaymentId()
            );

            assertEquals(
                    "TXN_FAILED",
                    ride.getTransactionId()
            );

            verify(rideRepository).save(ride);
        }


        @Test
        @DisplayName("should update payment ID")
        void shouldUpdatePaymentId() {

            ride.setId(rideId);
            ride.setPaymentId(50L);

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.updatePaymentStatus(
                    rideId,
                    PaymentStatus.SUCCESS,
                    200L,
                    "TXN200"
            );

            assertEquals(
                    200L,
                    ride.getPaymentId()
            );
        }


        @Test
        @DisplayName("should update transaction ID")
        void shouldUpdateTransactionId() {

            ride.setId(rideId);
            ride.setTransactionId("OLD_TXN");

            when(rideRepository.findById(rideId))
                    .thenReturn(Optional.of(ride));

            when(rideRepository.save(any(Ride.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            rideService.updatePaymentStatus(
                    rideId,
                    PaymentStatus.SUCCESS,
                    101L,
                    "NEW_TXN"
            );

            assertEquals(
                    "NEW_TXN",
                    ride.getTransactionId()
            );
        }
    }
}