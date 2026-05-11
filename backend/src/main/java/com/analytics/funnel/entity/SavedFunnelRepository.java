package com.analytics.funnel.entity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SavedFunnelRepository extends JpaRepository<SavedFunnel, Long> {
    List<SavedFunnel> findByOwnerOrderByCreatedAtDesc(String owner);
}
