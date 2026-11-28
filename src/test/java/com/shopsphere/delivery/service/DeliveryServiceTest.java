package com.shopsphere.delivery.service;

import com.shopsphere.delivery.entity.Shipment;
import com.shopsphere.delivery.entity.TrackingEvent;
import com.shopsphere.delivery.repository.ShipmentRepository;
import com.shopsphere.delivery.repository.TrackingEventRepository;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeliveryServiceTest {

    @Mock
    private ShipmentRepository shipmentRepository;

    @Mock
    private TrackingEventRepository eventRepository;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private DeliveryService deliveryService;

    private Order order;

    @BeforeEach
    void setUp() {
        order = new Order();
        order.setId(10L);
        order.setOrderNo("ORD-TEST-001");
        order.setPaymentStatus(Order.PaymentStatus.PAID);
        order.setOrderStatus(Order.OrderStatus.CONFIRMED);
        order.setShippingAddressSnapshot("123 Test St, Kolkata");
    }

    @Test
    void createShipmentForOrder_Success() {
        when(shipmentRepository.findByOrderId(order.getId())).thenReturn(Optional.empty());
        when(shipmentRepository.save(any(Shipment.class))).thenAnswer(inv -> {
            Shipment s = inv.getArgument(0);
            s.setId(100L);
            return s;
        });

        Shipment shipment = deliveryService.createShipmentForOrder(order);

        assertThat(shipment).isNotNull();
        assertThat(shipment.getStatus()).isEqualTo(Shipment.ShipmentStatus.CREATED);
        assertThat(shipment.getTrackingNo()).startsWith("TRK-");
        assertThat(shipment.getShipmentNo()).startsWith("SHP-");
        verify(eventRepository, times(1)).save(any(TrackingEvent.class));
    }

    @Test
    void createShipmentForOrder_UnpaidFails() {
        order.setPaymentStatus(Order.PaymentStatus.PENDING);

        assertThatThrownBy(() -> deliveryService.createShipmentForOrder(order))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("confirmed payment");
    }

    @Test
    void advanceShipmentStatus_SequentialProgression() {
        Shipment shipment = new Shipment();
        shipment.setId(100L);
        shipment.setOrder(order);
        shipment.setStatus(Shipment.ShipmentStatus.CREATED);

        when(shipmentRepository.findById(100L)).thenReturn(Optional.of(shipment));
        when(shipmentRepository.save(any(Shipment.class))).thenReturn(shipment);

        // CREATED -> PACKED
        Shipment s1 = deliveryService.advanceShipmentStatus(100L);
        assertThat(s1.getStatus()).isEqualTo(Shipment.ShipmentStatus.PACKED);
        assertThat(order.getOrderStatus()).isEqualTo(Order.OrderStatus.PACKED);

        // PACKED -> DISPATCHED
        Shipment s2 = deliveryService.advanceShipmentStatus(100L);
        assertThat(s2.getStatus()).isEqualTo(Shipment.ShipmentStatus.DISPATCHED);
        assertThat(order.getOrderStatus()).isEqualTo(Order.OrderStatus.SHIPPED);

        // DISPATCHED -> IN_TRANSIT
        Shipment s3 = deliveryService.advanceShipmentStatus(100L);
        assertThat(s3.getStatus()).isEqualTo(Shipment.ShipmentStatus.IN_TRANSIT);

        // IN_TRANSIT -> OUT_FOR_DELIVERY
        Shipment s4 = deliveryService.advanceShipmentStatus(100L);
        assertThat(s4.getStatus()).isEqualTo(Shipment.ShipmentStatus.OUT_FOR_DELIVERY);
        assertThat(order.getOrderStatus()).isEqualTo(Order.OrderStatus.OUT_FOR_DELIVERY);

        // OUT_FOR_DELIVERY -> DELIVERED
        Shipment s5 = deliveryService.advanceShipmentStatus(100L);
        assertThat(s5.getStatus()).isEqualTo(Shipment.ShipmentStatus.DELIVERED);
        assertThat(order.getOrderStatus()).isEqualTo(Order.OrderStatus.DELIVERED);
        assertThat(shipment.getDeliveredAt()).isNotNull();

        // Terminal state should throw
        assertThatThrownBy(() -> deliveryService.advanceShipmentStatus(100L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("terminal state");
    }
}
