package kurban.softwareProducts.user.service;

import kurban.softwareProducts.common.exception.base.BadRequestException;
import kurban.softwareProducts.common.exception.base.ConflictException;
import kurban.softwareProducts.common.exception.base.ForbiddenException;
import kurban.softwareProducts.common.util.PasswordUtils;
import kurban.softwareProducts.developmentTask.repository.DevelopmentTaskRepository;
import kurban.softwareProducts.softwareProduct.repository.SoftwareProductRepository;
import kurban.softwareProducts.user.exception.UserNotFoundException;
import kurban.softwareProducts.user.mapper.UserMapper;
import kurban.softwareProducts.user.model.User;
import kurban.softwareProducts.user.repository.UserRepository;
import kurban.softwareProducts.user.web.request.CreateUserRequest;
import kurban.softwareProducts.user.web.request.UpdateUserRequest;
import kurban.softwareProducts.user.web.response.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static kurban.softwareProducts.common.security.SecurityUtils.getCurrentUserId;
import static kurban.softwareProducts.common.security.SecurityUtils.isAdmin;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserMapper userMapper;

    private final UserRepository userRepository;
    private final SoftwareProductRepository softwareProductRepository;
    private final DevelopmentTaskRepository developmentTaskRepository;
    private final PasswordEncoder passwordEncoder;

    public List<UserResponse> getUsers() {
        return userRepository.findAll()
                .stream()
                .map(userMapper::toUserResponse)
                .toList();
    }

    public UserResponse getUser(Long userId){
        return userRepository.findById(userId)
                .map(userMapper::toUserResponse)
                .orElseThrow(UserNotFoundException::new);
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {

        if(userRepository.existsByUsername(request.getUsername())){
            throw new ConflictException("Имя занято");
        }

        if (PasswordUtils.isWeak(request.getPassword())) {
            throw new BadRequestException("Пароль: минимум 8 символов, буквы и цифры");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        userRepository.save(user);
        return userMapper.toUserResponse(user);
    }

    @Transactional
    public UserResponse updateUser(Long userId, UpdateUserRequest request) {

        if(!isAdmin() && !getCurrentUserId().equals(userId)){
            throw new ForbiddenException("Вы можете менять только свой профиль");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(UserNotFoundException::new);
        userMapper.updateFromUpdateUserRequest(request, user);
        return userMapper.toUserResponse(user);
    }

    @Transactional
    public void deleteUser(Long userId) {
        if (softwareProductRepository.existsByResponsibleUserId(userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "User " + userId + " is responsible for software products");
        }
        if (developmentTaskRepository.existsByAssigneeUserId(userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "User " + userId + " is assigned to development tasks");
        }
        userRepository.deleteById(userId);
    }
}