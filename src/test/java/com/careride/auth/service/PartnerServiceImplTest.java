package com.careride.auth.service;

import com.careride.auth.dto.CreatePartnerRequest;
import com.careride.user.dto.UserResponse;
import com.careride.user.entity.Role;
import com.careride.user.entity.User;
import com.careride.user.mapper.UserMapper;
import com.careride.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PartnerServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private UserMapper userMapper;
    @InjectMocks
    private PartnerServiceImpl service;

    @Test
    void createsPartnerWithHashedPassword() {
        CreatePartnerRequest request = new CreatePartnerRequest(
                "  Partner@Example.com ", "Partner@123", null, null);

        when(userRepository.existsByEmail("partner@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Partner@123")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userMapper.toResponse(any(User.class))).thenReturn(new UserResponse(
                1L, "partner", "partner@example.com", "", Role.PARTNER));

        UserResponse response = service.createPartner(request);

        assertThat(response.role()).isEqualTo(Role.PARTNER);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("partner@example.com");
        assertThat(captor.getValue().getName()).isEqualTo("partner");
        assertThat(captor.getValue().getPassword()).isEqualTo("hashed-password");
        assertThat(captor.getValue().getRole()).isEqualTo(Role.PARTNER);
    }

    @Test
    void rejectsDuplicateEmail() {
        when(userRepository.existsByEmail("partner@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.createPartner(
                new CreatePartnerRequest("partner@example.com", "Partner@123", null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Email is already registered");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void listsPartners() {
        User partner = User.builder().id(1L).email("partner@example.com").role(Role.PARTNER).build();
        UserResponse response = new UserResponse(1L, "partner", "partner@example.com", "", Role.PARTNER);
        when(userRepository.findByRoleOrderByIdDesc(Role.PARTNER)).thenReturn(List.of(partner));
        when(userMapper.toResponse(partner)).thenReturn(response);

        assertThat(service.listPartners()).containsExactly(response);
    }
}
