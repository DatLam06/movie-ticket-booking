package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Users;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

//TV5 - Tuần 02

@Repository
public interface UserRepository extends JpaRepository<Users, Integer> {

    Page<Users> findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(String fullName, String email, Pageable pageable);

}