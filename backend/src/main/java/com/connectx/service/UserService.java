package com.connectx.service;

import com.connectx.dto.DtoMapper;
import com.connectx.dto.request.UpdateProfileRequest;
import com.connectx.dto.response.UserResponse;
import com.connectx.entity.User;
import com.connectx.exception.DuplicateResourceException;
import com.connectx.exception.ResourceNotFoundException;
import com.connectx.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers(Long currentUserId) {
        return userRepository.findByIdNotOrderByUsernameAsc(currentUserId)
            .stream()
            .map(DtoMapper::toUserResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> searchUsers(String query, Long currentUserId) {
        if (query == null || query.trim().isEmpty()) {
            return getAllUsers(currentUserId);
        }
        return userRepository.searchUsers(query.trim(), currentUserId)
            .stream()
            .map(DtoMapper::toUserResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        return DtoMapper.toUserResponse(user);
    }

    @Transactional
    public UserResponse updateProfile(Long currentUserId, UpdateProfileRequest request) {
        User user = userRepository.findById(currentUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (request.getUsername() != null && !request.getUsername().trim().isEmpty()) {
            String newUsername = request.getUsername().trim();
            if (!newUsername.equalsIgnoreCase(user.getUsername())
                && userRepository.existsByUsernameIgnoreCase(newUsername)) {
                throw new DuplicateResourceException("This username is already taken");
            }
            user.setUsername(newUsername);
        }

        if (request.getBio() != null) {
            user.setBio(request.getBio().trim());
        }

        if (request.getProfilePicture() != null) {
            String picture = request.getProfilePicture().trim();
            user.setProfilePicture(picture.isEmpty() ? null : picture);
        }

        User updated = userRepository.save(user);
        return DtoMapper.toUserResponse(updated);
    }
}
