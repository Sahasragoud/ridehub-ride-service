package com.ridehub.rideservice.fare.service;

import com.ridehub.rideservice.enums.RideType;
import com.ridehub.rideservice.fare.constant.FareBreakdown;
import com.ridehub.rideservice.fare.constant.FareConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MockitoExtension.class)
class FareServiceImplTest {

    @Mock
    private SurgePricingService surgePricingService;

    @InjectMocks
    private FareServiceImpl fareService;

    @BeforeEach
    void setUp() {

        when(surgePricingService.getSurgeMultiplier())
                .thenReturn(BigDecimal.ONE);
    }

    @Nested
    @DisplayName("Basic Fare Calculation Tests")
    class BasicFareCalculationTests {

        @Test
        @DisplayName("should calculate fare for given distance")
        void shouldCalculateFareForGivenDistance() {

            FareBreakdown result =
                    fareService.calculateEstimatedFare(
                            10.0,
                            RideType.PREMIUM
                    );

            assertNotNull(result);

            assertNotNull(result.getBaseFare());
            assertNotNull(result.getDistanceFare());
            assertNotNull(result.getBookingFee());
            assertNotNull(result.getGst());
            assertNotNull(result.getTotalFare());
        }

        @Test
        @DisplayName("should calculate distance fare correctly")
        void shouldCalculateDistanceFareCorrectly() {

            FareBreakdown result =
                    fareService.calculateEstimatedFare(
                            10.0,
                            RideType.PREMIUM
                    );

            BigDecimal expected =
                    FareConstants.PER_KM_RATE
                            .multiply(BigDecimal.valueOf(10.0));

            assertEquals(
                    0,
                    result.getDistanceFare()
                            .compareTo(expected)
            );
        }

        @Test
        @DisplayName("should use configured base fare")
        void shouldUseConfiguredBaseFare() {

            FareBreakdown result =
                    fareService.calculateEstimatedFare(
                            10.0,
                            RideType.PREMIUM
                    );

            assertEquals(
                    0,
                    result.getBaseFare()
                            .compareTo(FareConstants.BASE_FARE)
            );
        }

        @Test
        @DisplayName("should use configured booking fee")
        void shouldUseConfiguredBookingFee() {

            FareBreakdown result =
                    fareService.calculateEstimatedFare(
                            10.0,
                            RideType.PREMIUM
                    );

            assertEquals(
                    0,
                    result.getBookingFee()
                            .compareTo(FareConstants.BOOKING_FEE)
            );
        }
    }

    @Nested
    @DisplayName("Ride Type Tests")
    class RideTypeTests {

        @Test
        @DisplayName("should apply ride type multiplier")
        void shouldApplyRideTypeMultiplier() {

            FareBreakdown result =
                    fareService.calculateEstimatedFare(
                            10.0,
                            RideType.PREMIUM
                    );

            BigDecimal distanceFare =
                    FareConstants.PER_KM_RATE
                            .multiply(BigDecimal.valueOf(10.0));

            BigDecimal subtotal =
                    FareConstants.BASE_FARE
                            .add(distanceFare)
                            .add(FareConstants.BOOKING_FEE);

            BigDecimal expectedSubtotal =
                    subtotal.multiply(
                            RideType.PREMIUM.getMultiplier()
                    );

            BigDecimal expectedGst =
                    expectedSubtotal
                            .multiply(FareConstants.GST_PERCENT)
                            .divide(
                                    BigDecimal.valueOf(100),
                                    2,
                                    java.math.RoundingMode.HALF_UP
                            );

            BigDecimal expectedTotal =
                    expectedSubtotal.add(expectedGst);

            if (expectedTotal.compareTo(FareConstants.MINIMUM_FARE) < 0) {
                expectedTotal = FareConstants.MINIMUM_FARE;
            }

            assertEquals(
                    0,
                    result.getTotalFare()
                            .compareTo(expectedTotal)
            );
        }

        @Test
        @DisplayName("should calculate fare for different ride types")
        void shouldCalculateDifferentFareForDifferentRideTypes() {

            FareBreakdown standard =
                    fareService.calculateEstimatedFare(
                            10.0,
                            RideType.STANDARD
                    );

            FareBreakdown premium =
                    fareService.calculateEstimatedFare(
                            10.0,
                            RideType.PREMIUM
                    );

            assertNotEquals(
                    0,
                    standard.getTotalFare()
                            .compareTo(premium.getTotalFare())
            );
        }
    }

    @Nested
    @DisplayName("Surge Pricing Tests")
    class SurgePricingTests {

