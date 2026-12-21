package com.careride.auth.service;

import com.careride.auth.dto.CreatePartnerRequest;
import com.careride.user.dto.UserResponse;
import com.careride.user.entity.Role;
import com.careride.user.entity.User;
import com.careride.user.mapper.UserMapper;
import com.careride.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class PartnerServiceImpl implements PartnerService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> listPartners() {
        return userRepository.findByRoleOrderByIdDesc(Role.PARTNER).stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public UserResponse createPartner(CreatePartnerRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email is already registered");
        }

        String name = request.name() == null || request.name().isBlank()
                ? email.substring(0, email.indexOf('@'))
                : request.name().trim();
        User partner = userRepository.save(User.builder()
                .name(name)
                .email(email)
                .phone(request.phone() == null ? "" : request.phone().trim())
                .password(passwordEncoder.encode(request.password()))
                .role(Role.PARTNER)
                .build());
        return userMapper.toResponse(partner);
    }
}
