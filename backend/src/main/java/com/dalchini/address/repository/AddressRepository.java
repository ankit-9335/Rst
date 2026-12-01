package com.dalchini.address.repository;

import com.dalchini.address.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AddressRepository extends JpaRepository<Address, Long> {
    List<Address> findByUserIdAndDeletedAtIsNullOrderByIsDefaultDesc(Long userId);
    Optional<Address> findByIdAndUserId(Long id, Long userId);
    Optional<Address> findByIdAndUserIdAndDeletedAtIsNull(Long id, Long userId);
    long countByUserIdAndDeletedAtIsNull(Long userId);
}
