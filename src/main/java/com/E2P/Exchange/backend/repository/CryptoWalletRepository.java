package com.E2P.Exchange.backend.repository;



import com.E2P.Exchange.backend.model.Blockchain;

import com.E2P.Exchange.backend.model.CryptoCurrency;

import com.E2P.Exchange.backend.model.CryptoWallet;

import com.E2P.Exchange.backend.model.User;

import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.stereotype.Repository;


import java.util.List;

import java.util.Optional;


@Repository

public interface CryptoWalletRepository extends JpaRepository<CryptoWallet, Long> {

// Buscar una billetera específica de un usuario por tipo de moneda y blockchain

    Optional<CryptoWallet> findByUserAndCurrencyAndBlockchain(User user, CryptoCurrency currency, Blockchain blockchain);


// Buscar todas las billeteras de un usuario

    List<CryptoWallet> findByUser(User user);


// Buscar una billetera por su dirección

    Optional<CryptoWallet> findByAddress(String address);


}