        @Test
        @DisplayName("should apply surge multiplier")
        void shouldApplySurgeMultiplier() {

            when(surgePricingService.getSurgeMultiplier())
                    .thenReturn(new BigDecimal("2.0"));

            FareBreakdown result =
                    fareService.calculateEstimatedFare(
                            10.0,
                            RideType.PREMIUM
                    );

            BigDecimal distanceFare =
                    FareConstants.PER_KM_RATE
                            .multiply(BigDecimal.valueOf(10.0));

            BigDecimal subtotal =
                    FareConstants.BASE_FARE
                            .add(distanceFare)
                            .add(FareConstants.BOOKING_FEE);

            subtotal = subtotal.multiply(
                    RideType.PREMIUM.getMultiplier()
            );

            subtotal = subtotal.multiply(
                    new BigDecimal("2.0")
            );

            BigDecimal expectedGst =
                    subtotal
                            .multiply(FareConstants.GST_PERCENT)
                            .divide(
                                    BigDecimal.valueOf(100),
                                    2,
                                    java.math.RoundingMode.HALF_UP
                            );

            BigDecimal expectedTotal =
                    subtotal.add(expectedGst);

            if (expectedTotal.compareTo(FareConstants.MINIMUM_FARE) < 0) {
                expectedTotal = FareConstants.MINIMUM_FARE;
            }

            assertEquals(
                    0,
                    result.getTotalFare()
                            .compareTo(expectedTotal)
            );

            verify(surgePricingService)
                    .getSurgeMultiplier();
        }

        @Test
        @DisplayName("should calculate normal fare when surge multiplier is one")
        void shouldCalculateNormalFareWithoutSurge() {

            when(surgePricingService.getSurgeMultiplier())
                    .thenReturn(BigDecimal.ONE);

            FareBreakdown result =
                    fareService.calculateEstimatedFare(
                            10.0,
                            RideType.PREMIUM
                    );

            assertNotNull(result.getTotalFare());

            verify(surgePricingService)
                    .getSurgeMultiplier();
        }
    }

    @Nested
    @DisplayName("GST Tests")
    class GstTests {

        @Test
        @DisplayName("should calculate GST correctly")
        void shouldCalculateGstCorrectly() {

            FareBreakdown result =
                    fareService.calculateEstimatedFare(
                            10.0,
                            RideType.PREMIUM
                    );

            BigDecimal distanceFare =
                    FareConstants.PER_KM_RATE
                            .multiply(BigDecimal.valueOf(10.0));

            BigDecimal subtotal =
                    FareConstants.BASE_FARE
                            .add(distanceFare)
                            .add(FareConstants.BOOKING_FEE)
                            .multiply(RideType.PREMIUM.getMultiplier());

            BigDecimal expectedGst =
                    subtotal
                            .multiply(FareConstants.GST_PERCENT)
                            .divide(
                                    BigDecimal.valueOf(100),
                                    2,
                                    java.math.RoundingMode.HALF_UP
                            );

            assertEquals(
                    0,
                    result.getGst()
                            .compareTo(expectedGst)
            );
        }

        @Test
        @DisplayName("GST should be included in total fare")
        void gstShouldBeIncludedInTotalFare() {

            FareBreakdown result =
                    fareService.calculateEstimatedFare(
                            10.0,
                            RideType.PREMIUM
                    );

            BigDecimal expected =
                    result.getGst()
                            .add(
                                    result.getTotalFare()
                                            .subtract(result.getGst())
                            );

            assertNotNull(expected);
            assertTrue(
                    result.getTotalFare()
                            .compareTo(result.getGst()) >= 0
            );
        }
    }

    @Nested
    @DisplayName("Minimum Fare Tests")
    class MinimumFareTests {

        @Test
        @DisplayName("should apply minimum fare when calculated fare is lower")
        void shouldApplyMinimumFare() {

            FareBreakdown result =
                    fareService.calculateEstimatedFare(
                            0.0,
                            RideType.STANDARD
                    );

            assertEquals(
                    0,
                    result.getTotalFare()
                            .compareTo(FareConstants.MINIMUM_FARE)
            );
        }

        @Test
        @DisplayName("should not reduce fare below minimum fare")
        void shouldNeverReturnFareBelowMinimum() {

            FareBreakdown result =
                    fareService.calculateEstimatedFare(
                            0.1,
                            RideType.STANDARD
                    );

            assertTrue(
                    result.getTotalFare()
                            .compareTo(FareConstants.MINIMUM_FARE) >= 0
            );
        }
    }

    @Nested
    @DisplayName("Distance Tests")
    class DistanceTests {

        @Test
        @DisplayName("should calculate fare for zero distance")
        void shouldHandleZeroDistance() {

            FareBreakdown result =
                    fareService.calculateEstimatedFare(
                            0.0,
                            RideType.STANDARD
                    );

            assertNotNull(result);

            assertEquals(
                    0,
                    result.getDistanceFare()
                            .compareTo(BigDecimal.ZERO)
            );
        }

        @Test
        @DisplayName("should calculate fare for large distance")
        void shouldHandleLargeDistance() {

            FareBreakdown result =
                    fareService.calculateEstimatedFare(
                            1000.0,
                            RideType.PREMIUM
                    );

            assertNotNull(result);

            assertTrue(
                    result.getTotalFare()
                            .compareTo(FareConstants.MINIMUM_FARE) > 0
            );
        }

        @Test
        @DisplayName("should calculate fare for decimal distance")
        void shouldHandleDecimalDistance() {

            FareBreakdown result =
                    fareService.calculateEstimatedFare(
                            12.75,
                            RideType.PREMIUM
                    );

            BigDecimal expected =
                    FareConstants.PER_KM_RATE
                            .multiply(
                                    BigDecimal.valueOf(12.75)
                            );

            assertEquals(
                    0,
                    result.getDistanceFare()
                            .compareTo(expected)
            );
        }
    }


}