
package edu.jsp.ecommerce.service.impl;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import edu.jsp.ecommerce.entity.Address;
import edu.jsp.ecommerce.entity.Cart;
import edu.jsp.ecommerce.entity.CartItem;
import edu.jsp.ecommerce.entity.Inventory;
import edu.jsp.ecommerce.entity.Order;
import edu.jsp.ecommerce.entity.OrderItem;
import edu.jsp.ecommerce.entity.User;
import edu.jsp.ecommerce.enums.OrderStatus;
import edu.jsp.ecommerce.exeception.BadRequestException;
import edu.jsp.ecommerce.exeception.ResourceNotFoundException;
import edu.jsp.ecommerce.repository.AddressRepository;
import edu.jsp.ecommerce.repository.CartRepositroy;
import edu.jsp.ecommerce.repository.OrderRepository;
import edu.jsp.ecommerce.repository.UserRepository;
import edu.jsp.ecommerce.request.OrderRequest;
import edu.jsp.ecommerce.response.OrderResponse;
import edu.jsp.ecommerce.service.CartService;
import edu.jsp.ecommerce.service.OrderService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final CartRepositroy cartRepositroy;
    private final AddressRepository addressRepository;
    private final CartService cartService;

    @Override
    public OrderResponse placeOrder(String email, OrderRequest request) {

        User user = findUser(email);

        Cart cart = cartRepositroy.findByUserId(user.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Cart Not found!!!"));

        if (cart.getItems().isEmpty()) {
            throw new BadRequestException("Cart is empty!!!!");
        }

        Address address;

        if (request.getShippingAddressId() != null) {

            address = addressRepository.findById(request.getShippingAddressId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Address Not found!!!"));

            if (!address.getUser().getId().equals(user.getId())) {
                throw new BadRequestException("Access denied!!!!");
            }

        } else if (request.getNewAddress() != null) {

            List<Address> addresses =
                    addressRepository.findByUserId(user.getId());

            address = Address.builder()
                    .user(user)
                    .fullName(request.getNewAddress().getFullName())
                    .phone(request.getNewAddress().getPhone())
                    .addressLine1(request.getNewAddress().getAddressLine1())
                    .addressLine2(request.getNewAddress().getAddressLine2())
                    .city(request.getNewAddress().getCity())
                    .state(request.getNewAddress().getState())
                    .postalCode(request.getNewAddress().getPostalCode())
                    .country(request.getNewAddress().getCountry())
                    .build();

            if (request.getNewAddress().isDefaultAddress()) {
                addresses.forEach(a -> a.setDefaultAddress(false));
                addressRepository.saveAll(addresses);
                address.setDefaultAddress(true);
            }

            address = addressRepository.save(address);

        } else {

            List<Address> addresses =
                    addressRepository.findByUserId(user.getId());

            address = addresses.stream()
                    .filter(Address::isDefaultAddress)
                    .findFirst()
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "No delivery address found. Please provide an address."));
        }

        List<CartItem> items = cart.getItems();

        List<OrderItem> orderItems = items.stream().map(item -> {

            Inventory inventory = item.getProduct().getInventory();

            if (inventory == null ||
                    inventory.getQuantity() < item.getQuantity()) {
                throw new BadRequestException("Insufficient Quantity!!!!");
            }

            inventory.setQuantity(
                    inventory.getQuantity() - item.getQuantity());

            BigDecimal itemTotal = item.getProduct().getPrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()));

            return OrderItem.builder()
                    .product(item.getProduct())
                    .quantity(item.getQuantity())
                    .unitPrice(item.getProduct().getPrice())
                    .totalPrice(itemTotal)
                    .build();

        }).toList();

        // Calculate the correct order total.
        BigDecimal total = BigDecimal.ZERO;

        for (OrderItem item : orderItems) {
            total = total.add(item.getTotalPrice());
        }

        Order order = Order.builder()
                .user(user)
                .totalAmount(total)
                .shippingAddress(address)
                .paymentMethod(request.getPaymentMethod())
                .trackingNumber(
                        "TRK-" +
                        UUID.randomUUID().toString()
                                .substring(0, 8).toUpperCase())
                .status(OrderStatus.CONFIRMED)
                .items(orderItems)
                .build();

        orderItems.forEach(item -> item.setOrder(order));

        Order saved = orderRepository.save(order);

        cartService.clearCart(email);

        return mapToResponse(saved);
    }

    @Override
    public OrderResponse getOrderById(Long id, String email) {

        User user = findUser(email);

        Order order = orderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found!!!"));

        if (!order.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Access denied!!");
        }

        return mapToResponse(order);
    }

    @Override
    public Page<OrderResponse> getUserOrders(
            String email, Pageable pageable) {

        User user = findUser(email);

        return orderRepository
                .findByUserId(user.getId(), pageable)
                .map(this::mapToResponse);
    }

    @Override
    public Page<OrderResponse> getAllOrders(Pageable pageable) {

        return orderRepository.findAll(pageable)
                .map(this::mapToResponse);
    }

    @Override
    public OrderResponse updateOrderStatus(
            Long id, OrderStatus status) {

        Order order = orderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found!!!"));

        order.setStatus(status);

        return mapToResponse(orderRepository.save(order));
    }

    @Override
    public void cancelOrder(
            Long id, String email, String reason) {

        User user = findUser(email);

        Order order = orderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found: " + id));

        if (!order.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Access denied");
        }

        if (order.getStatus() == OrderStatus.DELIVERED ||
                order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException(
                    "Cannot cancel order in status: " + order.getStatus());
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancellationReason(reason);

        order.getItems().forEach(item -> {
            Inventory inventory = item.getProduct().getInventory();

            if (inventory != null) {
                inventory.setQuantity(
                        inventory.getQuantity() + item.getQuantity());
            }
        });

        orderRepository.save(order);
    }

    private User findUser(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found: " + email));
    }

    public OrderResponse mapToResponse(Order order) {

        List<OrderResponse.OrderItemResponse> items =
                order.getItems().stream().map(item ->

                        OrderResponse.OrderItemResponse.builder()
                                .productId(item.getProduct().getId())
                                .productName(item.getProduct().getName())
                                .thumbnailUrl(
                                        item.getProduct().getThumbnailUrl())
                                .quantity(item.getQuantity())
                                .unitPrice(item.getUnitPrice())
                                .totalPrice(item.getTotalPrice())
                                .build()

                ).toList();

        Address address = order.getShippingAddress();

        OrderResponse.AddressResponse shippingAddress = null;

        if (address != null) {
            shippingAddress = OrderResponse.AddressResponse.builder()
                    .fullName(address.getFullName())
                    .phone(address.getPhone())
                    .addressLine1(address.getAddressLine1())
                    .addressLine2(address.getAddressLine2())
                    .city(address.getCity())
                    .state(address.getState())
                    .postalCode(address.getPostalCode())
                    .country(address.getCountry())
                    .build();
        }

        return OrderResponse.builder()
                .id(order.getId())
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .trackingNumber(order.getTrackingNumber())
                .paymentMethod(order.getPaymentMethod())
                .shippingAddress(shippingAddress)
                .items(items)
                .createdAt(order.getCreatedAt())
                .build();
    }
}
