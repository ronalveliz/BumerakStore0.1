package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.domain.entity.StoreEmployee;
import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.domain.enums.RolName;
import com.BumerakStore.Backend.exception.ResourceNotFoundException;
import com.BumerakStore.Backend.repository.StoreEmployeeRepository;
import com.BumerakStore.Backend.repository.StoreRepository;
import com.BumerakStore.Backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class StoreEmployeeService {

    private final StoreEmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final StoreRepository storeRepository;
    private final StoreAccessService accessService;

    @Transactional
    public void addEmployee(Long storeId, String email, String position) {
        // Ahora esta línea funcionará sin errores
        accessService.assertOwnerOrAdmin(storeId);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con email: " + email));

        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Tienda no encontrada"));

        StoreEmployee emp = StoreEmployee.builder()
                .store(store)
                .user(user)
                .position(position)
                .hiredAt(LocalDateTime.now())
                .build();

        employeeRepository.save(emp);

        // Si el usuario era un cliente, ahora pasa a ser empleado
        if (user.getRol() == RolName.USER) {
            user.setRol(RolName.EMPLEADO);
            userRepository.save(user);
        }
    }
}