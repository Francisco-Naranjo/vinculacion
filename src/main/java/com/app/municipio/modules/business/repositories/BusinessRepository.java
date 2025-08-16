package com.app.municipio.modules.business.repositories;

import com.app.municipio.modules.business.models.Business;
import com.app.municipio.modules.business.models.enums.ValidationStatus;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BusinessRepository extends JpaRepository<Business, Long> {


    @Query("SELECT b FROM Business b WHERE b.category.name = :category")
    Page<Business> findAllByCategory(String category, Pageable pageable);

    @Query("SELECT b FROM Business b WHERE b.category.name = :category AND b.user.id = :UserId")
    Page<Business> findAllByCategoryAndUserId(String category,Long UserId, Pageable pageable);

    @Query("SELECT b FROM Business b WHERE b.user.id = :user_id")
    Page<Business> findAllByUserId(Long user_id, Pageable pageable);

    @Query("SELECT b FROM Business b WHERE b.user.id = :user_id")
    List<Business> findAllByUserId(Long user_id);

    @Query("SELECT b FROM Business b WHERE b.category.name = :category AND b.validationStatus = :status")
    Page<Business> findAllByCategoryAndValidationStatus(String category, ValidationStatus status, Pageable pageable);

    Page<Business> findByValidationStatus(ValidationStatus validationStatus, Pageable pageable);
}
