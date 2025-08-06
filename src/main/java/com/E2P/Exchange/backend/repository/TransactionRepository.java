package com.E2P.Exchange.backend.repository;



import com.E2P.Exchange.backend.model.Transaction;

import com.E2P.Exchange.backend.model.User;

import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Page;

import org.springframework.data.domain.Pageable;


@Repository

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

// Obtener transacciones por usuario

    Page<Transaction> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);


// También puedes añadir métodos para buscar por estado, tipo, etc.

// List<Transaction> findByUserAndStatus(User user, TransactionStatus status);

}