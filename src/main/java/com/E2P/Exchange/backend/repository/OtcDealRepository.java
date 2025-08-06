package com.E2P.Exchange.backend.repository;




import com.E2P.Exchange.backend.model.OtcDeal;

import com.E2P.Exchange.backend.model.User;

import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Page;

import org.springframework.data.domain.Pageable;


@Repository

public interface OtcDealRepository extends JpaRepository<OtcDeal, Long> {

// Buscar ofertas OTC iniciadas por un usuario

    Page<OtcDeal> findByInitiatorUserOrderByProposalTimeDesc(User initiatorUser, Pageable pageable);


// Puedes añadir búsquedas por estado si lo necesitas

// List<OtcDeal> findByStatus(OtcDealStatus status);

}