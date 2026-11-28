package com.shopsphere.delivery.service;

import com.shopsphere.delivery.entity.Shipment;
import com.shopsphere.delivery.entity.TrackingEvent;
import com.shopsphere.delivery.repository.ShipmentRepository;
import com.shopsphere.delivery.repository.TrackingEventRepository;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class DeliveryService {

    private final ShipmentRepository shipmentRepository;
    private final TrackingEventRepository eventRepository;
    private final OrderRepository orderRepository;

    public DeliveryService(ShipmentRepository shipmentRepository,
                           TrackingEventRepository eventRepository,
                           OrderRepository orderRepository) {
        this.shipmentRepository = shipmentRepository;
        this.eventRepository = eventRepository;
        this.orderRepository = orderRepository;
    }

    // FR-DT-01 to FR-DT-03: Create shipment upon confirmed & paid order
    @Transactional
    public Shipment createShipmentForOrder(Order order) {
        if (order.getPaymentStatus() != Order.PaymentStatus.PAID) {
            throw new IllegalStateException("Shipment requires confirmed payment");
        }

        Optional<Shipment> existing = shipmentRepository.findByOrderId(order.getId());
        if (existing.isPresent()) {
            return existing.get();
        }

        String shipmentNo = "SHP-" + System.currentTimeMillis();
        String trackingNo = "TRK-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();

        Shipment shipment = new Shipment();
        shipment.setOrder(order);
        shipment.setShipmentNo(shipmentNo);
        shipment.setTrackingNo(trackingNo);
        shipment.setStatus(Shipment.ShipmentStatus.CREATED);
        shipment.setServiceLabel("Internal Simulator");
        shipment.setDeliveryAddressSnapshot(order.getShippingAddressSnapshot());
        shipment = shipmentRepository.save(shipment);

        // Append initial CREATED event (FR-DT-03)
        TrackingEvent initEvent = new TrackingEvent(
                shipment,
                Shipment.ShipmentStatus.CREATED,
                "Central Fulfillment Hub",
                "Order received and shipment record registered in internal simulator."
        );
        eventRepository.save(initEvent);
        shipment.getEvents().add(initEvent);

        return shipment;
    }

    // FR-DT-04 & FR-DT-05: Admin advances shipment sequentially
    @Transactional
    public Shipment advanceShipmentStatus(Long shipmentId) {
        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Shipment not found"));

        Shipment.ShipmentStatus current = shipment.getStatus();
        Shipment.ShipmentStatus next;
        String location;
        String desc;

        switch (current) {
            case CREATED -> {
                next = Shipment.ShipmentStatus.PACKED;
                location = "Regional Fulfillment Center";
                desc = "Items verified, packed and labeled for dispatch.";
                shipment.getOrder().setOrderStatus(Order.OrderStatus.PACKED);
            }
            case PACKED -> {
                next = Shipment.ShipmentStatus.DISPATCHED;
                location = "Logistics Hub";
                desc = "Handed over to internal transit fleet.";
                shipment.getOrder().setOrderStatus(Order.OrderStatus.SHIPPED);
            }
            case DISPATCHED -> {
                next = Shipment.ShipmentStatus.IN_TRANSIT;
                location = "Sorting Terminal (Kolkata Hub)";
                desc = "Package in transit to nearest local delivery hub.";
                shipment.getOrder().setOrderStatus(Order.OrderStatus.SHIPPED);
            }
            case IN_TRANSIT -> {
                next = Shipment.ShipmentStatus.OUT_FOR_DELIVERY;
                location = "Local Delivery Station";
                desc = "Out for delivery with assigned delivery agent.";
                shipment.getOrder().setOrderStatus(Order.OrderStatus.OUT_FOR_DELIVERY);
            }
            case OUT_FOR_DELIVERY -> {
                next = Shipment.ShipmentStatus.DELIVERED;
                location = "Customer Delivery Address";
                desc = "Package delivered safely to customer.";
                shipment.setDeliveredAt(LocalDateTime.now());
                shipment.getOrder().setOrderStatus(Order.OrderStatus.DELIVERED);
                shipment.getOrder().setDeliveredAt(LocalDateTime.now());
            }
            default -> throw new IllegalStateException("Shipment is already at terminal state: " + current);
        }

        shipment.setStatus(next);
        orderRepository.save(shipment.getOrder());
        shipmentRepository.save(shipment);

        TrackingEvent event = new TrackingEvent(shipment, next, location, desc);
        eventRepository.save(event);
        shipment.getEvents().add(event);

        return shipment;
    }

    public Optional<Shipment> getShipmentForOrder(Long orderId) {
        return shipmentRepository.findByOrderId(orderId);
    }
}
