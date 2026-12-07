package com.nexus.nexus_server.product.repository;

import com.nexus.nexus_server.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID> {
}