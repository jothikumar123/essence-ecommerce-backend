
package edu.jsp.ecommerce.service.impl;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.jsp.ecommerce.entity.Cart;
import edu.jsp.ecommerce.entity.CartItem;
import edu.jsp.ecommerce.entity.Product;
import edu.jsp.ecommerce.entity.User;
import edu.jsp.ecommerce.exeception.BadRequestException;
import edu.jsp.ecommerce.exeception.ResourceNotFoundException;
import edu.jsp.ecommerce.repository.CartRepositroy;
import edu.jsp.ecommerce.repository.ProductRepository;
import edu.jsp.ecommerce.repository.UserRepository;
import edu.jsp.ecommerce.response.CartResponse;
import edu.jsp.ecommerce.service.CartService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class CartServiceImpl implements CartService {

    private final CartRepositroy cartRepositroy;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    // GET CART
    @Override
    public CartResponse getCart(String email) {

        Cart cart = getOrCreate(email);

        return mapToResponse(cart);
    }

    // ADD PRODUCT TO CART
    @Override
    public CartResponse addToCart(
            String email,
            Long productId,
            int quantity) {

        if (quantity <= 0) {
            throw new BadRequestException(
                    "Quantity must be greater than zero"
            );
        }

        Cart cart = getOrCreate(email);

        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Product not found: " + productId
                    )
                );

        if (!product.isActive()) {
            throw new BadRequestException(
                    "Product is not available"
            );
        }

        if (product.getInventory() == null) {
            throw new BadRequestException(
                    "Product inventory is not available"
            );
        }

        CartItem existingItem = cart.getItems()
                .stream()
                .filter(item ->
                    item.getProduct().getId().equals(productId)
                )
                .findFirst()
                .orElse(null);

        int existingQuantity = existingItem == null
                ? 0
                : existingItem.getQuantity();

        int requestedQuantity = existingQuantity + quantity;

        if (product.getInventory().getQuantity() < requestedQuantity) {
            throw new BadRequestException(
                    "Only "
                    + product.getInventory().getQuantity()
                    + " items are available in stock"
            );
        }

        if (existingItem != null) {

            existingItem.setQuantity(requestedQuantity);

        } else {

            CartItem newItem = CartItem.builder()
                    .cart(cart)
                    .product(product)
                    .quantity(quantity)
                    .build();

            cart.getItems().add(newItem);
        }

        Cart savedCart = cartRepositroy.save(cart);

        return mapToResponse(savedCart);
    }

    // UPDATE CART ITEM QUANTITY
    @Override
    public CartResponse updateCartItem(
            String email,
            Long cartItemId,
            int quantity) {

        Cart cart = getOrCreate(email);

        CartItem cartItem = cart.getItems()
                .stream()
                .filter(item ->
                    item.getId() != null
                    && item.getId().equals(cartItemId)
                )
                .findFirst()
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Cart item not found: " + cartItemId
                    )
                );

        if (quantity <= 0) {

            cart.getItems().remove(cartItem);

        } else {

            Product product = cartItem.getProduct();

            if (product.getInventory() == null
                    || product.getInventory().getQuantity() < quantity) {

                throw new BadRequestException(
                        "Requested quantity is not available"
                );
            }

            cartItem.setQuantity(quantity);
        }

        Cart savedCart = cartRepositroy.save(cart);

        return mapToResponse(savedCart);
    }

    // REMOVE ITEM FROM CART
    @Override
    public CartResponse removeFromCart(
            String email,
            Long cartItemId) {

        Cart cart = getOrCreate(email);

        CartItem cartItem = cart.getItems()
                .stream()
                .filter(item ->
                    item.getId() != null
                    && item.getId().equals(cartItemId)
                )
                .findFirst()
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Cart item not found: " + cartItemId
                    )
                );

        cart.getItems().remove(cartItem);

        Cart savedCart = cartRepositroy.save(cart);

        return mapToResponse(savedCart);
    }

    // CLEAR CART
    @Override
    public void clearCart(String email) {

        Cart cart = getOrCreate(email);

        cart.getItems().clear();

        cartRepositroy.save(cart);
    }

    // FIND EXISTING CART OR CREATE NEW CART
    private Cart getOrCreate(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "User not found: " + email
                    )
                );

        return cartRepositroy.findByUserId(user.getId())
                .orElseGet(() -> {
                    Cart newCart = Cart.builder()
                            .user(user)
                            .build();

                    return cartRepositroy.save(newCart);
                });
    }

    // MAP CART ENTITY TO RESPONSE
    public CartResponse mapToResponse(Cart cart) {

        List<CartResponse.CartItemResponse> items =
                cart.getItems()
                        .stream()
                        .map(item -> {

                            BigDecimal subtotal =
                                    item.getProduct()
                                            .getPrice()
                                            .multiply(
                                                BigDecimal.valueOf(
                                                    item.getQuantity()
                                                )
                                            );

                            return CartResponse.CartItemResponse.builder()
                                    .cartItemId(item.getId())
                                    .productId(
                                        item.getProduct().getId()
                                    )
                                    .productName(
                                        item.getProduct().getName()
                                    )
                                    .thumbnailUrl(
                                        item.getProduct().getThumbnailUrl()
                                    )
                                    .unitPrice(
                                        item.getProduct().getPrice()
                                    )
                                    .quantity(item.getQuantity())
                                    .subTotal(subtotal)
                                    .build();
                        })
                        .toList();

        BigDecimal totalAmount = BigDecimal.ZERO;
        int totalQuantity = 0;

        for (CartResponse.CartItemResponse item : items) {

            totalAmount = totalAmount.add(item.getSubTotal());

            totalQuantity += item.getQuantity();
        }

        return CartResponse.builder()
                .cartId(cart.getId())
                .items(items)
                .totalAmount(totalAmount)
                .totalItems(totalQuantity)
                .build();
    }
}
