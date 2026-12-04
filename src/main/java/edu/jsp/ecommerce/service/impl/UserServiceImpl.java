
package edu.jsp.ecommerce.service.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import edu.jsp.ecommerce.entity.RoleEntity;
import edu.jsp.ecommerce.entity.Seller;
import edu.jsp.ecommerce.entity.User;
import edu.jsp.ecommerce.enums.Role;
import edu.jsp.ecommerce.exeception.BadRequestException;
import edu.jsp.ecommerce.exeception.ResourceNotFoundException;
import edu.jsp.ecommerce.repository.RoleEntityRepository;
import edu.jsp.ecommerce.repository.SellerRepository;
import edu.jsp.ecommerce.repository.UserRepository;
import edu.jsp.ecommerce.request.LoginRequest;
import edu.jsp.ecommerce.request.RegisterRequest;
import edu.jsp.ecommerce.response.UserResponse;
import edu.jsp.ecommerce.service.UserService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleEntityRepository roleEntityRepository;
    private final SellerRepository sellerRepository;

    // REGISTER USER
    @Override
    public User register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email Already exists!!!");
        }

        HashSet<RoleEntity> roles = new HashSet<>();

        if (request.getRoles() != null) {
            request.getRoles().stream()
                    .filter(r -> r != Role.ROLE_ADMIN)
                    .forEach(r ->
                        roleEntityRepository.findByName(r)
                                .ifPresent(roles::add)
                    );
        }

        if (roles.isEmpty()) {
            roleEntityRepository.findByName(Role.ROLE_CUSTOMER)
                    .ifPresent(roles::add);
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(request.getPassword())
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .phone(request.getPhoneNumber())
                .roles(roles)
                .build();

        user = userRepository.save(user);

        Boolean isSeller = roles.stream()
                .anyMatch(r -> r.getName() == Role.ROLE_SELLER);

        if (isSeller) {
            Seller seller = Seller.builder()
                    .user(user)
                    .businessName(user.getFirstName() + " store!!!")
                    .approved(true)
                    .build();

            sellerRepository.save(seller);
        }

        return user;
    }

    // LOGIN USER
    @Override
    public UserResponse login(LoginRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                    new BadRequestException("Invalid email or password")
                );

        if (!user.getPassword().equals(request.getPassword())) {
            throw new BadRequestException("Invalid email or password");
        }

        if (!user.isAccountEnabled()) {
            throw new BadRequestException("Your account is disabled");
        }

        if (user.isAccountLocked()) {
            throw new BadRequestException("Your account is locked");
        }

        return mapToResponse(user);
    }

    // GET USER PROFILE
    @Override
    public UserResponse getProfile(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                    new ResourceNotFoundException(email + " not found!!!")
                );

        return mapToResponse(user);
    }

    // GET USER BY ID
    @Override
    public UserResponse getUserById(Long id) {

        return mapToResponse(findbyId(id));
    }

    // GET ALL USERS
    @Override
    public List<UserResponse> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // ADD ROLE
    @Override
    public void addRole(Long userId, Role role) {

        User user = findbyId(userId);

        RoleEntity roleEntity = roleEntityRepository.findByName(role)
                .orElseThrow(() ->
                    new ResourceNotFoundException(role + " not found!!!")
                );

        user.getRoles().add(roleEntity);

        userRepository.save(user);
    }

    // REMOVE ROLE
    @Override
    public void removeRole(Long userId, Role role) {

        User user = findbyId(userId);

        if (user.getRoles().size() <= 1) {
            throw new BadRequestException(
                    "User should have at least one role"
            );
        }

        RoleEntity roleEntity = roleEntityRepository.findByName(role)
                .orElseThrow(() ->
                    new ResourceNotFoundException(role + " not found!!!")
                );

        user.getRoles().removeIf(
                r -> r.getName() == roleEntity.getName()
        );

        userRepository.save(user);
    }

    // ENABLE / DISABLE USER
    @Override
    public void toggleUserEnabled(Long userId) {

        User user = findbyId(userId);

        user.setAccountEnabled(!user.isAccountEnabled());

        userRepository.save(user);
    }

    // FIND USER BY ID
    private User findbyId(long id) {

        return userRepository.findById(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(id + " not found!!!")
                );
    }

    // MAP USER ENTITY TO RESPONSE
    public UserResponse mapToResponse(User user) {

        HashSet<Role> roles = new HashSet<>();

        Set<RoleEntity> roleEntities = user.getRoles();

        for (RoleEntity roleEntity : roleEntities) {
            roles.add(roleEntity.getName());
        }

        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .phoneNumber(user.getPhone())
                .profilePictureUrl(user.getProfilePictureUrl())
                .emailVerified(user.isEmailVerfied())
                .accountEnabled(user.isAccountEnabled())
                .roles(roles)
                .createdAt(user.getCreatedAt())
                .build();
    }
}
